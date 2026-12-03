import React, { useState } from "react";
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
import { db, functions } from "../firebase";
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
        <h3>Leaderboard (Top Results)</h3>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Rank</th><th>User UID</th><th>Quiz</th><th>Score</th><th>Accuracy</th></tr></thead>
            <tbody>
              {sorted.map((r, idx) => (
                <tr key={r.id}>
                  <td>#{idx + 1}</td>
                  <td className="mono">{r.userId}</td>
                  <td>{r.titleEn}</td>
                  <td>{r.score}/{r.totalMarks} ({r.percentage}%)</td>
                  <td>{r.accuracy}%</td>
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
          <strong>Strict Non-Cash / Zero-Gambling Policy:</strong> Paid quiz wagering, real-money deposits, cash withdrawals, and peer transfers are prohibited. Study packs priced in ৳ (BDT) unlock via Admin-approved coupons, Admin pack grants, or non-cash Learning Points benefits (external bKash/Nagad/SSLCommerz/Play Billing remain unconfigured until merchant approval).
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

  return (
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
  );
}

export function NotificationsSection({ p }: { p: AdminSharedProps }) {
  const [titleEn, setTitleEn] = useState("");
  const [titleBn, setTitleBn] = useState("");
  const [bodyEn, setBodyEn] = useState("");
  const [bodyBn, setBodyBn] = useState("");
  const [category, setCategory] = useState("announcements");
  const [busy, setBusy] = useState(false);

  async function dispatch(mode: "push" | "in_app", e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    try {
      const fn = httpsCallable(functions, mode === "push" ? "sendPushCampaign" : "publishInAppNotice");
      const res: any = await fn({ titleEn, titleBn, bodyEn, bodyBn, category });
      p.notify(`${mode === "push" ? "Push & Inbox" : "In-App Notice"} delivered to ${res.data.deliveredUsers} user(s).`);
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

  return (
    <div className="grid-2">
      <div className="card">
        <h3>Compose Push & In-App Campaign</h3>
        <form onSubmit={(e) => dispatch("push", e)} className="form-grid">
          <input className="input" placeholder="Title (EN)" value={titleEn} onChange={(e) => setTitleEn(e.target.value)} required />
          <input className="input" placeholder="Title (BN)" value={titleBn} onChange={(e) => setTitleBn(e.target.value)} />
          <textarea className="textarea" placeholder="Body (EN)" value={bodyEn} onChange={(e) => setBodyEn(e.target.value)} required />
          <textarea className="textarea" placeholder="Body (BN)" value={bodyBn} onChange={(e) => setBodyBn(e.target.value)} />
          <select className="select" value={category} onChange={(e) => setCategory(e.target.value)}>
            <option value="announcements">announcements</option>
            <option value="exams">exams</option>
            <option value="results">results</option>
            <option value="learning_benefits">learning_benefits</option>
            <option value="support">support</option>
          </select>
          <div className="row-actions">
            <button className="btn btn-primary" disabled={busy} type="submit">
              {busy ? "Dispatching..." : "Send FCM + Inbox"}
            </button>
            <button
              className="btn"
              disabled={busy || !titleEn.trim() || !bodyEn.trim()}
              type="button"
              onClick={(e) => dispatch("in_app", e)}
            >
              In-App Notice Only
            </button>
          </div>
        </form>
      </div>
      <div className="card">
        <h3>Campaign History ({p.notifications.length})</h3>
        <table>
          <thead><tr><th>Title</th><th>Category</th><th>Status</th></tr></thead>
          <tbody>
            {p.notifications.map((n) => (
              <tr key={n.id}>
                <td>{n.titleEn}</td>
                <td>{n.category}</td>
                <td><span className="pill ok">{n.status}</span></td>
              </tr>
            ))}
          </tbody>
        </table>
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
