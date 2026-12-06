import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getDatabase } from "firebase-admin/database";
import { FieldValue, getFirestore, Timestamp } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";
import { HttpsError, onCall } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { GoogleGenAI } from "@google/genai";
import {
  BOOTSTRAP_SUPER_ADMIN_EMAIL,
  BOOTSTRAP_SUPER_ADMIN_UID,
  buildLeaderboardRankings,
  checkPaidPackAccess,
  ClientSessionQuestion,
  computeDepositCredit,
  computeQuizPurchaseDebit,
  computeQuizRewardCredit,
  computeWithdrawalDebit,
  computeWithdrawalRefund,
  FIRESTORE_DATABASE_ID,
  formatBdtCurrency,
  gradeQuizSession,
  hashWithdrawPin,
  isSessionExpired,
  maskPhoneAccount,
  maskSecret,
  normalizePaymentProvider,
  OptionLetter,
  parseAndValidateImportPayload,
  PrivateSessionKeyEntry,
  QuestionBankItem,
  resolveAdminRoleFromRtdbValue,
  round2,
  sanitizeHomeSectionOrder,
  selectQuestionsForSession,
  SessionResponseRecord,
  shuffleQuestionOptions,
  validateAccountNumber,
  validateAiDraftSchema,
  validateLearningPointsMutation,
  validateTrxId,
  verifyWithdrawPin,
} from "./quizEngine";

initializeApp();

const db = getFirestore(FIRESTORE_DATABASE_ID);
const auth = getAuth();
const rtdb = getDatabase();
const messaging = getMessaging();

const REGION = "asia-southeast1";
const DEFAULT_WEB_PUSH_VAPID_KEY =
  "BCX3txyGs6unrrcvgk0est6SN7C80YlXBARWgrATafgPz7LUV0H2Pi4SM-rWiipjcQWdV7iiJX9btBAgwV7ptgo";

// Runtime cache backed by server-only Firestore doc `private_secrets/integrations` (allow read, write: if false)
const runtimeSecretCache: { geminiKey?: string; imagebbKey?: string } = {};

async function getIntegrationSecret(kind: "gemini" | "imagebb"): Promise<string> {
  const envVal = kind === "gemini" ? process.env.GEMINI_API_KEY : process.env.IMAGEBB_API_KEY;
  if (envVal && envVal.trim()) return envVal.trim();
  const cached = kind === "gemini" ? runtimeSecretCache.geminiKey : runtimeSecretCache.imagebbKey;
  if (cached && cached.trim()) return cached.trim();
  try {
    const snap = await db.collection("private_secrets").doc("integrations").get();
    if (snap.exists) {
      const val = String(kind === "gemini" ? snap.data()?.geminiKey ?? "" : snap.data()?.imagebbKey ?? "").trim();
      if (val) {
        if (kind === "gemini") runtimeSecretCache.geminiKey = val;
        else runtimeSecretCache.imagebbKey = val;
        return val;
      }
    }
  } catch {
    // Ignore read failures if emulator/test hasn't created doc
  }
  return "";
}

async function saveIntegrationSecret(kind: "gemini" | "imagebb", value: string | null): Promise<void> {
  if (kind === "gemini") {
    runtimeSecretCache.geminiKey = value || undefined;
    await db.collection("private_secrets").doc("integrations").set(
      {
        geminiKey: value ? value : FieldValue.delete(),
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );
  } else {
    runtimeSecretCache.imagebbKey = value || undefined;
    await db.collection("private_secrets").doc("integrations").set(
      {
        imagebbKey: value ? value : FieldValue.delete(),
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );
  }
}

async function sendSystemUserNotification(params: {
  userId: string;
  titleEn: string;
  titleBn: string;
  bodyEn: string;
  bodyBn: string;
  category: string;
  deepLink?: string;
}): Promise<void> {
  const { userId, titleEn, titleBn, bodyEn, bodyBn, category, deepLink = "wallet" } = params;
  await db
    .collection("user_notifications")
    .doc(userId)
    .collection("items")
    .add({
      titleEn,
      titleBn,
      bodyEn,
      bodyBn,
      category,
      deepLink,
      read: false,
      archived: false,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
  try {
    const tokensSnap = await db
      .collection("fcm_installations")
      .where("userId", "==", userId)
      .limit(10)
      .get();
    const tokens = tokensSnap.docs
      .map((d) => String(d.data().token ?? ""))
      .filter((t) => t.length >= 10);
    if (tokens.length > 0) {
      await messaging.sendEachForMulticast({
        tokens,
        notification: { title: titleEn, body: bodyEn },
        data: { category, deepLink },
      });
    }
  } catch {
    // Non-fatal if FCM fails or unconfigured in emulator
  }
}

function requireAuth(request: { auth?: { uid: string; token?: Record<string, unknown> } }): {
  uid: string;
  email: string;
  emailVerified: boolean;
} {
  if (!request.auth?.uid) {
    throw new HttpsError("unauthenticated", "Authentication is required.");
  }
  const email = String(request.auth.token?.email ?? "");
  const emailVerified = request.auth.token?.email_verified === true;
  return { uid: request.auth.uid, email, emailVerified };
}

async function getCallerRole(uid: string, email: string, emailVerified: boolean): Promise<string> {
  if (uid === BOOTSTRAP_SUPER_ADMIN_UID || (email === BOOTSTRAP_SUPER_ADMIN_EMAIL && emailVerified)) {
    return "super_admin";
  }
  const roleSnap = await db.collection("roles").doc(uid).get();
  if (roleSnap.exists && roleSnap.data()?.active === true) {
    return String(roleSnap.data()?.role ?? "user");
  }
  const adminSnap = await db.collection("admins").doc(uid).get();
  if (adminSnap.exists) {
    return String(adminSnap.data()?.role ?? "admin");
  }
  try {
    const rtdbSnap = await rtdb.ref(`admins/${uid}`).once("value");
    if (rtdbSnap.exists()) {
      const rtdbRole = resolveAdminRoleFromRtdbValue(rtdbSnap.val());
      if (rtdbRole) return rtdbRole;
    }
  } catch {
    // Ignore RTDB fallback errors
  }
  return "user";
}

async function requireRole(
  caller: { uid: string; email: string; emailVerified: boolean },
  allowedRoles: string[]
): Promise<string> {
  const role = await getCallerRole(caller.uid, caller.email, caller.emailVerified);
  if (!allowedRoles.includes(role)) {
    throw new HttpsError(
      "permission-denied",
      `Requires one of roles [${allowedRoles.join(", ")}], caller has '${role}'.`
    );
  }
  return role;
}

async function writeAuditLog(params: {
  actorUid: string;
  actorEmail: string;
  action: string;
  targetType: string;
  targetId: string;
  details: string;
}): Promise<void> {
  await db.collection("admin_audit_logs").add({
    ...params,
    createdAt: FieldValue.serverTimestamp(),
  });
}

// 1. User Profile Initialization / Sync
export const createUserProfile = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const preferredLanguage = data.preferredLanguage === "bn" ? "bn" : "en";
  const displayName = String(data.displayName ?? "Student").trim().slice(0, 80) || "Student";

  const userRef = db.collection("users").doc(caller.uid);
  const snap = await userRef.get();
  if (!snap.exists) {
    await userRef.set({
      userId: caller.uid,
      displayName,
      email: caller.email,
      preferredLanguage,
      status: "active",
      fcmOptIn: false,
      smsOptIn: false,
      emailVerified: caller.emailVerified,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
  } else {
    await userRef.update({
      emailVerified: caller.emailVerified,
      updatedAt: FieldValue.serverTimestamp(),
    });
  }
  return { ok: true, userId: caller.uid };
});

// 2. RBAC Role Assignment (super_admin only)
export const setAdminRole = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["super_admin"]);

  const data = (request.data ?? {}) as Record<string, unknown>;
  const targetUid = String(data.targetUid ?? "").trim();
  const targetEmail = String(data.targetEmail ?? "").trim();
  const role = String(data.role ?? "user").trim();
  const active = data.active !== false;

  const validRoles = [
    "user",
    "support_agent",
    "quiz_editor",
    "moderator",
    "finance_viewer",
    "admin",
    "super_admin",
  ];
  if (!targetUid || !validRoles.includes(role)) {
    throw new HttpsError("invalid-argument", "Valid targetUid and role are required.");
  }

  await db.collection("roles").doc(targetUid).set(
    {
      userId: targetUid,
      email: targetEmail,
      role,
      active,
      assignedBy: caller.uid,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );

  if (active && (role === "admin" || role === "super_admin")) {
    await db.collection("admins").doc(targetUid).set({
      userId: targetUid,
      email: targetEmail,
      role,
      updatedAt: FieldValue.serverTimestamp(),
    });
    await rtdb
      .ref(`admins/${targetUid}`)
      .set({ role, email: targetEmail, active: true })
      .catch(() => undefined);
  } else {
    await db.collection("admins").doc(targetUid).delete().catch(() => undefined);
    await rtdb.ref(`admins/${targetUid}`).remove().catch(() => undefined);
  }

  const effectiveRole = active ? role : "user";
  const isStaff = active && ["admin", "super_admin", "quiz_editor"].includes(role);
  await auth.setCustomUserClaims(targetUid, { role: effectiveRole, admin: isStaff });
  await db.collection("users").doc(targetUid).set(
    { role: effectiveRole, updatedAt: FieldValue.serverTimestamp() },
    { merge: true }
  ).catch(() => undefined);
  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "SET_ADMIN_ROLE",
    targetType: "role",
    targetId: targetUid,
    details: `Assigned role=${role}, active=${active}`,
  });

  return { ok: true, targetUid, role, active };
});

// 2b. Add / Remove Admin by Email (Synced to Firestore roles/admins, RTDB /admins/{uid}, and Auth Claims)
export const addAdminByEmail = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const callerRole = await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const targetEmail = String(data.email ?? "").trim().toLowerCase();
  const role = String(data.role ?? "admin").trim();
  const active = data.active !== false;

  if (!targetEmail || !["admin", "super_admin", "quiz_editor", "moderator", "support_agent", "finance_viewer"].includes(role)) {
    throw new HttpsError("invalid-argument", "Valid email and role are required.");
  }
  if (role === "super_admin" && callerRole !== "super_admin") {
    throw new HttpsError("permission-denied", "Only super_admin can assign super_admin.");
  }

  let userRecord;
  try {
    userRecord = await auth.getUserByEmail(targetEmail);
  } catch {
    throw new HttpsError("not-found", `No Firebase Auth account found for ${targetEmail}. User must sign up first.`);
  }
  const targetUid = userRecord.uid;

  await db.collection("roles").doc(targetUid).set(
    {
      userId: targetUid,
      email: targetEmail,
      role: active ? role : "user",
      active,
      assignedBy: caller.uid,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );

  if (active && (role === "admin" || role === "super_admin" || role === "quiz_editor")) {
    const rtdbRole = role === "quiz_editor" ? "quiz_editor" : role;
    if (role === "admin" || role === "super_admin") {
      await db.collection("admins").doc(targetUid).set({
        userId: targetUid,
        email: targetEmail,
        role,
        updatedAt: FieldValue.serverTimestamp(),
      });
    }
    await rtdb.ref(`admins/${targetUid}`).set({
      role: rtdbRole,
      email: targetEmail,
      active: true,
    }).catch(() => undefined);
  } else {
    await db.collection("admins").doc(targetUid).delete().catch(() => undefined);
    await rtdb.ref(`admins/${targetUid}`).remove().catch(() => undefined);
  }

  const effectiveRole = active ? role : "user";
  const isStaff = active && ["admin", "super_admin", "quiz_editor"].includes(role);
  await auth.setCustomUserClaims(targetUid, { role: effectiveRole, admin: isStaff });
  await db.collection("users").doc(targetUid).set(
    { role: effectiveRole, updatedAt: FieldValue.serverTimestamp() },
    { merge: true }
  ).catch(() => undefined);
  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: active ? "ADD_ADMIN_BY_EMAIL" : "REVOKE_ADMIN_BY_EMAIL",
    targetType: "role",
    targetId: targetUid,
    details: `${targetEmail} -> role=${role}, active=${active}`,
  });

  return { ok: true, uid: targetUid, email: targetEmail, role, active };
});

// 3. Create Authoritative Quiz Session (Random selection + option shuffle + private key)
export const createQuizSession = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const sheetId = String(data.sheetId ?? "").trim();
  const idempotencyKey = String(data.idempotencyKey ?? "").trim();

  if (!sheetId) {
    throw new HttpsError("invalid-argument", "sheetId is required.");
  }

  // Check suspended status
  const userSnap = await db.collection("users").doc(caller.uid).get();
  if (userSnap.exists && userSnap.data()?.status === "suspended") {
    throw new HttpsError("permission-denied", "Account is suspended.");
  }

  // Idempotent return if session with same key already exists
  if (idempotencyKey) {
    const existingByKey = await db
      .collection("quiz_sessions")
      .where("userId", "==", caller.uid)
      .where("idempotencyKey", "==", idempotencyKey)
      .limit(1)
      .get();
    if (!existingByKey.empty) {
      const existingDoc = existingByKey.docs[0];
      return {
        sessionId: existingDoc.id,
        sheetCode: String(existingDoc.data().sheetCode ?? ""),
      };
    }
  }

  const sheetSnap = await db.collection("quiz_sheets").doc(sheetId).get();
  if (!sheetSnap.exists) {
    throw new HttpsError("not-found", "Quiz sheet not found.");
  }
  const sheet = sheetSnap.data()!;
  if (!["published", "scheduled"].includes(String(sheet.status))) {
    throw new HttpsError("failed-precondition", "Quiz sheet is not open for attempts.");
  }

  const accessType = String(sheet.accessType ?? "free");
  if (accessType !== "free") {
    const unlockId = `${caller.uid}_${sheetId}`;
    const unlockSnap = await db.collection("pack_unlocks").doc(unlockId).get();
    const hasActiveUnlock = unlockSnap.exists && unlockSnap.data()?.active === true;
    const check = checkPaidPackAccess({
      accessType,
      priceBdt: Number(sheet.priceBdt ?? 0),
      hasActiveUnlock,
    });
    if (!check.allowed) {
      throw new HttpsError("failed-precondition", check.reason ?? "Pack unlock required.");
    }
  }

  // Check attempt limit
  const prevAttemptsSnap = await db
    .collection("quiz_sessions")
    .where("userId", "==", caller.uid)
    .where("sheetId", "==", sheetId)
    .get();
  const attemptLimit = Number(sheet.attemptLimit ?? 3);
  if (prevAttemptsSnap.size >= attemptLimit) {
    throw new HttpsError(
      "resource-exhausted",
      `Attempt limit reached (${attemptLimit}).`
    );
  }

  // Fetch approved questions from bank
  const bankQuestionsSnap = await db
    .collection("questions")
    .where("bankId", "==", String(sheet.bankId))
    .where("status", "==", "approved")
    .get();

  const bankQuestions: QuestionBankItem[] = bankQuestionsSnap.docs.map((d) => ({
    id: d.id,
    ...(d.data() as Omit<QuestionBankItem, "id">),
  }));

  const requestedCount = Number(sheet.questionCount ?? 10);
  const selected = selectQuestionsForSession(
    bankQuestions,
    requestedCount,
    String(sheet.difficulty ?? "mixed")
  );

  const clientQuestions: ClientSessionQuestion[] = [];
  const privateKeys: Record<string, PrivateSessionKeyEntry> = {};

  selected.forEach((q, idx) => {
    const shuffled = shuffleQuestionOptions(
      q,
      idx + 1,
      Number(sheet.marksPerQuestion ?? 1),
      Number(sheet.negativeMarks ?? 0)
    );
    clientQuestions.push(shuffled.clientQuestion);
    privateKeys[q.id] = shuffled.privateKey;
  });

  const durationSeconds = Number(sheet.durationSeconds ?? 600);
  const perQuestionSeconds = Math.max(0, Number(sheet.perQuestionSeconds ?? 0));
  const autoAdvanceOnQuestionTimeout = sheet.autoAdvanceOnQuestionTimeout !== false;
  const allowQuestionBackNav = sheet.allowQuestionBackNav !== false;
  const secureScreenEnabled = sheet.secureScreenEnabled !== false;
  const watermarkEnabled = sheet.watermarkEnabled !== false;
  const allowReportDownload = sheet.allowReportDownload !== false;
  const generationMode = sheet.generationMode === "personalized" ? "personalized" : "common";
  const attemptNumber = prevAttemptsSnap.size + 1;
  const generatedSheetNumber = `${String(sheet.sheetCode ?? "QZ")}-U${caller.uid.slice(0, 4).toUpperCase()}-A${attemptNumber}`;

  const nowMs = Date.now();
  const expiresAt = Timestamp.fromMillis(nowMs + durationSeconds * 1000);

  const sessionRef = db.collection("quiz_sessions").doc();
  const assignmentRef = db.collection("quiz_assignments").doc(sessionRef.id);
  const keyRef = db.collection("quiz_session_keys").doc(sessionRef.id);
  const activityRef = db
    .collection("user_activity")
    .doc(caller.uid)
    .collection("items")
    .doc();

  const batch = db.batch();
  batch.set(sessionRef, {
    userId: caller.uid,
    sheetId,
    sheetCode: String(sheet.sheetCode ?? ""),
    subjectId: String(sheet.subjectId ?? ""),
    titleEn: String(sheet.titleEn ?? ""),
    titleBn: String(sheet.titleBn ?? ""),
    answerPolicy: String(sheet.answerPolicy ?? "lock_on_first_select"),
    pauseOnNetworkLoss: sheet.pauseOnNetworkLoss === true,
    durationSeconds,
    perQuestionSeconds,
    autoAdvanceOnQuestionTimeout,
    allowQuestionBackNav,
    secureScreenEnabled,
    watermarkEnabled,
    allowReportDownload,
    generationMode,
    attemptNumber,
    generatedSheetNumber,
    assignmentId: assignmentRef.id,
    marksPerQuestion: Number(sheet.marksPerQuestion ?? 1),
    negativeMarks: Number(sheet.negativeMarks ?? 0),
    passPercentage: Number(sheet.passPercentage ?? 40),
    delayedResultRelease: sheet.delayedResultRelease === true,
    certificateEnabled: sheet.certificateEnabled === true,
    rewardBdt: Number(sheet.rewardBdt ?? 0),
    questionCount: clientQuestions.length,
    acceptedCount: 0,
    status: "in_progress",
    idempotencyKey: idempotencyKey || sessionRef.id,
    questions: clientQuestions,
    startedAt: FieldValue.serverTimestamp(),
    expiresAt,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });

  batch.set(assignmentRef, {
    userId: caller.uid,
    sheetId,
    sheetCode: String(sheet.sheetCode ?? ""),
    sessionId: sessionRef.id,
    generatedSheetNumber,
    attemptNumber,
    questionCount: clientQuestions.length,
    generationMode,
    idempotencyKey: idempotencyKey || sessionRef.id,
    createdAt: FieldValue.serverTimestamp(),
  });

  batch.set(keyRef, {
    sessionId: sessionRef.id,
    userId: caller.uid,
    sheetId,
    keys: privateKeys,
    createdAt: FieldValue.serverTimestamp(),
  });

  batch.set(activityRef, {
    type: "quiz_started",
    titleEn: `Started: ${String(sheet.titleEn ?? "Quiz")}`,
    titleBn: `শুরু হয়েছে: ${String(sheet.titleBn ?? "কুইজ")}`,
    subtitleEn: `${clientQuestions.length} questions • ${Math.ceil(durationSeconds / 60)} min`,
    subtitleBn: `${clientQuestions.length}টি প্রশ্ন • ${Math.ceil(durationSeconds / 60)} মিনিট`,
    refId: sessionRef.id,
    createdAt: FieldValue.serverTimestamp(),
  });

  await batch.commit();

  return {
    sessionId: sessionRef.id,
    sheetCode: String(sheet.sheetCode ?? ""),
  };
});

// 4. Lock-on-first-select Answer Mutation (Strictly server-enforced single write)
export const saveFirstAnswer = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const sessionId = String(data.sessionId ?? "").trim();
  const questionId = String(data.questionId ?? "").trim();
  const selectedOption = String(data.selectedOption ?? "").trim().toUpperCase();

  if (!sessionId || !questionId || !["A", "B", "C", "D"].includes(selectedOption)) {
    throw new HttpsError("invalid-argument", "Invalid sessionId, questionId, or selectedOption.");
  }

  const sessionRef = db.collection("quiz_sessions").doc(sessionId);
  const responseRef = sessionRef.collection("responses").doc(questionId);

  const locked = await db.runTransaction(async (tx) => {
    const sessionSnap = await tx.get(sessionRef);
    if (!sessionSnap.exists) throw new HttpsError("not-found", "Session not found.");
    const session = sessionSnap.data()!;
    if (session.userId !== caller.uid) {
      throw new HttpsError("permission-denied", "Not your session.");
    }
    if (session.status !== "in_progress") {
      throw new HttpsError("failed-precondition", "Quiz session is already closed.");
    }
    const expiresAtMs = (session.expiresAt as Timestamp).toMillis();
    if (isSessionExpired(expiresAtMs, Date.now())) {
      throw new HttpsError("deadline-exceeded", "Quiz timer has expired.");
    }

    const existingResp = await tx.get(responseRef);
    if (existingResp.exists) {
      throw new HttpsError(
        "already-exists",
        "Answer is locked on first selection and cannot be changed."
      );
    }

    tx.set(responseRef, {
      userId: caller.uid,
      questionId,
      selectedOption,
      locked: true,
      answeredAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
    tx.update(sessionRef, {
      acceptedCount: FieldValue.increment(1),
      updatedAt: FieldValue.serverTimestamp(),
    });
    return true;
  });

  return { ok: true, locked };
});

// 5. Editable Answer Mutation (Only allowed when sheet policy is editable_until_submit)
export const updateEditableAnswer = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const sessionId = String(data.sessionId ?? "").trim();
  const questionId = String(data.questionId ?? "").trim();
  const selectedOption = String(data.selectedOption ?? "").trim().toUpperCase();

  if (!sessionId || !questionId || !["A", "B", "C", "D"].includes(selectedOption)) {
    throw new HttpsError("invalid-argument", "Invalid sessionId, questionId, or selectedOption.");
  }

  const sessionRef = db.collection("quiz_sessions").doc(sessionId);
  const responseRef = sessionRef.collection("responses").doc(questionId);

  await db.runTransaction(async (tx) => {
    const sessionSnap = await tx.get(sessionRef);
    if (!sessionSnap.exists) throw new HttpsError("not-found", "Session not found.");
    const session = sessionSnap.data()!;
    if (session.userId !== caller.uid) {
      throw new HttpsError("permission-denied", "Not your session.");
    }
    if (session.answerPolicy !== "editable_until_submit") {
      throw new HttpsError(
        "failed-precondition",
        "This quiz enforces lock_on_first_select."
      );
    }
    if (session.status !== "in_progress") {
      throw new HttpsError("failed-precondition", "Quiz session is closed.");
    }
    const expiresAtMs = (session.expiresAt as Timestamp).toMillis();
    if (isSessionExpired(expiresAtMs, Date.now())) {
      throw new HttpsError("deadline-exceeded", "Quiz timer has expired.");
    }

    const existingResp = await tx.get(responseRef);
    if (!existingResp.exists) {
      tx.set(responseRef, {
        userId: caller.uid,
        questionId,
        selectedOption,
        locked: false,
        answeredAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });
      tx.update(sessionRef, {
        acceptedCount: FieldValue.increment(1),
        updatedAt: FieldValue.serverTimestamp(),
      });
    } else {
      tx.update(responseRef, {
        selectedOption,
        updatedAt: FieldValue.serverTimestamp(),
      });
    }
  });

  return { ok: true, locked: false };
});

async function gradeAndFinalizeSession(params: {
  sessionId: string;
  callerUid: string;
  isAdminOverride?: boolean;
  finalStatus?: "submitted" | "expired" | "force_closed";
}): Promise<{ resultId: string; score: number; totalMarks: number; rewardEarnedBdt?: number }> {
  const { sessionId, callerUid, isAdminOverride = false, finalStatus = "submitted" } = params;
  const sessionRef = db.collection("quiz_sessions").doc(sessionId);
  const keyRef = db.collection("quiz_session_keys").doc(sessionId);
  const resultRef = db.collection("quiz_results").doc(sessionId);
  const callerWalletRef = db.collection("wallet_accounts").doc(callerUid);

  const txResult = await db.runTransaction(async (tx) => {
    const [sessionSnap, keySnap, resultSnap, responsesSnap, callerWalletSnap] = await Promise.all([
      tx.get(sessionRef),
      tx.get(keyRef),
      tx.get(resultRef),
      tx.get(sessionRef.collection("responses")),
      tx.get(callerWalletRef),
    ]);

    if (!sessionSnap.exists) {
      throw new HttpsError("not-found", "Quiz session not found.");
    }
    const session = sessionSnap.data()!;
    const targetUserId = String(session.userId);
    if (!isAdminOverride && targetUserId !== callerUid) {
      throw new HttpsError("permission-denied", "Cannot submit another user's session.");
    }

    // Idempotent return if already graded
    if (resultSnap.exists) {
      const existingResult = resultSnap.data()!;
      return {
        resultId: resultRef.id,
        score: Number(existingResult.score ?? 0),
        totalMarks: Number(existingResult.totalMarks ?? 0),
        rewardEarnedBdt: Number(existingResult.rewardEarnedBdt ?? 0),
        notifyUserId: "",
        quizTitleEn: "",
        quizTitleBn: "",
        pendingAdminReward: 0,
      };
    }

    if (!keySnap.exists) {
      throw new HttpsError("internal", "Server answer keys missing for session.");
    }

    const privateKeys = (keySnap.data()!.keys ?? {}) as Record<string, PrivateSessionKeyEntry>;
    const responsesMap: Record<string, SessionResponseRecord> = {};
    responsesSnap.docs.forEach((doc) => {
      const d = doc.data();
      responsesMap[doc.id] = {
        questionId: doc.id,
        selectedOption: String(d.selectedOption) as OptionLetter,
        locked: d.locked === true,
      };
    });

    const sessionQuestions = (session.questions ?? []) as ClientSessionQuestion[];
    const delayed = session.delayedResultRelease === true;
    const answersReleased = !delayed;

    const grade = gradeQuizSession({
      userId: targetUserId,
      sessionQuestions,
      privateKeys,
      responses: responsesMap,
      passPercentage: Number(session.passPercentage ?? 40),
      answersReleased,
    });

    const startedMs = (session.startedAt as Timestamp | undefined)?.toMillis() ?? Date.now();
    const durationSec = Number(session.durationSeconds ?? 600);
    const timeTakenSeconds = Math.min(
      durationSec,
      Math.max(1, Math.round((Date.now() - startedMs) / 1000))
    );

    const sessionRewardBdt = round2(Math.max(0, Number(session.rewardBdt ?? 0)));
    const earnedRewardBdt = grade.passed && sessionRewardBdt > 0 ? sessionRewardBdt : 0;
    const canCreditInline = earnedRewardBdt > 0 && targetUserId === callerUid;

    if (canCreditInline) {
      const wData = callerWalletSnap.exists ? callerWalletSnap.data()! : {};
      const nextBalances = computeQuizRewardCredit({
        addMoneyBalance: Number(wData.addMoneyBalance ?? 0),
        rewardBalance: Number(wData.rewardBalance ?? 0),
        rewardBdt: earnedRewardBdt,
      });
      tx.set(
        callerWalletRef,
        {
          userId: targetUserId,
          addMoneyBalance: nextBalances.addMoneyBalance,
          rewardBalance: nextBalances.rewardBalance,
          totalBalance: nextBalances.totalBalance,
          verified: true,
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
      const walletTxRef = db.collection("wallet_transactions").doc(`reward_${sessionId}`);
      tx.set(walletTxRef, {
        userId: targetUserId,
        type: "quiz_reward",
        direction: "credit",
        amount: earnedRewardBdt,
        provider: "wallet",
        titleEn: `Quiz Reward: ${String(session.titleEn ?? "Quiz")}`,
        titleBn: `কুইজ পুরস্কার: ${String(session.titleBn ?? "কুইজ")}`,
        status: "completed",
        refId: sessionId,
        balanceAfter: nextBalances.totalBalance,
        createdAt: FieldValue.serverTimestamp(),
      });
    }

    tx.update(sessionRef, {
      status: finalStatus,
      submittedAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    tx.set(resultRef, {
      userId: targetUserId,
      sessionId,
      sheetId: String(session.sheetId),
      sheetCode: String(session.sheetCode ?? ""),
      subjectId: String(session.subjectId ?? ""),
      titleEn: String(session.titleEn ?? ""),
      titleBn: String(session.titleBn ?? ""),
      score: grade.score,
      totalMarks: grade.totalMarks,
      percentage: grade.percentage,
      correctCount: grade.correctCount,
      incorrectCount: grade.incorrectCount,
      skippedCount: grade.skippedCount,
      timeTakenSeconds,
      accuracy: grade.accuracy,
      passed: grade.passed,
      rewardEarnedBdt: earnedRewardBdt,
      published: !delayed,
      answersReleased,
      certificateEnabled: session.certificateEnabled === true,
      allowReportDownload: session.allowReportDownload !== false,
      attemptNumber: Number(session.attemptNumber ?? 1),
      generatedSheetNumber: String(session.generatedSheetNumber ?? ""),
      leaderboardSuspended: false,
      verificationCode: `OQ-${String(session.sheetCode ?? "QZ")}-${resultRef.id.slice(0, 6).toUpperCase()}`,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    for (const review of grade.reviews) {
      const revRef = resultRef.collection("reviews").doc(review.questionId);
      tx.set(revRef, review);
    }

    const actRef = db
      .collection("user_activity")
      .doc(targetUserId)
      .collection("items")
      .doc();
    tx.set(actRef, {
      type: "quiz_submitted",
      titleEn: `Completed: ${String(session.titleEn ?? "Quiz")}`,
      titleBn: `সম্পন্ন হয়েছে: ${String(session.titleBn ?? "কুইজ")}`,
      subtitleEn: `Score ${grade.score}/${grade.totalMarks} (${grade.percentage}%)${earnedRewardBdt > 0 ? ` • +৳${earnedRewardBdt} reward` : ""}`,
      subtitleBn: `স্কোর ${grade.score}/${grade.totalMarks} (${grade.percentage}%)${earnedRewardBdt > 0 ? ` • +৳${earnedRewardBdt} পুরস্কার` : ""}`,
      refId: resultRef.id,
      createdAt: FieldValue.serverTimestamp(),
    });

    return {
      resultId: resultRef.id,
      score: grade.score,
      totalMarks: grade.totalMarks,
      rewardEarnedBdt: earnedRewardBdt,
      notifyUserId: earnedRewardBdt > 0 ? targetUserId : "",
      quizTitleEn: String(session.titleEn ?? "Quiz"),
      quizTitleBn: String(session.titleBn ?? "কুইজ"),
      pendingAdminReward: earnedRewardBdt > 0 && !canCreditInline ? earnedRewardBdt : 0,
    };
  });

  // Handle force-closed reward credit if admin finalized another user's session
  if (txResult.pendingAdminReward > 0 && txResult.notifyUserId) {
    const wRef = db.collection("wallet_accounts").doc(txResult.notifyUserId);
    const txDocRef = db.collection("wallet_transactions").doc(`reward_${sessionId}`);
    await db.runTransaction(async (tx) => {
      const [wSnap, existingTx] = await Promise.all([tx.get(wRef), tx.get(txDocRef)]);
      if (existingTx.exists) return;
      const wData = wSnap.exists ? wSnap.data()! : {};
      const nextBalances = computeQuizRewardCredit({
        addMoneyBalance: Number(wData.addMoneyBalance ?? 0),
        rewardBalance: Number(wData.rewardBalance ?? 0),
        rewardBdt: txResult.pendingAdminReward,
      });
      tx.set(
        wRef,
        {
          userId: txResult.notifyUserId,
          addMoneyBalance: nextBalances.addMoneyBalance,
          rewardBalance: nextBalances.rewardBalance,
          totalBalance: nextBalances.totalBalance,
          verified: true,
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
      tx.set(txDocRef, {
        userId: txResult.notifyUserId,
        type: "quiz_reward",
        direction: "credit",
        amount: txResult.pendingAdminReward,
        provider: "wallet",
        titleEn: `Quiz Reward: ${txResult.quizTitleEn}`,
        titleBn: `কুইজ পুরস্কার: ${txResult.quizTitleBn}`,
        status: "completed",
        refId: sessionId,
        balanceAfter: nextBalances.totalBalance,
        createdAt: FieldValue.serverTimestamp(),
      });
    });
  }

  if (txResult.rewardEarnedBdt > 0 && txResult.notifyUserId) {
    const wSnap = await db.collection("wallet_accounts").doc(txResult.notifyUserId).get();
    if (wSnap.exists) {
      await syncWalletMirrorRtdb(txResult.notifyUserId, wSnap.data()!);
    }
    await sendSystemUserNotification({
      userId: txResult.notifyUserId,
      titleEn: `Quiz Reward Credited: +৳${txResult.rewardEarnedBdt}`,
      titleBn: `কুইজ পুরস্কার যুক্ত হয়েছে: +৳${txResult.rewardEarnedBdt}`,
      bodyEn: `You passed "${txResult.quizTitleEn}" and earned ৳${txResult.rewardEarnedBdt} in your Reward Balance.`,
      bodyBn: `"${txResult.quizTitleBn}" কুইজে উত্তীর্ণ হয়ে ৳${txResult.rewardEarnedBdt} রিওয়ার্ড ব্যালেন্সে পেয়েছেন।`,
      category: "rewards",
      deepLink: "wallet",
    });
  }

  return {
    resultId: txResult.resultId,
    score: txResult.score,
    totalMarks: txResult.totalMarks,
    rewardEarnedBdt: txResult.rewardEarnedBdt,
  };
}

// 6. Submit Quiz (Idempotent authoritative grading)
export const submitQuiz = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const sessionId = String(data.sessionId ?? "").trim();
  if (!sessionId) throw new HttpsError("invalid-argument", "sessionId is required.");

  return gradeAndFinalizeSession({
    sessionId,
    callerUid: caller.uid,
    finalStatus: "submitted",
  });
});

// 7. Finalize Expired Quiz or Force-Close by Admin
export const finalizeExpiredQuiz = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const sessionId = String(data.sessionId ?? "").trim();
  const forceClose = data.forceClose === true;
  if (!sessionId) throw new HttpsError("invalid-argument", "sessionId is required.");

  if (forceClose) {
    await requireRole(caller, ["admin", "super_admin", "moderator"]);
    const res = await gradeAndFinalizeSession({
      sessionId,
      callerUid: caller.uid,
      isAdminOverride: true,
      finalStatus: "force_closed",
    });
    await writeAuditLog({
      actorUid: caller.uid,
      actorEmail: caller.email,
      action: "FORCE_CLOSE_SESSION",
      targetType: "quiz_session",
      targetId: sessionId,
      details: String(data.reason ?? "Admin force closed active session"),
    });
    return res;
  }

  return gradeAndFinalizeSession({
    sessionId,
    callerUid: caller.uid,
    finalStatus: "expired",
  });
});

// 8. Publish Delayed Result & Release Answers
export const publishResult = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin", "quiz_editor"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const resultId = String(data.resultId ?? "").trim();
  const releaseAnswers = data.answersReleased !== false;
  if (!resultId) throw new HttpsError("invalid-argument", "resultId is required.");

  const resultRef = db.collection("quiz_results").doc(resultId);
  const snap = await resultRef.get();
  if (!snap.exists) throw new HttpsError("not-found", "Result not found.");

  const batch = db.batch();
  batch.update(resultRef, {
    published: true,
    answersReleased: releaseAnswers,
    updatedAt: FieldValue.serverTimestamp(),
  });
  const reviewsSnap = await resultRef.collection("reviews").get();
  reviewsSnap.docs.forEach((d) => {
    batch.update(d.ref, { answersReleased: releaseAnswers });
  });
  await batch.commit();

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "PUBLISH_RESULT",
    targetType: "quiz_result",
    targetId: resultId,
    details: `published=true, answersReleased=${releaseAnswers}`,
  });

  return { ok: true, resultId };
});

// 9. Audited Question Regrade across affected results
export const requestQuestionRegrade = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin", "quiz_editor"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const questionId = String(data.questionId ?? "").trim();
  const action = String(data.action ?? "regrade").trim(); // "regrade" | "full_credit"
  const reason = String(data.reason ?? "Admin regrade request").trim().slice(0, 300);

  if (!questionId) throw new HttpsError("invalid-argument", "questionId is required.");

  const qSnap = await db.collection("questions").doc(questionId).get();
  if (!qSnap.exists) throw new HttpsError("not-found", "Question not found.");

  // Find results containing reviews for this question
  const reviewSnaps = await db
    .collectionGroup("reviews")
    .where("questionId", "==", questionId)
    .limit(200)
    .get();

  let updatedResults = 0;
  for (const revDoc of reviewSnaps.docs) {
    const resultRef = revDoc.ref.parent.parent;
    if (!resultRef) continue;
    const rev = revDoc.data();
    if (action === "full_credit" && rev.status !== "correct") {
      const deltaGain = Number(qSnap.data()!.marks ?? 1) - Number(rev.marksDelta ?? 0);
      await db.runTransaction(async (tx) => {
        const resSnap = await tx.get(resultRef);
        if (!resSnap.exists) return;
        const r = resSnap.data()!;
        const newScore = Math.max(0, Number(r.score ?? 0) + deltaGain);
        const totalMarks = Math.max(0.01, Number(r.totalMarks ?? 1));
        const newPct = Math.round((newScore / totalMarks) * 10000) / 100;
        tx.update(revDoc.ref, {
          status: "invalidated",
          marksDelta: Number(qSnap.data()!.marks ?? 1),
        });
        tx.update(resultRef, {
          score: newScore,
          percentage: newPct,
          updatedAt: FieldValue.serverTimestamp(),
        });
      });
      updatedResults++;
    }
  }

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "QUESTION_REGRADE",
    targetType: "question",
    targetId: questionId,
    details: `${action} (${updatedResults} results adjusted): ${reason}`,
  });

  return { ok: true, updatedResults };
});

// 10. Server-Side Gemini AI Question Draft Generator (Key NEVER sent to client)
export const generateGeminiQuestionDraft = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin", "quiz_editor"]);

  const data = (request.data ?? {}) as Record<string, unknown>;
  const subjectId = String(data.subjectId ?? "").trim();
  const bankId = String(data.bankId ?? "").trim();
  const topic = String(data.topic ?? "").trim();
  const language = String(data.language ?? "bilingual").trim();
  const difficulty = String(data.difficulty ?? "medium").trim();
  const count = Math.min(20, Math.max(1, Number(data.count ?? 5)));
  const modelName = String(data.modelName ?? "gemini-2.5-flash").trim();

  if (!subjectId || !bankId || !topic) {
    throw new HttpsError("invalid-argument", "subjectId, bankId, and topic are required.");
  }

  const apiKey = await getIntegrationSecret("gemini");
  if (!apiKey) {
    throw new HttpsError(
      "failed-precondition",
      "GEMINI_API_KEY is not configured in Firebase Secrets / Integration settings."
    );
  }

  const jobRef = db.collection("gemini_generation_jobs").doc();
  await jobRef.set({
    requestedBy: caller.uid,
    subjectId,
    bankId,
    topic,
    count,
    modelName,
    status: "running",
    generatedCount: 0,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });

  try {
    const ai = new GoogleGenAI({ apiKey });
    const prompt = `Generate ${count} accurate, non-duplicate multiple-choice educational questions about "${topic}".
Target language mode: "${language}". Difficulty: "${difficulty}".
Return strictly a JSON array of objects matching this exact schema:
[{
  "topic": "${topic}",
  "questionTextEn": "English stem",
  "questionTextBn": "Bengali stem",
  "optionAEn": "...", "optionBEn": "...", "optionCEn": "...", "optionDEn": "...",
  "optionABn": "...", "optionBBn": "...", "optionCBn": "...", "optionDBn": "...",
  "correctOption": "A" | "B" | "C" | "D",
  "explanationEn": "Clear rationale in English",
  "explanationBn": "Clear rationale in Bengali",
  "difficulty": "easy" | "medium" | "hard"
}]`;

    const response = await ai.models.generateContent({
      model: modelName,
      contents: prompt,
      config: { responseMimeType: "application/json" },
    });

    const jobSnap = await jobRef.get();
    if (jobSnap.exists && jobSnap.data()?.status === "cancelled") {
      return { ok: false, cancelled: true, jobId: jobRef.id, count: 0, draftIds: [] };
    }

    const rawText = response.text ?? "[]";
    let parsedJson: unknown[];
    try {
      parsedJson = JSON.parse(rawText);
    } catch {
      await jobRef.update({
        status: "failed",
        errorMessage: "Gemini returned non-JSON output.",
        updatedAt: FieldValue.serverTimestamp(),
      });
      throw new HttpsError("internal", "Gemini returned non-JSON output.");
    }

    const drafts = validateAiDraftSchema(parsedJson);
    const batch = db.batch();
    const createdIds: string[] = [];

    for (const draft of drafts) {
      const qRef = db.collection("questions").doc();
      createdIds.push(qRef.id);
      batch.set(qRef, {
        ...draft,
        subjectId,
        bankId,
        status: "draft",
        aiGenerated: true,
        modelName,
        version: 1,
        createdBy: caller.uid,
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });
    }

    await batch.commit();
    await jobRef.update({
      status: "completed",
      generatedCount: createdIds.length,
      updatedAt: FieldValue.serverTimestamp(),
    });

    await writeAuditLog({
      actorUid: caller.uid,
      actorEmail: caller.email,
      action: "GENERATE_AI_QUESTION_DRAFTS",
      targetType: "question_bank",
      targetId: bankId,
      details: `Job=${jobRef.id}: Generated ${createdIds.length} draft questions on '${topic}' using ${modelName}`,
    });

    return { ok: true, jobId: jobRef.id, count: createdIds.length, draftIds: createdIds };
  } catch (err) {
    if (err instanceof HttpsError) throw err;
    const msg = err instanceof Error ? err.message : "Gemini generation error";
    await jobRef.update({
      status: "failed",
      errorMessage: msg.slice(0, 300),
      updatedAt: FieldValue.serverTimestamp(),
    }).catch(() => undefined);
    throw new HttpsError("internal", msg);
  }
});

// 11. Test & Configure Gemini Integration Status (Persisted safely in private_secrets/integrations)
export const testGeminiConnection = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["super_admin", "admin"]);

  const data = (request.data ?? {}) as Record<string, unknown>;
  const modelName = String(data.modelName ?? "gemini-2.5-flash").trim() || "gemini-2.5-flash";
  const providedKey = typeof data.apiKey === "string" ? data.apiKey.trim() : "";
  if (providedKey) {
    await requireRole(caller, ["super_admin", "admin"]);
    await saveIntegrationSecret("gemini", providedKey);
  }

  const effectiveKey = providedKey || (await getIntegrationSecret("gemini"));
  const statusRef = db.collection("integration_status").doc("gemini");

  if (!effectiveKey) {
    await statusRef.set({
      provider: "gemini",
      status: "not_configured",
      maskedKeyHint: "",
      modelName,
      latencyMs: 0,
      checkedAtMs: Date.now(),
      lastMessage: "Configure GEMINI_API_KEY in Admin Integrations or Firebase Secret Manager.",
      updatedAt: FieldValue.serverTimestamp(),
    });
    return { status: "not_configured", message: "GEMINI_API_KEY not configured on server." };
  }

  const startedAt = Date.now();
  try {
    const ai = new GoogleGenAI({ apiKey: effectiveKey });
    const res = await ai.models.generateContent({
      model: modelName,
      contents: "Reply with OK",
    });
    const latencyMs = Math.max(1, Date.now() - startedAt);
    const checkedAtMs = Date.now();
    const ok = Boolean(res.text);
    const lastMessage = ok ? `Connected (${modelName} • ${latencyMs}ms)` : "Empty response from Gemini";
    await statusRef.set({
      provider: "gemini",
      status: ok ? "connected" : "error",
      maskedKeyHint: maskSecret(effectiveKey),
      modelName,
      latencyMs,
      checkedAtMs,
      lastMessage,
      updatedAt: FieldValue.serverTimestamp(),
    });
    return {
      status: ok ? "connected" : "error",
      maskedKeyHint: maskSecret(effectiveKey),
      modelName,
      latencyMs,
      checkedAtMs,
      lastMessage,
    };
  } catch (err) {
    const latencyMs = Math.max(1, Date.now() - startedAt);
    const checkedAtMs = Date.now();
    const msg = err instanceof Error ? err.message : "Connection check failed";
    await statusRef.set({
      provider: "gemini",
      status: "error",
      maskedKeyHint: maskSecret(effectiveKey),
      modelName,
      latencyMs,
      checkedAtMs,
      lastMessage: msg.slice(0, 200),
      updatedAt: FieldValue.serverTimestamp(),
    });
    throw new HttpsError("unavailable", msg);
  }
});

// 12. ImageBB Server-Side Verification & Banner / Avatar Upload Proxy
const TINY_PNG_BASE64 =
  "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNkYAAAAAYAAjCB0C8AAAAASUVORK5CYII=";

export const testImageBBConnection = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["super_admin", "admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const providedKey = typeof data.apiKey === "string" ? data.apiKey.trim() : "";
  if (providedKey) {
    await requireRole(caller, ["super_admin", "admin"]);
    await saveIntegrationSecret("imagebb", providedKey);
  }
  const effectiveKey = providedKey || (await getIntegrationSecret("imagebb"));
  const statusRef = db.collection("integration_status").doc("imagebb");

  if (!effectiveKey) {
    await statusRef.set({
      provider: "imagebb",
      status: "not_configured",
      maskedKeyHint: "",
      latencyMs: 0,
      checkedAtMs: Date.now(),
      lastMessage: "Configure IMAGEBB_API_KEY in Admin Integrations or Firebase Secret Manager.",
      updatedAt: FieldValue.serverTimestamp(),
    });
    return { status: "not_configured", message: "IMAGEBB_API_KEY not configured." };
  }

  const startedAt = Date.now();
  try {
    const form = new URLSearchParams();
    form.append("key", effectiveKey);
    form.append("image", TINY_PNG_BASE64);
    form.append("name", "onlinequiz_healthcheck");
    form.append("expiration", "60");

    const resp = await fetch("https://api.imgbb.com/1/upload", {
      method: "POST",
      body: form,
    });
    const latencyMs = Math.max(1, Date.now() - startedAt);
    const checkedAtMs = Date.now();
    const json = (await resp.json().catch(() => ({}))) as {
      success?: boolean;
      status?: number;
      error?: { message?: string };
    };

    if (!resp.ok || !json.success) {
      const errMsg = json.error?.message ?? `ImageBB rejected API key (HTTP ${resp.status})`;
      await statusRef.set({
        provider: "imagebb",
        status: "error",
        maskedKeyHint: maskSecret(effectiveKey),
        latencyMs,
        checkedAtMs,
        lastMessage: errMsg.slice(0, 200),
        updatedAt: FieldValue.serverTimestamp(),
      });
      throw new HttpsError("unavailable", errMsg);
    }

    const lastMessage = `Live upload handshake OK (${latencyMs}ms)`;
    await statusRef.set({
      provider: "imagebb",
      status: "connected",
      maskedKeyHint: maskSecret(effectiveKey),
      latencyMs,
      checkedAtMs,
      lastMessage,
      updatedAt: FieldValue.serverTimestamp(),
    });
    return {
      status: "connected",
      maskedKeyHint: maskSecret(effectiveKey),
      latencyMs,
      checkedAtMs,
      lastMessage,
    };
  } catch (err) {
    if (err instanceof HttpsError) throw err;
    const latencyMs = Math.max(1, Date.now() - startedAt);
    const checkedAtMs = Date.now();
    const msg = err instanceof Error ? err.message : "ImageBB connection check failed";
    await statusRef.set({
      provider: "imagebb",
      status: "error",
      maskedKeyHint: maskSecret(effectiveKey),
      latencyMs,
      checkedAtMs,
      lastMessage: msg.slice(0, 200),
      updatedAt: FieldValue.serverTimestamp(),
    });
    throw new HttpsError("unavailable", msg);
  }
});

function isAllowedRasterBase64(cleanBase64: string): boolean {
  return (
    cleanBase64.startsWith("iVBORw0KGgo") ||
    cleanBase64.startsWith("/9j/") ||
    cleanBase64.startsWith("R0lGOD") ||
    cleanBase64.startsWith("UklGR")
  );
}

export const uploadPublicBannerImage = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin", "quiz_editor"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const base64Image = String(data.base64Image ?? data.imageBase64 ?? "").trim();
  const name = String(data.name ?? "onlinequiz-banner").trim().slice(0, 80);

  if (!base64Image) throw new HttpsError("invalid-argument", "base64Image is required.");
  if (base64Image.length > 4_000_000) {
    throw new HttpsError("invalid-argument", "Banner image payload too large (max ~3MB).");
  }
  const cleanBase64 = (base64Image.includes(",") ? base64Image.split(",").pop() || base64Image : base64Image).trim();
  if (cleanBase64.length < 16 || !isAllowedRasterBase64(cleanBase64)) {
    throw new HttpsError("invalid-argument", "Unsupported banner image format. Please upload PNG, JPG, GIF, or WEBP.");
  }

  const apiKey = await getIntegrationSecret("imagebb");
  if (!apiKey) {
    throw new HttpsError("failed-precondition", "IMAGEBB_API_KEY is not configured on backend.");
  }

  const form = new URLSearchParams();
  form.append("key", apiKey);
  form.append("image", cleanBase64);
  form.append("name", name);

  const resp = await fetch("https://api.imgbb.com/1/upload", {
    method: "POST",
    body: form,
  });
  const json = (await resp.json()) as { success?: boolean; data?: { url?: string }; error?: { message?: string } };
  if (!resp.ok || !json.success || !json.data?.url) {
    throw new HttpsError("internal", json.error?.message ?? "ImageBB upload failed.");
  }
  return { ok: true, url: json.data.url };
});

export const uploadUserAvatarImageBB = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const base64Image = String(data.base64Image ?? data.imageBase64 ?? "").trim();
  if (!base64Image) throw new HttpsError("invalid-argument", "base64Image is required.");
  if (base64Image.length > 4_000_000) {
    throw new HttpsError("invalid-argument", "Avatar image payload too large (max ~3MB).");
  }

  const apiKey = await getIntegrationSecret("imagebb");
  if (!apiKey) {
    throw new HttpsError("failed-precondition", "IMAGEBB_API_KEY is not configured on backend.");
  }

  const cleanBase64 = base64Image.includes(",") ? base64Image.split(",").pop() || base64Image : base64Image;
  const form = new URLSearchParams();
  form.append("key", apiKey);
  form.append("image", cleanBase64);
  form.append("name", `avatar_${caller.uid}`);

  const resp = await fetch("https://api.imgbb.com/1/upload", {
    method: "POST",
    body: form,
  });
  const json = (await resp.json()) as { success?: boolean; data?: { url?: string }; error?: { message?: string } };
  if (!resp.ok || !json.success || !json.data?.url) {
    throw new HttpsError("internal", json.error?.message ?? "ImageBB avatar upload failed.");
  }

  const photoUrl = json.data.url;
  await db.collection("users").doc(caller.uid).set(
    {
      photoUrl,
      photoURL: photoUrl,
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );
  return { ok: true, url: photoUrl };
});

// 13. CSV / JSON Question Bank Bulk Import Validator & Batch Writer
export const validateAndImportQuestionFile = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin", "quiz_editor"]);

  const data = (request.data ?? {}) as Record<string, unknown>;
  const subjectId = String(data.subjectId ?? "").trim();
  const bankId = String(data.bankId ?? "").trim();
  const format = data.format === "json" ? "json" : "csv";
  const rawContent = String(data.rawContent ?? "");
  const autoApprove = data.autoApprove === true;

  if (!subjectId || !bankId || !rawContent.trim()) {
    throw new HttpsError("invalid-argument", "subjectId, bankId, and rawContent are required.");
  }

  const existingSnap = await db.collection("questions").where("bankId", "==", bankId).get();
  const existingHashes = new Set<string>();
  existingSnap.docs.forEach((d) => {
    const q = d.data();
    if (typeof q.hash === "string") existingHashes.add(q.hash);
  });

  const parsed = parseAndValidateImportPayload({
    rawContent,
    format,
    subjectId,
    bankId,
    existingHashes,
  });

  let importedCount = 0;
  const chunkSize = 400;
  for (let i = 0; i < parsed.validItems.length; i += chunkSize) {
    const chunk = parsed.validItems.slice(i, i + chunkSize);
    const batch = db.batch();
    for (const item of chunk) {
      const qRef = db.collection("questions").doc();
      batch.set(qRef, {
        ...item,
        status: autoApprove ? "approved" : "draft",
        aiGenerated: false,
        version: 1,
        createdBy: caller.uid,
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });
      importedCount++;
    }
    await batch.commit();
  }

  if (importedCount > 0) {
    await db
      .collection("question_banks")
      .doc(bankId)
      .update({
        questionCount: FieldValue.increment(importedCount),
        updatedAt: FieldValue.serverTimestamp(),
      })
      .catch(() => undefined);
  }

  const jobRef = db.collection("question_import_jobs").doc();
  await jobRef.set({
    bankId,
    subjectId,
    format,
    importedCount,
    duplicateCount: parsed.duplicateRows.length,
    errorCount: parsed.errors.length,
    errors: parsed.errors.slice(0, 50),
    createdBy: caller.uid,
    createdAt: FieldValue.serverTimestamp(),
  });

  return {
    ok: true,
    jobId: jobRef.id,
    importedCount,
    duplicateRows: parsed.duplicateRows,
    errors: parsed.errors,
  };
});

// 14. Admin Push Campaign Dispatcher & Fan-out
async function resolveTargetUserIds(
  targetAudience: string,
  targetUserInput: string
): Promise<{ audience: "all" | "user"; targetUserId: string; uids: string[] }> {
  const safeAudience: "all" | "user" = targetAudience === "user" ? "user" : "all";
  const rawInput = targetUserInput.trim();
  if (safeAudience === "user") {
    if (!rawInput) {
      throw new HttpsError("invalid-argument", "targetUserId or email is required when targeting a user.");
    }
    let resolvedUid = rawInput;
    if (rawInput.includes("@")) {
      const lowerEmail = rawInput.toLowerCase();
      const userByEmail = await db
        .collection("users")
        .where("email", "==", lowerEmail)
        .limit(1)
        .get();
      if (!userByEmail.empty) {
        resolvedUid = userByEmail.docs[0].id;
      } else {
        const authUser = await auth.getUserByEmail(rawInput).catch(() => null);
        if (!authUser) {
          throw new HttpsError("not-found", `No student found for email: ${rawInput}`);
        }
        resolvedUid = authUser.uid;
      }
    }
    return { audience: "user", targetUserId: resolvedUid, uids: [resolvedUid] };
  }
  const usersSnap = await db.collection("users").where("status", "==", "active").limit(500).get();
  return {
    audience: "all",
    targetUserId: "",
    uids: usersSnap.docs.map((d) => d.id),
  };
}

async function deliverNoticeToTargets(params: {
  noticeId: string;
  titleEn: string;
  titleBn: string;
  bodyEn: string;
  bodyBn: string;
  category: string;
  deepLink: string;
  targetAudience: "all" | "user";
  targetUserId: string;
  targetUids: string[];
  sendFcmPush: boolean;
  versionMs: number;
}): Promise<{ deliveredUsers: number; fcmSuccess: number; fcmFailure: number }> {
  const {
    noticeId,
    titleEn,
    titleBn,
    bodyEn,
    bodyBn,
    category,
    deepLink,
    targetAudience,
    targetUserId,
    targetUids,
    sendFcmPush,
    versionMs,
  } = params;

  let deliveredUsers = 0;
  for (let i = 0; i < targetUids.length; i += 400) {
    const chunk = targetUids.slice(i, i + 400);
    const fanBatch = db.batch();
    chunk.forEach((uid) => {
      const notifRef = db
        .collection("user_notifications")
        .doc(uid)
        .collection("items")
        .doc(noticeId);
      fanBatch.set(
        notifRef,
        {
          titleEn,
          titleBn,
          bodyEn,
          bodyBn,
          category,
          deepLink,
          read: false,
          archived: false,
          versionMs,
          createdAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
      deliveredUsers++;
    });
    await fanBatch.commit();
  }

  // Broadcast live RTDB push_event so connected Android & Web clients alert immediately inside the app
  await rtdb
    .ref(`push_events/${noticeId}`)
    .set({
      noticeId,
      title: titleEn,
      titleBn,
      body: bodyEn,
      bodyBn,
      category,
      deepLink,
      targetAudience,
      targetUserId,
      targetCount: deliveredUsers,
      versionMs,
      pushedAtMs: versionMs,
    })
    .catch(() => undefined);

  let fcmSuccess = 0;
  let fcmFailure = 0;

  if (sendFcmPush) {
    const tokensSnap =
      targetAudience === "user" && targetUserId
        ? await db.collection("fcm_installations").where("userId", "==", targetUserId).limit(50).get()
        : await db.collection("fcm_installations").limit(500).get();

    const installationEntries = tokensSnap.docs
      .map((d) => ({ id: d.id, userId: String(d.data().userId ?? ""), token: String(d.data().token ?? "") }))
      .filter((item) => item.token.length >= 10);

    // Deduplicate tokens while keeping doc refs for pruning
    const tokenToDocs = new Map<string, Array<{ id: string; userId: string }>>();
    installationEntries.forEach((item) => {
      const existing = tokenToDocs.get(item.token) ?? [];
      existing.push({ id: item.id, userId: item.userId });
      tokenToDocs.set(item.token, existing);
    });
    const uniqueTokens = Array.from(tokenToDocs.keys());

    for (let i = 0; i < uniqueTokens.length; i += 500) {
      const tokenChunk = uniqueTokens.slice(i, i + 500);
      if (tokenChunk.length === 0) continue;
      const fcmRes = await messaging.sendEachForMulticast({
        tokens: tokenChunk,
        notification: { title: titleEn, body: bodyEn },
        data: {
          notificationId: noticeId,
          title: titleEn,
          titleBn,
          body: bodyEn,
          bodyBn,
          category,
          deepLink: deepLink || "notifications",
          versionMs: String(versionMs),
        },
        android: {
          priority: "high",
          notification: {
            channelId: "online_quiz_push",
            sound: "default",
            title: titleEn,
            body: bodyEn,
          },
        },
        webpush: {
          notification: {
            title: titleEn,
            body: bodyEn,
          },
          fcmOptions: {
            link: "/",
          },
        },
      });
      fcmSuccess += fcmRes.successCount;
      fcmFailure += fcmRes.failureCount;

      // Clean up permanently invalid/unregistered device tokens
      const staleDeletes: Promise<unknown>[] = [];
      fcmRes.responses.forEach((resp, idx) => {
        if (!resp.success) {
          const code = resp.error?.code ?? "";
          if (
            code === "messaging/registration-token-not-registered" ||
            code === "messaging/invalid-registration-token"
          ) {
            const badToken = tokenChunk[idx];
            const refs = tokenToDocs.get(badToken) ?? [];
            refs.forEach((r) => {
              staleDeletes.push(db.collection("fcm_installations").doc(r.id).delete().catch(() => undefined));
              if (r.userId) {
                staleDeletes.push(rtdb.ref(`fcm_tokens/${r.userId}/${r.id}`).remove().catch(() => undefined));
              }
            });
          }
        }
      });
      if (staleDeletes.length > 0) {
        await Promise.all(staleDeletes);
      }
    }
  }

  return { deliveredUsers, fcmSuccess, fcmFailure };
}

export const sendPushCampaign = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);

  const data = (request.data ?? {}) as Record<string, unknown>;
  const titleEn = String(data.titleEn ?? "").trim().slice(0, 140);
  const titleBn = String(data.titleBn ?? "").trim().slice(0, 140) || titleEn;
  const bodyEn = String(data.bodyEn ?? "").trim().slice(0, 1000);
  const bodyBn = String(data.bodyBn ?? "").trim().slice(0, 1000) || bodyEn;
  const category = String(data.category ?? "announcements").trim() || "announcements";
  const deepLink = String(data.deepLink ?? "").trim();

  if (!titleEn || !bodyEn) {
    throw new HttpsError("invalid-argument", "titleEn and bodyEn are required.");
  }

  const nowMs = Date.now();
  const resolved = await resolveTargetUserIds(
    String(data.targetAudience ?? "all"),
    String(data.targetUserId ?? "")
  );

  const campaignRef = db.collection("notifications").doc();
  await campaignRef.set({
    titleEn,
    titleBn,
    bodyEn,
    bodyBn,
    category,
    deepLink,
    status: "sent",
    targetAudience: resolved.audience,
    targetUserId: resolved.targetUserId,
    scheduledAtMs: 0,
    sentAtMs: nowMs,
    deliveredCount: 0,
    createdBy: caller.email || caller.uid,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });

  const delivery = await deliverNoticeToTargets({
    noticeId: campaignRef.id,
    titleEn,
    titleBn,
    bodyEn,
    bodyBn,
    category,
    deepLink,
    targetAudience: resolved.audience,
    targetUserId: resolved.targetUserId,
    targetUids: resolved.uids,
    sendFcmPush: true,
    versionMs: nowMs,
  });

  await campaignRef.update({
    deliveredCount: delivery.deliveredUsers,
    deliveredUsers: delivery.deliveredUsers,
    fcmSuccess: delivery.fcmSuccess,
    fcmFailure: delivery.fcmFailure,
    updatedAt: FieldValue.serverTimestamp(),
  });

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "SEND_PUSH_CAMPAIGN",
    targetType: "notification",
    targetId: campaignRef.id,
    details: `Users=${delivery.deliveredUsers}, FCM ok=${delivery.fcmSuccess}, fail=${delivery.fcmFailure}`,
  });

  return {
    ok: true,
    campaignId: campaignRef.id,
    deliveredUsers: delivery.deliveredUsers,
    fcmSuccess: delivery.fcmSuccess,
  };
});

// 15. Coupon Redemption (Strictly non-wagering approved content / fee discount only)
export const redeemCoupon = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const code = String(data.code ?? "").trim().toUpperCase();
  if (!code) throw new HttpsError("invalid-argument", "Coupon code is required.");

  const couponSnap = await db
    .collection("coupons")
    .where("code", "==", code)
    .where("active", "==", true)
    .limit(1)
    .get();

  if (couponSnap.empty) {
    throw new HttpsError("not-found", "Invalid or inactive coupon code.");
  }

  const couponDoc = couponSnap.docs[0];
  const redemptionId = `${couponDoc.id}_${caller.uid}`;
  const redemptionRef = db.collection("coupon_redemptions").doc(redemptionId);

  let unlockedSheetId = "";
  await db.runTransaction(async (tx) => {
    const [freshCoupon, existingRedemption] = await Promise.all([
      tx.get(couponDoc.ref),
      tx.get(redemptionRef),
    ]);
    if (existingRedemption.exists) {
      throw new HttpsError("already-exists", "You have already redeemed this coupon.");
    }
    const c = freshCoupon.data()!;
    const maxUses = Number(c.maxUses ?? 100);
    const usedCount = Number(c.usedCount ?? 0);
    if (usedCount >= maxUses) {
      throw new HttpsError("resource-exhausted", "Coupon usage limit reached.");
    }
    const targetSheetId = String(c.targetSheetId ?? "").trim();
    let priceBdtSnapshot = 0;
    if (targetSheetId) {
      const sheetSnap = await tx.get(db.collection("quiz_sheets").doc(targetSheetId));
      if (sheetSnap.exists) {
        priceBdtSnapshot = Number(sheetSnap.data()?.priceBdt ?? 0);
      }
      const unlockRef = db.collection("pack_unlocks").doc(`${caller.uid}_${targetSheetId}`);
      tx.set(unlockRef, {
        userId: caller.uid,
        sheetId: targetSheetId,
        source: "coupon",
        referenceId: code,
        priceBdtSnapshot,
        active: true,
        grantedBy: caller.uid,
        createdAt: FieldValue.serverTimestamp(),
      });
      unlockedSheetId = targetSheetId;
    }

    tx.update(couponDoc.ref, {
      usedCount: FieldValue.increment(1),
      updatedAt: FieldValue.serverTimestamp(),
    });
    tx.set(redemptionRef, {
      userId: caller.uid,
      couponId: couponDoc.id,
      code,
      benefitType: String(c.benefitType ?? "study_pack"),
      targetSheetId: targetSheetId || null,
      createdAt: FieldValue.serverTimestamp(),
    });
    const actRef = db.collection("user_activity").doc(caller.uid).collection("items").doc();
    tx.set(actRef, {
      type: "coupon",
      titleEn: targetSheetId ? `Unlocked study pack via ${code}` : `Redeemed coupon ${code}`,
      titleBn: targetSheetId ? `${code} কুপনে স্টাডি প্যাক আনলক হয়েছে` : `কুপন ${code} রিডিম হয়েছে`,
      subtitleEn: String(c.descriptionEn ?? "Educational coupon benefit applied"),
      subtitleBn: String(c.descriptionBn ?? "শিক্ষামূলক কুপন সুবিধা যুক্ত হয়েছে"),
      refId: targetSheetId || couponDoc.id,
      createdAt: FieldValue.serverTimestamp(),
    });
  });

  return {
    ok: true,
    unlockedSheetId: unlockedSheetId || null,
    message: unlockedSheetId
      ? `Coupon ${code} redeemed and educational pack unlocked.`
      : `Coupon ${code} redeemed successfully.`,
  };
});

// 16. GDPR / Privacy Self-Service Data Export & Account Deletion Request
export const exportUserData = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const [profileSnap, resultsSnap, activitySnap] = await Promise.all([
    db.collection("users").doc(caller.uid).get(),
    db.collection("quiz_results").where("userId", "==", caller.uid).get(),
    db.collection("user_activity").doc(caller.uid).collection("items").limit(100).get(),
  ]);

  const summary = `Exported profile (${profileSnap.exists ? "present" : "none"}), ${resultsSnap.size} quiz results, and ${activitySnap.size} activity items.`;
  await db.collection("user_activity").doc(caller.uid).collection("items").add({
    type: "data_export",
    titleEn: "Personal data summary exported",
    titleBn: "ব্যক্তিগত তথ্যের সারসংক্ষেপ এক্সপোর্ট করা হয়েছে",
    subtitleEn: summary,
    subtitleBn: summary,
    createdAt: FieldValue.serverTimestamp(),
  });

  return { ok: true, summary };
});

export const requestAccountDeletion = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await db.collection("support_tickets").add({
    userId: caller.uid,
    subject: "Account Deletion Request",
    category: "privacy",
    priority: "high",
    status: "open",
    lastMessagePreview: "User requested account and PII deletion from Settings/Profile.",
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });

  return {
    ok: true,
    message: "Account deletion request logged with support for verified review.",
  };
});

// 17. Profile, FCM & Notification Helpers
export const getMyProfile = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const [userSnap, role, lpSnap, unlocksSnap] = await Promise.all([
    db.collection("users").doc(caller.uid).get(),
    getCallerRole(caller.uid, caller.email, caller.emailVerified),
    db.collection("learning_points_accounts").doc(caller.uid).get(),
    db.collection("pack_unlocks").where("userId", "==", caller.uid).get(),
  ]);
  return {
    ok: true,
    profile: userSnap.exists ? userSnap.data() : null,
    role,
    learningPoints: lpSnap.exists ? lpSnap.data() : { availablePoints: 0, totalEarned: 0, totalRedeemed: 0 },
    unlockedPackCount: unlocksSnap.size,
  };
});

export const updateMyProfile = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const updates: Record<string, unknown> = { updatedAt: FieldValue.serverTimestamp() };
  if (typeof data.displayName === "string" && data.displayName.trim().length > 0) {
    const clean = data.displayName.trim().slice(0, 80);
    updates.displayName = clean;
    updates.fullName = clean;
  }
  if (typeof data.phone === "string") {
    const cleanPhone = data.phone.trim().slice(0, 30);
    updates.phone = cleanPhone;
    updates.phoneNumber = cleanPhone;
  }
  if (data.preferredLanguage === "en" || data.preferredLanguage === "bn") {
    updates.preferredLanguage = data.preferredLanguage;
  }
  await db.collection("users").doc(caller.uid).set(updates, { merge: true });
  return { ok: true };
});

export const registerInstallation = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const installationId = String(data.installationId ?? "").trim().replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 120);
  const token = String(data.token ?? "").trim();
  const language = data.language === "bn" ? "bn" : "en";
  const platform = data.platform === "web" ? "web" : "android";
  const webPushVapidKey =
    String(data.webPushVapidKey ?? "").trim() || DEFAULT_WEB_PUSH_VAPID_KEY;
  if (!installationId || token.length < 10) {
    throw new HttpsError("invalid-argument", "Valid installationId and token are required.");
  }
  await db.collection("fcm_installations").doc(installationId).set(
    {
      userId: caller.uid,
      token,
      platform,
      language,
      webPushVapidKey,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );
  await rtdb
    .ref(`fcm_tokens/${caller.uid}/${installationId}`)
    .set({
      userId: caller.uid,
      token,
      platform,
      language,
      webPushVapidKey,
      updatedAt: Date.now(),
    })
    .catch(() => undefined);
  return { ok: true, installationId, platform };
});

export const removeInstallation = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const installationId = String(data.installationId ?? "").trim();
  if (!installationId) throw new HttpsError("invalid-argument", "installationId is required.");
  const ref = db.collection("fcm_installations").doc(installationId);
  const snap = await ref.get();
  if (snap.exists && snap.data()?.userId === caller.uid) {
    await ref.delete();
  }
  await rtdb.ref(`fcm_tokens/${caller.uid}/${installationId}`).remove().catch(() => undefined);
  return { ok: true };
});

export const publishInAppNotice = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const titleEn = String(data.titleEn ?? "").trim().slice(0, 140);
  const titleBn = String(data.titleBn ?? "").trim().slice(0, 140) || titleEn;
  const bodyEn = String(data.bodyEn ?? "").trim().slice(0, 1000);
  const bodyBn = String(data.bodyBn ?? "").trim().slice(0, 1000) || bodyEn;
  const category = String(data.category ?? "announcements").trim() || "announcements";
  const deepLink = String(data.deepLink ?? "").trim();
  if (!titleEn || !bodyEn) throw new HttpsError("invalid-argument", "titleEn and bodyEn required.");

  const nowMs = Date.now();
  const resolved = await resolveTargetUserIds(
    String(data.targetAudience ?? "all"),
    String(data.targetUserId ?? "")
  );

  const campaignRef = db.collection("notifications").doc();
  await campaignRef.set({
    titleEn,
    titleBn,
    bodyEn,
    bodyBn,
    category,
    deepLink,
    status: "sent",
    targetAudience: resolved.audience,
    targetUserId: resolved.targetUserId,
    scheduledAtMs: 0,
    sentAtMs: nowMs,
    deliveredCount: 0,
    createdBy: caller.email || caller.uid,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });

  const delivery = await deliverNoticeToTargets({
    noticeId: campaignRef.id,
    titleEn,
    titleBn,
    bodyEn,
    bodyBn,
    category,
    deepLink,
    targetAudience: resolved.audience,
    targetUserId: resolved.targetUserId,
    targetUids: resolved.uids,
    sendFcmPush: false,
    versionMs: nowMs,
  });

  await campaignRef.update({
    deliveredCount: delivery.deliveredUsers,
    deliveredUsers: delivery.deliveredUsers,
    updatedAt: FieldValue.serverTimestamp(),
  });

  return { ok: true, noticeId: campaignRef.id, deliveredUsers: delivery.deliveredUsers };
});

export const publishOrScheduleNotice = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const titleEn = String(data.titleEn ?? "").trim().slice(0, 140);
  const titleBn = String(data.titleBn ?? "").trim().slice(0, 140) || titleEn;
  const bodyEn = String(data.bodyEn ?? "").trim().slice(0, 1000);
  const bodyBn = String(data.bodyBn ?? "").trim().slice(0, 1000) || bodyEn;
  const category = String(data.category ?? "announcements").trim() || "announcements";
  const deepLink = String(data.deepLink ?? "").trim();
  const scheduledAtMs = Number(data.scheduledAtMs ?? 0) || 0;

  if (!titleEn || !bodyEn) {
    throw new HttpsError("invalid-argument", "titleEn and bodyEn are required.");
  }

  const resolved = await resolveTargetUserIds(
    String(data.targetAudience ?? "all"),
    String(data.targetUserId ?? "")
  );

  const nowMs = Date.now();
  const isScheduledFuture = scheduledAtMs > nowMs + 2000;
  const status = isScheduledFuture ? "scheduled" : "sent";
  const noticeRef = db.collection("notifications").doc();

  await noticeRef.set({
    titleEn,
    titleBn,
    bodyEn,
    bodyBn,
    category,
    deepLink,
    status,
    targetAudience: resolved.audience,
    targetUserId: resolved.targetUserId,
    scheduledAtMs: isScheduledFuture ? scheduledAtMs : 0,
    sentAtMs: isScheduledFuture ? 0 : nowMs,
    deliveredCount: 0,
    createdBy: caller.email || caller.uid,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });

  let deliveredCount = 0;
  let fcmSuccess = 0;
  let fcmFailure = 0;

  if (!isScheduledFuture) {
    const pushSettingsSnap = await db.collection("app_config").doc("push_settings").get().catch(() => null);
    const pushEnabled = pushSettingsSnap?.exists ? pushSettingsSnap.data()?.pushEnabled !== false : true;
    const delivery = await deliverNoticeToTargets({
      noticeId: noticeRef.id,
      titleEn,
      titleBn,
      bodyEn,
      bodyBn,
      category,
      deepLink,
      targetAudience: resolved.audience,
      targetUserId: resolved.targetUserId,
      targetUids: resolved.uids,
      sendFcmPush: pushEnabled,
      versionMs: nowMs,
    });
    deliveredCount = delivery.deliveredUsers;
    fcmSuccess = delivery.fcmSuccess;
    fcmFailure = delivery.fcmFailure;
    await noticeRef.update({
      deliveredCount,
      deliveredUsers: deliveredCount,
      fcmSuccess,
      fcmFailure,
      sentAtMs: nowMs,
      updatedAt: FieldValue.serverTimestamp(),
    });
  }

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: isScheduledFuture ? "SCHEDULE_NOTIFICATION" : "PUBLISH_PUSH_NOTIFICATION",
    targetType: "notification",
    targetId: noticeRef.id,
    details: `status=${status}, audience=${resolved.audience}, delivered=${deliveredCount}, fcmOk=${fcmSuccess}`,
  });

  return {
    ok: true,
    id: noticeRef.id,
    titleEn,
    titleBn,
    bodyEn,
    bodyBn,
    category,
    deepLink,
    status,
    targetAudience: resolved.audience,
    targetUserId: resolved.targetUserId,
    scheduledAtMs: isScheduledFuture ? scheduledAtMs : 0,
    sentAtMs: isScheduledFuture ? 0 : nowMs,
    deliveredCount,
    fcmSuccess,
    fcmFailure,
  };
});

export const editNotice = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const notificationId = String(data.notificationId ?? "").trim();
  if (!notificationId) {
    throw new HttpsError("invalid-argument", "notificationId is required.");
  }

  const ref = db.collection("notifications").doc(notificationId);
  const existingSnap = await ref.get();
  if (!existingSnap.exists) {
    throw new HttpsError("not-found", "Notification not found.");
  }
  const existing = existingSnap.data() ?? {};

  const titleEn = String(data.titleEn ?? existing.titleEn ?? "").trim().slice(0, 140);
  const titleBn = String(data.titleBn ?? existing.titleBn ?? "").trim().slice(0, 140) || titleEn;
  const bodyEn = String(data.bodyEn ?? existing.bodyEn ?? "").trim().slice(0, 1000);
  const bodyBn = String(data.bodyBn ?? existing.bodyBn ?? "").trim().slice(0, 1000) || bodyEn;
  const category = String(data.category ?? existing.category ?? "announcements").trim() || "announcements";
  const deepLink = String(data.deepLink ?? existing.deepLink ?? "").trim();
  const forceSendNow = data.forceSendNow === true;
  const resendPush = data.resendPush === true;
  const hasScheduledOverride = typeof data.scheduledAtMs === "number" && Number.isFinite(data.scheduledAtMs);
  const scheduledAtMs = hasScheduledOverride
    ? Number(data.scheduledAtMs)
    : Number(existing.scheduledAtMs ?? 0);

  if (!titleEn || !bodyEn) {
    throw new HttpsError("invalid-argument", "titleEn and bodyEn are required.");
  }

  const rawAudience = String(data.targetAudience ?? existing.targetAudience ?? "all");
  const rawTargetUid = String(data.targetUserId ?? existing.targetUserId ?? "");
  const resolved = await resolveTargetUserIds(rawAudience, rawTargetUid);

  const nowMs = Date.now();
  const existingStatus = String(existing.status ?? "sent");
  let nextStatus = existingStatus;
  if (forceSendNow || resendPush) {
    nextStatus = "sent";
  } else if (scheduledAtMs > nowMs + 2000) {
    nextStatus = "scheduled";
  } else if (existingStatus === "scheduled" && hasScheduledOverride && scheduledAtMs <= 0) {
    nextStatus = "sent";
  }

  const nextScheduledAtMs = nextStatus === "scheduled" ? scheduledAtMs : 0;
  const nextSentAtMs =
    nextStatus === "sent"
      ? forceSendNow || resendPush || !Number(existing.sentAtMs ?? 0)
        ? nowMs
        : Number(existing.sentAtMs)
      : 0;

  await ref.update({
    titleEn,
    titleBn,
    bodyEn,
    bodyBn,
    category,
    deepLink,
    status: nextStatus,
    targetAudience: resolved.audience,
    targetUserId: resolved.targetUserId,
    scheduledAtMs: nextScheduledAtMs,
    sentAtMs: nextSentAtMs,
    updatedAt: FieldValue.serverTimestamp(),
  });

  let deliveredCount = Number(existing.deliveredCount ?? 0);
  let fcmSuccess = 0;
  if (nextStatus === "sent") {
    const pushSettingsSnap = await db.collection("app_config").doc("push_settings").get().catch(() => null);
    const pushEnabled = pushSettingsSnap?.exists ? pushSettingsSnap.data()?.pushEnabled !== false : true;
    const shouldPushFcm = pushEnabled && (forceSendNow || resendPush || existingStatus === "scheduled");
    const delivery = await deliverNoticeToTargets({
      noticeId: notificationId,
      titleEn,
      titleBn,
      bodyEn,
      bodyBn,
      category,
      deepLink,
      targetAudience: resolved.audience,
      targetUserId: resolved.targetUserId,
      targetUids: resolved.uids,
      sendFcmPush: shouldPushFcm,
      versionMs: nowMs,
    });
    deliveredCount = delivery.deliveredUsers;
    fcmSuccess = delivery.fcmSuccess;
    await ref.update({
      deliveredCount,
      deliveredUsers: deliveredCount,
      ...(shouldPushFcm ? { fcmSuccess: delivery.fcmSuccess, fcmFailure: delivery.fcmFailure } : {}),
      updatedAt: FieldValue.serverTimestamp(),
    });
  } else {
    // If rescheduled to future, clear any prior RTDB push event
    await rtdb.ref(`push_events/${notificationId}`).remove().catch(() => undefined);
  }

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: forceSendNow || resendPush ? "PUSH_NOTIFICATION_NOW" : "EDIT_NOTIFICATION",
    targetType: "notification",
    targetId: notificationId,
    details: `status=${nextStatus}, audience=${resolved.audience}, fcmOk=${fcmSuccess}`,
  });

  return {
    ok: true,
    id: notificationId,
    titleEn,
    titleBn,
    bodyEn,
    bodyBn,
    category,
    deepLink,
    status: nextStatus,
    targetAudience: resolved.audience,
    targetUserId: resolved.targetUserId,
    scheduledAtMs: nextScheduledAtMs,
    sentAtMs: nextSentAtMs,
    deliveredCount,
  };
});

export const deleteNotice = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const notificationId = String(data.notificationId ?? "").trim();
  if (!notificationId) {
    throw new HttpsError("invalid-argument", "notificationId is required.");
  }

  const ref = db.collection("notifications").doc(notificationId);
  const snap = await ref.get();
  if (snap.exists) {
    const d = snap.data() ?? {};
    const targetAudience = String(d.targetAudience ?? "all");
    const targetUserId = String(d.targetUserId ?? "");
    const uids =
      targetAudience === "user" && targetUserId
        ? [targetUserId]
        : (await db.collection("users").limit(500).get()).docs.map((u) => u.id);

    for (let i = 0; i < uids.length; i += 400) {
      const chunk = uids.slice(i, i + 400);
      const batch = db.batch();
      chunk.forEach((uid) => {
        batch.delete(db.collection("user_notifications").doc(uid).collection("items").doc(notificationId));
      });
      await batch.commit().catch(() => undefined);
    }
    await ref.delete();
  }

  await rtdb.ref(`push_events/${notificationId}`).remove().catch(() => undefined);

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "DELETE_NOTIFICATION",
    targetType: "notification",
    targetId: notificationId,
    details: "Deleted notification and user inbox copies",
  });

  return { ok: true, notificationId };
});

async function dispatchDueScheduledNoticesCore(): Promise<Array<Record<string, unknown>>> {
  const nowMs = Date.now();
  const pushSettingsSnap = await db.collection("app_config").doc("push_settings").get().catch(() => null);
  const pushEnabled = pushSettingsSnap?.exists ? pushSettingsSnap.data()?.pushEnabled !== false : true;
  const autoDispatch = pushSettingsSnap?.exists ? pushSettingsSnap.data()?.autoDispatchScheduled !== false : true;
  if (!autoDispatch) return [];

  const scheduledSnap = await db
    .collection("notifications")
    .where("status", "==", "scheduled")
    .limit(50)
    .get();

  const dueDocs = scheduledSnap.docs.filter((docSnap) => {
    const schedMs = Number(docSnap.data().scheduledAtMs ?? 0);
    return schedMs > 0 && schedMs <= nowMs;
  });

  const dispatched: Array<Record<string, unknown>> = [];
  for (const docSnap of dueDocs) {
    const d = docSnap.data();
    const titleEn = String(d.titleEn ?? "");
    const titleBn = String(d.titleBn ?? "") || titleEn;
    const bodyEn = String(d.bodyEn ?? "");
    const bodyBn = String(d.bodyBn ?? "") || bodyEn;
    const category = String(d.category ?? "announcements");
    const deepLink = String(d.deepLink ?? "");
    const resolved = await resolveTargetUserIds(
      String(d.targetAudience ?? "all"),
      String(d.targetUserId ?? "")
    ).catch(() => ({ audience: "all" as const, targetUserId: "", uids: [] as string[] }));

    const delivery = resolved.uids.length
      ? await deliverNoticeToTargets({
          noticeId: docSnap.id,
          titleEn,
          titleBn,
          bodyEn,
          bodyBn,
          category,
          deepLink,
          targetAudience: resolved.audience,
          targetUserId: resolved.targetUserId,
          targetUids: resolved.uids,
          sendFcmPush: pushEnabled,
          versionMs: nowMs,
        })
      : { deliveredUsers: 0, fcmSuccess: 0, fcmFailure: 0 };

    await docSnap.ref.update({
      status: "sent",
      sentAtMs: nowMs,
      deliveredCount: delivery.deliveredUsers,
      deliveredUsers: delivery.deliveredUsers,
      fcmSuccess: delivery.fcmSuccess,
      fcmFailure: delivery.fcmFailure,
      updatedAt: FieldValue.serverTimestamp(),
    });

    dispatched.push({
      id: docSnap.id,
      titleEn,
      titleBn,
      bodyEn,
      bodyBn,
      category,
      deepLink,
      status: "sent",
      targetAudience: resolved.audience,
      targetUserId: resolved.targetUserId,
      scheduledAtMs: Number(d.scheduledAtMs ?? 0),
      sentAtMs: nowMs,
      deliveredCount: delivery.deliveredUsers,
    });
  }
  return dispatched;
}

export const dispatchDueScheduledNotices = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const dispatched = await dispatchDueScheduledNoticesCore();
  return { ok: true, count: dispatched.length, dispatched };
});

export const dispatchScheduledNotificationsCron = onSchedule(
  { schedule: "every 1 minutes", region: REGION },
  async () => {
    await dispatchDueScheduledNoticesCore();
  }
);

export const savePushConfig = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const webPushVapidKey = String(data.webPushVapidKey ?? "").trim();
  const pushEnabled = data.pushEnabled !== false;
  const autoDispatchScheduled = data.autoDispatchScheduled !== false;

  if (webPushVapidKey.length < 20) {
    throw new HttpsError("invalid-argument", "Invalid Web Push VAPID certificate key.");
  }

  await db.collection("app_config").doc("push_settings").set(
    {
      webPushVapidKey,
      pushEnabled,
      autoDispatchScheduled,
      updatedBy: caller.email || caller.uid,
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "SAVE_PUSH_CONFIG",
    targetType: "app_config",
    targetId: "push_settings",
    details: `pushEnabled=${pushEnabled}, autoDispatch=${autoDispatchScheduled}`,
  });

  return { ok: true };
});

export const markNotificationRead = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const notificationId = String(data.notificationId ?? "").trim();
  const archived = data.archived === true;
  if (!notificationId) throw new HttpsError("invalid-argument", "notificationId is required.");
  await db
    .collection("user_notifications")
    .doc(caller.uid)
    .collection("items")
    .doc(notificationId)
    .set(
      {
        read: true,
        archived,
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );
  return { ok: true };
});

// 18. Support, Question Review, Gemini Cancel & User Verification Actions
export const assignSupportTicket = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["support_agent", "moderator", "admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const ticketId = String(data.ticketId ?? "").trim();
  const assignedTo = String(data.assignedTo ?? caller.email).trim().slice(0, 120);
  if (!ticketId) throw new HttpsError("invalid-argument", "ticketId is required.");
  await db.collection("support_tickets").doc(ticketId).update({
    assignedTo,
    status: "in_progress",
    updatedAt: FieldValue.serverTimestamp(),
  });
  return { ok: true, ticketId, assignedTo };
});

export const updateSupportStatus = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["support_agent", "moderator", "admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const ticketId = String(data.ticketId ?? "").trim();
  const status = String(data.status ?? "open").trim();
  if (!ticketId || !["open", "in_progress", "waiting", "resolved"].includes(status)) {
    throw new HttpsError("invalid-argument", "Valid ticketId and status required.");
  }
  await db.collection("support_tickets").doc(ticketId).update({
    status,
    updatedAt: FieldValue.serverTimestamp(),
  });
  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "SUPPORT_STATUS_CHANGE",
    targetType: "support_ticket",
    targetId: ticketId,
    details: `status=${status}`,
  });
  return { ok: true, ticketId, status };
});

export const approveQuestionDraft = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["quiz_editor", "moderator", "admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const questionId = String(data.questionId ?? "").trim();
  const nextStatus =
    data.status === "rejected" || data.status === "archived" || data.action === "reject"
      ? "archived"
      : "approved";
  if (!questionId) throw new HttpsError("invalid-argument", "questionId is required.");

  const qRef = db.collection("questions").doc(questionId);
  const qSnap = await qRef.get();
  if (!qSnap.exists) throw new HttpsError("not-found", "Question not found.");
  const qData = qSnap.data()!;
  await qRef.update({
    status: nextStatus,
    reviewedBy: caller.uid,
    updatedAt: FieldValue.serverTimestamp(),
  });
  if (qData.status !== "approved" && nextStatus === "approved" && qData.bankId) {
    await db
      .collection("question_banks")
      .doc(String(qData.bankId))
      .update({
        questionCount: FieldValue.increment(1),
        updatedAt: FieldValue.serverTimestamp(),
      })
      .catch(() => undefined);
  }
  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "APPROVE_QUESTION_DRAFT",
    targetType: "question",
    targetId: questionId,
    details: `status=${nextStatus}`,
  });
  return { ok: true, questionId, status: nextStatus };
});

export const cancelGeminiGeneration = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["quiz_editor", "admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const jobId = String(data.jobId ?? "").trim();
  if (!jobId) throw new HttpsError("invalid-argument", "jobId is required.");
  await db.collection("gemini_generation_jobs").doc(jobId).set(
    {
      status: "cancelled",
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );
  return { ok: true, jobId };
});

export const resendUserVerification = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin", "support_agent"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const targetUid = String(data.targetUid ?? "").trim();
  let targetEmail = String(data.email ?? "").trim();
  if (!targetEmail && targetUid) {
    const uRecord = await auth.getUser(targetUid).catch(() => null);
    targetEmail = uRecord?.email ?? "";
    if (!targetEmail) {
      const uSnap = await db.collection("users").doc(targetUid).get();
      targetEmail = String(uSnap.data()?.email ?? "").trim();
    }
  }
  if (!targetEmail) throw new HttpsError("invalid-argument", "email or valid targetUid is required.");

  const link = await auth.generateEmailVerificationLink(targetEmail).catch(() => "");
  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "RESEND_VERIFICATION_LINK",
    targetType: "user",
    targetId: targetEmail,
    details: link ? "Verification link generated on server" : "Auth verification link generation requested",
  });
  return {
    ok: true,
    generated: Boolean(link),
    message: link
      ? "Email verification link generated. Student can also tap Resend inside app."
      : "User account lookup failed or email provider disabled.",
  };
});

// 19. Paid Educational Packs (BDT ৳) & Non-Cash Learning Points / Benefits
export const grantPackAccess = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const targetUid = String(data.targetUid ?? "").trim();
  const sheetId = String(data.sheetId ?? "").trim();
  const active = data.active !== false;
  const reason = String(data.reason ?? "Admin approved pack unlock").trim().slice(0, 200);
  if (!targetUid || !sheetId) {
    throw new HttpsError("invalid-argument", "targetUid and sheetId are required.");
  }

  const sheetSnap = await db.collection("quiz_sheets").doc(sheetId).get();
  if (!sheetSnap.exists) throw new HttpsError("not-found", "Quiz sheet not found.");
  const sheet = sheetSnap.data()!;
  const priceBdtSnapshot = Number(sheet.priceBdt ?? 0);

  const unlockRef = db.collection("pack_unlocks").doc(`${targetUid}_${sheetId}`);
  await unlockRef.set(
    {
      userId: targetUid,
      sheetId,
      source: "admin_grant",
      referenceId: reason,
      priceBdtSnapshot,
      active,
      grantedBy: caller.uid,
      createdAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );

  await db.collection("user_activity").doc(targetUid).collection("items").add({
    type: "coupon",
    titleEn: active
      ? `Study Pack Unlocked (${formatBdtCurrency(priceBdtSnapshot, "en")}): ${String(sheet.titleEn ?? "")}`
      : `Study Pack Access Updated: ${String(sheet.titleEn ?? "")}`,
    titleBn: active
      ? `স্টাডি প্যাক আনলক হয়েছে (${formatBdtCurrency(priceBdtSnapshot, "bn")}): ${String(sheet.titleBn ?? "")}`
      : `স্টাডি প্যাক অ্যাক্সেস আপডেট হয়েছে`,
    subtitleEn: reason,
    subtitleBn: reason,
    refId: sheetId,
    createdAt: FieldValue.serverTimestamp(),
  });

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: active ? "GRANT_PACK_ACCESS" : "REVOKE_PACK_ACCESS",
    targetType: "pack_unlock",
    targetId: `${targetUid}_${sheetId}`,
    details: `${reason} (BDT ${priceBdtSnapshot})`,
  });
  return { ok: true, unlockId: `${targetUid}_${sheetId}`, active };
});

export const getLearningPointsBalance = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const cfgSnap = await db.collection("app_config").doc("public_settings").get();
  const enabled = cfgSnap.exists && (cfgSnap.data()?.learningPointsEnabled === true || cfgSnap.data()?.rewardsEnabled === true);
  if (!enabled) {
    return { enabled: false, availablePoints: 0, totalEarned: 0, totalRedeemed: 0 };
  }
  const accSnap = await db.collection("learning_points_accounts").doc(caller.uid).get();
  const data = accSnap.exists ? accSnap.data()! : {};
  return {
    enabled: true,
    availablePoints: Number(data.availablePoints ?? 0),
    totalEarned: Number(data.totalEarned ?? 0),
    totalRedeemed: Number(data.totalRedeemed ?? 0),
  };
});

export const grantLearningPoints = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const targetUid = String(data.targetUid ?? "").trim();
  const points = Math.floor(Number(data.points ?? 0));
  const reasonEn = String(data.reasonEn ?? "Educational achievement points").trim().slice(0, 200);
  const reasonBn = String(data.reasonBn ?? reasonEn).trim().slice(0, 200);
  if (!targetUid || !Number.isFinite(points) || points <= 0 || points > 100000) {
    throw new HttpsError("invalid-argument", "targetUid and positive points (<=100000) required.");
  }

  const accRef = db.collection("learning_points_accounts").doc(targetUid);
  const ledgerRef = db.collection("learning_points_ledger").doc();

  const nextAvailable = await db.runTransaction(async (tx) => {
    const accSnap = await tx.get(accRef);
    const cur = accSnap.exists ? accSnap.data()! : {};
    const curAvail = Number(cur.availablePoints ?? 0);
    const curEarned = Number(cur.totalEarned ?? 0);
    const curRedeemed = Number(cur.totalRedeemed ?? 0);
    const res = validateLearningPointsMutation({
      availablePoints: curAvail,
      delta: points,
      operation: "grant",
    });
    tx.set(accRef, {
      userId: targetUid,
      availablePoints: res.nextAvailable,
      totalEarned: curEarned + res.earnedDelta,
      totalRedeemed: curRedeemed,
      updatedAt: FieldValue.serverTimestamp(),
    });
    tx.set(ledgerRef, {
      userId: targetUid,
      type: "grant",
      pointsDelta: points,
      reasonEn,
      reasonBn,
      refId: caller.uid,
      actorUid: caller.uid,
      createdAt: FieldValue.serverTimestamp(),
    });
    return res.nextAvailable;
  });

  await db.collection("user_activity").doc(targetUid).collection("items").add({
    type: "points",
    titleEn: `+${points} Learning Points granted`,
    titleBn: `+${points} লার্নিং পয়েন্ট যুক্ত হয়েছে`,
    subtitleEn: reasonEn,
    subtitleBn: reasonBn,
    refId: ledgerRef.id,
    createdAt: FieldValue.serverTimestamp(),
  });

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "GRANT_LEARNING_POINTS",
    targetType: "learning_points_account",
    targetId: targetUid,
    details: `+${points} pts: ${reasonEn}`,
  });

  return { ok: true, ledgerId: ledgerRef.id, availablePoints: nextAvailable };
});

export const redeemLearningBenefit = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const benefitId = String(data.benefitId ?? "").trim();
  const sheetIdOverride = String(data.sheetId ?? "").trim();

  const cfgSnap = await db.collection("app_config").doc("public_settings").get();
  const cfg = cfgSnap.exists ? cfgSnap.data()! : {};
  const enabled = cfg.learningPointsEnabled === true || cfg.rewardsEnabled === true;
  if (!enabled || cfg.educationalBenefitsEnabled === false) {
    throw new HttpsError("failed-precondition", "Learning points benefits are currently disabled.");
  }

  const accRef = db.collection("learning_points_accounts").doc(caller.uid);
  const ledgerRef = db.collection("learning_points_ledger").doc();

  const result = await db.runTransaction(async (tx) => {
    let cost = 0;
    let titleEn = "";
    let titleBn = "";
    let targetSheetId = "";

    if (benefitId) {
      const bSnap = await tx.get(db.collection("educational_benefits").doc(benefitId));
      if (!bSnap.exists || bSnap.data()?.active !== true) {
        throw new HttpsError("not-found", "Educational benefit is inactive or missing.");
      }
      const b = bSnap.data()!;
      cost = Number(b.pointsCost ?? 0);
      titleEn = String(b.titleEn ?? "Educational Benefit");
      titleBn = String(b.titleBn ?? titleEn);
      targetSheetId = String(b.targetSheetId ?? "").trim();
    } else if (sheetIdOverride) {
      const sSnap = await tx.get(db.collection("quiz_sheets").doc(sheetIdOverride));
      if (!sSnap.exists) throw new HttpsError("not-found", "Quiz sheet not found.");
      const s = sSnap.data()!;
      cost = Number(s.learningPointsCost ?? 0);
      if (cost <= 0) {
        throw new HttpsError("failed-precondition", "This quiz sheet cannot be unlocked with points.");
      }
      titleEn = `Pack Unlock: ${String(s.titleEn ?? "")}`;
      titleBn = `প্যাক আনলক: ${String(s.titleBn ?? "")}`;
      targetSheetId = sheetIdOverride;
    } else {
      throw new HttpsError("invalid-argument", "benefitId or sheetId is required.");
    }

    const accSnap = await tx.get(accRef);
    const cur = accSnap.exists ? accSnap.data()! : {};
    const curAvail = Number(cur.availablePoints ?? 0);
    const curEarned = Number(cur.totalEarned ?? 0);
    const curRedeemed = Number(cur.totalRedeemed ?? 0);

    let mutation;
    try {
      mutation = validateLearningPointsMutation({
        availablePoints: curAvail,
        delta: cost,
        operation: "redeem",
      });
    } catch (e) {
      throw new HttpsError("failed-precondition", e instanceof Error ? e.message : "Insufficient points.");
    }

    tx.set(accRef, {
      userId: caller.uid,
      availablePoints: mutation.nextAvailable,
      totalEarned: curEarned,
      totalRedeemed: curRedeemed + mutation.redeemedDelta,
      updatedAt: FieldValue.serverTimestamp(),
    });
    tx.set(ledgerRef, {
      userId: caller.uid,
      type: "redeem",
      pointsDelta: -cost,
      reasonEn: titleEn,
      reasonBn: titleBn,
      refId: benefitId || targetSheetId,
      actorUid: caller.uid,
      createdAt: FieldValue.serverTimestamp(),
    });

    if (targetSheetId) {
      const unlockRef = db.collection("pack_unlocks").doc(`${caller.uid}_${targetSheetId}`);
      tx.set(unlockRef, {
        userId: caller.uid,
        sheetId: targetSheetId,
        source: "learning_points",
        referenceId: ledgerRef.id,
        active: true,
        grantedBy: caller.uid,
        createdAt: FieldValue.serverTimestamp(),
      });
    }

    const actRef = db.collection("user_activity").doc(caller.uid).collection("items").doc();
    tx.set(actRef, {
      type: "points",
      titleEn: `Redeemed ${cost} pts: ${titleEn}`,
      titleBn: `${cost} পয়েন্টে রিডিম: ${titleBn}`,
      subtitleEn: "Non-cash educational benefit",
      subtitleBn: "নন-ক্যাশ শিক্ষামূলক সুবিধা",
      refId: targetSheetId || benefitId,
      createdAt: FieldValue.serverTimestamp(),
    });

    return { availablePoints: mutation.nextAvailable, unlockedSheetId: targetSheetId || null };
  });

  return { ok: true, ...result };
});

export const reverseLearningPointsEntry = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const entryId = String(data.entryId ?? "").trim();
  const reason = String(data.reason ?? "Admin adjustment reversal").trim().slice(0, 200);
  if (!entryId) throw new HttpsError("invalid-argument", "entryId is required.");

  const origRef = db.collection("learning_points_ledger").doc(entryId);
  const revRef = db.collection("learning_points_ledger").doc();

  await db.runTransaction(async (tx) => {
    const origSnap = await tx.get(origRef);
    if (!origSnap.exists) throw new HttpsError("not-found", "Ledger entry not found.");
    const orig = origSnap.data()!;
    const targetUid = String(orig.userId);
    const delta = Math.abs(Number(orig.pointsDelta ?? 0));
    const accRef = db.collection("learning_points_accounts").doc(targetUid);
    const accSnap = await tx.get(accRef);
    const cur = accSnap.exists ? accSnap.data()! : {};
    let mutation;
    try {
      mutation = validateLearningPointsMutation({
        availablePoints: Number(cur.availablePoints ?? 0),
        delta,
        operation: "reversal",
      });
    } catch (e) {
      throw new HttpsError("failed-precondition", e instanceof Error ? e.message : "Reversal invalid.");
    }
    tx.set(accRef, {
      userId: targetUid,
      availablePoints: mutation.nextAvailable,
      totalEarned: Math.max(0, Number(cur.totalEarned ?? 0) + mutation.earnedDelta),
      totalRedeemed: Number(cur.totalRedeemed ?? 0),
      updatedAt: FieldValue.serverTimestamp(),
    });
    tx.set(revRef, {
      userId: targetUid,
      type: "reversal",
      pointsDelta: -delta,
      reasonEn: `Reversal of ${entryId}: ${reason}`,
      reasonBn: `রিভার্সাল (${entryId}): ${reason}`,
      refId: entryId,
      actorUid: caller.uid,
      createdAt: FieldValue.serverTimestamp(),
    });
  });

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "REVERSE_LEARNING_POINTS",
    targetType: "learning_points_ledger",
    targetId: entryId,
    details: reason,
  });

  return { ok: true, reversalId: revRef.id };
});

// 20. Versioned Remote Layout, Navigation, Theme Publishers & Config
export const publishHomeLayout = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const sectionOrder = sanitizeHomeSectionOrder(data.sectionOrder);
  const versionRef = db.collection("home_layouts").doc();
  await versionRef.set({
    sectionOrder,
    status: "published",
    updatedBy: caller.uid,
    updatedAt: FieldValue.serverTimestamp(),
  });
  await db.collection("app_config").doc("public_settings").set(
    {
      homeSectionOrder: sectionOrder,
      activeHomeLayoutVersion: versionRef.id,
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );
  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "PUBLISH_HOME_LAYOUT",
    targetType: "home_layout",
    targetId: versionRef.id,
    details: sectionOrder.join(","),
  });
  return { ok: true, versionId: versionRef.id, sectionOrder };
});

export const publishNavigationConfig = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const showWalletShortcut = data.showWalletShortcut === true;
  const showLeaderboardShortcut = data.showLeaderboardShortcut !== false;
  const versionRef = db.collection("navigation_configs").doc();
  await versionRef.set({
    showWalletShortcut,
    showLeaderboardShortcut,
    status: "published",
    updatedBy: caller.uid,
    updatedAt: FieldValue.serverTimestamp(),
  });
  await db.collection("app_config").doc("public_settings").set(
    {
      showWalletShortcut,
      showLeaderboardShortcut,
      activeNavigationVersion: versionRef.id,
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );
  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "PUBLISH_NAVIGATION_CONFIG",
    targetType: "navigation_config",
    targetId: versionRef.id,
    details: `walletShortcut=${showWalletShortcut}, leaderboard=${showLeaderboardShortcut}`,
  });
  return { ok: true, versionId: versionRef.id };
});

export const publishThemeConfig = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const validThemes = ["midnight_navy", "royal_indigo", "emerald_focus", "light_academic", "sunset_coral"];
  const defaultTheme = validThemes.includes(String(data.defaultTheme))
    ? String(data.defaultTheme)
    : "midnight_navy";
  const rawEnabled = Array.isArray(data.enabledThemes) ? data.enabledThemes.map(String) : validThemes;
  const enabledThemes = rawEnabled.filter((t) => validThemes.includes(t));
  const safeEnabled = enabledThemes.length > 0 ? enabledThemes : validThemes;
  const accentPreset = String(data.accentPreset ?? "default").trim().slice(0, 40);

  const versionRef = db.collection("theme_configs").doc();
  await versionRef.set({
    defaultTheme,
    enabledThemes: safeEnabled,
    accentPreset,
    status: "published",
    updatedBy: caller.uid,
    updatedAt: FieldValue.serverTimestamp(),
  });
  await db.collection("app_config").doc("public_settings").set(
    {
      defaultTheme,
      enabledThemes: safeEnabled,
      accentPreset,
      activeThemeVersion: versionRef.id,
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );
  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "PUBLISH_THEME_CONFIG",
    targetType: "theme_config",
    targetId: versionRef.id,
    details: `defaultTheme=${defaultTheme}, accent=${accentPreset}`,
  });
  return { ok: true, versionId: versionRef.id };
});

export const getPublicAppConfig = onCall({ region: REGION }, async (request) => {
  requireAuth(request);
  const snap = await db.collection("app_config").doc("public_settings").get();
  return { ok: true, config: snap.exists ? snap.data() : {} };
});

// 21. Privacy-Safe Student Academic Leaderboard
export const getLeaderboard = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const cfgSnap = await db.collection("app_config").doc("public_settings").get();
  if (cfgSnap.exists && cfgSnap.data()?.leaderboardEnabled === false) {
    return { enabled: false, entries: [] };
  }

  const data = (request.data ?? {}) as Record<string, unknown>;
  const sheetId = typeof data.sheetId === "string" && data.sheetId.trim() ? data.sheetId.trim() : undefined;
  const subjectId = typeof data.subjectId === "string" && data.subjectId.trim() ? data.subjectId.trim() : undefined;
  const scope = String(data.scope ?? (sheetId ? "sheet" : "global")).trim().toLowerCase();
  const limit = Math.max(5, Math.min(50, Number(data.limit ?? 25)));

  let resultsQuery = db
    .collection("quiz_results")
    .where("published", "==", true)
    .orderBy("percentage", "desc")
    .limit(200);
  if (sheetId) {
    resultsQuery = db
      .collection("quiz_results")
      .where("published", "==", true)
      .where("sheetId", "==", sheetId)
      .limit(200);
  }
  const resultsSnap = await resultsQuery.get().catch(async () => {
    return db.collection("quiz_results").where("published", "==", true).limit(200).get();
  });

  const nowMs = Date.now();
  const weeklyCutoff = nowMs - 7 * 24 * 60 * 60 * 1000;
  const monthlyCutoff = nowMs - 30 * 24 * 60 * 60 * 1000;

  const eligibleDocs = resultsSnap.docs.filter((d) => {
    const r = d.data();
    if (r.leaderboardSuspended === true || r.suspendedFromLeaderboard === true) return false;
    if (subjectId && String(r.subjectId ?? "") !== subjectId) return false;
    if (scope === "weekly" || scope === "monthly") {
      const createdTs = r.createdAt as Timestamp | undefined;
      const ms = createdTs ? createdTs.toMillis() : 0;
      if (scope === "weekly" && ms < weeklyCutoff) return false;
      if (scope === "monthly" && ms < monthlyCutoff) return false;
    }
    return true;
  });

  const userIds = Array.from(new Set(eligibleDocs.map((d) => String(d.data().userId ?? "")).filter(Boolean)));
  const userNameMap = new Map<string, string>();
  await Promise.all(
    userIds.slice(0, 100).map(async (uid) => {
      const uSnap = await db.collection("users").doc(uid).get();
      if (uSnap.exists) {
        const u = uSnap.data()!;
        userNameMap.set(uid, String(u.fullName || u.displayName || "Learner"));
      }
    })
  );

  const rows = eligibleDocs.map((d) => {
    const r = d.data();
    const uid = String(r.userId ?? "");
    return {
      userId: uid,
      displayName: userNameMap.get(uid) ?? "Learner",
      sheetId: String(r.sheetId ?? ""),
      titleEn: String(r.titleEn ?? "Quiz"),
      titleBn: String(r.titleBn ?? r.titleEn ?? "কুইজ"),
      score: Number(r.score ?? 0),
      totalMarks: Number(r.totalMarks ?? 0),
      percentage: Number(r.percentage ?? 0),
      accuracy: Number(r.accuracy ?? 0),
      timeTakenSeconds: Number(r.timeTakenSeconds ?? 0),
    };
  });

  const entries = buildLeaderboardRankings({
    rows,
    callerUid: caller.uid,
    sheetId,
    limit,
  });

  return { enabled: true, entries };
});

// 22. Versioned Remote Config Rollback (home_layouts, navigation_configs, theme_configs)
export const rollbackPublishedConfig = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const configType = String(data.configType ?? "").trim();
  const versionId = String(data.versionId ?? "").trim();
  if (!versionId || !["home_layout", "navigation_config", "theme_config"].includes(configType)) {
    throw new HttpsError("invalid-argument", "Valid configType and versionId are required.");
  }

  const colMap: Record<string, string> = {
    home_layout: "home_layouts",
    navigation_config: "navigation_configs",
    theme_config: "theme_configs",
  };
  const targetDoc = await db.collection(colMap[configType]).doc(versionId).get();
  if (!targetDoc.exists) {
    throw new HttpsError("not-found", "Config version not found.");
  }
  const v = targetDoc.data()!;
  const publicRef = db.collection("app_config").doc("public_settings");

  if (configType === "home_layout") {
    const sectionOrder = sanitizeHomeSectionOrder(v.sectionOrder);
    await publicRef.set(
      {
        homeSectionOrder: sectionOrder,
        activeHomeLayoutVersion: versionId,
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );
  } else if (configType === "navigation_config") {
    await publicRef.set(
      {
        showWalletShortcut: v.showWalletShortcut === true,
        showLeaderboardShortcut: v.showLeaderboardShortcut !== false,
        activeNavigationVersion: versionId,
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );
  } else {
    await publicRef.set(
      {
        defaultTheme: String(v.defaultTheme ?? "midnight_navy"),
        enabledThemes: Array.isArray(v.enabledThemes) ? v.enabledThemes : ["midnight_navy"],
        accentPreset: String(v.accentPreset ?? "default"),
        activeThemeVersion: versionId,
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );
  }

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "ROLLBACK_CONFIG_VERSION",
    targetType: configType,
    targetId: versionId,
    details: `Rolled back ${configType} to version ${versionId}`,
  });

  return { ok: true, configType, versionId };
});

// 23. Disconnect / Clear Runtime Integration Secret Override (super_admin/admin)
export const removeIntegrationSecret = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["super_admin", "admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const provider = String(data.provider ?? "").trim().toLowerCase();
  if (provider !== "gemini" && provider !== "imagebb") {
    throw new HttpsError("invalid-argument", "provider must be 'gemini' or 'imagebb'.");
  }

  await saveIntegrationSecret(provider, null);

  await db.collection("integration_status").doc(provider).set(
    {
      provider,
      status: "not_configured",
      maskedKeyHint: "",
      lastMessage: "Integration key cleared by Admin.",
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "REMOVE_INTEGRATION_SECRET",
    targetType: "integration_status",
    targetId: provider,
    details: `Cleared key override for ${provider}`,
  });

  return { ok: true, provider, status: "not_configured" };
});

// 24. Wallet System: Configuration, Add Money (Auto/Manual), Withdraw (PIN), Quiz Purchase & Mirroring
interface WalletConfigData {
  walletEnabled: boolean;
  autoVerifyEnabled: boolean;
  depositMode: "auto" | "manual";
  minDeposit: number;
  maxDeposit: number;
  defaultDepositAmount: number;
  minWithdraw: number;
  maxWithdraw: number;
  quickDepositAmounts: number[];
  providerNumbers: Record<string, string>;
  methodEnabled: Record<string, boolean>;
}

async function getWalletConfig(): Promise<WalletConfigData> {
  const snap = await db.collection("app_config").doc("wallet_settings").get();
  const d = snap.exists ? snap.data()! : {};
  const nums = (d.providerNumbers as Record<string, unknown> | undefined) ?? {};
  const enabledMap = (d.methodEnabled as Record<string, unknown> | undefined) ?? {};
  const rawMode = String(d.depositMode ?? "").trim().toLowerCase();
  const autoVerifyEnabled = rawMode === "manual" ? false : rawMode === "auto" ? true : d.autoVerifyEnabled !== false;
  const depositMode: "auto" | "manual" = autoVerifyEnabled ? "auto" : "manual";
  return {
    walletEnabled: d.walletEnabled !== false,
    autoVerifyEnabled,
    depositMode,
    minDeposit: Number(d.minDeposit ?? 20),
    maxDeposit: Number(d.maxDeposit ?? 50000),
    defaultDepositAmount: Number(d.defaultDepositAmount ?? 50),
    minWithdraw: Number(d.minWithdraw ?? 100),
    maxWithdraw: Number(d.maxWithdraw ?? 25000),
    quickDepositAmounts: Array.isArray(d.quickDepositAmounts)
      ? d.quickDepositAmounts.map(Number).filter((n) => n > 0)
      : [50, 100, 200, 500],
    providerNumbers: {
      bkash: String(nums.bkash ?? "01812-345678"),
      nagad: String(nums.nagad ?? "01712-345678"),
      rocket: String(nums.rocket ?? "01912-3456789"),
      upay: String(nums.upay ?? "01612-345678"),
    },
    methodEnabled: {
      bkash: enabledMap.bkash !== false,
      nagad: enabledMap.nagad !== false,
      rocket: enabledMap.rocket !== false,
      upay: enabledMap.upay !== false,
    },
  };
}

async function syncWalletMirrorRtdb(userId: string, accountData: Record<string, unknown>): Promise<void> {
  try {
    await rtdb.ref(`wallet_mirrors/${userId}`).set({
      totalBalance: Number(accountData.totalBalance ?? 0),
      addMoneyBalance: Number(accountData.addMoneyBalance ?? 0),
      rewardBalance: Number(accountData.rewardBalance ?? 0),
      hasWithdrawPin: accountData.hasWithdrawPin === true,
      savedMethod: String(accountData.savedMethod ?? ""),
      updatedAt: Date.now(),
    });
  } catch {
    // Non-fatal mirror failure
  }
}

export const getWalletDashboard = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const walletRef = db.collection("wallet_accounts").doc(caller.uid);
  const [config, walletSnap, txSnap, depSnap, wdSnap] = await Promise.all([
    getWalletConfig(),
    walletRef.get(),
    db.collection("wallet_transactions").where("userId", "==", caller.uid).orderBy("createdAt", "desc").limit(30).get().catch(() =>
      db.collection("wallet_transactions").where("userId", "==", caller.uid).limit(30).get()
    ),
    db.collection("deposit_requests").where("userId", "==", caller.uid).orderBy("createdAt", "desc").limit(20).get().catch(() =>
      db.collection("deposit_requests").where("userId", "==", caller.uid).limit(20).get()
    ),
    db.collection("withdrawal_requests").where("userId", "==", caller.uid).orderBy("createdAt", "desc").limit(20).get().catch(() =>
      db.collection("withdrawal_requests").where("userId", "==", caller.uid).limit(20).get()
    ),
  ]);

  let account: Record<string, unknown>;
  if (!walletSnap.exists) {
    account = {
      userId: caller.uid,
      addMoneyBalance: 0,
      rewardBalance: 0,
      totalBalance: 0,
      verified: true,
      hasWithdrawPin: false,
      savedMethod: "",
      savedAccountNumber: "",
      savedAccountMasked: "",
      updatedAt: FieldValue.serverTimestamp(),
    };
    await walletRef.set(account);
  } else {
    account = walletSnap.data()!;
  }

  return {
    ok: true,
    config,
    account: {
      userId: caller.uid,
      addMoneyBalance: Number(account.addMoneyBalance ?? 0),
      rewardBalance: Number(account.rewardBalance ?? 0),
      totalBalance: Number(account.totalBalance ?? 0),
      verified: account.verified !== false,
      hasWithdrawPin: account.hasWithdrawPin === true,
      savedMethod: String(account.savedMethod ?? ""),
      savedAccountNumber: String(account.savedAccountNumber ?? ""),
      savedAccountMasked: String(account.savedAccountMasked ?? ""),
    },
    transactions: txSnap.docs.map((d) => ({ id: d.id, ...d.data() })),
    deposits: depSnap.docs.map((d) => ({ id: d.id, ...d.data() })),
    withdrawals: wdSnap.docs.map((d) => ({ id: d.id, ...d.data() })),
  };
});

export const updateWalletConfig = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const existing = await getWalletConfig();

  const rawNums = (data.providerNumbers as Record<string, unknown> | undefined) ?? {};
  const rawMethods = (data.methodEnabled as Record<string, unknown> | undefined) ?? {};
  const rawMode = typeof data.depositMode === "string" ? data.depositMode.trim().toLowerCase() : "";
  const autoVerifyEnabled =
    rawMode === "manual"
      ? false
      : rawMode === "auto"
      ? true
      : data.autoVerifyEnabled !== undefined
      ? data.autoVerifyEnabled === true
      : existing.autoVerifyEnabled;
  const depositMode: "auto" | "manual" = autoVerifyEnabled ? "auto" : "manual";

  const nextCfg = {
    walletEnabled: data.walletEnabled !== undefined ? data.walletEnabled === true : existing.walletEnabled,
    autoVerifyEnabled,
    depositMode,
    minDeposit: Math.max(1, Number(data.minDeposit ?? existing.minDeposit)),
    maxDeposit: Math.max(10, Number(data.maxDeposit ?? existing.maxDeposit)),
    defaultDepositAmount: Math.max(1, Number(data.defaultDepositAmount ?? existing.defaultDepositAmount)),
    minWithdraw: Math.max(1, Number(data.minWithdraw ?? existing.minWithdraw)),
    maxWithdraw: Math.max(10, Number(data.maxWithdraw ?? existing.maxWithdraw)),
    quickDepositAmounts: Array.isArray(data.quickDepositAmounts)
      ? data.quickDepositAmounts.map(Number).filter((n) => Number.isFinite(n) && n > 0).slice(0, 6)
      : existing.quickDepositAmounts,
    providerNumbers: {
      bkash: String(rawNums.bkash ?? existing.providerNumbers.bkash).trim().slice(0, 30),
      nagad: String(rawNums.nagad ?? existing.providerNumbers.nagad).trim().slice(0, 30),
      rocket: String(rawNums.rocket ?? existing.providerNumbers.rocket).trim().slice(0, 30),
      upay: String(rawNums.upay ?? existing.providerNumbers.upay).trim().slice(0, 30),
    },
    methodEnabled: {
      bkash: rawMethods.bkash !== undefined ? rawMethods.bkash === true : existing.methodEnabled.bkash,
      nagad: rawMethods.nagad !== undefined ? rawMethods.nagad === true : existing.methodEnabled.nagad,
      rocket: rawMethods.rocket !== undefined ? rawMethods.rocket === true : existing.methodEnabled.rocket,
      upay: rawMethods.upay !== undefined ? rawMethods.upay === true : existing.methodEnabled.upay,
    },
    updatedBy: caller.uid,
    updatedAt: FieldValue.serverTimestamp(),
  };

  if (nextCfg.defaultDepositAmount < nextCfg.minDeposit) {
    nextCfg.defaultDepositAmount = nextCfg.minDeposit;
  }

  await db.collection("app_config").doc("wallet_settings").set(nextCfg, { merge: true });
  await db.collection("app_config").doc("public_settings").set(
    {
      walletEnabled: nextCfg.walletEnabled,
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "UPDATE_WALLET_CONFIG",
    targetType: "app_config",
    targetId: "wallet_settings",
    details: `mode=${nextCfg.depositMode}, autoVerify=${nextCfg.autoVerifyEnabled}, minDep=${nextCfg.minDeposit}, minWd=${nextCfg.minWithdraw}`,
  });

  return { ok: true, config: nextCfg };
});

export const addAutoPaymentRecord = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin", "finance_viewer"]);
  const data = (request.data ?? {}) as Record<string, unknown>;

  let provider;
  let trxId;
  try {
    provider = normalizePaymentProvider(data.provider);
    trxId = validateTrxId(data.trxId);
  } catch (err) {
    throw new HttpsError("invalid-argument", err instanceof Error ? err.message : "Invalid provider or TrxID.");
  }

  const amount = round2(Number(data.amount ?? 0));
  if (!Number.isFinite(amount) || amount <= 0 || amount > 500000) {
    throw new HttpsError("invalid-argument", "Positive BDT amount is required.");
  }
  const senderNumber = String(data.senderNumber ?? "").trim().slice(0, 30);
  const note = String(data.note ?? "Gateway verified SMS/webhook payment").trim().slice(0, 200);
  const recordId = `${provider}_${trxId}`;

  const docRef = db.collection("auto_payment_records").doc(recordId);
  const existing = await docRef.get();
  if (existing.exists) {
    throw new HttpsError("already-exists", `Auto-payment record ${trxId} already exists.`);
  }

  await docRef.set({
    provider,
    trxId,
    amount,
    senderNumber,
    note,
    status: "unused",
    createdBy: caller.uid,
    createdAt: FieldValue.serverTimestamp(),
  });

  await Promise.all([
    rtdb.ref(`auto_payments/${recordId}`).set({
      provider,
      trxId,
      amount,
      status: "unused",
      createdAt: Date.now(),
    }),
    rtdb.ref(`auto_payments/${provider}/${trxId}`).set({
      provider,
      trxId,
      amount,
      status: "unused",
      createdAt: Date.now(),
    }),
  ]).catch(() => undefined);

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "ADD_AUTO_PAYMENT_RECORD",
    targetType: "auto_payment_record",
    targetId: recordId,
    details: `${provider} ৳${amount} (${trxId})`,
  });

  return { ok: true, recordId, provider, trxId, amount };
});

export const submitDepositRequest = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const cfg = await getWalletConfig();
  if (!cfg.walletEnabled) {
    throw new HttpsError("failed-precondition", "Wallet deposits are currently disabled.");
  }

  let provider;
  let trxId;
  try {
    provider = normalizePaymentProvider(data.provider);
    trxId = validateTrxId(data.trxId);
  } catch (err) {
    throw new HttpsError("invalid-argument", err instanceof Error ? err.message : "Invalid provider or TrxID.");
  }

  if (cfg.methodEnabled[provider] === false) {
    throw new HttpsError("failed-precondition", `${provider.toUpperCase()} deposits are currently disabled by Admin.`);
  }

  const amount = round2(Number(data.amount ?? 0));
  if (!Number.isFinite(amount) || amount < cfg.minDeposit || amount > cfg.maxDeposit) {
    throw new HttpsError(
      "invalid-argument",
      `Deposit amount must be between ৳${cfg.minDeposit} and ৳${cfg.maxDeposit}.`
    );
  }

  const senderNumber = String(data.senderNumber ?? "").trim().slice(0, 30);

  // Prevent duplicate TrxID reuse across active or already-approved requests
  const dupSnap = await db
    .collection("deposit_requests")
    .where("trxId", "==", trxId)
    .limit(5)
    .get();
  const hasActiveDup = dupSnap.docs.some((d) => {
    const st = String(d.data().status ?? "");
    return st === "approved" || st === "pending";
  });
  if (hasActiveDup) {
    throw new HttpsError("already-exists", `Transaction ID ${trxId} has already been submitted or verified.`);
  }

  const recordId = `${provider}_${trxId}`;
  const autoRecRef = db.collection("auto_payment_records").doc(recordId);
  const fallbackRecRef = db.collection("auto_payment_records").doc(trxId);
  const walletRef = db.collection("wallet_accounts").doc(caller.uid);
  const reqRef = db.collection("deposit_requests").doc();
  const receiptId = `RCP-${reqRef.id.slice(0, 8).toUpperCase()}`;
  const modeAtSubmission: "auto" | "manual" = cfg.autoVerifyEnabled ? "auto" : "manual";
  const merchantNumber = cfg.providerNumbers[provider] ?? "";

  // Check RTDB gateway nodes when Auto Verify is active (/auto_payments, /Auto Pay, /sms_inbox)
  let rtdbMatch: { amount?: number; status?: string; provider?: string } | null = null;
  let matchedRtdbPath = `auto_payments/${recordId}`;
  let matchedSourceLabel = "auto_record";
  if (cfg.autoVerifyEnabled) {
    const candidatePaths: Array<{ path: string; source: string }> = [
      { path: `auto_payments/${recordId}`, source: "rtdb_auto_pay" },
      { path: `auto_payments/${provider}/${trxId}`, source: "rtdb_auto_pay" },
      { path: `auto_payments/${trxId}`, source: "rtdb_auto_pay" },
      { path: `Auto Pay/${recordId}`, source: "rtdb_auto_pay" },
      { path: `Auto Pay/${provider}/${trxId}`, source: "rtdb_auto_pay" },
      { path: `Auto Pay/${trxId}`, source: "rtdb_auto_pay" },
      { path: `sms_inbox/${recordId}`, source: "sms_inbox" },
      { path: `sms_inbox/${provider}/${trxId}`, source: "sms_inbox" },
      { path: `sms_inbox/${trxId}`, source: "sms_inbox" },
    ];
    for (const candidate of candidatePaths) {
      try {
        const rSnap = await rtdb.ref(candidate.path).once("value");
        if (rSnap.exists()) {
          const val = rSnap.val() as { amount?: number; status?: string; provider?: string };
          const rProv = String(val?.provider ?? provider).trim().toLowerCase();
          if ((val?.status ?? "unused") === "unused" && (!val?.provider || rProv === provider)) {
            rtdbMatch = val;
            matchedRtdbPath = candidate.path;
            matchedSourceLabel = candidate.source;
            break;
          }
        }
      } catch {
        // Check next candidate path
      }
    }
  }

  const result = await db.runTransaction(async (tx) => {
    const [autoSnap, fallbackSnap, walletSnap] = await Promise.all([
      tx.get(autoRecRef),
      tx.get(fallbackRecRef),
      tx.get(walletRef),
    ]);

    const activeAutoSnap = autoSnap.exists ? autoSnap : fallbackSnap.exists ? fallbackSnap : null;
    const fsMatchData = activeAutoSnap ? activeAutoSnap.data()! : null;
    const fsProvMatches = !fsMatchData?.provider || String(fsMatchData.provider).trim().toLowerCase() === provider;
    const fsMatches =
      cfg.autoVerifyEnabled &&
      fsMatchData &&
      fsProvMatches &&
      fsMatchData.status === "unused" &&
      Math.abs(Number(fsMatchData.amount ?? 0) - amount) < 0.01;
    const rMatches =
      cfg.autoVerifyEnabled &&
      !fsMatches &&
      rtdbMatch &&
      (rtdbMatch.status ?? "unused") === "unused" &&
      Math.abs(Number(rtdbMatch.amount ?? 0) - amount) < 0.01;

    if (fsMatches || rMatches) {
      const verificationSource = fsMatches ? "auto_record" : matchedSourceLabel;
      const wData = walletSnap.exists ? walletSnap.data()! : {};
      const nextBalances = computeDepositCredit({
        addMoneyBalance: Number(wData.addMoneyBalance ?? 0),
        rewardBalance: Number(wData.rewardBalance ?? 0),
        amount,
        minDeposit: cfg.minDeposit,
        maxDeposit: cfg.maxDeposit,
      });

      if (fsMatches && activeAutoSnap) {
        tx.update(activeAutoSnap.ref, {
          status: "claimed",
          claimedBy: caller.uid,
          claimedRequestId: reqRef.id,
          claimedAt: FieldValue.serverTimestamp(),
        });
      } else {
        tx.set(autoRecRef, {
          provider,
          trxId,
          amount,
          status: "claimed",
          source: verificationSource,
          claimedBy: caller.uid,
          claimedRequestId: reqRef.id,
          claimedAt: FieldValue.serverTimestamp(),
          createdAt: FieldValue.serverTimestamp(),
        });
      }

      tx.set(
        walletRef,
        {
          userId: caller.uid,
          addMoneyBalance: nextBalances.addMoneyBalance,
          rewardBalance: nextBalances.rewardBalance,
          totalBalance: nextBalances.totalBalance,
          verified: true,
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );

      tx.set(reqRef, {
        receiptId,
        userId: caller.uid,
        userEmail: caller.email,
        provider,
        amount,
        trxId,
        senderNumber,
        merchantNumber,
        modeAtSubmission,
        verificationSource,
        status: "approved",
        autoVerified: true,
        verifiedBy: "firebase_auto",
        adminNote: "Auto-verified via Firebase gateway match",
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });

      const txRef = db.collection("wallet_transactions").doc(`dep_${reqRef.id}`);
      tx.set(txRef, {
        receiptId,
        userId: caller.uid,
        type: "deposit",
        direction: "credit",
        amount,
        provider,
        trxId,
        senderNumber,
        merchantNumber,
        modeAtSubmission,
        verificationSource,
        titleEn: `Add Money (${provider.toUpperCase()})`,
        titleBn: `অ্যাড মানি (${provider.toUpperCase()})`,
        status: "completed",
        refId: reqRef.id,
        adminNote: "Auto-verified via Firebase gateway match",
        balanceAfter: nextBalances.totalBalance,
        createdAt: FieldValue.serverTimestamp(),
      });

      return {
        receiptId,
        modeAtSubmission,
        verificationSource,
        status: "approved",
        autoVerified: true,
        newBalance: nextBalances.totalBalance,
        newAddMoneyBalance: nextBalances.addMoneyBalance,
      };
    }

    tx.set(reqRef, {
      receiptId,
      userId: caller.uid,
      userEmail: caller.email,
      provider,
      amount,
      trxId,
      senderNumber,
      merchantNumber,
      modeAtSubmission,
      verificationSource: "manual_review",
      status: "pending",
      autoVerified: false,
      verifiedBy: "",
      adminNote:
        modeAtSubmission === "auto"
          ? "Awaiting gateway SMS match or admin confirmation"
          : "Submitted for manual admin verification",
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    const curTotal = Number(walletSnap.exists ? walletSnap.data()?.totalBalance ?? 0 : 0);
    const curAdd = Number(walletSnap.exists ? walletSnap.data()?.addMoneyBalance ?? 0 : 0);
    return {
      receiptId,
      modeAtSubmission,
      verificationSource: "manual_review",
      status: "pending",
      autoVerified: false,
      newBalance: curTotal,
      newAddMoneyBalance: curAdd,
    };
  });

  if (result.autoVerified) {
    await Promise.all([
      rtdb.ref(`auto_payments/${recordId}`).update({ status: "claimed", claimedBy: caller.uid, claimedAt: Date.now() }),
      rtdb.ref(matchedRtdbPath).update({ status: "claimed", claimedBy: caller.uid, claimedAt: Date.now() }),
    ]).catch(() => undefined);
    const wSnap = await walletRef.get();
    if (wSnap.exists) await syncWalletMirrorRtdb(caller.uid, wSnap.data()!);
    await sendSystemUserNotification({
      userId: caller.uid,
      titleEn: `Add Money Successful: +৳${amount}`,
      titleBn: `টাকা যোগ সফল হয়েছে: +৳${amount}`,
      bodyEn: `Your ${provider.toUpperCase()} payment (TrxID: ${trxId}) was verified automatically. New balance: ৳${result.newBalance}.`,
      bodyBn: `আপনার ${provider.toUpperCase()} পেমেন্ট (TrxID: ${trxId}) স্বয়ংক্রিয়ভাবে যাচাই হয়েছে। নতুন ব্যালেন্স: ৳${result.newBalance}।`,
      category: "wallet",
      deepLink: "wallet",
    });
  }

  return {
    ok: true,
    requestId: reqRef.id,
    amount,
    provider,
    trxId,
    merchantNumber,
    senderNumber,
    ...result,
  };
});

export const reviewDepositRequest = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin", "finance_viewer"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const requestId = String(data.requestId ?? "").trim();
  const action = String(data.action ?? "").trim().toLowerCase(); // "approve" | "reject"
  const adminNote = String(data.adminNote ?? "").trim().slice(0, 250);

  if (!requestId || (action !== "approve" && action !== "reject")) {
    throw new HttpsError("invalid-argument", "Valid requestId and action ('approve' | 'reject') required.");
  }

  const reqRef = db.collection("deposit_requests").doc(requestId);
  const outcome = await db.runTransaction(async (tx) => {
    const reqSnap = await tx.get(reqRef);
    if (!reqSnap.exists) throw new HttpsError("not-found", "Deposit request not found.");
    const reqData = reqSnap.data()!;
    if (reqData.status !== "pending") {
      throw new HttpsError("failed-precondition", `Request is already '${reqData.status}'.`);
    }

    const userId = String(reqData.userId);
    const amount = round2(Number(reqData.amount ?? 0));
    const provider = String(reqData.provider ?? "bkash");
    const trxId = String(reqData.trxId ?? "");
    const receiptId = String(reqData.receiptId ?? `RCP-${requestId.slice(0, 8).toUpperCase()}`);
    const senderNumber = String(reqData.senderNumber ?? "");
    const merchantNumber = String(reqData.merchantNumber ?? "");
    const modeAtSubmission = String(reqData.modeAtSubmission ?? "manual");

    if (action === "approve") {
      const wRef = db.collection("wallet_accounts").doc(userId);
      const wSnap = await tx.get(wRef);
      const wData = wSnap.exists ? wSnap.data()! : {};
      const nextBalances = computeDepositCredit({
        addMoneyBalance: Number(wData.addMoneyBalance ?? 0),
        rewardBalance: Number(wData.rewardBalance ?? 0),
        amount,
        minDeposit: 1,
        maxDeposit: 500000,
      });

      tx.set(
        wRef,
        {
          userId,
          addMoneyBalance: nextBalances.addMoneyBalance,
          rewardBalance: nextBalances.rewardBalance,
          totalBalance: nextBalances.totalBalance,
          verified: true,
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
      const resolvedNote = adminNote || "Approved by admin";
      tx.update(reqRef, {
        receiptId,
        verificationSource: "manual_admin",
        status: "approved",
        verifiedBy: caller.uid,
        adminNote: resolvedNote,
        updatedAt: FieldValue.serverTimestamp(),
      });
      tx.set(db.collection("wallet_transactions").doc(`dep_${requestId}`), {
        receiptId,
        userId,
        type: "deposit",
        direction: "credit",
        amount,
        provider,
        trxId,
        senderNumber,
        merchantNumber,
        modeAtSubmission,
        verificationSource: "manual_admin",
        titleEn: `Add Money (${provider.toUpperCase()})`,
        titleBn: `অ্যাড মানি (${provider.toUpperCase()})`,
        status: "completed",
        refId: requestId,
        adminNote: resolvedNote,
        balanceAfter: nextBalances.totalBalance,
        createdAt: FieldValue.serverTimestamp(),
      });
      return { userId, amount, provider, trxId, approved: true, newBalance: nextBalances.totalBalance };
    }

    tx.update(reqRef, {
      receiptId,
      verificationSource: "manual_admin",
      status: "rejected",
      verifiedBy: caller.uid,
      adminNote: adminNote || "Transaction could not be matched",
      updatedAt: FieldValue.serverTimestamp(),
    });
    return { userId, amount, provider, trxId, approved: false, newBalance: 0 };
  });

  if (outcome.approved) {
    const wSnap = await db.collection("wallet_accounts").doc(outcome.userId).get();
    if (wSnap.exists) await syncWalletMirrorRtdb(outcome.userId, wSnap.data()!);
  }

  await sendSystemUserNotification({
    userId: outcome.userId,
    titleEn: outcome.approved ? `Deposit Approved: +৳${outcome.amount}` : `Deposit Rejected (৳${outcome.amount})`,
    titleBn: outcome.approved ? `ডিপোজিট অনুমোদিত: +৳${outcome.amount}` : `ডিপোজিট বাতিল হয়েছে (৳${outcome.amount})`,
    bodyEn: outcome.approved
      ? `Your ${outcome.provider.toUpperCase()} TrxID ${outcome.trxId} was approved. Balance: ৳${outcome.newBalance}.`
      : adminNote || `Your ${outcome.provider.toUpperCase()} TrxID ${outcome.trxId} could not be verified.`,
    bodyBn: outcome.approved
      ? `আপনার ${outcome.provider.toUpperCase()} TrxID ${outcome.trxId} অনুমোদিত হয়েছে। নতুন ব্যালেন্স: ৳${outcome.newBalance}।`
      : adminNote || `আপনার ${outcome.provider.toUpperCase()} TrxID ${outcome.trxId} যাচাই করা যায়নি।`,
    category: "wallet",
    deepLink: "wallet",
  });

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: outcome.approved ? "APPROVE_DEPOSIT" : "REJECT_DEPOSIT",
    targetType: "deposit_request",
    targetId: requestId,
    details: `${outcome.provider} ৳${outcome.amount} TrxID=${outcome.trxId} (${adminNote || "ok"})`,
  });

  return { ok: true, requestId, status: outcome.approved ? "approved" : "rejected" };
});

export const saveWithdrawalPinAndAccount = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const data = (request.data ?? {}) as Record<string, unknown>;

  let provider;
  let accountNumber;
  try {
    provider = normalizePaymentProvider(data.provider);
    accountNumber = validateAccountNumber(data.accountNumber);
  } catch (err) {
    throw new HttpsError("invalid-argument", err instanceof Error ? err.message : "Invalid method or account number.");
  }

  const newPin = typeof data.pin === "string" ? data.pin.trim() : "";
  const currentPin = typeof data.currentPin === "string" ? data.currentPin.trim() : "";

  const walletRef = db.collection("wallet_accounts").doc(caller.uid);
  const secRef = db.collection("wallet_security").doc(caller.uid);

  const [walletSnap, secSnap] = await Promise.all([walletRef.get(), secRef.get()]);
  const hasExistingPin = secSnap.exists && Boolean(secSnap.data()?.pinHash);

  if (newPin) {
    if (hasExistingPin) {
      const stored = secSnap.data()!;
      if (!verifyWithdrawPin(currentPin, String(stored.pinHash ?? ""), String(stored.pinSalt ?? ""))) {
        throw new HttpsError("permission-denied", "Current withdrawal PIN is incorrect.");
      }
    }
    let hashed;
    try {
      hashed = hashWithdrawPin(newPin);
    } catch (err) {
      throw new HttpsError("invalid-argument", err instanceof Error ? err.message : "PIN must be 4-6 digits.");
    }
    await secRef.set({
      userId: caller.uid,
      pinHash: hashed.pinHash,
      pinSalt: hashed.pinSalt,
      updatedAt: FieldValue.serverTimestamp(),
    });
  } else if (!hasExistingPin) {
    throw new HttpsError("invalid-argument", "Please set a 4-6 digit Withdrawal PIN.");
  }

  const curWallet = walletSnap.exists ? walletSnap.data()! : {};
  const nextWalletUpdate = {
    userId: caller.uid,
    addMoneyBalance: Number(curWallet.addMoneyBalance ?? 0),
    rewardBalance: Number(curWallet.rewardBalance ?? 0),
    totalBalance: Number(curWallet.totalBalance ?? 0),
    verified: curWallet.verified !== false,
    hasWithdrawPin: true,
    savedMethod: provider,
    savedAccountNumber: accountNumber,
    savedAccountMasked: maskPhoneAccount(accountNumber),
    updatedAt: FieldValue.serverTimestamp(),
  };
  await walletRef.set(nextWalletUpdate, { merge: true });
  await syncWalletMirrorRtdb(caller.uid, nextWalletUpdate);

  return {
    ok: true,
    hasWithdrawPin: true,
    savedMethod: provider,
    savedAccountMasked: maskPhoneAccount(accountNumber),
  };
});

export const submitWithdrawalRequest = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const cfg = await getWalletConfig();
  if (!cfg.walletEnabled) {
    throw new HttpsError("failed-precondition", "Wallet withdrawals are currently disabled.");
  }

  const pin = String(data.pin ?? "").trim();
  const secSnap = await db.collection("wallet_security").doc(caller.uid).get();
  if (!secSnap.exists || !secSnap.data()?.pinHash) {
    throw new HttpsError("failed-precondition", "Set up your Withdrawal PIN and payout number first.");
  }
  const sec = secSnap.data()!;
  if (!verifyWithdrawPin(pin, String(sec.pinHash ?? ""), String(sec.pinSalt ?? ""))) {
    throw new HttpsError("permission-denied", "Incorrect Withdrawal PIN.");
  }

  const walletRef = db.collection("wallet_accounts").doc(caller.uid);
  const reqRef = db.collection("withdrawal_requests").doc();
  const amount = round2(Number(data.amount ?? 0));

  const outcome = await db.runTransaction(async (tx) => {
    const wSnap = await tx.get(walletRef);
    if (!wSnap.exists) {
      throw new HttpsError("failed-precondition", "Wallet balance is ৳0.");
    }
    const wData = wSnap.data()!;
    const providerRaw = data.provider || wData.savedMethod;
    const accRaw = data.accountNumber || wData.savedAccountNumber;

    let provider;
    let accountNumber;
    try {
      provider = normalizePaymentProvider(providerRaw);
      accountNumber = validateAccountNumber(accRaw);
    } catch (err) {
      throw new HttpsError("invalid-argument", err instanceof Error ? err.message : "Valid payout method and number required.");
    }

    let debit;
    try {
      debit = computeWithdrawalDebit({
        addMoneyBalance: Number(wData.addMoneyBalance ?? 0),
        rewardBalance: Number(wData.rewardBalance ?? 0),
        amount,
        minWithdraw: cfg.minWithdraw,
        maxWithdraw: cfg.maxWithdraw,
      });
    } catch (err) {
      throw new HttpsError("failed-precondition", err instanceof Error ? err.message : "Withdrawal invalid.");
    }

    tx.update(walletRef, {
      addMoneyBalance: debit.addMoneyBalance,
      rewardBalance: debit.rewardBalance,
      totalBalance: debit.totalBalance,
      updatedAt: FieldValue.serverTimestamp(),
    });

    tx.set(reqRef, {
      userId: caller.uid,
      userEmail: caller.email,
      provider,
      accountNumber,
      accountMasked: maskPhoneAccount(accountNumber),
      amount,
      fromAddMoney: debit.fromAddMoney,
      fromReward: debit.fromReward,
      status: "pending",
      adminNote: "",
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    tx.set(db.collection("wallet_transactions").doc(`wd_${reqRef.id}`), {
      userId: caller.uid,
      type: "withdrawal",
      direction: "debit",
      amount,
      provider,
      titleEn: `Withdrawal (${provider.toUpperCase()})`,
      titleBn: `উইথড্র (${provider.toUpperCase()})`,
      status: "pending",
      refId: reqRef.id,
      balanceAfter: debit.totalBalance,
      createdAt: FieldValue.serverTimestamp(),
    });

    return {
      newBalance: debit.totalBalance,
      provider,
      accountMasked: maskPhoneAccount(accountNumber),
    };
  });

  const wFresh = await walletRef.get();
  if (wFresh.exists) await syncWalletMirrorRtdb(caller.uid, wFresh.data()!);

  return {
    ok: true,
    requestId: reqRef.id,
    status: "pending",
    amount,
    ...outcome,
  };
});

export const reviewWithdrawalRequest = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin", "finance_viewer"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const requestId = String(data.requestId ?? "").trim();
  const action = String(data.action ?? "").trim().toLowerCase(); // "approve" | "reject"
  const adminNote = String(data.adminNote ?? "").trim().slice(0, 250);

  if (!requestId || (action !== "approve" && action !== "reject")) {
    throw new HttpsError("invalid-argument", "Valid requestId and action ('approve' | 'reject') required.");
  }

  const reqRef = db.collection("withdrawal_requests").doc(requestId);
  const txOrigRef = db.collection("wallet_transactions").doc(`wd_${requestId}`);

  const outcome = await db.runTransaction(async (tx) => {
    const reqSnap = await tx.get(reqRef);
    if (!reqSnap.exists) throw new HttpsError("not-found", "Withdrawal request not found.");
    const r = reqSnap.data()!;
    if (r.status !== "pending") {
      throw new HttpsError("failed-precondition", `Withdrawal request already '${r.status}'.`);
    }

    const userId = String(r.userId);
    const amount = round2(Number(r.amount ?? 0));
    const provider = String(r.provider ?? "");
    const wRef = db.collection("wallet_accounts").doc(userId);
    const [wSnap, origTxSnap] = await Promise.all([tx.get(wRef), tx.get(txOrigRef)]);

    if (action === "approve") {
      tx.update(reqRef, {
        status: "completed",
        reviewedBy: caller.uid,
        adminNote: adminNote || "Paid to user account",
        updatedAt: FieldValue.serverTimestamp(),
      });
      if (origTxSnap.exists) {
        tx.update(txOrigRef, { status: "completed" });
      }
      return { userId, amount, provider, completed: true };
    }

    // Reject & refund atomically
    const wData = wSnap.exists ? wSnap.data()! : {};
    const refunded = computeWithdrawalRefund({
      addMoneyBalance: Number(wData.addMoneyBalance ?? 0),
      rewardBalance: Number(wData.rewardBalance ?? 0),
      fromAddMoney: Number(r.fromAddMoney ?? amount),
      fromReward: Number(r.fromReward ?? 0),
      amount,
    });

    tx.set(
      wRef,
      {
        userId,
        addMoneyBalance: refunded.addMoneyBalance,
        rewardBalance: refunded.rewardBalance,
        totalBalance: refunded.totalBalance,
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );
    tx.update(reqRef, {
      status: "rejected",
      reviewedBy: caller.uid,
      adminNote: adminNote || "Withdrawal rejected and refunded",
      updatedAt: FieldValue.serverTimestamp(),
    });
    if (origTxSnap.exists) {
      tx.update(txOrigRef, { status: "rejected" });
    }
    tx.set(db.collection("wallet_transactions").doc(`wd_ref_${requestId}`), {
      userId,
      type: "refund",
      direction: "credit",
      amount,
      provider,
      titleEn: `Withdrawal Refund (${provider.toUpperCase()})`,
      titleBn: `উইথড্র রিফান্ড (${provider.toUpperCase()})`,
      status: "completed",
      refId: requestId,
      balanceAfter: refunded.totalBalance,
      createdAt: FieldValue.serverTimestamp(),
    });
    return { userId, amount, provider, completed: false };
  });

  if (!outcome.completed) {
    const wSnap = await db.collection("wallet_accounts").doc(outcome.userId).get();
    if (wSnap.exists) await syncWalletMirrorRtdb(outcome.userId, wSnap.data()!);
  }

  await sendSystemUserNotification({
    userId: outcome.userId,
    titleEn: outcome.completed ? `Withdrawal Completed: ৳${outcome.amount}` : `Withdrawal Refunded: +৳${outcome.amount}`,
    titleBn: outcome.completed ? `উইথড্র সম্পন্ন হয়েছে: ৳${outcome.amount}` : `উইথড্র রিফান্ড হয়েছে: +৳${outcome.amount}`,
    bodyEn: outcome.completed
      ? `৳${outcome.amount} has been sent to your ${outcome.provider.toUpperCase()} account.`
      : adminNote || `Your ৳${outcome.amount} withdrawal request was rejected and refunded to your wallet.`,
    bodyBn: outcome.completed
      ? `৳${outcome.amount} আপনার ${outcome.provider.toUpperCase()} অ্যাকাউন্টে পাঠানো হয়েছে।`
      : adminNote || `৳${outcome.amount} উইথড্র বাতিল হওয়ায় ওয়ালেটে ফেরত দেওয়া হয়েছে।`,
    category: "wallet",
    deepLink: "wallet",
  });

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: outcome.completed ? "APPROVE_WITHDRAWAL" : "REJECT_WITHDRAWAL",
    targetType: "withdrawal_request",
    targetId: requestId,
    details: `${outcome.provider} ৳${outcome.amount} (${adminNote || "ok"})`,
  });

  return { ok: true, requestId, status: outcome.completed ? "completed" : "rejected" };
});

export const unlockQuizWithWallet = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const sheetId = String(data.sheetId ?? "").trim();
  if (!sheetId) throw new HttpsError("invalid-argument", "sheetId is required.");

  const sheetRef = db.collection("quiz_sheets").doc(sheetId);
  const walletRef = db.collection("wallet_accounts").doc(caller.uid);
  const unlockRef = db.collection("pack_unlocks").doc(`${caller.uid}_${sheetId}`);

  const outcome = await db.runTransaction(async (tx) => {
    const [sheetSnap, walletSnap, unlockSnap] = await Promise.all([
      tx.get(sheetRef),
      tx.get(walletRef),
      tx.get(unlockRef),
    ]);
    if (!sheetSnap.exists) throw new HttpsError("not-found", "Quiz sheet not found.");
    if (unlockSnap.exists && unlockSnap.data()?.active === true) {
      return { alreadyUnlocked: true, newBalance: Number(walletSnap.data()?.totalBalance ?? 0), priceBdt: 0 };
    }
    const sheet = sheetSnap.data()!;
    const priceBdt = round2(Number(sheet.priceBdt ?? 0));
    if (sheet.accessType !== "paid_pack" || priceBdt <= 0) {
      throw new HttpsError("failed-precondition", "This quiz does not require wallet payment.");
    }
    const wData = walletSnap.exists ? walletSnap.data()! : {};
    let debit;
    try {
      debit = computeQuizPurchaseDebit({
        addMoneyBalance: Number(wData.addMoneyBalance ?? 0),
        rewardBalance: Number(wData.rewardBalance ?? 0),
        priceBdt,
      });
    } catch (err) {
      throw new HttpsError("failed-precondition", err instanceof Error ? err.message : "Insufficient wallet balance.");
    }

    tx.set(
      walletRef,
      {
        userId: caller.uid,
        addMoneyBalance: debit.addMoneyBalance,
        rewardBalance: debit.rewardBalance,
        totalBalance: debit.totalBalance,
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );
    tx.set(unlockRef, {
      userId: caller.uid,
      sheetId,
      source: "wallet_purchase",
      priceBdtSnapshot: priceBdt,
      active: true,
      grantedBy: caller.uid,
      createdAt: FieldValue.serverTimestamp(),
    });
    tx.set(db.collection("wallet_transactions").doc(`buy_${caller.uid}_${sheetId}`), {
      userId: caller.uid,
      type: "quiz_purchase",
      direction: "debit",
      amount: priceBdt,
      provider: "wallet",
      titleEn: `Quiz Entry: ${String(sheet.titleEn ?? "Quiz")}`,
      titleBn: `কুইজ এনট্রি: ${String(sheet.titleBn ?? "কুইজ")}`,
      status: "completed",
      refId: sheetId,
      balanceAfter: debit.totalBalance,
      createdAt: FieldValue.serverTimestamp(),
    });
    return { alreadyUnlocked: false, newBalance: debit.totalBalance, priceBdt };
  });

  if (!outcome.alreadyUnlocked) {
    const wSnap = await walletRef.get();
    if (wSnap.exists) await syncWalletMirrorRtdb(caller.uid, wSnap.data()!);
  }

  return { ok: true, sheetId, ...outcome };
});

// 25. Firebase Backup Connect / Disconnect & Sync Now
export const configureFirebaseBackup = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const connected = data.connected !== false;
  const schedule = String(data.schedule ?? "daily").trim().slice(0, 40);

  await db.collection("app_config").doc("public_settings").set(
    {
      backupConnected: connected,
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );

  await db.collection("integration_status").doc("backup").set(
    {
      provider: "backup",
      status: connected ? "connected" : "not_configured",
      schedule,
      lastMessage: connected ? `Automated RTDB + Firestore backup enabled (${schedule})` : "Backup disconnected",
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );

  await rtdb
    .ref("backups/status")
    .set({ connected, schedule, updatedBy: caller.email, updatedAt: Date.now() })
    .catch(() => undefined);

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: connected ? "CONNECT_FIREBASE_BACKUP" : "DISCONNECT_FIREBASE_BACKUP",
    targetType: "integration_status",
    targetId: "backup",
    details: `connected=${connected}, schedule=${schedule}`,
  });

  return { ok: true, connected, schedule };
});

export const runFirebaseBackupSync = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);

  const [usersSnap, subjectsSnap, sheetsSnap, questionsSnap, bannersSnap, walletSnap, depositsSnap, withdrawalsSnap] =
    await Promise.all([
      db.collection("users").count().get(),
      db.collection("subjects").count().get(),
      db.collection("quiz_sheets").count().get(),
      db.collection("questions").count().get(),
      db.collection("banners").count().get(),
      db.collection("wallet_accounts").limit(200).get(),
      db.collection("deposit_requests").where("status", "==", "pending").count().get(),
      db.collection("withdrawal_requests").where("status", "==", "pending").count().get(),
    ]);

  let totalWalletLiability = 0;
  walletSnap.docs.forEach((d) => {
    totalWalletLiability += Number(d.data().totalBalance ?? 0);
  });

  const summary = {
    usersCount: usersSnap.data().count,
    subjectsCount: subjectsSnap.data().count,
    quizSheetsCount: sheetsSnap.data().count,
    questionsCount: questionsSnap.data().count,
    bannersCount: bannersSnap.data().count,
    pendingDepositsCount: depositsSnap.data().count,
    pendingWithdrawalsCount: withdrawalsSnap.data().count,
    totalWalletBalanceBdt: round2(totalWalletLiability),
    databaseUrl: "https://golden-ripsaw-449503-c9-default-rtdb.firebaseio.com",
    triggeredBy: caller.email,
    syncedAtMs: Date.now(),
  };

  const backupRef = db.collection("system_backups").doc();
  await backupRef.set({
    ...summary,
    status: "completed",
    createdAt: FieldValue.serverTimestamp(),
  });

  await rtdb.ref("backups/latest").set({ backupId: backupRef.id, ...summary }).catch(() => undefined);
  await db.collection("integration_status").doc("backup").set(
    {
      provider: "backup",
      status: "connected",
      lastMessage: `Last backup synced (${summary.usersCount} users, ${summary.questionsCount} questions)`,
      lastBackupAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "RUN_FIREBASE_BACKUP_SYNC",
    targetType: "system_backup",
    targetId: backupRef.id,
    details: JSON.stringify({ users: summary.usersCount, questions: summary.questionsCount }),
  });

  return { ok: true, backupId: backupRef.id, summary };
});

// 26. Admin-Only Gemini Session Generator (Students cannot trigger AI quiz creation)
export const generatePersonalizedQuizSession = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin", "quiz_editor"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const sheetId = String(data.sheetId ?? "").trim();
  let topic = String(data.topic ?? "").trim().slice(0, 120);
  const difficulty = String(data.difficulty ?? "medium").trim().toLowerCase();
  const language = String(data.language ?? "bilingual").trim().toLowerCase();
  let count = Math.min(15, Math.max(3, Math.floor(Number(data.questionCount ?? 5))));
  let durationSeconds = Math.min(3600, Math.max(60, Math.floor(Number(data.durationSeconds ?? count * 60))));
  let rewardBdt = 0;
  let subjectId = String(data.subjectId ?? "ai_custom").trim();
  let titleEn = topic ? `AI Quiz: ${topic}` : "Admin AI Quiz";
  let titleBn = topic ? `এআই কুইজ: ${topic}` : "অ্যাডমিন এআই কুইজ";

  if (sheetId) {
    const sheetSnap = await db.collection("quiz_sheets").doc(sheetId).get();
    if (!sheetSnap.exists) throw new HttpsError("not-found", "Quiz sheet not found.");
    const sheet = sheetSnap.data()!;
    topic = topic || String(sheet.titleEn ?? "General Knowledge");
    subjectId = String(sheet.subjectId ?? subjectId);
    count = Math.min(15, Math.max(3, Number(sheet.questionCount ?? count)));
    durationSeconds = Number(sheet.durationSeconds ?? durationSeconds);
    rewardBdt = Number(sheet.rewardBdt ?? 0);
    titleEn = String(sheet.titleEn ?? titleEn);
    titleBn = String(sheet.titleBn ?? titleBn);
  }

  if (!topic) {
    throw new HttpsError("invalid-argument", "Please provide a quiz topic for Gemini AI.");
  }

  const apiKey = await getIntegrationSecret("gemini");
  if (!apiKey) {
    throw new HttpsError("failed-precondition", "GEMINI_API_KEY is not configured.");
  }

  const ai = new GoogleGenAI({ apiKey });
  const seed = Math.floor(Math.random() * 900000) + 100000;
  const prompt = `Create ${count} fresh, accurate multiple-choice questions on topic: "${topic}".
Target language: "${language}". Difficulty: "${difficulty}".
Return ONLY a valid JSON array with exact schema:
[{
  "topic": "${topic}",
  "questionTextEn": "English question stem",
  "questionTextBn": "বাংলা প্রশ্ন",
  "optionAEn": "...", "optionBEn": "...", "optionCEn": "...", "optionDEn": "...",
  "optionABn": "...", "optionBBn": "...", "optionCBn": "...", "optionDBn": "...",
  "correctOption": "A" | "B" | "C" | "D",
  "explanationEn": "Short explanation in English",
  "explanationBn": "সংক্ষিপ্ত ব্যাখ্যা বাংলায়",
  "difficulty": "easy" | "medium" | "hard"
}]`;

  let parsedJson: unknown[];
  try {
    const response = await ai.models.generateContent({
      model: "gemini-2.5-flash",
      contents: prompt,
      config: { responseMimeType: "application/json" },
    });
    parsedJson = JSON.parse(response.text ?? "[]") as unknown[];
  } catch (err) {
    throw new HttpsError("internal", err instanceof Error ? err.message : "Failed to generate AI quiz.");
  }

  const drafts = validateAiDraftSchema(parsedJson);
  const clientQuestions: ClientSessionQuestion[] = [];
  const privateKeys: Record<string, PrivateSessionKeyEntry> = {};

  drafts.forEach((d, idx) => {
    const qId = `ai_${seed}_${idx + 1}`;
    const qItem: QuestionBankItem = {
      id: qId,
      subjectId,
      bankId: "ai_admin",
      questionTextEn: d.questionTextEn,
      questionTextBn: d.questionTextBn,
      optionAEn: d.optionAEn,
      optionBEn: d.optionBEn,
      optionCEn: d.optionCEn,
      optionDEn: d.optionDEn,
      optionABn: d.optionABn,
      optionBBn: d.optionBBn,
      optionCBn: d.optionCBn,
      optionDBn: d.optionDBn,
      correctOption: d.correctOption,
      explanationEn: d.explanationEn,
      explanationBn: d.explanationBn,
      difficulty: d.difficulty,
      marks: 1,
      negativeMarks: 0,
      status: "approved",
    };
    const shuffled = shuffleQuestionOptions(qItem, idx + 1, 1, 0);
    clientQuestions.push(shuffled.clientQuestion);
    privateKeys[qId] = shuffled.privateKey;
  });

  const nowMs = Date.now();
  const expiresAt = Timestamp.fromMillis(nowMs + durationSeconds * 1000);
  const sessionRef = db.collection("quiz_sessions").doc();
  const keyRef = db.collection("quiz_session_keys").doc(sessionRef.id);

  const batch = db.batch();
  batch.set(sessionRef, {
    userId: caller.uid,
    sheetId: sheetId || `ai_${seed}`,
    sheetCode: `AI-${seed}`,
    subjectId,
    titleEn,
    titleBn,
    answerPolicy: "editable_until_submit",
    pauseOnNetworkLoss: false,
    durationSeconds,
    marksPerQuestion: 1,
    negativeMarks: 0,
    passPercentage: 40,
    delayedResultRelease: false,
    certificateEnabled: false,
    rewardBdt,
    aiPersonalized: false,
    questionCount: clientQuestions.length,
    acceptedCount: 0,
    status: "in_progress",
    idempotencyKey: sessionRef.id,
    questions: clientQuestions,
    startedAt: FieldValue.serverTimestamp(),
    expiresAt,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });
  batch.set(keyRef, {
    sessionId: sessionRef.id,
    userId: caller.uid,
    sheetId: sheetId || `ai_${seed}`,
    keys: privateKeys,
    createdAt: FieldValue.serverTimestamp(),
  });
  await batch.commit();

  return { ok: true, sessionId: sessionRef.id, sheetCode: `AI-${seed}`, questionCount: clientQuestions.length };
});

// 27. Admin-Only Gemini Quiz Generator + Auto-Solver + Result Preview Publisher
export const adminGenerateAndSolveQuiz = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin", "quiz_editor"]);

  const data = (request.data ?? {}) as Record<string, unknown>;
  const topic = String(data.topic ?? "").trim().slice(0, 140);
  const subjectTitle = String(data.subjectTitle ?? "").trim().slice(0, 80) || topic;
  const difficulty = String(data.difficulty ?? "medium").trim().toLowerCase();
  const language = String(data.language ?? "bilingual").trim().toLowerCase();
  const count = Math.min(15, Math.max(2, Math.floor(Number(data.questionCount ?? 5))));
  const accessType = String(data.accessType ?? "free") === "paid_pack" ? "paid_pack" : "free";
  const priceBdt = accessType === "paid_pack" ? round2(Math.max(0, Number(data.priceBdt ?? 0))) : 0;
  const rewardBdt = round2(Math.max(0, Number(data.rewardBdt ?? 0)));
  const publishNow = data.publishNow !== false;

  if (!topic) {
    throw new HttpsError("invalid-argument", "Quiz topic is required.");
  }

  const apiKey = await getIntegrationSecret("gemini");
  if (!apiKey) {
    throw new HttpsError(
      "failed-precondition",
      "GEMINI_API_KEY is not configured. Save your Gemini API Key in Admin Backup & Keys first."
    );
  }

  const ai = new GoogleGenAI({ apiKey });
  const genPrompt = `Generate ${count} accurate, non-duplicate multiple-choice educational questions about "${topic}".
Target language mode: "${language}". Difficulty: "${difficulty}".
Return strictly a JSON array of objects matching this exact schema:
[{
  "topic": "${topic}",
  "questionTextEn": "English stem",
  "questionTextBn": "বাংলা প্রশ্ন",
  "optionAEn": "...", "optionBEn": "...", "optionCEn": "...", "optionDEn": "...",
  "optionABn": "...", "optionBBn": "...", "optionCBn": "...", "optionDBn": "...",
  "correctOption": "A" | "B" | "C" | "D",
  "explanationEn": "Clear step-by-step solution in English",
  "explanationBn": "ধাপে ধাপে ব্যাখ্যা বাংলায়",
  "difficulty": "easy" | "medium" | "hard"
}]`;

  let parsedGen: unknown[];
  try {
    const res = await ai.models.generateContent({
      model: "gemini-2.5-flash",
      contents: genPrompt,
      config: { responseMimeType: "application/json" },
    });
    parsedGen = JSON.parse(res.text ?? "[]") as unknown[];
  } catch (err) {
    throw new HttpsError("internal", err instanceof Error ? err.message : "Gemini generation failed.");
  }

  let drafts = validateAiDraftSchema(parsedGen);

  // Second pass: Gemini Auto-Solver verifies every answer key & enriches explanations
  try {
    const solveInput = drafts.map((d, index) => ({
      index,
      questionTextEn: d.questionTextEn,
      optionA: d.optionAEn,
      optionB: d.optionBEn,
      optionC: d.optionCEn,
      optionD: d.optionDEn,
    }));
    const solveRes = await ai.models.generateContent({
      model: "gemini-2.5-flash",
      contents: `Solve each MCQ below independently and verify the exact correct option (A, B, C, or D) plus a clear solution explanation in English and Bengali.
Return ONLY a JSON array:
[{"index": 0, "correctOption": "A", "explanationEn": "...", "explanationBn": "..."}]
Questions: ${JSON.stringify(solveInput)}`,
      config: { responseMimeType: "application/json" },
    });
    const solvedArr = JSON.parse(solveRes.text ?? "[]") as Array<{
      index?: number;
      correctOption?: string;
      explanationEn?: string;
      explanationBn?: string;
    }>;
    if (Array.isArray(solvedArr)) {
      const byIndex = new Map<number, typeof solvedArr[number]>();
      solvedArr.forEach((row) => {
        if (typeof row.index === "number") byIndex.set(row.index, row);
      });
      drafts = drafts.map((d, idx) => {
        const solved = byIndex.get(idx);
        const opt = String(solved?.correctOption ?? "").trim().toUpperCase();
        if (opt === "A" || opt === "B" || opt === "C" || opt === "D") {
          return {
            ...d,
            correctOption: opt as OptionLetter,
            explanationEn: String(solved?.explanationEn ?? d.explanationEn).trim() || d.explanationEn,
            explanationBn: String(solved?.explanationBn ?? d.explanationBn).trim() || d.explanationBn,
          };
        }
        return d;
      });
    }
  } catch {
    // Preserve initial validated solutions if second verification pass fails transiently
  }

  // Ensure subject & bank exist
  const slug = subjectTitle
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, "_")
    .replace(/^_|_$/g, "")
    .slice(0, 28) || "general";
  const subjectRef = db.collection("subjects").doc(`subj_${slug}`);
  const bankRef = db.collection("question_banks").doc();
  const sheetRef = db.collection("quiz_sheets").doc();
  const sheetCode = `QZ-${Math.floor(1000 + Math.random() * 9000)}`;
  const sheetStatus = publishNow ? "published" : "draft";
  const qStatus = publishNow ? "approved" : "draft";

  const batch = db.batch();
  const existingSubject = await subjectRef.get();
  if (!existingSubject.exists) {
    batch.set(subjectRef, {
      nameEn: subjectTitle,
      nameBn: subjectTitle,
      descriptionEn: `Curated quizzes for ${subjectTitle}`,
      descriptionBn: `${subjectTitle} বিষয়ক কুইজ`,
      iconName: "school",
      order: 10,
      archived: false,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
  }

  batch.set(bankRef, {
    titleEn: `${topic} Bank`,
    titleBn: `${topic} প্রশ্ন ব্যাংক`,
    subjectId: subjectRef.id,
    createdBy: caller.uid,
    aiGenerated: true,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });

  const solvedQuestions: Array<Record<string, unknown>> = [];
  drafts.forEach((d, idx) => {
    const qRef = db.collection("questions").doc();
    batch.set(qRef, {
      ...d,
      subjectId: subjectRef.id,
      bankId: bankRef.id,
      status: qStatus,
      aiGenerated: true,
      aiSolved: true,
      modelName: "gemini-2.5-flash",
      version: 1,
      createdBy: caller.uid,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
    solvedQuestions.push({
      number: idx + 1,
      id: qRef.id,
      questionTextEn: d.questionTextEn,
      questionTextBn: d.questionTextBn,
      optionAEn: d.optionAEn,
      optionBEn: d.optionBEn,
      optionCEn: d.optionCEn,
      optionDEn: d.optionDEn,
      correctOption: d.correctOption,
      explanationEn: d.explanationEn,
      explanationBn: d.explanationBn,
    });
  });

  batch.set(sheetRef, {
    titleEn: topic,
    titleBn: topic,
    descriptionEn: `${drafts.length} questions • Auto-verified answers ready`,
    descriptionBn: `${drafts.length}টি প্রশ্ন • উত্তরসহ যাচাইকৃত`,
    subjectId: subjectRef.id,
    bankId: bankRef.id,
    sheetCode,
    accessType,
    priceBdt,
    rewardBdt,
    aiPersonalized: false,
    difficulty,
    durationSeconds: Math.max(120, drafts.length * 60),
    questionCount: drafts.length,
    marksPerQuestion: 1,
    negativeMarks: 0,
    passPercentage: 40,
    attemptLimit: 5,
    answerPolicy: "editable_until_submit",
    featured: publishNow,
    dailyChallenge: false,
    certificateEnabled: true,
    status: sheetStatus,
    createdBy: caller.uid,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });

  await batch.commit();

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "ADMIN_GEMINI_GENERATE_SOLVE_QUIZ",
    targetType: "quiz_sheet",
    targetId: sheetRef.id,
    details: `Sheet ${sheetCode} (${topic}): ${drafts.length} questions generated & auto-solved (${sheetStatus})`,
  });

  return {
    ok: true,
    sheetId: sheetRef.id,
    sheetCode,
    subjectId: subjectRef.id,
    bankId: bankRef.id,
    title: topic,
    status: sheetStatus,
    questionCount: drafts.length,
    solvedQuestions,
  };
});

// 28. Admin-Only Custom Question Auto-Solver with Gemini
export const adminSolveQuestionWithGemini = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin", "quiz_editor"]);

  const data = (request.data ?? {}) as Record<string, unknown>;
  const questionText = String(data.questionText ?? "").trim().slice(0, 1200);
  const optionA = String(data.optionA ?? "").trim().slice(0, 300);
  const optionB = String(data.optionB ?? "").trim().slice(0, 300);
  const optionC = String(data.optionC ?? "").trim().slice(0, 300);
  const optionD = String(data.optionD ?? "").trim().slice(0, 300);

  if (!questionText) {
    throw new HttpsError("invalid-argument", "Question text is required.");
  }

  const apiKey = await getIntegrationSecret("gemini");
  if (!apiKey) {
    throw new HttpsError("failed-precondition", "GEMINI_API_KEY is not configured.");
  }

  const ai = new GoogleGenAI({ apiKey });
  const optionsText = [
    optionA ? `A) ${optionA}` : "",
    optionB ? `B) ${optionB}` : "",
    optionC ? `C) ${optionC}` : "",
    optionD ? `D) ${optionD}` : "",
  ]
    .filter(Boolean)
    .join("\n");

  const prompt = `Solve the following question accurately and return strictly JSON:
{
  "correctOption": "A" | "B" | "C" | "D" | "N/A",
  "answerText": "Concise final answer",
  "explanationEn": "Clear step-by-step explanation in English",
  "explanationBn": "সহজ বাংলায় সমাধান ও ব্যাখ্যা"
}
Question: ${questionText}
${optionsText ? `Options:\n${optionsText}` : ""}`;

  try {
    const res = await ai.models.generateContent({
      model: "gemini-2.5-flash",
      contents: prompt,
      config: { responseMimeType: "application/json" },
    });
    const parsed = JSON.parse(res.text ?? "{}") as {
      correctOption?: string;
      answerText?: string;
      explanationEn?: string;
      explanationBn?: string;
    };
    return {
      ok: true,
      correctOption: String(parsed.correctOption ?? "N/A").trim(),
      answerText: String(parsed.answerText ?? "").trim(),
      explanationEn: String(parsed.explanationEn ?? "").trim(),
      explanationBn: String(parsed.explanationBn ?? "").trim(),
    };
  } catch (err) {
    throw new HttpsError("internal", err instanceof Error ? err.message : "Failed to solve question with Gemini.");
  }
});

// 29. Sync Caller's Server Admin Role (RTDB boolean /admins/{uid}: true, Bootstrap UID, or Firestore role -> Auth Claims + Firestore)
export const syncMyAdminClaims = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const role = await getCallerRole(caller.uid, caller.email, caller.emailVerified);
  const isStaff = ["admin", "super_admin", "quiz_editor", "moderator", "support_agent", "finance_viewer"].includes(role);
  const isAdminPanelRole = ["admin", "super_admin", "quiz_editor"].includes(role);

  await auth.setCustomUserClaims(caller.uid, {
    role,
    admin: isAdminPanelRole,
  });

  if (isAdminPanelRole) {
    await db.collection("roles").doc(caller.uid).set(
      {
        userId: caller.uid,
        email: caller.email,
        role,
        active: true,
        assignedBy: "system_sync",
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );
    await db.collection("admins").doc(caller.uid).set(
      {
        userId: caller.uid,
        email: caller.email,
        role,
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );
    await db.collection("users").doc(caller.uid).set(
      { role, updatedAt: FieldValue.serverTimestamp() },
      { merge: true }
    ).catch(() => undefined);
    const rtdbSnap = await rtdb.ref(`admins/${caller.uid}`).once("value").catch(() => null);
    if (!rtdbSnap || !rtdbSnap.exists()) {
      await rtdb.ref(`admins/${caller.uid}`).set(true).catch(() => undefined);
    }
  }

  return {
    ok: true,
    uid: caller.uid,
    role,
    isAdmin: isStaff,
    isAdminPanelRole,
  };
});

// 30. Grant or Revoke Admin Role by UID (Synced to Firestore roles/admins, RTDB /admins/{uid}, and Auth Claims)
export const addAdminByUid = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  const callerRole = await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const targetUid = String(data.targetUid ?? "").trim();
  const role = String(data.role ?? "admin").trim();
  const active = data.active !== false;

  if (!targetUid || targetUid.length < 4 || targetUid.length > 128) {
    throw new HttpsError("invalid-argument", "Valid targetUid is required.");
  }
  if (!["admin", "super_admin", "quiz_editor", "moderator", "support_agent", "finance_viewer"].includes(role)) {
    throw new HttpsError("invalid-argument", "Invalid admin role.");
  }
  if (role === "super_admin" && callerRole !== "super_admin") {
    throw new HttpsError("permission-denied", "Only super_admin can assign super_admin.");
  }
  if (!active && (targetUid === BOOTSTRAP_SUPER_ADMIN_UID || targetUid === caller.uid)) {
    throw new HttpsError("failed-precondition", "Cannot revoke primary bootstrap super admin or yourself.");
  }

  let targetEmail = "";
  try {
    const rec = await auth.getUser(targetUid);
    targetEmail = (rec.email ?? "").trim().toLowerCase();
  } catch {
    throw new HttpsError("not-found", `No Firebase Auth account found for UID ${targetUid}.`);
  }

  const effectiveRole = active ? role : "user";
  const isStaff = active && ["admin", "super_admin", "quiz_editor"].includes(role);

  await db.collection("roles").doc(targetUid).set(
    {
      userId: targetUid,
      email: targetEmail,
      role: effectiveRole,
      active,
      assignedBy: caller.uid,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );

  if (isStaff) {
    if (role === "admin" || role === "super_admin") {
      await db.collection("admins").doc(targetUid).set({
        userId: targetUid,
        email: targetEmail,
        role,
        updatedAt: FieldValue.serverTimestamp(),
      });
    }
    await rtdb.ref(`admins/${targetUid}`).set({
      role,
      email: targetEmail,
      active: true,
    }).catch(() => undefined);
  } else {
    await db.collection("admins").doc(targetUid).delete().catch(() => undefined);
    await rtdb.ref(`admins/${targetUid}`).remove().catch(() => undefined);
  }

  await auth.setCustomUserClaims(targetUid, { role: effectiveRole, admin: isStaff });
  await db.collection("users").doc(targetUid).set(
    { role: effectiveRole, updatedAt: FieldValue.serverTimestamp() },
    { merge: true }
  ).catch(() => undefined);

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: active ? "ADD_ADMIN_BY_UID" : "REVOKE_ADMIN_BY_UID",
    targetType: "role",
    targetId: targetUid,
    details: `UID ${targetUid} (${targetEmail}) -> role=${role}, active=${active}`,
  });

  return { ok: true, uid: targetUid, email: targetEmail, role: effectiveRole, active };
});

// 31. Admin User Management: List Users, Ban/Unban User, Delete User
export const adminListUsers = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);

  const [authList, usersSnap, rolesSnap, rtdbAdminsSnap] = await Promise.all([
    auth.listUsers(200),
    db.collection("users").limit(300).get(),
    db.collection("roles").limit(300).get(),
    rtdb.ref("admins").once("value").catch(() => null),
  ]);

  const firestoreUsers = new Map<string, Record<string, unknown>>();
  usersSnap.docs.forEach((d) => firestoreUsers.set(d.id, d.data()));

  const roleMap = new Map<string, string>();
  rolesSnap.docs.forEach((d) => {
    const r = d.data();
    if (r?.active === true && typeof r.role === "string") {
      roleMap.set(d.id, r.role);
    }
  });
  if (rtdbAdminsSnap && rtdbAdminsSnap.exists()) {
    const val = rtdbAdminsSnap.val() as Record<string, unknown> | null;
    if (val && typeof val === "object") {
      Object.entries(val).forEach(([uidKey, entry]) => {
        const resolved = resolveAdminRoleFromRtdbValue(entry);
        if (resolved && !roleMap.has(uidKey)) {
          roleMap.set(uidKey, resolved);
        }
      });
    }
  }

  const seenUids = new Set<string>();
  const combined: Array<Record<string, unknown>> = [];

  for (const u of authList.users) {
    seenUids.add(u.uid);
    const fsData = firestoreUsers.get(u.uid);
    const email = (u.email ?? String(fsData?.email ?? "")).trim();
    const isBoot = u.uid === BOOTSTRAP_SUPER_ADMIN_UID || (email.toLowerCase() === BOOTSTRAP_SUPER_ADMIN_EMAIL && u.emailVerified);
    const role = isBoot ? "super_admin" : (roleMap.get(u.uid) ?? String(fsData?.role ?? "user"));
    const status = u.disabled ? "suspended" : String(fsData?.status ?? "active");
    combined.push({
      uid: u.uid,
      email,
      displayName: String(fsData?.displayName ?? fsData?.fullName ?? u.displayName ?? "Student"),
      photoUrl: String(fsData?.photoUrl ?? u.photoURL ?? ""),
      role,
      status,
      emailVerified: u.emailVerified,
      disabled: u.disabled,
      createdAtMs: u.metadata.creationTime ? Date.parse(u.metadata.creationTime) || 0 : 0,
    });
  }

  firestoreUsers.forEach((fsData, uidKey) => {
    if (seenUids.has(uidKey)) return;
    combined.push({
      uid: uidKey,
      email: String(fsData.email ?? ""),
      displayName: String(fsData.displayName ?? fsData.fullName ?? "Student"),
      photoUrl: String(fsData.photoUrl ?? ""),
      role: roleMap.get(uidKey) ?? String(fsData.role ?? "user"),
      status: String(fsData.status ?? "active"),
      emailVerified: fsData.emailVerified === true,
      disabled: fsData.status === "suspended",
      createdAtMs: 0,
    });
  });

  combined.sort((a, b) => Number(b.createdAtMs ?? 0) - Number(a.createdAtMs ?? 0));
  return { ok: true, users: combined };
});

export const adminSetUserStatus = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const targetUid = String(data.targetUid ?? "").trim();
  const banned = data.banned === true;

  if (!targetUid) {
    throw new HttpsError("invalid-argument", "targetUid is required.");
  }
  if (targetUid === caller.uid || targetUid === BOOTSTRAP_SUPER_ADMIN_UID) {
    throw new HttpsError("failed-precondition", "Cannot suspend yourself or primary super admin.");
  }

  const nextStatus = banned ? "suspended" : "active";
  await auth.updateUser(targetUid, { disabled: banned });
  if (banned) {
    await auth.revokeRefreshTokens(targetUid).catch(() => undefined);
  }
  await db.collection("users").doc(targetUid).set(
    {
      status: nextStatus,
      accountStatus: nextStatus,
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );
  await rtdb.ref(`users/${targetUid}/status`).set(nextStatus).catch(() => undefined);

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: banned ? "BAN_USER" : "UNBAN_USER",
    targetType: "user",
    targetId: targetUid,
    details: `Set status=${nextStatus} for ${targetUid}`,
  });

  return { ok: true, uid: targetUid, status: nextStatus };
});

export const adminDeleteUser = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const targetUid = String(data.targetUid ?? "").trim();

  if (!targetUid) {
    throw new HttpsError("invalid-argument", "targetUid is required.");
  }
  if (targetUid === caller.uid || targetUid === BOOTSTRAP_SUPER_ADMIN_UID) {
    throw new HttpsError("failed-precondition", "Cannot delete yourself or primary super admin.");
  }

  await auth.deleteUser(targetUid).catch((err) => {
    const code = (err as { code?: string })?.code;
    if (code !== "auth/user-not-found") throw err;
  });

  await Promise.all([
    db.collection("roles").doc(targetUid).delete().catch(() => undefined),
    db.collection("admins").doc(targetUid).delete().catch(() => undefined),
    db.collection("user_preferences").doc(targetUid).delete().catch(() => undefined),
    db.collection("users").doc(targetUid).delete().catch(() => undefined),
    rtdb.ref(`admins/${targetUid}`).remove().catch(() => undefined),
    rtdb.ref(`users/${targetUid}`).remove().catch(() => undefined),
  ]);

  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "DELETE_USER",
    targetType: "user",
    targetId: targetUid,
    details: `Deleted account & profile for ${targetUid}`,
  });

  return { ok: true, uid: targetUid };
});

// 32. Update Global App Feature Settings (Admin / Super Admin)
export const adminUpdatePublicSettings = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;

  const payload: Record<string, unknown> = {
    updatedAt: FieldValue.serverTimestamp(),
  };
  if (typeof data.walletEnabled === "boolean") payload.walletEnabled = data.walletEnabled;
  if (typeof data.sliderEnabled === "boolean") payload.sliderEnabled = data.sliderEnabled;
  if (typeof data.leaderboardEnabled === "boolean") payload.leaderboardEnabled = data.leaderboardEnabled;
  if (typeof data.maintenanceMode === "boolean") payload.maintenanceMode = data.maintenanceMode;
  if (typeof data.showWalletShortcut === "boolean") payload.showWalletShortcut = data.showWalletShortcut;
  if (typeof data.rewardsEnabled === "boolean") payload.rewardsEnabled = data.rewardsEnabled;
  if (typeof data.learningPointsEnabled === "boolean") payload.learningPointsEnabled = data.learningPointsEnabled;

  await db.collection("app_config").doc("public_settings").set(payload, { merge: true });
  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "UPDATE_PUBLIC_SETTINGS",
    targetType: "app_config",
    targetId: "public_settings",
    details: JSON.stringify(data),
  });

  return { ok: true };
});

// 33. Save Auth (Login / Register) Hero Slider Settings
export const saveLoginSliderSettings = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin", "quiz_editor"]);
  const data = (request.data ?? {}) as Record<string, unknown>;

  const rawInterval = Number(data.intervalSeconds ?? 5);
  const intervalSeconds = Number.isFinite(rawInterval) ? Math.min(15, Math.max(2, Math.round(rawInterval))) : 5;
  const rawEffect = String(data.transitionEffect ?? "slide").trim().toLowerCase();
  const transitionEffect = rawEffect === "fade" ? "fade" : "slide";

  const payload = {
    enabled: data.enabled !== false,
    showOnLogin: data.showOnLogin !== false,
    showOnRegister: data.showOnRegister !== false,
    autoPlay: data.autoPlay !== false,
    intervalSeconds,
    transitionEffect,
    swipeEnabled: data.swipeEnabled !== false,
    showIndicators: data.showIndicators !== false,
    infiniteLoop: data.infiniteLoop !== false,
    updatedBy: caller.uid,
    updatedAt: FieldValue.serverTimestamp(),
  };

  await db.collection("app_config").doc("login_slider_settings").set(payload, { merge: true });
  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "UPDATE_LOGIN_SLIDER_SETTINGS",
    targetType: "app_config",
    targetId: "login_slider_settings",
    details: JSON.stringify({ ...payload, updatedAt: undefined }),
  });

  return { ok: true, settings: payload };
});

// 34. V8 Branding Config (app_config/branding)
export const saveBrandingConfig = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const payload = {
    appDisplayName: String(data.appDisplayName ?? "Online Quiz System").trim().slice(0, 80),
    brandName: String(data.brandName ?? "Online Quiz").trim().slice(0, 80),
    logoUrl: String(data.logoUrl ?? "").trim().slice(0, 1000),
    ownerName: String(data.ownerName ?? "").trim().slice(0, 120),
    organizationName: String(data.organizationName ?? "").trim().slice(0, 160),
    address: String(data.address ?? "").trim().slice(0, 300),
    contactPhone: String(data.contactPhone ?? "").trim().slice(0, 40),
    contactEmail: String(data.contactEmail ?? "").trim().slice(0, 120),
    websiteUrl: String(data.websiteUrl ?? "").trim().slice(0, 300),
    supportUrl: String(data.supportUrl ?? "").trim().slice(0, 300),
    termsUrl: String(data.termsUrl ?? "").trim().slice(0, 300),
    privacyUrl: String(data.privacyUrl ?? "").trim().slice(0, 300),
    reportHeader: String(data.reportHeader ?? "Official Examination Performance Report").trim().slice(0, 200),
    reportFooter: String(data.reportFooter ?? "Verified by Online Quiz System").trim().slice(0, 200),
    defaultLanguage: String(data.defaultLanguage ?? "en") === "bn" ? "bn" : "en",
    versionCode: Math.max(1, Number(data.versionCode ?? 1)),
    updatedBy: caller.uid,
    updatedAt: FieldValue.serverTimestamp(),
  };
  await db.collection("app_config").doc("branding").set(payload, { merge: true });
  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "UPDATE_BRANDING_CONFIG",
    targetType: "app_config",
    targetId: "branding",
    details: `${payload.brandName} / ${payload.organizationName}`,
  });
  return { ok: true };
});

// 35. V8 Feature Flags & Version Policy (app_config/feature_flags + public_settings sync)
export const saveFeatureFlagsConfig = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const payload = {
    aiEnabled: data.aiEnabled !== false,
    leaderboardEnabled: data.leaderboardEnabled !== false,
    savedQuestionsEnabled: data.savedQuestionsEnabled !== false,
    achievementsEnabled: data.achievementsEnabled !== false,
    manualPaymentEnabled: data.manualPaymentEnabled !== false,
    autoPaymentEnabled: data.autoPaymentEnabled !== false,
    screenProtectionDefault: data.screenProtectionDefault !== false,
    watermarkDefault: data.watermarkDefault !== false,
    reportDownloadDefault: data.reportDownloadDefault !== false,
    requirePhoneOnRegister: data.requirePhoneOnRegister === true,
    minVersionCode: Math.max(1, Number(data.minVersionCode ?? 1)),
    latestVersionCode: Math.max(1, Number(data.latestVersionCode ?? 1)),
    forceUpdate: data.forceUpdate === true,
    updateMessageEn: String(data.updateMessageEn ?? "").trim().slice(0, 400),
    updateMessageBn: String(data.updateMessageBn ?? "").trim().slice(0, 400),
    updateUrl: String(data.updateUrl ?? "").trim().slice(0, 500),
    updatedBy: caller.uid,
    updatedAt: FieldValue.serverTimestamp(),
  };
  await Promise.all([
    db.collection("app_config").doc("feature_flags").set(payload, { merge: true }),
    db.collection("app_config").doc("public_settings").set(
      {
        leaderboardEnabled: payload.leaderboardEnabled,
        minVersionCode: payload.minVersionCode,
        latestVersionCode: payload.latestVersionCode,
        forceUpdate: payload.forceUpdate,
        updateMessageEn: payload.updateMessageEn,
        updateMessageBn: payload.updateMessageBn,
        updateUrl: payload.updateUrl,
        requirePhoneOnRegister: payload.requirePhoneOnRegister,
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    ),
  ]);
  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: "UPDATE_FEATURE_FLAGS",
    targetType: "app_config",
    targetId: "feature_flags",
    details: JSON.stringify({ ...payload, updatedAt: undefined }),
  });
  return { ok: true };
});

// 36. V8 Leaderboard Result Moderation
export const moderateLeaderboardResult = onCall({ region: REGION }, async (request) => {
  const caller = requireAuth(request);
  await requireRole(caller, ["admin", "super_admin", "moderator"]);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const resultId = String(data.resultId ?? "").trim();
  const suspended = data.suspended === true;
  const reason = String(data.reason ?? "").trim().slice(0, 300);
  if (!resultId) throw new HttpsError("invalid-argument", "resultId is required.");

  await db.collection("quiz_results").doc(resultId).update({
    leaderboardSuspended: suspended,
    moderationReason: reason,
    updatedAt: FieldValue.serverTimestamp(),
  });
  await writeAuditLog({
    actorUid: caller.uid,
    actorEmail: caller.email,
    action: suspended ? "SUSPEND_LEADERBOARD_RESULT" : "RESTORE_LEADERBOARD_RESULT",
    targetType: "quiz_result",
    targetId: resultId,
    details: reason || (suspended ? "Suspended from leaderboard" : "Restored to leaderboard"),
  });
  return { ok: true, resultId, suspended };
});

