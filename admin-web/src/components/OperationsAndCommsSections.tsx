import React, { useEffect, useState } from "react";
import {
  addDoc,
  collection,
  deleteDoc,
  doc,
  getDocs,
  orderBy,
  query,
  serverTimestamp,
  setDoc,
  Timestamp,
  updateDoc,
} from "firebase/firestore";
import { httpsCallable } from "firebase/functions";
import { db, functions, registerWebPushToken, WEB_PUSH_VAPID_KEY } from "../firebase";
import { AdminSharedProps } from "./OverviewAndUsers";

export function LiveMonitorSection({ p }: { p: AdminSharedProps }) {
  const live = p.sessions.filter((s) => s.status === "in_progress");
  async function forceClose(sessionId: string) {
    const fn = httpsCallable(functions, "finalizeExpiredQuiz");
    await fn({ sessionId, forceClose: true, reason: "Force closed from Admin Live Monitor" });
    p.notify(`Force-closed session ${sessionId}`);
    await p.refreshData();
  }
  return (
    <div className="card">
      <h3>Live Quiz Monitor ({live.length} active)</h3>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Session</th><th>User</th><th>Sheet</th><th>Answered</th><th>Status</th><th>Action</th></tr></thead>
          <tbody>
            {live.map((s) => (
              <tr key={s.id}>
                <td className="mono">{s.id.slice(0, 10)}</td>
                <td className="mono">{s.userId}</td>
                <td>{s.titleEn} ({s.sheetCode})</td>
                <td>{s.acceptedCount || 0} / {s.questionCount}</td>
                <td><span className="pill ok">{s.status}</span></td>
                <td><button className="btn btn-danger" onClick={() => forceClose(s.id)}>Force Close</button></td>
              </tr>
            ))}
            {live.length === 0 && <tr><td colSpan={6} className="metric-label">No active quiz sessions right now.</td></tr>}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function SessionsSection({ p }: { p: AdminSharedProps }) {
  return (
    <div className="card">
      <h3>All Quiz Sessions ({p.sessions.length})</h3>
      <div className="table-wrap">
        <table>
          <thead><tr><th>ID</th><th>User</th><th>Sheet</th><th>Policy</th><th>Accepted</th><th>Status</th></tr></thead>
          <tbody>
            {p.sessions.slice(0, 60).map((s) => (
              <tr key={s.id}>
                <td className="mono">{s.id.slice(0, 10)}</td>
                <td className="mono">{s.userId}</td>
                <td>{s.titleEn}</td>
                <td>{s.answerPolicy}</td>
                <td>{s.acceptedCount || 0} / {s.questionCount}</td>
                <td><span className="pill">{s.status}</span></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function ResultsAndRegradeSection({ p }: { p: AdminSharedProps }) {
  const [regradeQid, setRegradeQid] = useState("");
  const [reason, setReason] = useState("");

  async function publish(resultId: string) {
    const fn = httpsCallable(functions, "publishResult");
    await fn({ resultId, answersReleased: true });
    p.notify(`Published & released answers for ${resultId}`);
    await p.refreshData();
  }

  async function regrade(e: React.FormEvent) {
    e.preventDefault();
    const fn = httpsCallable(functions, "requestQuestionRegrade");
    const res: any = await fn({ questionId: regradeQid.trim(), action: "full_credit", reason });
    p.notify(`Regraded ${res.data.updatedResults} result(s).`);
    setRegradeQid("");
    setReason("");
    await p.refreshData();
  }

  function exportCsv() {
    const header = "resultId,userId,sheetCode,score,totalMarks,percentage,passed\n";
    const rows = p.results
      .map((r) => `${r.id},${r.userId},${r.sheetCode},${r.score},${r.totalMarks},${r.percentage},${r.passed}`)
      .join("\n");
    const blob = new Blob([header + rows], { type: "text/csv" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = "online-quiz-results.csv";
    a.click();
    URL.revokeObjectURL(url);
  }

  return (
    <div>
      <div className="card">
        <div className="row-actions" style={{ justifyContent: "space-between", marginBottom: 10 }}>
          <h3>Results & Release Management ({p.results.length})</h3>
          <div className="row-actions">
            <button className="btn" onClick={() => window.print()}>Print / Save PDF</button>
            <button className="btn" onClick={exportCsv}>Export CSV</button>
          </div>
        </div>
        <div className="table-wrap">
          <table>
            <thead><tr><th>User</th><th>Sheet</th><th>Score</th><th>%</th><th>Published</th><th>Action</th></tr></thead>
            <tbody>
              {p.results.slice(0, 50).map((r) => (
                <tr key={r.id}>
                  <td className="mono">{r.userId}</td>
                  <td>{r.titleEn}</td>
                  <td>{r.score} / {r.totalMarks}</td>
                  <td>{r.percentage}%</td>
                  <td><span className={`pill ${r.published ? "ok" : "warn"}`}>{r.published ? "released" : "delayed"}</span></td>
                  <td>
                    {!r.published && <button className="btn btn-primary" onClick={() => publish(r.id)}>Publish Result</button>}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div className="card">
        <h3>Audited Question Regrade (Grant Full Credit)</h3>
        <form onSubmit={regrade} className="form-grid">
          <input className="input" placeholder="Question ID" value={regradeQid} onChange={(e) => setRegradeQid(e.target.value)} required />
          <input className="input" placeholder="Audit Reason" value={reason} onChange={(e) => setReason(e.target.value)} required />
          <button className="btn btn-primary" type="submit">Apply Regrade</button>
        </form>
      </div>
    </div>
  );
}

export function RegradingSection({ p }: { p: AdminSharedProps }) {
  const [regradeQid, setRegradeQid] = useState("");
  const [reason, setReason] = useState("");
  const [busy, setBusy] = useState(false);

  async function regrade(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "requestQuestionRegrade");
      const res: any = await fn({ questionId: regradeQid.trim(), action: "full_credit", reason });
      p.notify(`Regraded ${res.data.updatedResults} result(s).`);
      setRegradeQid("");
      setReason("");
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Regrade failed");
    } finally {
      setBusy(false);
    }
  }

  async function toggleAnswerRelease(r: Record<string, any>) {
    const fn = httpsCallable(functions, "publishResult");
    await fn({ resultId: r.id, answersReleased: !r.answersReleased });
    p.notify(`Updated answer review release for ${r.id}`);
    await p.refreshData();
  }

  return (
    <div>
      <div className="card">
        <h3>Audited Question Regrade & Answer Key Adjustments</h3>
        <p className="metric-label">
          Granting full credit logs an immutable entry in <code>admin_audit_logs</code> and recalculates impacted student results.
        </p>
        <form onSubmit={regrade} className="form-grid">
          <select className="select" value={regradeQid} onChange={(e) => setRegradeQid(e.target.value)} required>
            <option value="">Select Question...</option>
            {p.questions.slice(0, 100).map((q) => (
              <option key={q.id} value={q.id}>
                {q.id.slice(0, 10)} — {(q.questionTextEn || q.promptEn || "").slice(0, 60)}
              </option>
            ))}
          </select>
          <input className="input" placeholder="Audit Reason (e.g., Ambiguous stem)" value={reason} onChange={(e) => setReason(e.target.value)} required />
          <button className="btn btn-primary" disabled={busy} type="submit">
            {busy ? "Regrading..." : "Apply Audited Full-Credit Regrade"}
          </button>
        </form>
      </div>

      <div className="card">
        <h3>Answer Explanation Release Control ({p.results.length})</h3>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Result ID</th><th>User</th><th>Sheet</th><th>Score</th><th>Answers Released</th><th>Action</th></tr></thead>
            <tbody>
              {p.results.slice(0, 40).map((r) => (
                <tr key={r.id}>
                  <td className="mono">{r.id.slice(0, 10)}</td>
                  <td className="mono">{r.userId}</td>
                  <td>{r.titleEn}</td>
                  <td>{r.score}/{r.totalMarks} ({r.percentage}%)</td>
                  <td><span className={`pill ${r.answersReleased ? "ok" : "warn"}`}>{r.answersReleased ? "released" : "hidden"}</span></td>
                  <td>
                    <button className="btn" onClick={() => toggleAnswerRelease(r)}>
                      {r.answersReleased ? "Keep Published" : "Release Answers"}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

export function LeaderboardSection({ p }: { p: AdminSharedProps }) {
  const leaderboardEnabled = p.publicConfig.leaderboardEnabled !== false;
  const showLeaderboardShortcut = p.publicConfig.showLeaderboardShortcut !== false;
  const sorted = [...p.results].sort((a, b) => (b.percentage || 0) - (a.percentage || 0)).slice(0, 25);

  async function toggleLeaderboard(field: "leaderboardEnabled" | "showLeaderboardShortcut", value: boolean) {
    await setDoc(
      doc(db, "app_config", "public_settings"),
      { [field]: value, updatedAt: serverTimestamp() },
      { merge: true }
    );
    p.notify(`Updated ${field}=${value}`);
    await p.refreshData();
  }

  async function toggleModeration(r: Record<string, any>) {
    const fn = httpsCallable(functions, "moderateLeaderboardResult");
    const nextSuspended = !Boolean(r.leaderboardSuspended);
    await fn({
      resultId: r.id,
      suspended: nextSuspended,
      reason: nextSuspended ? "Moderated from Web Admin Console" : "Restored from Web Admin Console",
    });
    p.notify(nextSuspended ? `Suspended result ${r.id} from leaderboard` : `Restored result ${r.id}`);
    await p.refreshData();
  }

  return (
    <div>
      <div className="card">
        <h3>Leaderboard Controls & Visibility</h3>
        <div className="row-actions" style={{ gap: 16 }}>
          <label>
            <input
              type="checkbox"
              checked={leaderboardEnabled}
              onChange={(e) => toggleLeaderboard("leaderboardEnabled", e.target.checked)}
            /> Enable Academic Leaderboard
          </label>
          <label>
            <input
              type="checkbox"
              checked={showLeaderboardShortcut}
              onChange={(e) => toggleLeaderboard("showLeaderboardShortcut", e.target.checked)}
            /> Show Leaderboard Shortcut in App
          </label>
        </div>
      </div>
      <div className="card">
        <h3>Leaderboard (Top Results & Moderation)</h3>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Rank</th><th>User UID</th><th>Quiz</th><th>Score</th><th>Accuracy</th><th>Status</th><th>Action</th></tr></thead>
            <tbody>
              {sorted.map((r, idx) => (
                <tr key={r.id}>
                  <td>#{idx + 1}</td>
                  <td className="mono">{r.userId}</td>
                  <td>{r.titleEn}</td>
                  <td>{r.score}/{r.totalMarks} ({r.percentage}%)</td>
                  <td>{r.accuracy}%</td>
                  <td>
                    <span className={`pill ${r.leaderboardSuspended ? "bad" : "ok"}`}>
                      {r.leaderboardSuspended ? "suspended" : "visible"}
                    </span>
                  </td>
                  <td>
                    <button
                      type="button"
                      className={`btn ${r.leaderboardSuspended ? "btn-primary" : "btn-danger"}`}
                      onClick={() => toggleModeration(r)}
                    >
                      {r.leaderboardSuspended ? "Restore Rank" : "Suspend Rank"}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

export function LookupAndModerationSection({ p }: { p: AdminSharedProps }) {
  const [queryText, setQueryText] = useState("");
  const [reason, setReason] = useState("Admin moderation review");
  const [busyId, setBusyId] = useState<string | null>(null);
  const q = queryText.trim().toLowerCase();

  const matchedSheets = q
    ? p.sheets.filter((s) =>
        `${s.id} ${s.sheetCode || ""} ${s.titleEn || ""}`.toLowerCase().includes(q)
      )
    : [];
  const matchedSessions = q
    ? p.sessions.filter((s) =>
        `${s.id} ${s.userId || ""} ${s.sheetCode || ""} ${s.generatedSheetNumber || ""}`.toLowerCase().includes(q)
      )
    : [];
  const visibleResults = q
    ? p.results.filter((r) =>
        `${r.id} ${r.userId || ""} ${r.sheetCode || ""} ${r.verificationCode || ""} ${r.generatedSheetNumber || ""}`
          .toLowerCase()
          .includes(q)
      )
    : p.results.slice(0, 25);

  async function toggleModeration(r: Record<string, any>) {
    setBusyId(r.id);
    try {
      const fn = httpsCallable(functions, "moderateLeaderboardResult");
      const nextSuspended = !Boolean(r.leaderboardSuspended);
      await fn({ resultId: r.id, suspended: nextSuspended, reason: reason.trim() });
      p.notify(nextSuspended ? `Suspended ${r.id}` : `Restored ${r.id}`);
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Moderation update failed");
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div>
      <div className="card">
        <h3>Lookup by Sheet Code, UID, Session ID, or Verification Code</h3>
        <div className="form-grid">
          <input
            className="input"
            placeholder="Enter sheetCode, UID, sessionId, verificationCode..."
            value={queryText}
            onChange={(e) => setQueryText(e.target.value)}
          />
          <input
            className="input"
            placeholder="Moderation reason"
            value={reason}
            onChange={(e) => setReason(e.target.value)}
          />
        </div>
        {q && (
          <p className="metric-label" style={{ marginTop: 8 }}>
            Matched {matchedSheets.length} sheets, {matchedSessions.length} sessions, {visibleResults.length} results.
          </p>
        )}
      </div>
      <div className="card">
        <h3>Results & Leaderboard Moderation ({visibleResults.length})</h3>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Verify Code</th><th>Sheet</th><th>User UID</th><th>Score</th><th>Status</th><th>Action</th></tr></thead>
            <tbody>
              {visibleResults.map((r) => (
                <tr key={r.id}>
                  <td className="mono">{r.verificationCode || r.id.slice(0, 10)}</td>
                  <td>{r.titleEn} ({r.sheetCode})</td>
                  <td className="mono">{r.userId}</td>
                  <td>{r.score}/{r.totalMarks} ({r.percentage}%)</td>
                  <td>
                    <span className={`pill ${r.leaderboardSuspended ? "bad" : "ok"}`}>
                      {r.leaderboardSuspended ? "suspended" : "visible"}
                    </span>
                  </td>
                  <td>
                    <button
                      type="button"
                      disabled={busyId === r.id}
                      className={`btn ${r.leaderboardSuspended ? "btn-primary" : "btn-danger"}`}
                      onClick={() => toggleModeration(r)}
                    >
                      {r.leaderboardSuspended ? "Restore" : "Suspend"}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

export function RewardsSection({ p }: { p: AdminSharedProps }) {
  const rewardsEnabled = p.publicConfig.rewardsEnabled === true;
  const learningPointsEnabled = p.publicConfig.learningPointsEnabled === true;
  const educationalBenefitsEnabled = p.publicConfig.educationalBenefitsEnabled !== false;

  // Grant Pack Access (৳ Paid Packs / Approved Access)
  const [packUserId, setPackUserId] = useState("");
  const [packSheetId, setPackSheetId] = useState("");
  const [packNote, setPackNote] = useState("Admin approved Taka educational pack unlock");

  // Grant Learning Points
  const [ptsUserId, setPtsUserId] = useState("");
  const [ptsAmount, setPtsAmount] = useState(50);
  const [ptsReasonEn, setPtsReasonEn] = useState("Academic achievement recognition");
  const [ptsReasonBn, setPtsReasonBn] = useState("একাডেমিক সাফল্যের স্বীকৃতি");

  // Create Educational Benefit
  const [benTitleEn, setBenTitleEn] = useState("");
  const [benTitleBn, setBenTitleBn] = useState("");
  const [benCost, setBenCost] = useState(100);
  const [benSheetId, setBenSheetId] = useState("");

  async function toggleFlag(field: string, nextVal: boolean) {
    await setDoc(
      doc(db, "app_config", "public_settings"),
      { [field]: nextVal, updatedAt: serverTimestamp() },
      { merge: true }
    );
    p.notify(`${field} set to ${nextVal}`);
    await p.refreshData();
  }

  async function submitPackAccess(e: React.FormEvent) {
    e.preventDefault();
    const fn = httpsCallable(functions, "grantPackAccess");
    await fn({ targetUid: packUserId.trim(), sheetId: packSheetId, active: true, reason: packNote.trim() });
    p.notify("Paid pack access granted");
    setPackUserId("");
    await p.refreshData();
  }

  async function revokePackAccess(targetUid: string, sheetId: string) {
    const fn = httpsCallable(functions, "grantPackAccess");
    await fn({ targetUid, sheetId, active: false, reason: "Admin revoked pack unlock" });
    p.notify("Pack access revoked");
    await p.refreshData();
  }

  async function submitGrantPoints(e: React.FormEvent) {
    e.preventDefault();
    const fn = httpsCallable(functions, "grantLearningPoints");
    await fn({
      targetUid: ptsUserId.trim(),
      points: Number(ptsAmount),
      reasonEn: ptsReasonEn.trim(),
      reasonBn: ptsReasonBn.trim() || ptsReasonEn.trim(),
    });
    p.notify(`Granted ${ptsAmount} non-cash learning points`);
    setPtsUserId("");
    await p.refreshData();
  }

  async function reverseLedger(entryId: string) {
    const fn = httpsCallable(functions, "reverseLearningPointsEntry");
    await fn({ entryId, reason: "Admin ledger reversal" });
    p.notify(`Reversed points entry ${entryId}`);
    await p.refreshData();
  }

  async function createBenefit(e: React.FormEvent) {
    e.preventDefault();
    await addDoc(collection(db, "educational_benefits"), {
      titleEn: benTitleEn.trim(),
      titleBn: benTitleBn.trim() || benTitleEn.trim(),
      descriptionEn: "Non-cash educational study benefit",
      descriptionBn: "নন-ক্যাশ শিক্ষামূলক সুবিধা",
      pointsCost: Number(benCost),
      targetSheetId: benSheetId || null,
      active: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    setBenTitleEn("");
    setBenTitleBn("");
    p.notify("Educational benefit added");
    await p.refreshData();
  }

  const paidOrApprovedSheets = p.sheets.filter((s) => s.accessType !== "free");

  return (
    <div>
      <div className="card">
        <h3>Learning Points, Educational Benefits & Paid Packs (৳) — Compliance</h3>
        <p className="metric-label">
          <strong>Academic Fairness & Zero-Gambling Policy:</strong> Paid quiz wagering and betting are strictly prohibited. Study packs priced in ৳ (BDT) unlock via Verified Wallet Balance (bKash, Nagad, Rocket, Upay), Admin-approved coupons, Admin pack grants, or Learning Points benefits.
        </p>
        <div className="row-actions" style={{ gap: 16, flexWrap: "wrap" }}>
          <label>
            <input type="checkbox" checked={rewardsEnabled} onChange={(e) => toggleFlag("rewardsEnabled", e.target.checked)} /> Enable Rewards / Points Module
          </label>
          <label>
            <input type="checkbox" checked={learningPointsEnabled} onChange={(e) => toggleFlag("learningPointsEnabled", e.target.checked)} /> Enable Learning Points Balance
          </label>
          <label>
            <input type="checkbox" checked={educationalBenefitsEnabled} onChange={(e) => toggleFlag("educationalBenefitsEnabled", e.target.checked)} /> Enable Educational Benefits Catalog
          </label>
        </div>
      </div>

      <div className="grid-2">
        <div className="card">
          <h3>Grant Paid Pack Access (৳ Pack Unlock)</h3>
          <form onSubmit={submitPackAccess} className="form-grid">
            <select className="select" value={packUserId} onChange={(e) => setPackUserId(e.target.value)} required>
              <option value="">Select Student...</option>
              {p.users.map((u) => (
                <option key={u.id} value={u.id}>{u.displayName || u.email || u.id}</option>
              ))}
            </select>
            <select className="select" value={packSheetId} onChange={(e) => setPackSheetId(e.target.value)} required>
              <option value="">Select Paid / Approved Quiz Pack...</option>
              {(paidOrApprovedSheets.length ? paidOrApprovedSheets : p.sheets).map((s) => (
                <option key={s.id} value={s.id}>
                  {s.titleEn} ({s.accessType} {s.priceBdt ? `৳${s.priceBdt}` : ""})
                </option>
              ))}
            </select>
            <input className="input" placeholder="Approval Note" value={packNote} onChange={(e) => setPackNote(e.target.value)} />
            <button className="btn btn-primary" type="submit">Grant Pack Access</button>
          </form>
        </div>

        <div className="card">
          <h3>Grant Non-Cash Learning Points</h3>
          <form onSubmit={submitGrantPoints} className="form-grid">
            <select className="select" value={ptsUserId} onChange={(e) => setPtsUserId(e.target.value)} required>
              <option value="">Select Student...</option>
              {p.users.map((u) => (
                <option key={u.id} value={u.id}>{u.displayName || u.email || u.id}</option>
              ))}
            </select>
            <input className="input" type="number" min={1} max={100000} value={ptsAmount} onChange={(e) => setPtsAmount(Number(e.target.value))} required />
            <input className="input" placeholder="Reason (EN)" value={ptsReasonEn} onChange={(e) => setPtsReasonEn(e.target.value)} required />
            <input className="input" placeholder="Reason (BN)" value={ptsReasonBn} onChange={(e) => setPtsReasonBn(e.target.value)} />
            <button className="btn btn-primary" type="submit">Grant Learning Points</button>
          </form>
        </div>
      </div>

      <div className="grid-2">
        <div className="card">
          <h3>Create Educational Benefit</h3>
          <form onSubmit={createBenefit} className="form-grid">
            <input className="input" placeholder="Benefit Title (EN)" value={benTitleEn} onChange={(e) => setBenTitleEn(e.target.value)} required />
            <input className="input" placeholder="Benefit Title (BN)" value={benTitleBn} onChange={(e) => setBenTitleBn(e.target.value)} />
            <input className="input" type="number" min={1} placeholder="Points Cost" value={benCost} onChange={(e) => setBenCost(Number(e.target.value))} required />
            <select className="select" value={benSheetId} onChange={(e) => setBenSheetId(e.target.value)}>
              <option value="">Optional Target Quiz Pack...</option>
              {p.sheets.map((s) => (
                <option key={s.id} value={s.id}>{s.titleEn} (৳{s.priceBdt || 0})</option>
              ))}
            </select>
            <button className="btn btn-primary" type="submit">Add Educational Benefit</button>
          </form>
        </div>

        <div className="card">
          <h3>Educational Benefits Catalog ({p.benefits.length})</h3>
          <div className="table-wrap">
            <table>
              <thead><tr><th>Title</th><th>Cost</th><th>Pack</th><th>Active</th><th>Toggle</th></tr></thead>
              <tbody>
                {p.benefits.map((b) => (
                  <tr key={b.id}>
                    <td>{b.titleEn}</td>
                    <td>{b.pointsCost} pts</td>
                    <td className="mono">{b.targetSheetId || "-"}</td>
                    <td>{String(b.active)}</td>
                    <td>
                      <button
                        className="btn"
                        onClick={async () => {
                          await updateDoc(doc(db, "educational_benefits", b.id), { active: !b.active, updatedAt: serverTimestamp() });
                          await p.refreshData();
                        }}
                      >
                        Toggle
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      <div className="grid-2">
        <div className="card">
          <h3>Unlocked Paid Packs ({p.packUnlocks.length})</h3>
          <div className="table-wrap">
            <table>
              <thead><tr><th>User</th><th>Sheet</th><th>Source</th><th>৳ Snapshot</th><th>Status</th><th>Action</th></tr></thead>
              <tbody>
                {p.packUnlocks.slice(0, 40).map((u) => (
                  <tr key={u.id}>
                    <td className="mono">{u.userId}</td>
                    <td className="mono">{u.sheetId}</td>
                    <td>{u.source}</td>
                    <td>৳{u.priceBdtSnapshot ?? 0}</td>
                    <td><span className={`pill ${u.active ? "ok" : "warn"}`}>{u.active ? "active" : "revoked"}</span></td>
                    <td>
                      {u.active && (
                        <button className="btn btn-danger" onClick={() => revokePackAccess(u.userId, u.sheetId)}>
                          Revoke
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        <div className="card">
          <h3>Learning Points Ledger ({p.pointsLedger.length})</h3>
          <div className="table-wrap">
            <table>
              <thead><tr><th>User</th><th>Type</th><th>Delta</th><th>Reason</th><th>Action</th></tr></thead>
              <tbody>
                {p.pointsLedger.slice(0, 40).map((l) => (
                  <tr key={l.id}>
                    <td className="mono">{l.userId}</td>
                    <td>{l.type}</td>
                    <td>{l.pointsDelta}</td>
                    <td>{l.reasonEn}</td>
                    <td>
                      {l.type === "grant" && (
                        <button className="btn" onClick={() => reverseLedger(l.id)}>Reverse</button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  );
}

export function CouponsSection({ p }: { p: AdminSharedProps }) {
  const [code, setCode] = useState("");
  const [descEn, setDescEn] = useState("");
  const [benefitType, setBenefitType] = useState("unlock_paid_pack");
  const [targetSheetId, setTargetSheetId] = useState("");
  const [maxUses, setMaxUses] = useState(100);

  async function createCoupon(e: React.FormEvent) {
    e.preventDefault();
    await addDoc(collection(db, "coupons"), {
      code: code.trim().toUpperCase(),
      descriptionEn: descEn.trim(),
      descriptionBn: descEn.trim(),
      benefitType,
      targetSheetId: targetSheetId || null,
      discountPercent: 100,
      maxUses: Number(maxUses),
      usedCount: 0,
      active: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    setCode("");
    setDescEn("");
    setTargetSheetId("");
    p.notify("Coupon created");
    await p.refreshData();
  }

  return (
    <div className="grid-2">
      <div className="card">
        <h3>Create Paid-Pack / Study-Pack Coupon</h3>
        <form onSubmit={createCoupon} className="form-grid">
          <input className="input mono" placeholder="CODE2026" value={code} onChange={(e) => setCode(e.target.value)} required />
          <input className="input" placeholder="Description" value={descEn} onChange={(e) => setDescEn(e.target.value)} required />
          <select className="select" value={benefitType} onChange={(e) => setBenefitType(e.target.value)}>
            <option value="unlock_paid_pack">Unlock Paid Pack (৳)</option>
            <option value="study_pack_access">Study Pack Access</option>
            <option value="learning_points_bonus">Learning Points Bonus</option>
          </select>
          <select className="select" value={targetSheetId} onChange={(e) => setTargetSheetId(e.target.value)}>
            <option value="">All / General Educational Coupon</option>
            {p.sheets.map((s) => (
              <option key={s.id} value={s.id}>
                {s.titleEn} ({s.accessType} {s.priceBdt ? `৳${s.priceBdt}` : ""})
              </option>
            ))}
          </select>
          <input className="input" type="number" value={maxUses} onChange={(e) => setMaxUses(Number(e.target.value))} />
          <button className="btn btn-primary" type="submit">Create Coupon</button>
        </form>
      </div>
      <div className="card">
        <h3>Coupons ({p.coupons.length})</h3>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Code</th><th>Type</th><th>Target Pack</th><th>Usage</th><th>Active</th><th>Toggle</th></tr></thead>
            <tbody>
              {p.coupons.map((c) => (
                <tr key={c.id}>
                  <td className="mono">{c.code}</td>
                  <td>{c.benefitType || "study_pack_access"}</td>
                  <td className="mono">{c.targetSheetId || "-"}</td>
                  <td>{c.usedCount || 0} / {c.maxUses}</td>
                  <td>{String(c.active)}</td>
                  <td>
                    <button
                      className="btn"
                      onClick={async () => {
                        await updateDoc(doc(db, "coupons", c.id), { active: !c.active, updatedAt: serverTimestamp() });
                        await p.refreshData();
                      }}
                    >
                      Toggle
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

export function BannersSection({ p }: { p: AdminSharedProps }) {
  const [titleEn, setTitleEn] = useState("");
  const [titleBn, setTitleBn] = useState("");
  const [imageUrl, setImageUrl] = useState("");
  const [deepLink, setDeepLink] = useState("onlinequiz://quiz/QZ2026");
  const [placement, setPlacement] = useState<"home" | "auth">("home");
  const [startAtInput, setStartAtInput] = useState("");
  const [endAtInput, setEndAtInput] = useState("");
  const [uploading, setUploading] = useState(false);

  const lcfg = p.loginSliderSettings || {};
  const [lsEnabled, setLsEnabled] = useState(lcfg.enabled !== false);
  const [lsShowOnLogin, setLsShowOnLogin] = useState(lcfg.showOnLogin !== false);
  const [lsShowOnRegister, setLsShowOnRegister] = useState(lcfg.showOnRegister !== false);
  const [lsAutoPlay, setLsAutoPlay] = useState(lcfg.autoPlay !== false);
  const [lsInterval, setLsInterval] = useState(Number(lcfg.intervalSeconds ?? 5));
  const [lsEffect, setLsEffect] = useState<"slide" | "fade">(lcfg.transitionEffect === "fade" ? "fade" : "slide");
  const [lsSwipe, setLsSwipe] = useState(lcfg.swipeEnabled !== false);
  const [lsIndicators, setLsIndicators] = useState(lcfg.showIndicators !== false);
  const [lsLoop, setLsLoop] = useState(lcfg.infiniteLoop !== false);
  const [savingSliderCfg, setSavingSliderCfg] = useState(false);

  useEffect(() => {
    const nextCfg = p.loginSliderSettings || {};
    setLsEnabled(nextCfg.enabled !== false);
    setLsShowOnLogin(nextCfg.showOnLogin !== false);
    setLsShowOnRegister(nextCfg.showOnRegister !== false);
    setLsAutoPlay(nextCfg.autoPlay !== false);
    setLsInterval(Number(nextCfg.intervalSeconds ?? 5));
    setLsEffect(nextCfg.transitionEffect === "fade" ? "fade" : "slide");
    setLsSwipe(nextCfg.swipeEnabled !== false);
    setLsIndicators(nextCfg.showIndicators !== false);
    setLsLoop(nextCfg.infiniteLoop !== false);
  }, [p.loginSliderSettings]);

  const [editingBanner, setEditingBanner] = useState<Record<string, any> | null>(null);
  const [ebTitleEn, setEbTitleEn] = useState("");
  const [ebSubtitleEn, setEbSubtitleEn] = useState("");
  const [ebImageUrl, setEbImageUrl] = useState("");
  const [ebPlacement, setEbPlacement] = useState<"home" | "auth">("home");
  const [ebOrder, setEbOrder] = useState(1);
  const [ebActive, setEbActive] = useState(true);

  async function saveLoginSliderConfig(e: React.FormEvent) {
    e.preventDefault();
    setSavingSliderCfg(true);
    try {
      const fn = httpsCallable(functions, "saveLoginSliderSettings");
      await fn({
        enabled: lsEnabled,
        showOnLogin: lsShowOnLogin,
        showOnRegister: lsShowOnRegister,
        autoPlay: lsAutoPlay,
        intervalSeconds: Math.max(2, Math.min(30, Number(lsInterval) || 5)),
        transitionEffect: lsEffect,
        swipeEnabled: lsSwipe,
        showIndicators: lsIndicators,
        infiniteLoop: lsLoop,
      });
      p.notify("Login & Register slider settings saved");
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Failed to save slider settings");
    } finally {
      setSavingSliderCfg(false);
    }
  }

  async function handleImageUpload(file: File | null) {
    if (!file) return;
    setUploading(true);
    try {
      const base64 = await new Promise<string>((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => {
          const result = String(reader.result || "");
          resolve(result.includes(",") ? result.split(",")[1] : result);
        };
        reader.onerror = () => reject(new Error("Failed to read file"));
        reader.readAsDataURL(file);
      });
      const fn = httpsCallable(functions, "uploadPublicBannerImage");
      const res: any = await fn({ base64Image: base64, name: file.name });
      setImageUrl(res.data?.url || "");
      p.notify("Banner image uploaded via ImageBB");
    } catch (err: any) {
      p.notify(err?.message || "ImageBB upload failed (configure IMAGEBB_API_KEY in Integrations)");
    } finally {
      setUploading(false);
    }
  }

  async function addBanner(e: React.FormEvent) {
    e.preventDefault();
    const startAt = startAtInput ? Timestamp.fromDate(new Date(startAtInput)) : null;
    const endAt = endAtInput ? Timestamp.fromDate(new Date(endAtInput)) : null;
    await addDoc(collection(db, "banners"), {
      titleEn: titleEn.trim(),
      titleBn: titleBn.trim() || titleEn.trim(),
      subtitleEn: placement === "auth" ? "Welcome to Online Quiz" : "Featured Academic Challenge",
      subtitleBn: placement === "auth" ? "অনলাইন কুইজে স্বাগতম" : "বিশেষ একাডেমিক চ্যালেঞ্জ",
      imageUrl: imageUrl.trim(),
      deepLink: deepLink.trim(),
      placement,
      order: p.banners.length + 1,
      language: "all",
      active: true,
      startAt,
      endAt,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    setTitleEn("");
    setTitleBn("");
    setImageUrl("");
    setStartAtInput("");
    setEndAtInput("");
    p.notify(`Banner published (${placement})`);
    await p.refreshData();
  }

  async function saveBannerEdit(e: React.FormEvent) {
    e.preventDefault();
    if (!editingBanner) return;
    await updateDoc(doc(db, "banners", editingBanner.id), {
      titleEn: ebTitleEn.trim(),
      subtitleEn: ebSubtitleEn.trim(),
      imageUrl: ebImageUrl.trim(),
      placement: ebPlacement,
      order: Number(ebOrder) || 0,
      active: ebActive,
      updatedAt: serverTimestamp(),
    });
    setEditingBanner(null);
    p.notify("Banner updated");
    await p.refreshData();
  }

  return (
    <div className="form-grid" style={{ gap: 16 }}>
      <div className="card">
        <h3>Login & Register Slider Settings (app_config/login_slider_settings)</h3>
        <form onSubmit={saveLoginSliderConfig} className="form-grid">
          <label><input type="checkbox" checked={lsEnabled} onChange={(e) => setLsEnabled(e.target.checked)} /> Enable Auth Screen Slider</label>
          <label><input type="checkbox" checked={lsShowOnLogin} onChange={(e) => setLsShowOnLogin(e.target.checked)} /> Show on Login Screen</label>
          <label><input type="checkbox" checked={lsShowOnRegister} onChange={(e) => setLsShowOnRegister(e.target.checked)} /> Show on Register Screen</label>
          <label><input type="checkbox" checked={lsAutoPlay} onChange={(e) => setLsAutoPlay(e.target.checked)} /> Auto-Play Slides</label>
          <label><input type="checkbox" checked={lsSwipe} onChange={(e) => setLsSwipe(e.target.checked)} /> Allow User Swipe</label>
          <label><input type="checkbox" checked={lsIndicators} onChange={(e) => setLsIndicators(e.target.checked)} /> Show Dot Indicators</label>
          <label><input type="checkbox" checked={lsLoop} onChange={(e) => setLsLoop(e.target.checked)} /> Infinite Loop</label>
          <div>
            <label className="field-label">Transition Effect</label>
            <select className="select" value={lsEffect} onChange={(e) => setLsEffect(e.target.value as "slide" | "fade")}>
              <option value="slide">Slide</option>
              <option value="fade">Fade</option>
            </select>
          </div>
          <div>
            <label className="field-label">Slide Interval (2–30s)</label>
            <input className="input" type="number" min={2} max={30} value={lsInterval} onChange={(e) => setLsInterval(Number(e.target.value))} />
          </div>
          <div style={{ display: "flex", alignItems: "flex-end" }}>
            <button className="btn btn-primary" disabled={savingSliderCfg} type="submit">Save Auth Slider Settings</button>
          </div>
        </form>
      </div>

      {editingBanner && (
        <div className="card" style={{ borderColor: "#6366f1" }}>
          <h3>Edit Banner: {editingBanner.titleEn}</h3>
          <form onSubmit={saveBannerEdit} className="form-grid">
            <input className="input" placeholder="Title (EN)" value={ebTitleEn} onChange={(e) => setEbTitleEn(e.target.value)} required />
            <input className="input" placeholder="Subtitle (EN)" value={ebSubtitleEn} onChange={(e) => setEbSubtitleEn(e.target.value)} />
            <input className="input" placeholder="Image URL" value={ebImageUrl} onChange={(e) => setEbImageUrl(e.target.value)} />
            <select className="select" value={ebPlacement} onChange={(e) => setEbPlacement(e.target.value as "home" | "auth")}>
              <option value="home">Home Screen Slider</option>
              <option value="auth">Login & Register Slider</option>
            </select>
            <input className="input" type="number" placeholder="Order" value={ebOrder} onChange={(e) => setEbOrder(Number(e.target.value))} />
            <label><input type="checkbox" checked={ebActive} onChange={(e) => setEbActive(e.target.checked)} /> Active</label>
            <div className="row-actions">
              <button className="btn btn-primary" type="submit">Save Banner Changes</button>
              <button className="btn" type="button" onClick={() => setEditingBanner(null)}>Cancel</button>
            </div>
          </form>
        </div>
      )}

      <div className="grid-2">
        <div className="card">
          <h3>Add Slider Banner (Home / Auth)</h3>
          <form onSubmit={addBanner} className="form-grid">
            <select className="select" value={placement} onChange={(e) => setPlacement(e.target.value as "home" | "auth")}>
              <option value="home">Home Screen Slider</option>
              <option value="auth">Login & Register Slider (Max 3 slides shown)</option>
            </select>
            <input className="input" placeholder="Title (EN)" value={titleEn} onChange={(e) => setTitleEn(e.target.value)} required />
            <input className="input" placeholder="Title (BN)" value={titleBn} onChange={(e) => setTitleBn(e.target.value)} />
            <input className="input" placeholder="Image URL (optional)" value={imageUrl} onChange={(e) => setImageUrl(e.target.value)} />
            <div>
              <label className="field-label">Or Upload via ImageBB</label>
              <input
                className="input"
                type="file"
                accept="image/*"
                disabled={uploading}
                onChange={(e) => handleImageUpload(e.target.files?.[0] || null)}
              />
            </div>
            <input className="input" placeholder="Deep Link" value={deepLink} onChange={(e) => setDeepLink(e.target.value)} />
            <div>
              <label className="field-label">Schedule Start (optional)</label>
              <input className="input" type="datetime-local" value={startAtInput} onChange={(e) => setStartAtInput(e.target.value)} />
            </div>
            <div>
              <label className="field-label">Schedule End (optional)</label>
              <input className="input" type="datetime-local" value={endAtInput} onChange={(e) => setEndAtInput(e.target.value)} />
            </div>
            <button className="btn btn-primary" disabled={uploading} type="submit">
              {uploading ? "Uploading Image..." : "Publish Banner"}
            </button>
          </form>
        </div>
        <div className="card">
          <h3>Active Banners ({p.banners.length})</h3>
          <table>
            <thead><tr><th>Title</th><th>Placement</th><th>Active</th><th>Action</th></tr></thead>
            <tbody>
              {p.banners.map((b) => (
                <tr key={b.id}>
                  <td>{b.titleEn}</td>
                  <td><span className="pill warn">{b.placement || "home"}</span></td>
                  <td>{String(b.active)}</td>
                  <td className="row-actions">
                    <button
                      className="btn"
                      type="button"
                      onClick={() => {
                        setEditingBanner(b);
                        setEbTitleEn(String(b.titleEn || ""));
                        setEbSubtitleEn(String(b.subtitleEn || ""));
                        setEbImageUrl(String(b.imageUrl || ""));
                        setEbPlacement(b.placement === "auth" ? "auth" : "home");
                        setEbOrder(Number(b.order || 0));
                        setEbActive(b.active !== false);
                      }}
                    >
                      Edit
                    </button>
                    <button
                      className="btn"
                      onClick={async () => {
                        await updateDoc(doc(db, "banners", b.id), { active: !b.active, updatedAt: serverTimestamp() });
                        await p.refreshData();
                      }}
                    >
                      Toggle
                    </button>
                    <button
                      className="btn btn-danger"
                      onClick={async () => {
                        await deleteDoc(doc(db, "banners", b.id));
                        p.notify("Banner deleted");
                        await p.refreshData();
                      }}
                    >
                      Delete
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

export function NotificationsSection({ p }: { p: AdminSharedProps }) {
  const [titleEn, setTitleEn] = useState("");
  const [titleBn, setTitleBn] = useState("");
  const [bodyEn, setBodyEn] = useState("");
  const [bodyBn, setBodyBn] = useState("");
  const [category, setCategory] = useState("announcements");
  const [deepLink, setDeepLink] = useState("notifications");
  const [targetAudience, setTargetAudience] = useState<"all" | "user">("all");
  const [targetUserId, setTargetUserId] = useState("");
  const [sendMode, setSendMode] = useState<"now" | "schedule">("now");
  const [scheduleDatetime, setScheduleDatetime] = useState(() => {
    const dt = new Date(Date.now() + 15 * 60 * 1000);
    dt.setMinutes(dt.getMinutes() - dt.getTimezoneOffset());
    return dt.toISOString().slice(0, 16);
  });

  const [vapidKey, setVapidKey] = useState(
    () => String(p.pushConfig?.webPushVapidKey || WEB_PUSH_VAPID_KEY)
  );
  const [pushEnabled, setPushEnabled] = useState(
    () => p.pushConfig?.pushEnabled !== false
  );
  const [autoDispatchScheduled, setAutoDispatchScheduled] = useState(
    () => p.pushConfig?.autoDispatchScheduled !== false
  );

  useEffect(() => {
    setVapidKey(String(p.pushConfig?.webPushVapidKey || WEB_PUSH_VAPID_KEY));
    setPushEnabled(p.pushConfig?.pushEnabled !== false);
    setAutoDispatchScheduled(p.pushConfig?.autoDispatchScheduled !== false);
  }, [p.pushConfig]);

  const [statusFilter, setStatusFilter] = useState<"all" | "scheduled" | "sent">("all");
  const [editing, setEditing] = useState<Record<string, any> | null>(null);
  const [editTitleEn, setEditTitleEn] = useState("");
  const [editTitleBn, setEditTitleBn] = useState("");
  const [editBodyEn, setEditBodyEn] = useState("");
  const [editBodyBn, setEditBodyBn] = useState("");
  const [editCategory, setEditCategory] = useState("announcements");
  const [editDeepLink, setEditDeepLink] = useState("notifications");
  const [editAudience, setEditAudience] = useState<"all" | "user">("all");
  const [editTargetUid, setEditTargetUid] = useState("");
  const [editScheduleDatetime, setEditScheduleDatetime] = useState("");
  const [editResendPush, setEditResendPush] = useState(false);

  const [busy, setBusy] = useState(false);

  async function publishOrSchedule(e: React.FormEvent) {
    e.preventDefault();
    if (targetAudience === "user" && !targetUserId.trim()) {
      p.notify("Target User UID is required for single-user push.");
      return;
    }
    const scheduledAtMs =
      sendMode === "schedule" ? new Date(scheduleDatetime).getTime() || 0 : 0;
    if (sendMode === "schedule" && scheduledAtMs <= Date.now() + 2000) {
      p.notify("Choose a future date & time to schedule.");
      return;
    }
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "publishOrScheduleNotice");
      const res: any = await fn({
        titleEn,
        titleBn,
        bodyEn,
        bodyBn,
        category,
        deepLink,
        scheduledAtMs,
        targetAudience,
        targetUserId: targetAudience === "user" ? targetUserId.trim() : "",
      });
      p.notify(
        res.data?.status === "scheduled"
          ? `Scheduled push campaign for ${new Date(scheduledAtMs).toLocaleString()}.`
          : `Push & Inbox delivered to ${res.data?.deliveredCount ?? 0} user(s) (FCM ok=${res.data?.fcmSuccess ?? 0}).`
      );
      setTitleEn("");
      setTitleBn("");
      setBodyEn("");
      setBodyBn("");
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Notification dispatch failed");
    } finally {
      setBusy(false);
    }
  }

  async function sendInAppOnly() {
    if (!titleEn.trim() || !bodyEn.trim()) return;
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "publishInAppNotice");
      const res: any = await fn({
        titleEn,
        titleBn,
        bodyEn,
        bodyBn,
        category,
        deepLink,
        targetAudience,
        targetUserId: targetAudience === "user" ? targetUserId.trim() : "",
      });
      p.notify(`In-App Notice delivered to ${res.data?.deliveredUsers ?? 0} user(s).`);
      setTitleEn("");
      setTitleBn("");
      setBodyEn("");
      setBodyBn("");
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "In-App dispatch failed");
    } finally {
      setBusy(false);
    }
  }

  function startEditing(n: Record<string, any>) {
    setEditing(n);
    setEditTitleEn(String(n.titleEn || ""));
    setEditTitleBn(String(n.titleBn || ""));
    setEditBodyEn(String(n.bodyEn || ""));
    setEditBodyBn(String(n.bodyBn || ""));
    setEditCategory(String(n.category || "announcements"));
    setEditDeepLink(String(n.deepLink || "notifications"));
    setEditAudience(n.targetAudience === "user" ? "user" : "all");
    setEditTargetUid(String(n.targetUserId || ""));
    setEditResendPush(false);
    const schedMs = Number(n.scheduledAtMs || 0);
    if (schedMs > 0) {
      const dt = new Date(schedMs);
      dt.setMinutes(dt.getMinutes() - dt.getTimezoneOffset());
      setEditScheduleDatetime(dt.toISOString().slice(0, 16));
    } else {
      setEditScheduleDatetime("");
    }
  }

  async function saveEdit(e: React.FormEvent) {
    e.preventDefault();
    if (!editing) return;
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "editNotice");
      const schedMs = editScheduleDatetime
        ? new Date(editScheduleDatetime).getTime() || 0
        : 0;
      await fn({
        notificationId: editing.id,
        titleEn: editTitleEn,
        titleBn: editTitleBn,
        bodyEn: editBodyEn,
        bodyBn: editBodyBn,
        category: editCategory,
        deepLink: editDeepLink,
        targetAudience: editAudience,
        targetUserId: editAudience === "user" ? editTargetUid.trim() : "",
        scheduledAtMs: schedMs,
        resendPush: editResendPush,
      });
      p.notify("Notification updated.");
      setEditing(null);
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Failed to update notification");
    } finally {
      setBusy(false);
    }
  }

  async function pushNowOrResend(n: Record<string, any>, isResend: boolean) {
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "editNotice");
      const res: any = await fn({
        notificationId: n.id,
        forceSendNow: !isResend,
        resendPush: isResend,
      });
      p.notify(
        `${isResend ? "Resent" : "Pushed"} "${n.titleEn}" to ${res.data?.deliveredCount ?? 0} user(s).`
      );
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Push delivery failed");
    } finally {
      setBusy(false);
    }
  }

  async function removeNotice(notificationId: string) {
    if (!window.confirm("Delete this notification and all user inbox copies?")) return;
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "deleteNotice");
      await fn({ notificationId });
      p.notify("Notification deleted.");
      if (editing?.id === notificationId) setEditing(null);
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Delete failed");
    } finally {
      setBusy(false);
    }
  }

  async function saveWebPushSettings() {
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "savePushConfig");
      await fn({
        webPushVapidKey: vapidKey.trim() || WEB_PUSH_VAPID_KEY,
        pushEnabled,
        autoDispatchScheduled,
      });
      p.notify("Push & Web Push VAPID settings saved.");
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Failed to save push config");
    } finally {
      setBusy(false);
    }
  }

  async function registerBrowserToken() {
    setBusy(true);
    try {
      const { docId } = await registerWebPushToken(
        p.actorUid,
        vapidKey.trim() || WEB_PUSH_VAPID_KEY,
        p.lang
      );
      p.notify(`Browser registered for Web Push (${docId}).`);
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Browser Web Push registration failed");
    } finally {
      setBusy(false);
    }
  }

  async function dispatchDueNow() {
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "dispatchDueScheduledNotices");
      const res: any = await fn({});
      p.notify(`Dispatched ${res.data?.count ?? 0} due scheduled notification(s).`);
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Dispatch failed");
    } finally {
      setBusy(false);
    }
  }

  const filteredNotices = p.notifications.filter((n) => {
    if (statusFilter === "all") return true;
    return (n.status || "sent") === statusFilter;
  });

  return (
    <div className="form-grid" style={{ gap: 16 }}>
      <div className="grid-2">
        <div className="card">
          <h3>Compose / Schedule Push Notification</h3>
          <form onSubmit={publishOrSchedule} className="form-grid">
            <input className="input" placeholder="Title (EN)" value={titleEn} onChange={(e) => setTitleEn(e.target.value)} required />
            <input className="input" placeholder="Title (BN)" value={titleBn} onChange={(e) => setTitleBn(e.target.value)} />
            <textarea className="textarea" placeholder="Body (EN)" value={bodyEn} onChange={(e) => setBodyEn(e.target.value)} required />
            <textarea className="textarea" placeholder="Body (BN)" value={bodyBn} onChange={(e) => setBodyBn(e.target.value)} />
            <div className="grid-2">
              <select className="select" value={category} onChange={(e) => setCategory(e.target.value)}>
                <option value="announcements">announcements</option>
                <option value="exams">exams</option>
                <option value="results">results</option>
                <option value="learning_benefits">learning_benefits</option>
                <option value="support">support</option>
              </select>
              <select className="select" value={deepLink} onChange={(e) => setDeepLink(e.target.value)}>
                <option value="notifications">Deep link: notifications</option>
                <option value="home">Deep link: home</option>
                <option value="explore">Deep link: explore</option>
                <option value="wallet">Deep link: wallet</option>
                <option value="leaderboard">Deep link: leaderboard</option>
              </select>
            </div>
            <div className="grid-2">
              <select
                className="select"
                value={targetAudience}
                onChange={(e) => setTargetAudience(e.target.value as "all" | "user")}
              >
                <option value="all">Audience: All Users</option>
                <option value="user">Audience: Specific User UID</option>
              </select>
              <select
                className="select"
                value={sendMode}
                onChange={(e) => setSendMode(e.target.value as "now" | "schedule")}
              >
                <option value="now">Mode: Push Immediately</option>
                <option value="schedule">Mode: Schedule for Later</option>
              </select>
            </div>
            {targetAudience === "user" && (
              <input
                className="input"
                placeholder="Target User UID"
                value={targetUserId}
                onChange={(e) => setTargetUserId(e.target.value)}
                required
              />
            )}
            {sendMode === "schedule" && (
              <label className="metric-label">
                Scheduled Local Date & Time
                <input
                  type="datetime-local"
                  className="input"
                  value={scheduleDatetime}
                  onChange={(e) => setScheduleDatetime(e.target.value)}
                  required
                />
              </label>
            )}
            <div className="row-actions">
              <button className="btn btn-primary" disabled={busy} type="submit">
                {busy
                  ? "Processing..."
                  : sendMode === "schedule"
                  ? "Schedule Push + Inbox"
                  : "Send FCM + In-App Alert"}
              </button>
              <button
                className="btn"
                disabled={busy || !titleEn.trim() || !bodyEn.trim()}
                type="button"
                onClick={sendInAppOnly}
              >
                In-App Notice Only
              </button>
            </div>
          </form>
        </div>

        <div className="card">
          <h3>Web Push Certificate (VAPID) & Devices</h3>
          <div className="form-grid">
            <label className="metric-label">
              Web Push Certificate Key (VAPID)
              <input
                className="input mono"
                value={vapidKey}
                onChange={(e) => setVapidKey(e.target.value)}
              />
            </label>
            <label className="row-actions">
              <input
                type="checkbox"
                checked={pushEnabled}
                onChange={(e) => setPushEnabled(e.target.checked)}
              />
              <span>FCM Push Enabled Globally</span>
            </label>
            <label className="row-actions">
              <input
                type="checkbox"
                checked={autoDispatchScheduled}
                onChange={(e) => setAutoDispatchScheduled(e.target.checked)}
              />
              <span>Auto-Dispatch Scheduled Notifications (Every 1 min)</span>
            </label>
            <div className="row-actions" style={{ flexWrap: "wrap" }}>
              <button className="btn btn-primary" disabled={busy} type="button" onClick={saveWebPushSettings}>
                Save Push Config
              </button>
              <button className="btn" disabled={busy} type="button" onClick={registerBrowserToken}>
                Register Browser Web Push
              </button>
              <button className="btn" disabled={busy} type="button" onClick={dispatchDueNow}>
                Dispatch Due Scheduled Now
              </button>
            </div>
          </div>

          <h4 style={{ marginTop: 18, marginBottom: 8 }}>
            Registered FCM Devices ({p.fcmInstallations.length})
          </h4>
          <div className="table-wrap" style={{ maxHeight: 220, overflowY: "auto" }}>
            <table>
              <thead>
                <tr>
                  <th>Platform</th>
                  <th>User UID</th>
                  <th>Token Preview</th>
                  <th>Lang</th>
                </tr>
              </thead>
              <tbody>
                {p.fcmInstallations.map((inst) => (
                  <tr key={inst.id}>
                    <td><span className="pill ok">{inst.platform || "android"}</span></td>
                    <td className="mono">{String(inst.userId || "").slice(0, 14)}</td>
                    <td className="mono">{String(inst.token || "").slice(0, 16)}…</td>
                    <td>{inst.language || "en"}</td>
                  </tr>
                ))}
                {p.fcmInstallations.length === 0 && (
                  <tr>
                    <td colSpan={4} className="metric-label">No FCM devices registered yet.</td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      {editing && (
        <div className="card">
          <h3>Edit Notification: {editing.titleEn}</h3>
          <form onSubmit={saveEdit} className="form-grid">
            <div className="grid-2">
              <input className="input" placeholder="Title (EN)" value={editTitleEn} onChange={(e) => setEditTitleEn(e.target.value)} required />
              <input className="input" placeholder="Title (BN)" value={editTitleBn} onChange={(e) => setEditTitleBn(e.target.value)} />
            </div>
            <div className="grid-2">
              <textarea className="textarea" placeholder="Body (EN)" value={editBodyEn} onChange={(e) => setEditBodyEn(e.target.value)} required />
              <textarea className="textarea" placeholder="Body (BN)" value={editBodyBn} onChange={(e) => setEditBodyBn(e.target.value)} />
            </div>
            <div className="grid-2">
              <select className="select" value={editCategory} onChange={(e) => setEditCategory(e.target.value)}>
                <option value="announcements">announcements</option>
                <option value="exams">exams</option>
                <option value="results">results</option>
                <option value="learning_benefits">learning_benefits</option>
                <option value="support">support</option>
              </select>
              <select className="select" value={editDeepLink} onChange={(e) => setEditDeepLink(e.target.value)}>
                <option value="notifications">notifications</option>
                <option value="home">home</option>
                <option value="explore">explore</option>
                <option value="wallet">wallet</option>
                <option value="leaderboard">leaderboard</option>
              </select>
            </div>
            <div className="grid-2">
              <select
                className="select"
                value={editAudience}
                onChange={(e) => setEditAudience(e.target.value as "all" | "user")}
              >
                <option value="all">Audience: All Users</option>
                <option value="user">Audience: Specific User UID</option>
              </select>
              <input
                type="datetime-local"
                className="input"
                value={editScheduleDatetime}
                onChange={(e) => setEditScheduleDatetime(e.target.value)}
                title="Optional schedule date & time (leave empty to keep immediate)"
              />
            </div>
            {editAudience === "user" && (
              <input
                className="input"
                placeholder="Target User UID"
                value={editTargetUid}
                onChange={(e) => setEditTargetUid(e.target.value)}
                required
              />
            )}
            <label className="row-actions">
              <input
                type="checkbox"
                checked={editResendPush}
                onChange={(e) => setEditResendPush(e.target.checked)}
              />
              <span>Re-send FCM system push & live in-app alert immediately after saving</span>
            </label>
            <div className="row-actions">
              <button className="btn btn-primary" disabled={busy} type="submit">Save Changes</button>
              <button className="btn" type="button" onClick={() => setEditing(null)}>Cancel</button>
            </div>
          </form>
        </div>
      )}

      <div className="card">
        <div className="row-actions" style={{ justifyContent: "space-between", marginBottom: 12 }}>
          <h3 style={{ margin: 0 }}>Campaign History & Scheduled Queue ({filteredNotices.length})</h3>
          <div className="row-actions">
            {(["all", "scheduled", "sent"] as const).map((st) => (
              <button
                key={st}
                type="button"
                className={`btn ${statusFilter === st ? "btn-primary" : ""}`}
                onClick={() => setStatusFilter(st)}
              >
                {st.toUpperCase()}
              </button>
            ))}
          </div>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Title & Preview</th>
                <th>Category</th>
                <th>Audience</th>
                <th>Schedule / Sent</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {filteredNotices.map((n) => (
                <tr key={n.id}>
                  <td>
                    <strong>{n.titleEn}</strong>
                    <div className="metric-label">{String(n.bodyEn || "").slice(0, 80)}</div>
                  </td>
                  <td>{n.category || "announcements"}</td>
                  <td>
                    {n.targetAudience === "user"
                      ? `User (${String(n.targetUserId || "").slice(0, 10)})`
                      : "All Users"}
                  </td>
                  <td className="mono">
                    {n.status === "scheduled" && n.scheduledAtMs
                      ? new Date(Number(n.scheduledAtMs)).toLocaleString()
                      : n.sentAtMs
                      ? new Date(Number(n.sentAtMs)).toLocaleString()
                      : "Immediate"}
                  </td>
                  <td>
                    <span className={`pill ${n.status === "scheduled" ? "warn" : "ok"}`}>
                      {n.status || "sent"}
                    </span>
                  </td>
                  <td>
                    <div className="row-actions">
                      <button className="btn" disabled={busy} type="button" onClick={() => startEditing(n)}>
                        Edit
                      </button>
                      {n.status === "scheduled" ? (
                        <button
                          className="btn btn-primary"
                          disabled={busy}
                          type="button"
                          onClick={() => pushNowOrResend(n, false)}
                        >
                          Push Now
                        </button>
                      ) : (
                        <button
                          className="btn"
                          disabled={busy}
                          type="button"
                          onClick={() => pushNowOrResend(n, true)}
                        >
                          Resend
                        </button>
                      )}
                      <button
                        className="btn btn-danger"
                        disabled={busy}
                        type="button"
                        onClick={() => removeNotice(n.id)}
                      >
                        Delete
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
              {filteredNotices.length === 0 && (
                <tr>
                  <td colSpan={6} className="metric-label">No notifications match this filter.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

const CANNED_REPLIES = [
  "Thank you for reaching out! We have reviewed your quiz session and updated your ticket.",
  "Please use the Study Pack Coupon or Learning Points tab under Rewards to unlock this pack.",
  "Your email verification link can be resent from the Verify Email screen inside the app.",
];

export function SupportSection({ p }: { p: AdminSharedProps }) {
  const [selected, setSelected] = useState<Record<string, any> | null>(null);
  const [messages, setMessages] = useState<Record<string, any>[]>([]);
  const [replyText, setReplyText] = useState("");
  const [internalNote, setInternalNote] = useState(false);

  async function openTicket(t: Record<string, any>) {
    setSelected(t);
    const snap = await getDocs(query(collection(db, "support_tickets", t.id, "messages"), orderBy("createdAt", "asc")));
    setMessages(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
  }

  async function assignToMe(ticketId: string) {
    const fn = httpsCallable(functions, "assignSupportTicket");
    await fn({ ticketId, assignedTo: p.actorEmail || p.actorUid });
    p.notify("Assigned ticket to you");
    await p.refreshData();
  }

  async function changeStatus(ticketId: string, status: string) {
    const fn = httpsCallable(functions, "updateSupportStatus");
    await fn({ ticketId, status });
    p.notify(`Ticket status updated to ${status}`);
    await p.refreshData();
    if (selected && selected.id === ticketId) {
      setSelected({ ...selected, status });
    }
  }

  async function sendReply(e: React.FormEvent) {
    e.preventDefault();
    if (!selected || !replyText.trim()) return;
    await addDoc(collection(db, "support_tickets", selected.id, "messages"), {
      ticketId: selected.id,
      userId: selected.userId,
      senderId: p.actorUid,
      senderRole: p.actorRole === "support_agent" ? "support_agent" : "admin",
      text: replyText.trim(),
      internalNote,
      createdAt: serverTimestamp(),
    });
    if (!internalNote) {
      await updateDoc(doc(db, "support_tickets", selected.id), {
        status: "in_progress",
        lastMessagePreview: replyText.trim().slice(0, 280),
        updatedAt: serverTimestamp(),
      });
    }
    setReplyText("");
    await openTicket(selected);
    await p.refreshData();
  }

  return (
    <div className="grid-2">
      <div className="card">
        <h3>Support Tickets ({p.tickets.length})</h3>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Subject</th><th>Category</th><th>Priority</th><th>Status</th><th>Assigned</th><th>Open</th></tr></thead>
            <tbody>
              {p.tickets.map((t) => (
                <tr key={t.id}>
                  <td>{t.subject}</td>
                  <td>{t.category || "general"}</td>
                  <td>{t.priority}</td>
                  <td><span className={`pill ${t.status === "resolved" ? "ok" : "warn"}`}>{t.status}</span></td>
                  <td className="mono">{t.assignedTo || "-"}</td>
                  <td><button className="btn" onClick={() => openTicket(t)}>Thread</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
      <div className="card">
        <h3>{selected ? `Ticket: ${selected.subject}` : "Select a ticket"}</h3>
        {selected && (
          <div>
            <div className="row-actions" style={{ marginBottom: 10, flexWrap: "wrap" }}>
              <button className="btn" onClick={() => assignToMe(selected.id)}>Assign to Me</button>
              <button className="btn" onClick={() => changeStatus(selected.id, "waiting")}>Mark Waiting</button>
              <button className="btn btn-primary" onClick={() => changeStatus(selected.id, "resolved")}>Resolve</button>
              {selected.status === "resolved" && (
                <button className="btn" onClick={() => changeStatus(selected.id, "open")}>Reopen</button>
              )}
            </div>
            <div style={{ maxHeight: 260, overflowY: "auto", marginBottom: 12 }}>
              {messages.map((m) => (
                <div key={m.id} className="card" style={{ padding: 10, marginBottom: 8 }}>
                  <div className="row-actions" style={{ justifyContent: "space-between" }}>
                    <strong>{m.senderRole}</strong>
                    {m.internalNote && <span className="pill warn">Internal Staff Note</span>}
                  </div>
                  <div>{m.text}</div>
                  {m.attachmentUrl && (
                    <div style={{ marginTop: 6 }}>
                      <a className="btn" href={m.attachmentUrl} target="_blank" rel="noreferrer">
                        Attachment ({m.attachmentMimeType || "file"})
                      </a>
                    </div>
                  )}
                </div>
              ))}
            </div>
            <div className="row-actions" style={{ marginBottom: 8, flexWrap: "wrap" }}>
              {CANNED_REPLIES.map((r, idx) => (
                <button key={idx} className="btn" type="button" onClick={() => setReplyText(r)}>
                  Canned #{idx + 1}
                </button>
              ))}
            </div>
            <form onSubmit={sendReply}>
              <textarea className="textarea" value={replyText} onChange={(e) => setReplyText(e.target.value)} placeholder="Write reply or internal staff note..." required />
              <div className="row-actions" style={{ marginTop: 8, justifyContent: "space-between" }}>
                <label><input type="checkbox" checked={internalNote} onChange={(e) => setInternalNote(e.target.checked)} /> Internal Note (hidden from student)</label>
                <button className="btn btn-primary" type="submit">Send</button>
              </div>
            </form>
          </div>
        )}
      </div>
    </div>
  );
}

export function AnalyticsSection({ p }: { p: AdminSharedProps }) {
  const avgScore = p.results.length
    ? (p.results.reduce((acc, r) => acc + Number(r.percentage || 0), 0) / p.results.length).toFixed(1)
    : "0";
  const passedCount = p.results.filter((r) => r.passed).length;
  const passRate = p.results.length ? ((passedCount / p.results.length) * 100).toFixed(1) : "0";
  return (
    <div>
      <div className="card">
        <h3>Platform Analytics & Question Error Reports</h3>
        <p className="metric-label">
          Average Result Percentage: <strong>{avgScore}%</strong> across {p.results.length} submissions • Pass Rate: <strong>{passRate}%</strong>.
        </p>
      </div>
      <div className="card">
        <h3>Question Error Reports ({p.reports.length})</h3>
        <table>
          <thead><tr><th>Question ID</th><th>Reason</th><th>Status</th><th>Action</th></tr></thead>
          <tbody>
            {p.reports.map((rep) => (
              <tr key={rep.id}>
                <td className="mono">{rep.questionId}</td>
                <td>{rep.reason}</td>
                <td><span className="pill warn">{rep.status}</span></td>
                <td>
                  <button
                    className="btn btn-primary"
                    onClick={async () => {
                      await updateDoc(doc(db, "question_reports", rep.id), { status: "resolved", updatedAt: serverTimestamp() });
                      await p.refreshData();
                    }}
                  >
                    Mark Resolved
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
