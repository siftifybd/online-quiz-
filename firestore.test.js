const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";
const ADMIN_UID = "admin_staff_1";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("subjects").where("archived", "==", false).get());
  await assertFails(unauth.collection("quiz_sheets").where("status", "in", ["published"]).get());
  await assertFails(unauth.collection("questions").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
});

test("User profile PII isolation, role lock, status lock, and shadow field rejection", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      uid: ALICE_UID,
      displayName: "Alice Rahman",
      fullName: "Alice Rahman",
      email: "alice@example.com",
      authProvider: "email",
      role: "user",
      accountStatus: "active",
      preferredLanguage: "bn",
      status: "active",
      fcmOptIn: true,
      smsOptIn: false,
      emailVerified: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update allowed fields
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      displayName: "Alice R.",
      fullName: "Alice R.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot escalate role, status, or add ghost field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      status: "suspended",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      uid: BOB_UID,
      displayName: "Bob Escalator",
      fullName: "Bob Escalator",
      email: "bob@example.com",
      role: "admin",
      accountStatus: "active",
      preferredLanguage: "en",
      status: "active",
      fcmOptIn: false,
      smsOptIn: false,
      emailVerified: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ghost",
      email: "alice@example.com",
      preferredLanguage: "en",
      status: "active",
      fcmOptIn: false,
      smsOptIn: false,
      emailVerified: true,
      isAdmin: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob cannot read Alice's PII or list users
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").get());
});

test("Answer keys and private question bank are strictly unreadable/unwritable by students", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const past = new Date(Date.now() - 5000);
    await db.collection("questions").doc("q1").set({
      subjectId: "subj_math",
      bankId: "bank_1",
      language: "en",
      questionTextEn: "2 + 2 = ?",
      correctOption: "B",
      difficulty: "easy",
      marks: 1,
      negativeMarks: 0,
      status: "approved",
      version: 1,
      createdBy: ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("quiz_session_keys").doc("sess_1").set({
      userId: ALICE_UID,
      answerKey: { q1: { correctOption: "B" } },
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.collection("questions").doc("q1").get());
  await assertFails(alice.collection("questions").get());
  await assertFails(alice.collection("quiz_session_keys").doc("sess_1").get());
  await assertFails(alice.collection("roles").doc(ALICE_UID).set({
    userId: ALICE_UID,
    email: "alice@example.com",
    role: "super_admin",
    active: true,
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  }));
});

test("Quiz sheets, sessions, results, and delayed answer review gating", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("quiz_sheets").doc("sheet_pub").set({
      subjectId: "subj_math",
      bankId: "bank_1",
      titleEn: "Algebra Practice",
      titleBn: "বীজগণিত অনুশীলন",
      questionCount: 10,
      durationSeconds: 600,
      marksPerQuestion: 1,
      negativeMarks: 0.25,
      attemptLimit: 3,
      answerPolicy: "lock_on_first_select",
      accessType: "free",
      status: "published",
      sheetCode: "ALG101",
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("quiz_sheets").doc("sheet_draft").set({
      subjectId: "subj_math",
      bankId: "bank_1",
      titleEn: "Draft Sheet",
      titleBn: "খসড়া",
      questionCount: 10,
      durationSeconds: 600,
      marksPerQuestion: 1,
      negativeMarks: 0,
      attemptLimit: 1,
      answerPolicy: "lock_on_first_select",
      accessType: "free",
      status: "draft",
      sheetCode: "DRF101",
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("quiz_sessions").doc("sess_alice").set({
      userId: ALICE_UID,
      sheetId: "sheet_pub",
      sheetCode: "ALG101",
      answerPolicy: "lock_on_first_select",
      durationSeconds: 600,
      questionCount: 10,
      status: "in_progress",
      startedAt: past,
      expiresAt: new Date(Date.now() + 600000),
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("quiz_results").doc("res_alice").set({
      userId: ALICE_UID,
      sessionId: "sess_alice",
      sheetId: "sheet_pub",
      score: 8,
      totalMarks: 10,
      percentage: 80,
      correctCount: 8,
      incorrectCount: 1,
      skippedCount: 1,
      published: true,
      answersReleased: false,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("quiz_results").doc("res_alice").collection("reviews").doc("q1").set({
      userId: ALICE_UID,
      questionId: "q1",
      order: 1,
      correctOption: "B",
      status: "correct",
      answersReleased: false,
    });
    await db.collection("quiz_results").doc("res_alice").collection("reviews").doc("q2").set({
      userId: ALICE_UID,
      questionId: "q2",
      order: 2,
      correctOption: "A",
      status: "incorrect",
      answersReleased: true,
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  // Filtered query succeeds, unfiltered fails, draft get fails
  await assertSucceeds(
    alice.collection("quiz_sheets").where("status", "in", ["published", "scheduled", "closed"]).get()
  );
  await assertFails(alice.collection("quiz_sheets").get());
  await assertFails(alice.collection("quiz_sheets").doc("sheet_draft").get());

  // Session & result ownership + client write denial
  await assertSucceeds(alice.collection("quiz_sessions").where("userId", "==", ALICE_UID).get());
  await assertFails(bob.collection("quiz_sessions").doc("sess_alice").get());
  await assertFails(alice.collection("quiz_results").doc("res_alice").update({ score: 10 }));
  await assertFails(bob.collection("quiz_results").doc("res_alice").get());

  // Delayed answer review cannot be read until answersReleased == true
  await assertFails(alice.collection("quiz_results").doc("res_alice").collection("reviews").doc("q1").get());
  await assertSucceeds(alice.collection("quiz_results").doc("res_alice").collection("reviews").doc("q2").get());
});

test("Support ticket messages isolate internal staff notes", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("support_tickets").doc("t1").set({
      userId: ALICE_UID,
      subject: "Timer question",
      category: "exam",
      priority: "normal",
      status: "open",
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("support_tickets").doc("t1").collection("messages").doc("m_pub").set({
      ticketId: "t1",
      userId: ALICE_UID,
      senderId: ALICE_UID,
      senderRole: "user",
      text: "Hello support",
      internalNote: false,
      createdAt: past,
    });
    await db.collection("support_tickets").doc("t1").collection("messages").doc("m_internal").set({
      ticketId: "t1",
      userId: ALICE_UID,
      senderId: ADMIN_UID,
      senderRole: "admin",
      text: "Internal staff escalation note",
      internalNote: true,
      createdAt: past,
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    alice.collection("support_tickets").doc("t1").collection("messages")
      .where("userId", "==", ALICE_UID)
      .where("internalNote", "==", false)
      .get()
  );
  await assertFails(alice.collection("support_tickets").doc("t1").collection("messages").doc("m_internal").get());
  await assertFails(alice.collection("support_tickets").doc("t1").collection("messages").get());
});

test("Admin role & email_verified spoofing guard", async () => {
  const spoofedAdmin = testEnv.authenticatedContext("spoof_1", {
    email: "mdaponww2025@gmail.com",
    email_verified: false,
  }).firestore();
  const realBootstrapAdmin = testEnv.authenticatedContext("real_admin", {
    email: "mdaponww2025@gmail.com",
    email_verified: true,
  }).firestore();
  const past = new Date(Date.now() - 5000);

  await assertFails(
    spoofedAdmin.collection("subjects").doc("subj_1").set({
      nameEn: "Physics",
      nameBn: "পদার্থবিজ্ঞান",
      order: 1,
      archived: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    realBootstrapAdmin.collection("subjects").doc("subj_1").set({
      nameEn: "Physics",
      nameBn: "পদার্থবিজ্ঞান",
      order: 1,
      archived: false,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("V2 Paid educational packs (BDT), 5th theme (sunset_coral), and server-only learning points", async () => {
  const past = new Date(Date.now() - 5000);
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const realAdmin = testEnv.authenticatedContext("real_admin", {
    email: "mdaponww2025@gmail.com",
    email_verified: true,
  }).firestore();

  // 5th theme + accentPreset + quietHoursEnabled allowed for owner
  await assertSucceeds(
    alice.collection("user_preferences").doc(ALICE_UID).set({
      userId: ALICE_UID,
      themeId: "sunset_coral",
      themeMode: "dark",
      language: "bn",
      soundEnabled: true,
      hapticsEnabled: true,
      reduceMotion: false,
      textScale: 1.0,
      notifyExams: true,
      notifyResults: true,
      notifyAnnouncements: true,
      notifySupport: true,
      accentPreset: "amber_gold",
      quietHoursEnabled: false,
      updatedAt: past,
    })
  );

  // Admin can create a paid_pack quiz sheet in BDT (৳)
  await assertSucceeds(
    realAdmin.collection("quiz_sheets").doc("sheet_paid_1").set({
      subjectId: "subj_math",
      bankId: "bank_1",
      titleEn: "HSC Higher Math Paid Pack",
      titleBn: "এইচএসসি উচ্চতর গণিত পেইড প্যাক",
      questionCount: 25,
      durationSeconds: 1800,
      marksPerQuestion: 1,
      negativeMarks: 0.25,
      attemptLimit: 5,
      answerPolicy: "editable_until_submit",
      accessType: "paid_pack",
      priceBdt: 150,
      learningPointsCost: 300,
      status: "published",
      sheetCode: "MATH150",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Negative BDT price rejected even for admin
  await assertFails(
    realAdmin.collection("quiz_sheets").doc("sheet_paid_bad").set({
      subjectId: "subj_math",
      bankId: "bank_1",
      titleEn: "Bad Price",
      titleBn: "ভুল মূল্য",
      questionCount: 10,
      durationSeconds: 600,
      marksPerQuestion: 1,
      negativeMarks: 0,
      attemptLimit: 1,
      answerPolicy: "lock_on_first_select",
      accessType: "paid_pack",
      priceBdt: -50,
      status: "published",
      sheetCode: "BAD01",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Students cannot write pack_unlocks, learning_points_accounts, or learning_points_ledger
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("pack_unlocks").doc(`${ALICE_UID}_sheet_paid_1`).set({
      userId: ALICE_UID,
      sheetId: "sheet_paid_1",
      source: "coupon",
      active: true,
      priceBdtSnapshot: 150,
      createdAt: past,
    });
    await db.collection("learning_points_accounts").doc(ALICE_UID).set({
      userId: ALICE_UID,
      availablePoints: 500,
      totalEarned: 500,
      totalRedeemed: 0,
      updatedAt: past,
    });
    await db.collection("learning_points_ledger").doc("lp_1").set({
      userId: ALICE_UID,
      type: "grant",
      pointsDelta: 500,
      reasonEn: "Course completion",
      createdAt: past,
    });
  });

  await assertSucceeds(alice.collection("pack_unlocks").where("userId", "==", ALICE_UID).get());
  await assertFails(bob.collection("pack_unlocks").doc(`${ALICE_UID}_sheet_paid_1`).get());
  await assertFails(
    alice.collection("pack_unlocks").doc(`${ALICE_UID}_sheet_paid_2`).set({
      userId: ALICE_UID,
      sheetId: "sheet_paid_2",
      source: "coupon",
      active: true,
      createdAt: past,
    })
  );

  await assertSucceeds(alice.collection("learning_points_accounts").doc(ALICE_UID).get());
  await assertFails(bob.collection("learning_points_accounts").doc(ALICE_UID).get());
  await assertFails(alice.collection("learning_points_accounts").doc(ALICE_UID).update({ availablePoints: 99999 }));
  await assertFails(
    alice.collection("learning_points_ledger").doc("lp_fake").set({
      userId: ALICE_UID,
      type: "grant",
      pointsDelta: 1000,
      reasonEn: "Self grant",
      createdAt: past,
    })
  );

  // Active coupons readable by signed-in users via active==true filter; writes denied
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("coupons").doc("cp_active").set({
      code: "STUDY2026",
      active: true,
      maxUses: 50,
      usedCount: 0,
    });
    await db.collection("coupons").doc("cp_hidden").set({
      code: "SECRET2026",
      active: false,
      maxUses: 10,
      usedCount: 0,
    });
  });

  await assertSucceeds(alice.collection("coupons").where("active", "==", true).get());
  await assertFails(alice.collection("coupons").doc("cp_hidden").get());
  await assertFails(alice.collection("coupons").doc("cp_fake").set({ code: "HACK", active: true }));
});

test("GitHub auth provider profile creation, public auth banners, and wallet/secret isolation", async () => {
  const past = new Date(Date.now() - 5000);
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  // GitHub auth provider accepted for owner
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      uid: ALICE_UID,
      displayName: "Alice GitHub",
      fullName: "Alice GitHub",
      email: "alice@example.com",
      authProvider: "github",
      role: "user",
      accountStatus: "active",
      preferredLanguage: "en",
      status: "active",
      fcmOptIn: false,
      smsOptIn: false,
      emailVerified: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("banners").doc("auth_slide_1").set({
      titleEn: "Auth Slide 1",
      titleBn: "লগইন স্লাইড ১",
      placement: "auth",
      order: 1,
      active: true,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("banners").doc("home_slide_1").set({
      titleEn: "Home Slide 1",
      titleBn: "হোম স্লাইড ১",
      placement: "home",
      order: 1,
      active: true,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("private_secrets").doc("integrations").set({
      geminiKey: "AIzaSecretHidden",
    });
    await db.collection("wallet_security").doc(ALICE_UID).set({
      pinHash: "abc",
      pinSalt: "xyz",
    });
    await db.collection("wallet_accounts").doc(ALICE_UID).set({
      userId: ALICE_UID,
      totalBalance: 170,
      addMoneyBalance: 150,
      rewardBalance: 20,
      hasWithdrawPin: true,
      updatedAt: past,
    });
    await db.collection("deposit_requests").doc("dep_1").set({
      userId: ALICE_UID,
      provider: "bkash",
      amount: 50,
      trxId: "9FK7H6",
      status: "approved",
      createdAt: past,
    });
  });

  // Unauthenticated client can query active auth banners ONLY, never home banners or unfiltered
  await assertSucceeds(
    unauth.collection("banners").where("active", "==", true).where("placement", "==", "auth").get()
  );
  await assertFails(
    unauth.collection("banners").where("active", "==", true).where("placement", "==", "home").get()
  );
  await assertFails(unauth.collection("banners").doc("home_slide_1").get());

  // private_secrets & wallet_security unreadable and unwritable by all clients
  await assertFails(alice.collection("private_secrets").doc("integrations").get());
  await assertFails(alice.collection("wallet_security").doc(ALICE_UID).get());
  await assertFails(alice.collection("wallet_security").doc(ALICE_UID).set({ pinHash: "hack" }));

  // Owner can read own wallet & deposit_requests; Bob cannot; neither can client-write balance
  await assertSucceeds(alice.collection("wallet_accounts").doc(ALICE_UID).get());
  await assertFails(bob.collection("wallet_accounts").doc(ALICE_UID).get());
  await assertFails(alice.collection("wallet_accounts").doc(ALICE_UID).update({ totalBalance: 999999 }));
  await assertSucceeds(alice.collection("deposit_requests").where("userId", "==", ALICE_UID).get());
  await assertFails(bob.collection("deposit_requests").doc("dep_1").get());
  await assertFails(alice.collection("deposit_requests").doc("dep_fake").set({ userId: ALICE_UID, amount: 1000 }));
});



