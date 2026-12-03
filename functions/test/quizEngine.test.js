import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";

// Lightweight self-contained runner that validates the TypeScript-compiled quizEngine or pure logic.
// When `lib/quizEngine.js` is built, we test it directly; otherwise we compile or validate via node.
let engine;
const libPath = path.resolve(import.meta.dirname, "../lib/quizEngine.js");
if (fs.existsSync(libPath)) {
  engine = await import(libPath);
} else {
  // Load via TypeScript strip/fallback or fail loudly if neither exists
  const ts = await import("typescript").catch(() => null);
  if (ts) {
    const src = fs.readFileSync(path.resolve(import.meta.dirname, "../src/quizEngine.ts"), "utf8");
    const transpiled = ts.default.transpileModule(src, {
      compilerOptions: { module: ts.default.ModuleKind.CommonJS, target: ts.default.ScriptTarget.ES2022 },
    });
    const m = { exports: {} };
    const fn = new Function("exports", "require", "module", transpiled.outputText);
    const { createRequire } = await import("node:module");
    fn(m.exports, createRequire(import.meta.url), m);
    engine = m.exports;
  } else {
    throw new Error("Neither functions/lib/quizEngine.js nor typescript compiler is available. Run npm run build first.");
  }
}

function makeSampleQuestions(count = 12) {
  return Array.from({ length: count }, (_, idx) => ({
    id: `q_${idx + 1}`,
    subjectId: "math",
    bankId: "bank_1",
    questionTextEn: `Question ${idx + 1}`,
    questionTextBn: `প্রশ্ন ${idx + 1}`,
    optionAEn: `OptA_${idx + 1}`,
    optionBEn: `OptB_${idx + 1}`,
    optionCEn: `OptC_${idx + 1}`,
    optionDEn: `OptD_${idx + 1}`,
    optionABn: `ক_${idx + 1}`,
    optionBBn: `খ_${idx + 1}`,
    optionCBn: `গ_${idx + 1}`,
    optionDBn: `ঘ_${idx + 1}`,
    correctOption: ["A", "B", "C", "D"][idx % 4],
    explanationEn: `Explanation ${idx + 1}`,
    explanationBn: `ব্যাখ্যা ${idx + 1}`,
    difficulty: idx % 3 === 0 ? "easy" : idx % 3 === 1 ? "medium" : "hard",
    marks: 2,
    negativeMarks: 0.5,
    status: "approved",
  }));
}

test("selectQuestionsForSession picks exact requested count without replacement", () => {
  const pool = makeSampleQuestions(12);
  pool[0].status = "draft"; // Should be ignored
  const selected = engine.selectQuestionsForSession(pool, 10, "mixed");
  assert.equal(selected.length, 10);
  const uniqueIds = new Set(selected.map((q) => q.id));
  assert.equal(uniqueIds.size, 10);
  assert.ok(!uniqueIds.has("q_1"), "Draft questions must never be selected");
});

test("shuffleQuestionOptions strips answer keys from client payload and remaps private key accurately", () => {
  const q = makeSampleQuestions(1)[0];
  q.correctOption = "C"; // OptC_1
  for (let run = 0; run < 20; run++) {
    const { clientQuestion, privateKey } = engine.shuffleQuestionOptions(q, 1, 2, 0.5);
    assert.equal("correctOption" in clientQuestion, false, "Client payload must not contain correctOption");
    assert.equal("explanationEn" in clientQuestion, false, "Client payload must not contain explanation");
    const mappedText = clientQuestion[`option${privateKey.correctOption}En`];
    assert.equal(mappedText, "OptC_1", "Remapped correctOption must point to original correct text");
  }
});

test("gradeQuizSession computes score, negative marking, skipped count, accuracy, and pass status", () => {
  const pool = makeSampleQuestions(4);
  const clientQuestions = [];
  const privateKeys = {};
  pool.forEach((q, idx) => {
    const res = engine.shuffleQuestionOptions(q, idx + 1, 2, 0.5);
    clientQuestions.push(res.clientQuestion);
    privateKeys[q.id] = res.privateKey;
  });

  // q_1 correct (+2), q_2 incorrect (-0.5), q_3 correct (+2), q_4 skipped (0) -> total 3.5 / 8 = 43.75%
  const wrongOpt = privateKeys["q_2"].correctOption === "A" ? "B" : "A";
  const responses = {
    q_1: { questionId: "q_1", selectedOption: privateKeys["q_1"].correctOption, locked: true },
    q_2: { questionId: "q_2", selectedOption: wrongOpt, locked: true },
    q_3: { questionId: "q_3", selectedOption: privateKeys["q_3"].correctOption, locked: true },
  };

  const summary = engine.gradeQuizSession({
    userId: "student_1",
    sessionQuestions: clientQuestions,
    privateKeys,
    responses,
    passPercentage: 40,
    answersReleased: true,
  });

  assert.equal(summary.correctCount, 2);
  assert.equal(summary.incorrectCount, 1);
  assert.equal(summary.skippedCount, 1);
  assert.equal(summary.score, 3.5);
  assert.equal(summary.totalMarks, 8);
  assert.equal(summary.percentage, 43.75);
  assert.equal(summary.passed, true);
  assert.equal(summary.accuracy, 66.67);
});

test("isSessionExpired respects grace window", () => {
  const expiresAt = 1_000_000;
  assert.equal(engine.isSessionExpired(expiresAt, 1_010_000, 15_000), false);
  assert.equal(engine.isSessionExpired(expiresAt, 1_020_000, 15_000), true);
});

test("parseAndValidateImportPayload validates CSV, detects duplicates, and catches bad rows", () => {
  const csv = [
    "questionTextEn,questionTextBn,optionAEn,optionBEn,optionCEn,optionDEn,correctOption,difficulty,marks,negativeMarks",
    "Capital of Bangladesh?,বাংলাদেশের রাজধানী?,Dhaka,Chittagong,Sylhet,Rajshahi,A,easy,1,0",
    "Capital of Bangladesh?,বাংলাদেশের রাজধানী?,Dhaka,Chittagong,Sylhet,Rajshahi,A,easy,1,0",
    "Broken Row,ত্রুটিপূর্ণ,A,B,C,D,Z,medium,1,0",
  ].join("\n");

  const parsed = engine.parseAndValidateImportPayload({
    rawContent: csv,
    format: "csv",
    subjectId: "gk",
    bankId: "bank_gk",
  });

  assert.equal(parsed.validItems.length, 1);
  assert.deepEqual(parsed.duplicateRows, [2]);
  assert.equal(parsed.errors.length, 1);
  assert.equal(parsed.errors[0].row, 3);
});

test("maskSecret hides full API key while showing last 4 chars", () => {
  assert.equal(engine.maskSecret("AIzaSy1234567890ABCD"), "••••••ABCD");
  assert.equal(engine.maskSecret(""), "");
});

test("formatBdtCurrency formats Taka cleanly in EN and BN", () => {
  assert.equal(engine.formatBdtCurrency(150, "en"), "৳150");
  assert.equal(engine.formatBdtCurrency(150, "bn"), "৳১৫০");
  assert.equal(engine.formatBdtCurrency(-10, "en"), "৳0");
});

test("checkPaidPackAccess enforces unlock for paid_pack and approved_access while allowing free", () => {
  assert.deepEqual(
    engine.checkPaidPackAccess({ accessType: "free", priceBdt: 0, hasActiveUnlock: false }),
    { allowed: true }
  );
  const locked = engine.checkPaidPackAccess({ accessType: "paid_pack", priceBdt: 200, hasActiveUnlock: false });
  assert.equal(locked.allowed, false);
  assert.match(locked.reason, /৳200/);
  assert.deepEqual(
    engine.checkPaidPackAccess({ accessType: "paid_pack", priceBdt: 200, hasActiveUnlock: true }),
    { allowed: true }
  );
});

test("validateLearningPointsMutation enforces non-negative redemption & reversal math", () => {
  assert.deepEqual(
    engine.validateLearningPointsMutation({ availablePoints: 100, delta: 250, operation: "grant" }),
    { nextAvailable: 350, earnedDelta: 250, redeemedDelta: 0 }
  );
  assert.deepEqual(
    engine.validateLearningPointsMutation({ availablePoints: 350, delta: 150, operation: "redeem" }),
    { nextAvailable: 200, earnedDelta: 0, redeemedDelta: 150 }
  );
  assert.throws(() =>
    engine.validateLearningPointsMutation({ availablePoints: 50, delta: 100, operation: "redeem" })
  );
  assert.deepEqual(
    engine.validateLearningPointsMutation({ availablePoints: 200, delta: 50, operation: "reversal" }),
    { nextAvailable: 150, earnedDelta: -50, redeemedDelta: 0 }
  );
});

test("sanitizeHomeSectionOrder keeps allowlisted sections deduplicated with fallbacks", () => {
  const cleaned = engine.sanitizeHomeSectionOrder([
    "paid_packs",
    "evil_injected_section",
    "hero_slider",
    "paid_packs",
  ]);
  assert.equal(cleaned[0], "paid_packs");
  assert.equal(cleaned[1], "hero_slider");
  assert.equal(cleaned.includes("evil_injected_section"), false);
  assert.equal(cleaned.length, engine.ALLOWLISTED_HOME_SECTIONS.length);
});

test("buildLeaderboardRankings aggregates best scores and masks student names without PII", () => {
  const rankings = engine.buildLeaderboardRankings({
    callerUid: "u2",
    rows: [
      {
        userId: "u1",
        displayName: "Sadia Afrin Rahman",
        sheetId: "sh1",
        titleEn: "Physics",
        titleBn: "পদার্থবিজ্ঞান",
        score: 8,
        totalMarks: 10,
        percentage: 80,
        accuracy: 80,
        timeTakenSeconds: 120,
      },
      {
        userId: "u1",
        displayName: "Sadia Afrin Rahman",
        sheetId: "sh1",
        titleEn: "Physics",
        titleBn: "পদার্থবিজ্ঞান",
        score: 9.5,
        totalMarks: 10,
        percentage: 95,
        accuracy: 95,
        timeTakenSeconds: 95,
      },
      {
        userId: "u2",
        displayName: "Tariq",
        sheetId: "sh1",
        titleEn: "Physics",
        titleBn: "পদার্থবিজ্ঞান",
        score: 9,
        totalMarks: 10,
        percentage: 90,
        accuracy: 90,
        timeTakenSeconds: 110,
      },
    ],
  });
  assert.equal(rankings.length, 2);
  assert.equal(rankings[0].rank, 1);
  assert.equal(rankings[0].maskedName, "Sadia R.");
  assert.equal(rankings[0].bestPercentage, 95);
  assert.equal(rankings[0].attemptsCount, 2);
  assert.equal(rankings[0].isCurrentUser, false);
  assert.equal(rankings[1].rank, 2);
  assert.equal(rankings[1].isCurrentUser, true);
  assert.equal("userId" in rankings[0], false, "Raw UID must not be leaked on student leaderboard");
});

test("hashWithdrawPin and verifyWithdrawPin use scrypt + timingSafeEqual safely", () => {
  const { pinHash, pinSalt } = engine.hashWithdrawPin("4829");
  assert.ok(pinHash.length >= 64);
  assert.ok(pinSalt.length >= 32);
  assert.equal(engine.verifyWithdrawPin("4829", pinHash, pinSalt), true);
  assert.equal(engine.verifyWithdrawPin("9999", pinHash, pinSalt), false);
  assert.throws(() => engine.hashWithdrawPin("12a"));
  assert.throws(() => engine.hashWithdrawPin("123"));
});

test("wallet deposit, withdraw split, refund, purchase, and quiz reward math", () => {
  const afterDeposit = engine.computeDepositCredit({
    addMoneyBalance: 100,
    rewardBalance: 20,
    amount: 50,
    minDeposit: 20,
    maxDeposit: 10000,
  });
  assert.deepEqual(afterDeposit, { addMoneyBalance: 150, rewardBalance: 20, totalBalance: 170 });

  const afterWithdraw = engine.computeWithdrawalDebit({
    addMoneyBalance: 150,
    rewardBalance: 20,
    amount: 100,
    minWithdraw: 50,
    maxWithdraw: 5000,
  });
  assert.deepEqual(afterWithdraw, {
    addMoneyBalance: 70,
    rewardBalance: 0,
    totalBalance: 70,
    fromAddMoney: 80,
    fromReward: 20,
  });

  const afterRefund = engine.computeWithdrawalRefund({
    addMoneyBalance: afterWithdraw.addMoneyBalance,
    rewardBalance: afterWithdraw.rewardBalance,
    fromAddMoney: afterWithdraw.fromAddMoney,
    fromReward: afterWithdraw.fromReward,
    amount: 100,
  });
  assert.deepEqual(afterRefund, { addMoneyBalance: 150, rewardBalance: 20, totalBalance: 170 });

  const afterPurchase = engine.computeQuizPurchaseDebit({
    addMoneyBalance: 150,
    rewardBalance: 20,
    priceBdt: 160,
  });
  assert.deepEqual(afterPurchase, { addMoneyBalance: 0, rewardBalance: 10, totalBalance: 10 });

  const afterReward = engine.computeQuizRewardCredit({
    addMoneyBalance: 0,
    rewardBalance: 10,
    rewardBdt: 25,
  });
  assert.deepEqual(afterReward, { addMoneyBalance: 0, rewardBalance: 35, totalBalance: 35 });

  assert.throws(() =>
    engine.computeWithdrawalDebit({
      addMoneyBalance: 10,
      rewardBalance: 10,
      amount: 100,
      minWithdraw: 50,
    })
  );
});

test("resolveAdminRoleFromRtdbValue handles RTDB boolean true and structured admin objects", () => {
  assert.equal(engine.BOOTSTRAP_SUPER_ADMIN_UID, "LLRnT87ftxSbKIFCp5iVUuFCwSr1");
  assert.equal(engine.resolveAdminRoleFromRtdbValue(true), "super_admin");
  assert.equal(engine.resolveAdminRoleFromRtdbValue(false), null);
  assert.equal(engine.resolveAdminRoleFromRtdbValue(null), null);
  assert.equal(engine.resolveAdminRoleFromRtdbValue({ active: true, role: "admin" }), "admin");
  assert.equal(engine.resolveAdminRoleFromRtdbValue({ active: true, role: "quiz_editor" }), "quiz_editor");
  assert.equal(engine.resolveAdminRoleFromRtdbValue({ active: false, role: "admin" }), null);
});
