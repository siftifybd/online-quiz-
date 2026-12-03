import { createHash, randomBytes, randomInt, scryptSync, timingSafeEqual } from "crypto";

export const FIRESTORE_DATABASE_ID =
  "ai-studio-android-onlinequ-eef2f770-c77b-4b4f-a3ca-2813879b3374";

export const BOOTSTRAP_SUPER_ADMIN_EMAIL = "mdaponww2025@gmail.com";
export const BOOTSTRAP_SUPER_ADMIN_UID = "LLRnT87ftxSbKIFCp5iVUuFCwSr1";

export function resolveAdminRoleFromRtdbValue(val: unknown): string | null {
  if (val === true) return "super_admin";
  if (val && typeof val === "object") {
    const rec = val as Record<string, unknown>;
    if (rec.active === true) {
      const role = String(rec.role ?? "admin").trim();
      if (["admin", "super_admin", "quiz_editor", "moderator", "support_agent", "finance_viewer"].includes(role)) {
        return role;
      }
      return "admin";
    }
  }
  return null;
}

export type OptionLetter = "A" | "B" | "C" | "D";
export type DifficultyLevel = "easy" | "medium" | "hard";
export type AnswerPolicy = "lock_on_first_select" | "editable_until_submit";

export interface QuestionBankItem {
  id: string;
  subjectId: string;
  bankId: string;
  questionTextEn: string;
  questionTextBn: string;
  optionAEn: string;
  optionBEn: string;
  optionCEn: string;
  optionDEn: string;
  optionABn: string;
  optionBBn: string;
  optionCBn: string;
  optionDBn: string;
  correctOption: OptionLetter;
  explanationEn?: string;
  explanationBn?: string;
  imageUrl?: string | null;
  difficulty: DifficultyLevel;
  marks: number;
  negativeMarks: number;
  status: "draft" | "review" | "approved" | "archived";
}

export interface ClientSessionQuestion {
  questionId: string;
  order: number;
  questionTextEn: string;
  questionTextBn: string;
  optionAEn: string;
  optionBEn: string;
  optionCEn: string;
  optionDEn: string;
  optionABn: string;
  optionBBn: string;
  optionCBn: string;
  optionDBn: string;
  imageUrl: string | null;
  marks: number;
  negativeMarks: number;
}

export interface PrivateSessionKeyEntry {
  questionId: string;
  order: number;
  correctOption: OptionLetter;
  explanationEn: string;
  explanationBn: string;
  marks: number;
  negativeMarks: number;
}

export interface SessionResponseRecord {
  questionId: string;
  selectedOption: OptionLetter;
  locked: boolean;
}

export interface ReviewResultItem {
  userId: string;
  questionId: string;
  order: number;
  questionTextEn: string;
  questionTextBn: string;
  selectedOption: OptionLetter | null;
  correctOption: OptionLetter;
  status: "correct" | "incorrect" | "skipped" | "invalidated";
  explanationEn: string;
  explanationBn: string;
  marksDelta: number;
  answersReleased: boolean;
}

export interface GradeSummary {
  score: number;
  totalMarks: number;
  percentage: number;
  correctCount: number;
  incorrectCount: number;
  skippedCount: number;
  accuracy: number;
  passed: boolean;
  reviews: ReviewResultItem[];
}

export function cryptoShuffle<T>(items: readonly T[]): T[] {
  const arr = [...items];
  for (let i = arr.length - 1; i > 0; i--) {
    const j = randomInt(0, i + 1);
    const tmp = arr[i];
    arr[i] = arr[j];
    arr[j] = tmp;
  }
  return arr;
}

export function selectQuestionsForSession(
  approvedQuestions: QuestionBankItem[],
  requestedCount: number,
  difficultyFilter: string = "mixed"
): QuestionBankItem[] {
  const cleanApproved = approvedQuestions.filter((q) => q.status === "approved");
  if (cleanApproved.length < requestedCount) {
    throw new Error(
      `Insufficient approved questions: requested ${requestedCount}, available ${cleanApproved.length}`
    );
  }

  if (difficultyFilter === "easy" || difficultyFilter === "medium" || difficultyFilter === "hard") {
    const matching = cleanApproved.filter((q) => q.difficulty === difficultyFilter);
    if (matching.length >= requestedCount) {
      return cryptoShuffle(matching).slice(0, requestedCount);
    }
    const remaining = cleanApproved.filter((q) => q.difficulty !== difficultyFilter);
    return [
      ...cryptoShuffle(matching),
      ...cryptoShuffle(remaining).slice(0, requestedCount - matching.length),
    ];
  }

  return cryptoShuffle(cleanApproved).slice(0, requestedCount);
}

export function shuffleQuestionOptions(
  q: QuestionBankItem,
  order: number,
  defaultMarks: number,
  defaultNegativeMarks: number
): { clientQuestion: ClientSessionQuestion; privateKey: PrivateSessionKeyEntry } {
  const slots: OptionLetter[] = ["A", "B", "C", "D"];
  const sourceByLetter: Record<OptionLetter, { en: string; bn: string }> = {
    A: { en: q.optionAEn || "", bn: q.optionABn || "" },
    B: { en: q.optionBEn || "", bn: q.optionBBn || "" },
    C: { en: q.optionCEn || "", bn: q.optionCBn || "" },
    D: { en: q.optionDEn || "", bn: q.optionDBn || "" },
  };

  const permutedOriginals = cryptoShuffle(slots);
  const newToOld: Record<OptionLetter, OptionLetter> = {
    A: permutedOriginals[0],
    B: permutedOriginals[1],
    C: permutedOriginals[2],
    D: permutedOriginals[3],
  };

  let remappedCorrect: OptionLetter = "A";
  for (const newLetter of slots) {
    if (newToOld[newLetter] === q.correctOption) {
      remappedCorrect = newLetter;
      break;
    }
  }

  const marks = typeof q.marks === "number" && q.marks > 0 ? q.marks : defaultMarks;
  const negativeMarks =
    typeof q.negativeMarks === "number" && q.negativeMarks >= 0
      ? q.negativeMarks
      : defaultNegativeMarks;

  return {
    clientQuestion: {
      questionId: q.id,
      order,
      questionTextEn: q.questionTextEn || "",
      questionTextBn: q.questionTextBn || "",
      optionAEn: sourceByLetter[newToOld.A].en,
      optionBEn: sourceByLetter[newToOld.B].en,
      optionCEn: sourceByLetter[newToOld.C].en,
      optionDEn: sourceByLetter[newToOld.D].en,
      optionABn: sourceByLetter[newToOld.A].bn,
      optionBBn: sourceByLetter[newToOld.B].bn,
      optionCBn: sourceByLetter[newToOld.C].bn,
      optionDBn: sourceByLetter[newToOld.D].bn,
      imageUrl: q.imageUrl ?? null,
      marks,
      negativeMarks,
    },
    privateKey: {
      questionId: q.id,
      order,
      correctOption: remappedCorrect,
      explanationEn: q.explanationEn || "",
      explanationBn: q.explanationBn || "",
      marks,
      negativeMarks,
    },
  };
}

export function isSessionExpired(
  expiresAtMs: number,
  nowMs: number,
  graceMs: number = 15_000
): boolean {
  return nowMs > expiresAtMs + graceMs;
}

export function round2(n: number): number {
  return Math.round(n * 100) / 100;
}

export function gradeQuizSession(params: {
  userId: string;
  sessionQuestions: ClientSessionQuestion[];
  privateKeys: Record<string, PrivateSessionKeyEntry>;
  responses: Record<string, SessionResponseRecord>;
  passPercentage: number;
  answersReleased: boolean;
}): GradeSummary {
  const {
    userId,
    sessionQuestions,
    privateKeys,
    responses,
    passPercentage,
    answersReleased,
  } = params;

  let score = 0;
  let totalMarks = 0;
  let correctCount = 0;
  let incorrectCount = 0;
  let skippedCount = 0;
  const reviews: ReviewResultItem[] = [];

  for (const sq of sessionQuestions) {
    const key = privateKeys[sq.questionId];
    if (!key) {
      throw new Error(`Missing server answer key for question ${sq.questionId}`);
    }
    const resp = responses[sq.questionId];
    const selected = resp?.selectedOption ?? null;
    totalMarks += key.marks;

    let status: "correct" | "incorrect" | "skipped" = "skipped";
    let marksDelta = 0;

    if (!selected) {
      skippedCount++;
      status = "skipped";
      marksDelta = 0;
    } else if (selected === key.correctOption) {
      correctCount++;
      status = "correct";
      marksDelta = key.marks;
      score += key.marks;
    } else {
      incorrectCount++;
      status = "incorrect";
      marksDelta = -key.negativeMarks;
      score -= key.negativeMarks;
    }

    reviews.push({
      userId,
      questionId: sq.questionId,
      order: sq.order,
      questionTextEn: sq.questionTextEn,
      questionTextBn: sq.questionTextBn,
      selectedOption: selected,
      correctOption: key.correctOption,
      status,
      explanationEn: key.explanationEn,
      explanationBn: key.explanationBn,
      marksDelta: round2(marksDelta),
      answersReleased,
    });
  }

  const finalScore = round2(Math.max(0, score));
  const finalTotal = round2(Math.max(0.01, totalMarks));
  const percentage = round2((finalScore / finalTotal) * 100);
  const attempted = correctCount + incorrectCount;
  const accuracy = attempted > 0 ? round2((correctCount / attempted) * 100) : 0;

  return {
    score: finalScore,
    totalMarks: finalTotal,
    percentage,
    correctCount,
    incorrectCount,
    skippedCount,
    accuracy,
    passed: percentage >= passPercentage,
    reviews,
  };
}

export function computeQuestionHash(questionTextEn: string, questionTextBn: string): string {
  const norm = `${questionTextEn.trim().toLowerCase()}|${questionTextBn.trim().toLowerCase()}`;
  return createHash("sha256").update(norm).digest("hex");
}

export function maskSecret(rawSecret: string | undefined | null): string {
  const clean = (rawSecret || "").trim();
  if (!clean) return "";
  if (clean.length <= 6) return "******";
  return `••••••${clean.slice(-4)}`;
}

export function parseCsvLine(line: string): string[] {
  const fields: string[] = [];
  let current = "";
  let inQuotes = false;
  for (let i = 0; i < line.length; i++) {
    const ch = line[i];
    if (ch === '"') {
      if (inQuotes && line[i + 1] === '"') {
        current += '"';
        i++;
      } else {
        inQuotes = !inQuotes;
      }
    } else if (ch === "," && !inQuotes) {
      fields.push(current.trim());
      current = "";
    } else {
      current += ch;
    }
  }
  fields.push(current.trim());
  return fields;
}

export interface ParsedImportQuestion {
  subjectId: string;
  bankId: string;
  topic: string;
  language: "en" | "bn" | "bilingual";
  questionTextEn: string;
  questionTextBn: string;
  optionAEn: string;
  optionBEn: string;
  optionCEn: string;
  optionDEn: string;
  optionABn: string;
  optionBBn: string;
  optionCBn: string;
  optionDBn: string;
  correctOption: OptionLetter;
  explanationEn: string;
  explanationBn: string;
  difficulty: DifficultyLevel;
  marks: number;
  negativeMarks: number;
  hash: string;
}

export interface ImportValidationResult {
  validItems: ParsedImportQuestion[];
  duplicateRows: number[];
  errors: Array<{ row: number; message: string }>;
}

export function parseAndValidateImportPayload(params: {
  rawContent: string;
  format: "csv" | "json";
  subjectId: string;
  bankId: string;
  existingHashes?: Set<string>;
}): ImportValidationResult {
  const { rawContent, format, subjectId, bankId, existingHashes = new Set<string>() } = params;
  const seen = new Set<string>(existingHashes);
  const validItems: ParsedImportQuestion[] = [];
  const duplicateRows: number[] = [];
  const errors: Array<{ row: number; message: string }> = [];

  let rows: Array<Record<string, unknown>> = [];

  if (format === "json") {
    const parsed = JSON.parse(rawContent);
    if (!Array.isArray(parsed)) {
      throw new Error("JSON import payload must be an array of question objects.");
    }
    rows = parsed;
  } else {
    const lines = rawContent
      .split(/\r?\n/)
      .map((l) => l.trim())
      .filter((l) => l.length > 0);
    if (lines.length < 2) {
      throw new Error("CSV import requires a header row and at least one question row.");
    }
    const headers = parseCsvLine(lines[0]).map((h) => h.trim());
    for (let i = 1; i < lines.length; i++) {
      const vals = parseCsvLine(lines[i]);
      const obj: Record<string, string> = {};
      headers.forEach((h, idx) => {
        obj[h] = vals[idx] ?? "";
      });
      rows.push(obj);
    }
  }

  rows.forEach((row, index) => {
    const rowNum = index + 1;
    const questionTextEn = String(row.questionTextEn ?? row.question_en ?? "").trim();
    const questionTextBn = String(row.questionTextBn ?? row.question_bn ?? "").trim();
    if (!questionTextEn && !questionTextBn) {
      errors.push({ row: rowNum, message: "Missing questionTextEn and questionTextBn" });
      return;
    }

    const correctOption = String(row.correctOption ?? row.correct ?? "").trim().toUpperCase();
    if (!["A", "B", "C", "D"].includes(correctOption)) {
      errors.push({ row: rowNum, message: `Invalid correctOption '${correctOption}'` });
      return;
    }

    const optionAEn = String(row.optionAEn ?? row.a_en ?? "").trim();
    const optionBEn = String(row.optionBEn ?? row.b_en ?? "").trim();
    const optionCEn = String(row.optionCEn ?? row.c_en ?? "").trim();
    const optionDEn = String(row.optionDEn ?? row.d_en ?? "").trim();
    const optionABn = String(row.optionABn ?? row.a_bn ?? "").trim();
    const optionBBn = String(row.optionBBn ?? row.b_bn ?? "").trim();
    const optionCBn = String(row.optionCBn ?? row.c_bn ?? "").trim();
    const optionDBn = String(row.optionDBn ?? row.d_bn ?? "").trim();

    const hasEnOptions = optionAEn && optionBEn && optionCEn && optionDEn;
    const hasBnOptions = optionABn && optionBBn && optionCBn && optionDBn;
    if (!hasEnOptions && !hasBnOptions) {
      errors.push({ row: rowNum, message: "All 4 options (A-D) must be provided in EN or BN" });
      return;
    }

    const diffRaw = String(row.difficulty ?? "medium").trim().toLowerCase();
    const difficulty: DifficultyLevel =
      diffRaw === "easy" || diffRaw === "hard" ? diffRaw : "medium";

    const marks = Number(row.marks ?? 1);
    const negativeMarks = Number(row.negativeMarks ?? 0);
    if (!Number.isFinite(marks) || marks <= 0) {
      errors.push({ row: rowNum, message: "marks must be > 0" });
      return;
    }
    if (!Number.isFinite(negativeMarks) || negativeMarks < 0) {
      errors.push({ row: rowNum, message: "negativeMarks must be >= 0" });
      return;
    }

    const hash = computeQuestionHash(questionTextEn, questionTextBn);
    if (seen.has(hash)) {
      duplicateRows.push(rowNum);
      return;
    }
    seen.add(hash);

    const langRaw = String(row.language ?? "").trim().toLowerCase();
    const language: "en" | "bn" | "bilingual" =
      langRaw === "en" || langRaw === "bn"
        ? langRaw
        : questionTextEn && questionTextBn
          ? "bilingual"
          : questionTextBn
            ? "bn"
            : "en";

    validItems.push({
      subjectId,
      bankId,
      topic: String(row.topic ?? "General").trim().slice(0, 80),
      language,
      questionTextEn: questionTextEn || questionTextBn,
      questionTextBn: questionTextBn || questionTextEn,
      optionAEn: optionAEn || optionABn,
      optionBEn: optionBEn || optionBBn,
      optionCEn: optionCEn || optionCBn,
      optionDEn: optionDEn || optionDBn,
      optionABn: optionABn || optionAEn,
      optionBBn: optionBBn || optionBEn,
      optionCBn: optionCBn || optionCEn,
      optionDBn: optionDBn || optionDEn,
      correctOption: correctOption as OptionLetter,
      explanationEn: String(row.explanationEn ?? "").trim(),
      explanationBn: String(row.explanationBn ?? "").trim(),
      difficulty,
      marks,
      negativeMarks,
      hash,
    });
  });

  return { validItems, duplicateRows, errors };
}

export function validateAiDraftSchema(rawItems: unknown[]): ParsedImportQuestion[] {
  if (!Array.isArray(rawItems) || rawItems.length === 0) {
    throw new Error("AI response did not return a non-empty array of MCQs.");
  }
  const result: ParsedImportQuestion[] = [];
  for (const item of rawItems) {
    if (!item || typeof item !== "object") continue;
    const rec = item as Record<string, unknown>;
    const qEn = String(rec.questionTextEn ?? "").trim();
    const qBn = String(rec.questionTextBn ?? "").trim();
    const correct = String(rec.correctOption ?? "").trim().toUpperCase();
    const aEn = String(rec.optionAEn ?? "").trim();
    const bEn = String(rec.optionBEn ?? "").trim();
    const cEn = String(rec.optionCEn ?? "").trim();
    const dEn = String(rec.optionDEn ?? "").trim();
    const aBn = String(rec.optionABn ?? "").trim();
    const bBn = String(rec.optionBBn ?? "").trim();
    const cBn = String(rec.optionCBn ?? "").trim();
    const dBn = String(rec.optionDBn ?? "").trim();

    if ((!qEn && !qBn) || !["A", "B", "C", "D"].includes(correct)) continue;
    if (!(aEn && bEn && cEn && dEn) && !(aBn && bBn && cBn && dBn)) continue;

    const diffRaw = String(rec.difficulty ?? "medium").toLowerCase();
    const difficulty: DifficultyLevel =
      diffRaw === "easy" || diffRaw === "hard" ? diffRaw : "medium";

    result.push({
      subjectId: "",
      bankId: "",
      topic: String(rec.topic ?? "AI Draft").trim().slice(0, 80),
      language: qEn && qBn ? "bilingual" : qBn ? "bn" : "en",
      questionTextEn: qEn || qBn,
      questionTextBn: qBn || qEn,
      optionAEn: aEn || aBn,
      optionBEn: bEn || bBn,
      optionCEn: cEn || cBn,
      optionDEn: dEn || dBn,
      optionABn: aBn || aEn,
      optionBBn: bBn || bEn,
      optionCBn: cBn || cEn,
      optionDBn: dBn || dEn,
      correctOption: correct as OptionLetter,
      explanationEn: String(rec.explanationEn ?? "").trim(),
      explanationBn: String(rec.explanationBn ?? "").trim(),
      difficulty,
      marks: 1,
      negativeMarks: 0,
      hash: computeQuestionHash(qEn || qBn, qBn || qEn),
    });
  }
  if (result.length === 0) {
    throw new Error("No valid MCQ drafts matched the required schema.");
  }
  return result;
}

const BN_DIGITS = ["০", "১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯"];

export function toBengaliDigits(input: string): string {
  return input.replace(/[0-9]/g, (d) => BN_DIGITS[Number(d)] ?? d);
}

export function formatBdtCurrency(amount: number, lang: "en" | "bn" = "en"): string {
  const safe = Number.isFinite(amount) && amount >= 0 ? amount : 0;
  const formatted = Number.isInteger(safe) ? String(safe) : round2(safe).toFixed(2);
  return lang === "bn" ? `৳${toBengaliDigits(formatted)}` : `৳${formatted}`;
}

export function checkPaidPackAccess(params: {
  accessType: string;
  priceBdt: number;
  hasActiveUnlock: boolean;
}): { allowed: boolean; reason?: string } {
  const accessType = (params.accessType || "free").trim();
  if (accessType === "free") {
    return { allowed: true };
  }
  if (params.hasActiveUnlock) {
    return { allowed: true };
  }
  if (accessType === "paid_pack") {
    return {
      allowed: false,
      reason: `Paid educational pack (${formatBdtCurrency(params.priceBdt, "en")}) requires an active pack unlock, coupon redemption, or eligible learning benefit.`,
    };
  }
  return {
    allowed: false,
    reason: "Approved access is required before starting this quiz sheet.",
  };
}

export function validateLearningPointsMutation(params: {
  availablePoints: number;
  delta: number;
  operation: "grant" | "redeem" | "reversal";
}): { nextAvailable: number; earnedDelta: number; redeemedDelta: number } {
  const current = Math.max(0, Math.floor(params.availablePoints));
  const amount = Math.floor(Math.abs(params.delta));
  if (!Number.isFinite(amount) || amount <= 0) {
    throw new Error("Learning points amount must be positive.");
  }
  if (params.operation === "grant") {
    return { nextAvailable: current + amount, earnedDelta: amount, redeemedDelta: 0 };
  }
  if (params.operation === "redeem") {
    if (current < amount) {
      throw new Error(`Insufficient learning points: available ${current}, required ${amount}.`);
    }
    return { nextAvailable: current - amount, earnedDelta: 0, redeemedDelta: amount };
  }
  // reversal deducts previously granted points without allowing negative balance
  if (current < amount) {
    throw new Error(`Cannot reverse ${amount} points when available balance is ${current}.`);
  }
  return { nextAvailable: current - amount, earnedDelta: -amount, redeemedDelta: 0 };
}

export const ALLOWLISTED_HOME_SECTIONS = [
  "hero_slider",
  "quick_actions",
  "continue_learning",
  "study_progress",
  "subjects",
  "daily_challenge",
  "upcoming_exams",
  "paid_packs",
  "featured_quizzes",
  "newly_published",
  "latest_result",
  "rewards_shortcut",
  "announcements",
  "support_footer",
] as const;

export function sanitizeHomeSectionOrder(rawOrder: unknown): string[] {
  const allowSet = new Set<string>(ALLOWLISTED_HOME_SECTIONS);
  if (!Array.isArray(rawOrder)) {
    return [...ALLOWLISTED_HOME_SECTIONS];
  }
  const seen = new Set<string>();
  const clean: string[] = [];
  for (const item of rawOrder) {
    const id = String(item ?? "").trim();
    if (allowSet.has(id) && !seen.has(id)) {
      seen.add(id);
      clean.push(id);
    }
  }
  for (const fallback of ALLOWLISTED_HOME_SECTIONS) {
    if (!seen.has(fallback)) {
      clean.push(fallback);
    }
  }
  return clean;
}

export function maskDisplayNameForLeaderboard(rawName: string | undefined | null): string {
  const clean = (rawName ?? "").trim().replace(/\s+/g, " ");
  if (!clean) return "Learner";
  const parts = clean.split(" ");
  if (parts.length === 1) {
    const word = parts[0];
    return word.length <= 2 ? word : `${word.slice(0, Math.min(word.length, 10))}`;
  }
  const first = parts[0].slice(0, 12);
  const lastInitial = parts[parts.length - 1].charAt(0).toUpperCase();
  return `${first} ${lastInitial}.`;
}

export interface LeaderboardSourceRow {
  userId: string;
  displayName: string;
  sheetId: string;
  titleEn: string;
  titleBn: string;
  score: number;
  totalMarks: number;
  percentage: number;
  accuracy: number;
  timeTakenSeconds: number;
}

export interface LeaderboardEntryOutput {
  rank: number;
  maskedName: string;
  isCurrentUser: boolean;
  sheetId: string;
  titleEn: string;
  titleBn: string;
  bestPercentage: number;
  avgAccuracy: number;
  bestScore: number;
  totalMarks: number;
  attemptsCount: number;
  bestTimeSeconds: number;
}

export function buildLeaderboardRankings(params: {
  rows: LeaderboardSourceRow[];
  callerUid: string;
  sheetId?: string;
  limit?: number;
}): LeaderboardEntryOutput[] {
  const { rows, callerUid, sheetId, limit = 25 } = params;
  const filtered = sheetId ? rows.filter((r) => r.sheetId === sheetId) : rows;
  const byUser = new Map<
    string,
    {
      displayName: string;
      sheetId: string;
      titleEn: string;
      titleBn: string;
      bestPercentage: number;
      bestScore: number;
      totalMarks: number;
      bestTimeSeconds: number;
      accuracySum: number;
      attemptsCount: number;
    }
  >();

  for (const row of filtered) {
    if (!row.userId) continue;
    const prev = byUser.get(row.userId);
    const pct = Number.isFinite(row.percentage) ? row.percentage : 0;
    const acc = Number.isFinite(row.accuracy) ? row.accuracy : 0;
    const t = Number.isFinite(row.timeTakenSeconds) && row.timeTakenSeconds > 0 ? row.timeTakenSeconds : 9999;

    if (!prev) {
      byUser.set(row.userId, {
        displayName: row.displayName,
        sheetId: row.sheetId,
        titleEn: row.titleEn,
        titleBn: row.titleBn,
        bestPercentage: pct,
        bestScore: row.score,
        totalMarks: row.totalMarks,
        bestTimeSeconds: t,
        accuracySum: acc,
        attemptsCount: 1,
      });
    } else {
      prev.attemptsCount += 1;
      prev.accuracySum += acc;
      if (pct > prev.bestPercentage || (pct === prev.bestPercentage && t < prev.bestTimeSeconds)) {
        prev.bestPercentage = pct;
        prev.bestScore = row.score;
        prev.totalMarks = row.totalMarks;
        prev.bestTimeSeconds = t;
        prev.sheetId = row.sheetId;
        prev.titleEn = row.titleEn;
        prev.titleBn = row.titleBn;
      }
    }
  }

  const sorted = [...byUser.entries()]
    .sort(([, a], [, b]) => {
      if (b.bestPercentage !== a.bestPercentage) return b.bestPercentage - a.bestPercentage;
      const aAcc = a.accuracySum / a.attemptsCount;
      const bAcc = b.accuracySum / b.attemptsCount;
      if (bAcc !== aAcc) return bAcc - aAcc;
      return a.bestTimeSeconds - b.bestTimeSeconds;
    })
    .slice(0, Math.max(1, Math.min(100, limit)));

  return sorted.map(([uid, item], index) => ({
    rank: index + 1,
    maskedName: maskDisplayNameForLeaderboard(item.displayName),
    isCurrentUser: uid === callerUid,
    sheetId: item.sheetId,
    titleEn: item.titleEn,
    titleBn: item.titleBn,
    bestPercentage: round2(item.bestPercentage),
    avgAccuracy: round2(item.accuracySum / item.attemptsCount),
    bestScore: round2(item.bestScore),
    totalMarks: round2(item.totalMarks),
    attemptsCount: item.attemptsCount,
    bestTimeSeconds: item.bestTimeSeconds,
  }));
}

export type PaymentProvider = "bkash" | "nagad" | "rocket" | "upay";
export const VALID_PAYMENT_PROVIDERS: readonly PaymentProvider[] = [
  "bkash",
  "nagad",
  "rocket",
  "upay",
];

export function normalizePaymentProvider(raw: unknown): PaymentProvider {
  const clean = String(raw ?? "").trim().toLowerCase();
  if (clean === "bkash" || clean === "nagad" || clean === "rocket" || clean === "upay") {
    return clean;
  }
  throw new Error("Invalid payment provider. Choose bKash, Nagad, Rocket, or Upay.");
}

export function validateAccountNumber(accountNumberRaw: unknown): string {
  const digits = String(accountNumberRaw ?? "").replace(/[^0-9+]/g, "").trim();
  if (digits.length < 10 || digits.length > 16) {
    throw new Error("Account number must be 10-16 digits (e.g. 01812345678).");
  }
  return digits;
}

export function validateProviderAndNumber(
  providerRaw: unknown,
  accountNumberRaw: unknown
): { provider: PaymentProvider; accountNumber: string } {
  return {
    provider: normalizePaymentProvider(providerRaw),
    accountNumber: validateAccountNumber(accountNumberRaw),
  };
}

export function validateTrxId(trxRaw: unknown): string {
  const clean = String(trxRaw ?? "").trim().toUpperCase();
  if (!/^[A-Z0-9_-]{4,40}$/.test(clean)) {
    throw new Error("Transaction ID (TrxID) must be 4-40 alphanumeric characters.");
  }
  return clean;
}

export function maskPhoneAccount(accountNumber: string): string {
  const clean = String(accountNumber ?? "").trim();
  if (clean.length <= 4) return clean;
  return `${clean.slice(0, 3)}••••${clean.slice(-4)}`;
}

export function hashWithdrawPin(
  pinRaw: string,
  saltHex?: string
): { pinHash: string; pinSalt: string } {
  const pin = String(pinRaw ?? "").trim();
  if (!/^[0-9]{4,6}$/.test(pin)) {
    throw new Error("Withdrawal PIN must be 4 to 6 numeric digits.");
  }
  const salt = saltHex || randomBytes(16).toString("hex");
  const derived = scryptSync(pin, salt, 32).toString("hex");
  return { pinHash: derived, pinSalt: salt };
}

export function verifyWithdrawPin(
  pinRaw: string,
  storedHashHex: string,
  storedSaltHex: string
): boolean {
  const pin = String(pinRaw ?? "").trim();
  if (!/^[0-9]{4,6}$/.test(pin) || !storedHashHex || !storedSaltHex) {
    return false;
  }
  const derived = scryptSync(pin, storedSaltHex, 32);
  const storedBuf = Buffer.from(storedHashHex, "hex");
  if (derived.length !== storedBuf.length) {
    return false;
  }
  return timingSafeEqual(derived, storedBuf);
}

export interface WalletSplitBalances {
  addMoneyBalance: number;
  rewardBalance: number;
  totalBalance: number;
}

export function computeDepositCredit(params: {
  addMoneyBalance: number;
  rewardBalance: number;
  amount: number;
  minDeposit?: number;
  maxDeposit?: number;
}): WalletSplitBalances {
  const amount = round2(params.amount);
  const minD = params.minDeposit ?? 10;
  const maxD = params.maxDeposit ?? 50000;
  if (!Number.isFinite(amount) || amount < minD || amount > maxD) {
    throw new Error(`Deposit amount must be between ৳${minD} and ৳${maxD}.`);
  }
  const nextAdd = round2(Math.max(0, params.addMoneyBalance) + amount);
  const nextReward = round2(Math.max(0, params.rewardBalance));
  return {
    addMoneyBalance: nextAdd,
    rewardBalance: nextReward,
    totalBalance: round2(nextAdd + nextReward),
  };
}

export function computeWithdrawalDebit(params: {
  addMoneyBalance: number;
  rewardBalance: number;
  amount: number;
  minWithdraw?: number;
  maxWithdraw?: number;
}): WalletSplitBalances & { fromAddMoney: number; fromReward: number } {
  const amount = round2(params.amount);
  const minW = params.minWithdraw ?? 50;
  const maxW = params.maxWithdraw ?? 25000;
  if (!Number.isFinite(amount) || amount < minW || amount > maxW) {
    throw new Error(`Withdrawal amount must be between ৳${minW} and ৳${maxW}.`);
  }
  const curAdd = round2(Math.max(0, params.addMoneyBalance));
  const curReward = round2(Math.max(0, params.rewardBalance));
  const total = round2(curAdd + curReward);
  if (total < amount) {
    throw new Error(`Insufficient balance: available ৳${total}, requested ৳${amount}.`);
  }
  // Prefer debiting rewardBalance first, remainder from addMoneyBalance
  const fromReward = round2(Math.min(curReward, amount));
  const fromAddMoney = round2(amount - fromReward);
  const nextReward = round2(curReward - fromReward);
  const nextAdd = round2(curAdd - fromAddMoney);
  return {
    addMoneyBalance: nextAdd,
    rewardBalance: nextReward,
    totalBalance: round2(nextAdd + nextReward),
    fromAddMoney,
    fromReward,
  };
}

export function computeWithdrawalRefund(params: {
  addMoneyBalance: number;
  rewardBalance: number;
  fromAddMoney?: number;
  fromReward?: number;
  amount: number;
}): WalletSplitBalances {
  const refundReward = round2(Math.max(0, params.fromReward ?? 0));
  const refundAdd =
    params.fromAddMoney !== undefined
      ? round2(Math.max(0, params.fromAddMoney))
      : round2(Math.max(0, params.amount - refundReward));
  const nextAdd = round2(Math.max(0, params.addMoneyBalance) + refundAdd);
  const nextReward = round2(Math.max(0, params.rewardBalance) + refundReward);
  return {
    addMoneyBalance: nextAdd,
    rewardBalance: nextReward,
    totalBalance: round2(nextAdd + nextReward),
  };
}

export function computeQuizPurchaseDebit(params: {
  addMoneyBalance: number;
  rewardBalance: number;
  priceBdt: number;
}): WalletSplitBalances {
  const price = round2(params.priceBdt);
  if (!Number.isFinite(price) || price <= 0) {
    throw new Error("Quiz price must be greater than ৳0.");
  }
  const curAdd = round2(Math.max(0, params.addMoneyBalance));
  const curReward = round2(Math.max(0, params.rewardBalance));
  const total = round2(curAdd + curReward);
  if (total < price) {
    throw new Error(`Insufficient wallet balance: need ৳${price}, available ৳${total}.`);
  }
  const fromAdd = round2(Math.min(curAdd, price));
  const fromReward = round2(price - fromAdd);
  const nextAdd = round2(curAdd - fromAdd);
  const nextReward = round2(curReward - fromReward);
  return {
    addMoneyBalance: nextAdd,
    rewardBalance: nextReward,
    totalBalance: round2(nextAdd + nextReward),
  };
}

export function computeQuizRewardCredit(params: {
  addMoneyBalance: number;
  rewardBalance: number;
  rewardBdt: number;
}): WalletSplitBalances {
  const reward = round2(Math.max(0, params.rewardBdt));
  const nextAdd = round2(Math.max(0, params.addMoneyBalance));
  const nextReward = round2(Math.max(0, params.rewardBalance) + reward);
  return {
    addMoneyBalance: nextAdd,
    rewardBalance: nextReward,
    totalBalance: round2(nextAdd + nextReward),
  };
}



