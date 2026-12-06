import React, { useState } from "react";
import { doc, serverTimestamp, updateDoc } from "firebase/firestore";
import { httpsCallable } from "firebase/functions";
import { signOut } from "firebase/auth";
import { auth, db, functions } from "../firebase";
import { Lang } from "../i18n";

export interface AdminSharedProps {
  lang: Lang;
  actorUid: string;
  actorEmail: string;
  actorRole: string;
  notify: (msg: string) => void;
  refreshData: () => Promise<void>;
  users: Record<string, any>[];
  roles: Record<string, any>[];
  subjects: Record<string, any>[];
  categories: Record<string, any>[];
  banks: Record<string, any>[];
  questions: Record<string, any>[];
  sheets: Record<string, any>[];
  packUnlocks: Record<string, any>[];
  sessions: Record<string, any>[];
  results: Record<string, any>[];
  tickets: Record<string, any>[];
  banners: Record<string, any>[];
  coupons: Record<string, any>[];
  benefits: Record<string, any>[];
  pointsAccounts: Record<string, any>[];
  pointsLedger: Record<string, any>[];
  aiJobs: Record<string, any>[];
  notifications: Record<string, any>[];
  fcmInstallations: Record<string, any>[];
  pushConfig: Record<string, any>;
  reports: Record<string, any>[];
  auditLogs: Record<string, any>[];
  integrations: Record<string, any>[];
  homeLayouts: Record<string, any>[];
  navConfigs: Record<string, any>[];
  themeConfigs: Record<string, any>[];
  publicConfig: Record<string, any>;
  walletConfig: Record<string, any>;
  loginSliderSettings: Record<string, any>;
  onNavigate?: (sectionId: string) => void;
  depositRequests: Record<string, any>[];
  withdrawalRequests: Record<string, any>[];
  autoPaymentRecords: Record<string, any>[];
  systemBackups: Record<string, any>[];
  brandingConfig: Record<string, any>;
  featureFlagsConfig: Record<string, any>;
}

export function OverviewSection({ p }: { p: AdminSharedProps }) {
  const activeSessions = p.sessions.filter((s) => s.status === "in_progress").length;
  const openTickets = p.tickets.filter((t) => t.status !== "resolved").length;
  const openReports = p.reports.filter((r) => r.status === "open").length;
  const approvedQs = p.questions.filter((q) => q.status === "approved").length;
  const paidPacks = p.sheets.filter((s) => s.accessType === "paid_pack").length;
  const verifiedUsers = p.users.filter((u) => u.emailVerified).length;
  const unverifiedUsers = Math.max(0, p.users.length - verifiedUsers);
  const diffCounts = [
    { label: "Easy", value: p.questions.filter((q) => q.difficulty === "easy").length, color: "#10b981" },
    { label: "Medium", value: p.questions.filter((q) => q.difficulty === "medium").length, color: "#f59e0b" },
    { label: "Hard", value: p.questions.filter((q) => q.difficulty === "hard").length, color: "#ef4444" },
  ];
  const maxDiff = Math.max(1, ...diffCounts.map((d) => d.value));
  const subjectBars = p.subjects.slice(0, 6).map((sub) => ({
    label: sub.nameEn || sub.id,
    value: p.sheets.filter((sh) => sh.subjectId === sub.id).length,
  }));
  const maxSubjectSheets = Math.max(1, ...subjectBars.map((b) => b.value));

  return (
    <div>
      <div className="grid-cards">
        <div className="card">
          <div className="metric-label">{p.lang === "bn" ? "মোট ব্যবহারকারী" : "Total Users"}</div>
          <div className="metric-value">{p.users.length}</div>
        </div>
        <div className="card">
          <div className="metric-label">{p.lang === "bn" ? "চলমান সেশন" : "Live Quiz Sessions"}</div>
          <div className="metric-value">{activeSessions}</div>
        </div>
        <div className="card">
          <div className="metric-label">{p.lang === "bn" ? "অনুমোদিত প্রশ্ন" : "Approved Questions"}</div>
          <div className="metric-value">{approvedQs}</div>
        </div>
        <div className="card">
          <div className="metric-label">{p.lang === "bn" ? "কুইজ শিট (পেইড প্যাক)" : "Quiz Sheets (Paid Packs)"}</div>
          <div className="metric-value">{p.sheets.length} ({paidPacks})</div>
        </div>
        <div className="card">
          <div className="metric-label">{p.lang === "bn" ? "জমাকৃত ফলাফল" : "Submitted Results"}</div>
          <div className="metric-value">{p.results.length}</div>
        </div>
        <div className="card">
          <div className="metric-label">{p.lang === "bn" ? "খোলা সাপোর্ট ও রিপোর্ট" : "Open Tickets / Reports"}</div>
          <div className="metric-value">{openTickets + openReports}</div>
        </div>
      </div>

      {p.onNavigate && (
        <div className="card" style={{ marginBottom: 16 }}>
          <h3 style={{ marginBottom: 10 }}>{p.lang === "bn" ? "দ্রুত মডিউল নেভিগেশন" : "Quick Module Navigation"}</h3>
          <div className="row-actions" style={{ flexWrap: "wrap", gap: 8 }}>
            {[
              ["wallet_finance", "Wallet & Finance"],
              ["notifications", "Push Notifications"],
              ["banners", "Sliders & Login/Reg"],
              ["integrations", "Gemini & ImageBB"],
              ["users", "Users & Roles"],
              ["quiz_sheets", "Subjects & Quizzes"],
              ["ai_generator", "Gemini AI Generator"],
              ["support", "Support Inbox"],
              ["app_config", "App Settings"],
              ["branding_flags", "Branding & Flags"],
              ["lookup_moderation", "Lookup & Moderation"],
              ["maintenance", "Maintenance Mode"],
            ].map(([id, label]) => (
              <button key={id} className="btn" type="button" onClick={() => p.onNavigate?.(id)}>
                {label}
              </button>
            ))}
          </div>
        </div>
      )}

      <div className="grid-2" style={{ marginBottom: 16 }}>
        <div className="card">
          <h3>{p.lang === "bn" ? "বিষয়ভিত্তিক কুইজ শিট" : "Quiz Sheets by Subject"}</h3>
          {subjectBars.length === 0 ? (
            <p className="metric-label">No subjects created yet.</p>
          ) : (
            <svg width="100%" height={subjectBars.length * 30 + 10} role="img" aria-label="Quiz Sheets by Subject">
              {subjectBars.map((item, i) => {
                const barWidthPct = Math.round((item.value / maxSubjectSheets) * 60);
                const y = i * 30 + 8;
                return (
                  <g key={item.label} transform={`translate(0, ${y})`}>
                    <text x="0" y="14" fontSize="12" fill="currentColor">{item.label.slice(0, 18)}</text>
                    <rect x="34%" y="3" width={`${Math.max(2, barWidthPct)}%`} height="14" rx="4" fill="#6366f1" />
                    <text x="97%" y="14" fontSize="12" textAnchor="end" fill="currentColor">{item.value}</text>
                  </g>
                );
              })}
            </svg>
          )}
        </div>

        <div className="card">
          <h3>{p.lang === "bn" ? "প্রশ্নের কঠিনতা ও অ্যাকাউন্ট যাচাই" : "Question Difficulty & Account Verification"}</h3>
          <svg width="100%" height="110" role="img" aria-label="Question Difficulty Breakdown">
            {diffCounts.map((item, i) => {
              const barWidthPct = Math.round((item.value / maxDiff) * 58);
              const y = i * 28 + 6;
              return (
                <g key={item.label} transform={`translate(0, ${y})`}>
                  <text x="0" y="14" fontSize="12" fill="currentColor">{item.label}</text>
                  <rect x="28%" y="3" width={`${Math.max(2, barWidthPct)}%`} height="14" rx="4" fill={item.color} />
                  <text x="96%" y="14" fontSize="12" textAnchor="end" fill="currentColor">{item.value}</text>
                </g>
              );
            })}
          </svg>
          <div className="row-actions" style={{ justifyContent: "space-between", marginTop: 8 }}>
            <span className="pill ok">Verified: {verifiedUsers}</span>
            <span className="pill warn">Unverified: {unverifiedUsers}</span>
          </div>
        </div>
      </div>

      <div className="card">
        <h3>{p.lang === "bn" ? "সাম্প্রতিক অডিট কার্যক্রম" : "Recent Admin Activity"}</h3>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Action</th>
                <th>Actor</th>
                <th>Target</th>
                <th>Details</th>
              </tr>
            </thead>
            <tbody>
              {p.auditLogs.slice(0, 8).map((log) => (
                <tr key={log.id}>
                  <td><span className="pill warn">{log.action}</span></td>
                  <td>{log.actorEmail || log.actorUid}</td>
                  <td className="mono">{log.targetType}:{log.targetId}</td>
                  <td>{log.details}</td>
                </tr>
              ))}
              {p.auditLogs.length === 0 && (
                <tr><td colSpan={4} className="metric-label">No audit logs recorded yet.</td></tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

export function UsersSection({ p }: { p: AdminSharedProps }) {
  const [query, setQuery] = useState("");
  const [busyUid, setBusyUid] = useState<string | null>(null);
  const filtered = p.users.filter((u) =>
    `${u.displayName || ""} ${u.fullName || ""} ${u.email || ""} ${u.id}`.toLowerCase().includes(query.toLowerCase())
  );

  async function toggleStatus(u: Record<string, any>) {
    const nextStatus = u.status === "suspended" ? "active" : "suspended";
    await updateDoc(doc(db, "users", u.id), {
      status: nextStatus,
      accountStatus: nextStatus,
      updatedAt: serverTimestamp(),
    });
    p.notify(`Updated ${u.email} -> ${nextStatus}`);
    await p.refreshData();
  }

  async function resendVerification(uid: string) {
    setBusyUid(uid);
    try {
      const fn = httpsCallable(functions, "resendUserVerification");
      const res: any = await fn({ targetUid: uid });
      p.notify(res.data?.verificationLink ? "Verification link generated (check audit log / notifications)." : "Verification reminder triggered.");
    } catch (err: any) {
      p.notify(err?.message || "Verification trigger failed");
    } finally {
      setBusyUid(null);
    }
  }

  return (
    <div className="card">
      <div className="row-actions" style={{ justifyContent: "space-between", marginBottom: 12 }}>
        <h3>{p.lang === "bn" ? "ব্যবহারকারী তালিকা" : "Student & Staff Users"} ({filtered.length})</h3>
        <input
          className="input"
          style={{ maxWidth: 280 }}
          placeholder="Search name, email, UID..."
          value={query}
          onChange={(e) => setQuery(e.target.value)}
        />
      </div>
      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Name</th>
              <th>Email</th>
              <th>Provider / Verified</th>
              <th>Packs</th>
              <th>Status</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {filtered.map((u) => {
              const unlockCount = p.packUnlocks.filter((pk) => pk.userId === u.id && pk.active).length;
              return (
                <tr key={u.id}>
                  <td>{u.fullName || u.displayName || "Student"}</td>
                  <td>{u.email}</td>
                  <td>
                    <span>{u.authProvider || "email"} </span>
                    <span className={`pill ${u.emailVerified ? "ok" : "warn"}`}>
                      {u.emailVerified ? "verified" : "unverified"}
                    </span>
                  </td>
                  <td>{unlockCount}</td>
                  <td>
                    <span className={`pill ${u.status === "suspended" ? "bad" : "ok"}`}>
                      {u.status || "active"}
                    </span>
                  </td>
                  <td className="row-actions">
                    <button
                      className={`btn ${u.status === "suspended" ? "btn-primary" : "btn-danger"}`}
                      onClick={() => toggleStatus(u)}
                    >
                      {u.status === "suspended" ? "Restore" : "Suspend"}
                    </button>
                    {!u.emailVerified && (
                      <button
                        className="btn"
                        disabled={busyUid === u.id}
                        onClick={() => resendVerification(u.id)}
                      >
                        {busyUid === u.id ? "..." : "Send Verify"}
                      </button>
                    )}
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function EmailVerificationMonitorSection({ p }: { p: AdminSharedProps }) {
  const unverified = p.users.filter((u) => !u.emailVerified);
  const verified = p.users.filter((u) => u.emailVerified);
  const [busyUid, setBusyUid] = useState<string | null>(null);

  async function triggerVerify(uid: string) {
    setBusyUid(uid);
    try {
      const fn = httpsCallable(functions, "resendUserVerification");
      await fn({ targetUid: uid });
      p.notify(`Verification action logged for ${uid}`);
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Failed to trigger verification");
    } finally {
      setBusyUid(null);
    }
  }

  return (
    <div>
      <div className="grid-cards">
        <div className="card">
          <div className="metric-label">Verified Accounts</div>
          <div className="metric-value">{verified.length}</div>
        </div>
        <div className="card">
          <div className="metric-label">Pending Verification</div>
          <div className="metric-value">{unverified.length}</div>
        </div>
      </div>

      <div className="card">
        <h3>Unverified Accounts ({unverified.length})</h3>
        <div className="table-wrap">
          <table>
            <thead><tr><th>UID</th><th>Name</th><th>Email</th><th>Provider</th><th>Action</th></tr></thead>
            <tbody>
              {unverified.map((u) => (
                <tr key={u.id}>
                  <td className="mono">{u.id}</td>
                  <td>{u.fullName || u.displayName || "Student"}</td>
                  <td>{u.email}</td>
                  <td>{u.authProvider || "email"}</td>
                  <td>
                    <button className="btn btn-primary" disabled={busyUid === u.id} onClick={() => triggerVerify(u.id)}>
                      {busyUid === u.id ? "Sending..." : "Trigger Verification"}
                    </button>
                  </td>
                </tr>
              ))}
              {unverified.length === 0 && (
                <tr><td colSpan={5} className="metric-label">All tracked accounts are verified.</td></tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

export function RolesSection({ p }: { p: AdminSharedProps }) {
  const [targetUid, setTargetUid] = useState("");
  const [targetEmail, setTargetEmail] = useState("");
  const [role, setRole] = useState("quiz_editor");
  const [quickEmail, setQuickEmail] = useState("");
  const [quickRole, setQuickRole] = useState("admin");
  const [busy, setBusy] = useState(false);

  async function assignRole(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "setAdminRole");
      await fn({ targetUid: targetUid.trim(), targetEmail: targetEmail.trim(), role, active: true });
      p.notify(`Assigned role '${role}' to ${targetEmail || targetUid}`);
      setTargetUid("");
      setTargetEmail("");
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Failed to assign role");
    } finally {
      setBusy(false);
    }
  }

  async function grantByEmail(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "addAdminByEmail");
      await fn({ email: quickEmail.trim(), role: quickRole, active: true });
      p.notify(`Admin granted to ${quickEmail} (synced to RTDB /admins & Firestore)`);
      setQuickEmail("");
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Failed to add admin by email");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div>
      <div className="card">
        <h3>Quick Add Admin by Email (Auto-Admin Portal & RTDB Sync)</h3>
        <form onSubmit={grantByEmail} className="form-grid" style={{ marginBottom: 14 }}>
          <div>
            <label className="field-label">User Email</label>
            <input className="input" type="email" value={quickEmail} onChange={(e) => setQuickEmail(e.target.value)} placeholder="user@example.com" required />
          </div>
          <div>
            <label className="field-label">Role</label>
            <select className="select" value={quickRole} onChange={(e) => setQuickRole(e.target.value)}>
              <option value="admin">admin</option>
              <option value="super_admin">super_admin</option>
              <option value="quiz_editor">quiz_editor</option>
            </select>
          </div>
          <div style={{ display: "flex", alignItems: "flex-end" }}>
            <button className="btn btn-primary" disabled={busy || !quickEmail.includes("@")} type="submit">
              {busy ? "Syncing..." : "Grant Admin"}
            </button>
          </div>
        </form>
      </div>

      <div className="card">
        <h3>Assign Staff / Admin Role (Super Admin Only)</h3>
        <p className="metric-label">
          Current role: <span className="pill warn">{p.actorRole}</span> — Only verified{" "}
          <code>super_admin</code> can grant or revoke elevated access via Cloud Function + Auth custom claims.
        </p>
        <form onSubmit={assignRole} className="form-grid">
          <div>
            <label className="field-label">Target User UID</label>
            <input className="input" value={targetUid} onChange={(e) => setTargetUid(e.target.value)} required />
          </div>
          <div>
            <label className="field-label">Target Email</label>
            <input className="input" type="email" value={targetEmail} onChange={(e) => setTargetEmail(e.target.value)} required />
          </div>
          <div>
            <label className="field-label">Role</label>
            <select className="select" value={role} onChange={(e) => setRole(e.target.value)}>
              <option value="quiz_editor">quiz_editor</option>
              <option value="support_agent">support_agent</option>
              <option value="moderator">moderator</option>
              <option value="finance_viewer">finance_viewer</option>
              <option value="admin">admin</option>
              <option value="super_admin">super_admin</option>
              <option value="user">user (revoke staff)</option>
            </select>
          </div>
          <div style={{ display: "flex", alignItems: "flex-end" }}>
            <button className="btn btn-primary" disabled={busy || p.actorRole !== "super_admin"}>
              {busy ? "Updating..." : "Assign Role"}
            </button>
          </div>
        </form>
      </div>

      <div className="card">
        <h3>Role Permission Matrix</h3>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Role</th><th>Subjects / Questions / AI</th><th>Support & Moderation</th><th>Points / Config / Roles</th></tr></thead>
            <tbody>
              <tr><td><span className="pill ok">super_admin</span></td><td>Full Write + Approve</td><td>Full Support + Audit</td><td>Full Access + Role Assignment</td></tr>
              <tr><td><span className="pill warn">admin</span></td><td>Full Write + Approve</td><td>Full Support + Audit</td><td>Points / Config (No Super Roles)</td></tr>
              <tr><td><span className="pill">quiz_editor</span></td><td>Subjects, Banks, Drafts</td><td>Read Reports</td><td>No Config / No Points</td></tr>
              <tr><td><span className="pill">support_agent</span></td><td>Read Only</td><td>Tickets, Replies, Assign</td><td>No Content / No Config</td></tr>
              <tr><td><span className="pill">moderator</span></td><td>Read Questions</td><td>Reports & User Status</td><td>No Content / No Config</td></tr>
              <tr><td><span className="pill">finance_viewer</span></td><td>Read Only</td><td>Read Only</td><td>Read Points & Pack Unlocks Only</td></tr>
            </tbody>
          </table>
        </div>
      </div>

      <div className="card">
        <h3>Active Role Directory</h3>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>UID</th>
                <th>Email</th>
                <th>Role</th>
                <th>Active</th>
              </tr>
            </thead>
            <tbody>
              {p.roles.map((r) => (
                <tr key={r.id}>
                  <td className="mono">{r.userId || r.id}</td>
                  <td>{r.email}</td>
                  <td><span className="pill warn">{r.role}</span></td>
                  <td>{String(r.active)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

export function AdminProfileSection({ p }: { p: AdminSharedProps }) {
  return (
    <div className="card">
      <h3>Admin Profile & Session</h3>
      <p className="metric-label">Signed-in operator identity and active Firebase role claims.</p>
      <div className="form-grid" style={{ marginBottom: 16 }}>
        <div>
          <label className="field-label">Email</label>
          <div className="mono">{p.actorEmail || "—"}</div>
        </div>
        <div>
          <label className="field-label">UID</label>
          <div className="mono">{p.actorUid}</div>
        </div>
        <div>
          <label className="field-label">Role</label>
          <div><span className="pill ok">{p.actorRole}</span></div>
        </div>
      </div>
      <button className="btn btn-danger" onClick={() => signOut(auth)}>Sign Out of Admin Console</button>
    </div>
  );
}
