import React, { useEffect, useState } from "react";
import { httpsCallable } from "firebase/functions";
import { functions } from "../firebase";
import { AdminSharedProps } from "./OverviewAndUsers";

interface WebReceipt {
  receiptId: string;
  title: string;
  provider: string;
  amount: number;
  trxId: string;
  merchantNumber: string;
  senderNumber: string;
  modeAtSubmission: string;
  verificationSource: string;
  status: string;
  adminNote: string;
  timestampText: string;
}

function formatFirestoreTime(ts: any): string {
  if (!ts) return "—";
  try {
    const date = typeof ts.toDate === "function" ? ts.toDate() : new Date(ts);
    return isNaN(date.getTime()) ? "—" : date.toLocaleString();
  } catch {
    return "—";
  }
}

export function WalletFinanceSection({ p }: { p: AdminSharedProps }) {
  const cfg = p.walletConfig || {};
  const nums = cfg.providerNumbers || {};
  const enabledCfg = cfg.methodEnabled || {};

  const [walletEnabled, setWalletEnabled] = useState(cfg.walletEnabled !== false);
  const [depositMode, setDepositMode] = useState<"auto" | "manual">(
    cfg.depositMode === "manual" || cfg.autoVerifyEnabled === false ? "manual" : "auto"
  );
  const [methodEnabled, setMethodEnabled] = useState<Record<string, boolean>>({
    bkash: enabledCfg.bkash !== false,
    nagad: enabledCfg.nagad !== false,
    rocket: enabledCfg.rocket !== false,
    upay: enabledCfg.upay !== false,
  });
  const [minDeposit, setMinDeposit] = useState(Number(cfg.minDeposit ?? 20));
  const [maxDeposit, setMaxDeposit] = useState(Number(cfg.maxDeposit ?? 50000));
  const [defaultDepositAmount, setDefaultDepositAmount] = useState(Number(cfg.defaultDepositAmount ?? 50));
  const [minWithdraw, setMinWithdraw] = useState(Number(cfg.minWithdraw ?? 100));
  const [maxWithdraw, setMaxWithdraw] = useState(Number(cfg.maxWithdraw ?? 25000));
  const [bkashNum, setBkashNum] = useState(nums.bkash || "01812-345678");
  const [nagadNum, setNagadNum] = useState(nums.nagad || "01712-345678");
  const [rocketNum, setRocketNum] = useState(nums.rocket || "01912-3456789");
  const [upayNum, setUpayNum] = useState(nums.upay || "01612-345678");

  const [apProvider, setApProvider] = useState("bkash");
  const [apTrxId, setApTrxId] = useState("");
  const [apAmount, setApAmount] = useState(100);
  const [apSender, setApSender] = useState("");
  const [depFilter, setDepFilter] = useState<"all" | "pending" | "approved" | "rejected">("all");
  const [wdFilter, setWdFilter] = useState<"all" | "pending" | "approved" | "rejected">("all");
  const [reviewNote, setReviewNote] = useState("");
  const [selectedReceipt, setSelectedReceipt] = useState<WebReceipt | null>(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    const nextCfg = p.walletConfig || {};
    const nextNums = nextCfg.providerNumbers || {};
    const nextEnabled = nextCfg.methodEnabled || {};
    setWalletEnabled(nextCfg.walletEnabled !== false);
    setDepositMode(
      nextCfg.depositMode === "manual" || nextCfg.autoVerifyEnabled === false ? "manual" : "auto"
    );
    setMethodEnabled({
      bkash: nextEnabled.bkash !== false,
      nagad: nextEnabled.nagad !== false,
      rocket: nextEnabled.rocket !== false,
      upay: nextEnabled.upay !== false,
    });
    setMinDeposit(Number(nextCfg.minDeposit ?? 20));
    setMaxDeposit(Number(nextCfg.maxDeposit ?? 50000));
    setDefaultDepositAmount(Number(nextCfg.defaultDepositAmount ?? 50));
    setMinWithdraw(Number(nextCfg.minWithdraw ?? 100));
    setMaxWithdraw(Number(nextCfg.maxWithdraw ?? 25000));
    setBkashNum(nextNums.bkash || "01812-345678");
    setNagadNum(nextNums.nagad || "01712-345678");
    setRocketNum(nextNums.rocket || "01912-3456789");
    setUpayNum(nextNums.upay || "01612-345678");
  }, [p.walletConfig]);

  async function saveConfig(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "updateWalletConfig");
      await fn({
        walletEnabled,
        autoVerifyEnabled: depositMode === "auto",
        depositMode,
        methodEnabled,
        minDeposit: Number(minDeposit),
        maxDeposit: Number(maxDeposit),
        defaultDepositAmount: Number(defaultDepositAmount),
        minWithdraw: Number(minWithdraw),
        maxWithdraw: Number(maxWithdraw),
        providerNumbers: {
          bkash: bkashNum.trim(),
          nagad: nagadNum.trim(),
          rocket: rocketNum.trim(),
          upay: upayNum.trim(),
        },
      });
      p.notify(`Wallet configuration updated (${depositMode.toUpperCase()} mode)`);
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Failed to save wallet config");
    } finally {
      setBusy(false);
    }
  }

  async function addAutoPay(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "addAutoPaymentRecord");
      await fn({
        provider: apProvider,
        trxId: apTrxId.trim().toUpperCase(),
        amount: Number(apAmount),
        senderNumber: apSender.trim(),
      });
      setApTrxId("");
      setApSender("");
      p.notify("Auto-payment TrxID added");
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Failed to add TrxID");
    } finally {
      setBusy(false);
    }
  }

  async function reviewDeposit(requestId: string, action: "approve" | "reject") {
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "reviewDepositRequest");
      const note = reviewNote.trim() || (action === "reject" ? "Rejected by Admin" : "");
      await fn({ requestId, action, note });
      setReviewNote("");
      p.notify(`Deposit ${action}d`);
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Deposit review failed");
    } finally {
      setBusy(false);
    }
  }

  async function reviewWithdrawal(requestId: string, action: "approve" | "reject") {
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "reviewWithdrawalRequest");
      const note = reviewNote.trim() || (action === "reject" ? "Rejected & Refunded by Admin" : "");
      await fn({ requestId, action, note });
      setReviewNote("");
      p.notify(`Withdrawal ${action}d`);
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Withdrawal review failed");
    } finally {
      setBusy(false);
    }
  }

  const filteredDeposits = p.depositRequests.filter((d) => depFilter === "all" || d.status === depFilter);
  const filteredWithdrawals = p.withdrawalRequests.filter((w) => {
    const st = String(w.status || "").toLowerCase();
    if (wdFilter === "all") return true;
    if (wdFilter === "approved") return st === "approved" || st === "completed";
    return st === wdFilter;
  });

  return (
    <div>
      {selectedReceipt && (
        <div className="card" style={{ borderColor: "#6366f1", marginBottom: 16 }}>
          <div className="row-actions" style={{ justifyContent: "space-between", marginBottom: 8 }}>
            <h3 style={{ margin: 0 }}>{selectedReceipt.title}</h3>
            <button className="btn" type="button" onClick={() => setSelectedReceipt(null)}>Close</button>
          </div>
          <div className="form-grid">
            <div><span className="field-label">Receipt ID</span><div className="mono">{selectedReceipt.receiptId}</div></div>
            <div><span className="field-label">Provider</span><div>{selectedReceipt.provider.toUpperCase()}</div></div>
            <div><span className="field-label">Amount</span><div><strong>৳{selectedReceipt.amount}</strong></div></div>
            <div><span className="field-label">TrxID</span><div className="mono">{selectedReceipt.trxId || "—"}</div></div>
            <div><span className="field-label">Merchant / Account</span><div className="mono">{selectedReceipt.merchantNumber || "—"}</div></div>
            <div><span className="field-label">Sender / User</span><div className="mono">{selectedReceipt.senderNumber || "—"}</div></div>
            <div><span className="field-label">Verification Mode</span><div>{selectedReceipt.modeAtSubmission.toUpperCase()}</div></div>
            <div><span className="field-label">Verified By</span><div>{selectedReceipt.verificationSource || "—"}</div></div>
            <div><span className="field-label">Status</span><div><span className="pill ok">{selectedReceipt.status}</span></div></div>
            <div><span className="field-label">Timestamp</span><div>{selectedReceipt.timestampText}</div></div>
            {selectedReceipt.adminNote && (
              <div><span className="field-label">Admin Note</span><div>{selectedReceipt.adminNote}</div></div>
            )}
          </div>
          <div className="row-actions" style={{ marginTop: 10 }}>
            <button
              className="btn"
              type="button"
              onClick={() => {
                navigator.clipboard?.writeText(selectedReceipt.trxId || selectedReceipt.receiptId);
                p.notify("Copied receipt identifier");
              }}
            >
              Copy TrxID / Receipt ID
            </button>
          </div>
        </div>
      )}

      <div className="grid-2">
        <div className="card">
          <h3>Wallet & Payment Method Settings (৳)</h3>
          <form onSubmit={saveConfig} className="form-grid">
            <label>
              <input type="checkbox" checked={walletEnabled} onChange={(e) => setWalletEnabled(e.target.checked)} /> Wallet Enabled
            </label>
            <div>
              <label className="field-label">Verification Mode</label>
              <select className="select" value={depositMode} onChange={(e) => setDepositMode(e.target.value as "auto" | "manual")}>
                <option value="auto">Auto Verify (TrxID Instant Match)</option>
                <option value="manual">Manual Review (Admin Approval Queue)</option>
              </select>
            </div>
            <div>
              <label className="field-label">Min Deposit (৳)</label>
              <input className="input" type="number" value={minDeposit} onChange={(e) => setMinDeposit(Number(e.target.value))} />
            </div>
            <div>
              <label className="field-label">Max Deposit (৳)</label>
              <input className="input" type="number" value={maxDeposit} onChange={(e) => setMaxDeposit(Number(e.target.value))} />
            </div>
            <div>
              <label className="field-label">Default Deposit (৳)</label>
              <input className="input" type="number" value={defaultDepositAmount} onChange={(e) => setDefaultDepositAmount(Number(e.target.value))} />
            </div>
            <div>
              <label className="field-label">Min Withdraw (৳)</label>
              <input className="input" type="number" value={minWithdraw} onChange={(e) => setMinWithdraw(Number(e.target.value))} />
            </div>
            <div>
              <label className="field-label">Max Withdraw (৳)</label>
              <input className="input" type="number" value={maxWithdraw} onChange={(e) => setMaxWithdraw(Number(e.target.value))} />
            </div>
            <div>
              <label className="field-label">
                <input
                  type="checkbox"
                  checked={methodEnabled.bkash}
                  onChange={(e) => setMethodEnabled({ ...methodEnabled, bkash: e.target.checked })}
                />{" "}
                bKash Merchant Number
              </label>
              <input className="input" value={bkashNum} onChange={(e) => setBkashNum(e.target.value)} />
            </div>
            <div>
              <label className="field-label">
                <input
                  type="checkbox"
                  checked={methodEnabled.nagad}
                  onChange={(e) => setMethodEnabled({ ...methodEnabled, nagad: e.target.checked })}
                />{" "}
                Nagad Merchant Number
              </label>
              <input className="input" value={nagadNum} onChange={(e) => setNagadNum(e.target.value)} />
            </div>
            <div>
              <label className="field-label">
                <input
                  type="checkbox"
                  checked={methodEnabled.rocket}
                  onChange={(e) => setMethodEnabled({ ...methodEnabled, rocket: e.target.checked })}
                />{" "}
                Rocket Merchant Number
              </label>
              <input className="input" value={rocketNum} onChange={(e) => setRocketNum(e.target.value)} />
            </div>
            <div>
              <label className="field-label">
                <input
                  type="checkbox"
                  checked={methodEnabled.upay}
                  onChange={(e) => setMethodEnabled({ ...methodEnabled, upay: e.target.checked })}
                />{" "}
                Upay Merchant Number
              </label>
              <input className="input" value={upayNum} onChange={(e) => setUpayNum(e.target.value)} />
            </div>
            <div style={{ display: "flex", alignItems: "flex-end" }}>
              <button className="btn btn-primary" disabled={busy} type="submit">Save Wallet Settings</button>
            </div>
          </form>
        </div>

        <div className="card">
          <h3>Register Verified Auto-Pay TrxID</h3>
          <form onSubmit={addAutoPay} className="form-grid" style={{ marginBottom: 14 }}>
            <select className="select" value={apProvider} onChange={(e) => setApProvider(e.target.value)}>
              <option value="bkash">bKash</option>
              <option value="nagad">Nagad</option>
              <option value="rocket">Rocket</option>
              <option value="upay">Upay</option>
            </select>
            <input className="input mono" placeholder="TrxID (e.g. BKASH9X82)" value={apTrxId} onChange={(e) => setApTrxId(e.target.value)} required />
            <input className="input" type="number" placeholder="Amount (৳)" value={apAmount} onChange={(e) => setApAmount(Number(e.target.value))} required />
            <input className="input" placeholder="Sender Phone (optional)" value={apSender} onChange={(e) => setApSender(e.target.value)} />
            <button className="btn btn-primary" disabled={busy} type="submit">Add TrxID</button>
          </form>
          <div className="table-wrap">
            <table>
              <thead><tr><th>Provider</th><th>TrxID</th><th>Amount</th><th>Status</th></tr></thead>
              <tbody>
                {p.autoPaymentRecords.slice(0, 15).map((r) => (
                  <tr
                    key={r.id}
                    style={{ cursor: "pointer" }}
                    onClick={() =>
                      setSelectedReceipt({
                        receiptId: r.id,
                        title: `Auto-Pay Record (${String(r.provider || "").toUpperCase()})`,
                        provider: r.provider || "",
                        amount: Number(r.amount || 0),
                        trxId: r.trxId || "",
                        merchantNumber: nums[r.provider] || "",
                        senderNumber: r.senderNumber || "",
                        modeAtSubmission: "auto",
                        verificationSource: "auto_pay",
                        status: r.status || "unused",
                        adminNote: r.note || "",
                        timestampText: formatFirestoreTime(r.createdAt),
                      })
                    }
                  >
                    <td>{r.provider}</td>
                    <td className="mono">{r.trxId}</td>
                    <td>৳{r.amount}</td>
                    <td><span className={`pill ${r.status === "unused" ? "ok" : "warn"}`}>{r.status}</span></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      <div className="card" style={{ marginBottom: 16 }}>
        <label className="field-label">Optional Admin Review Note (applied to next Approve / Reject action)</label>
        <input
          className="input"
          placeholder="e.g. TrxID verified on merchant statement"
          value={reviewNote}
          onChange={(e) => setReviewNote(e.target.value)}
        />
      </div>

      <div className="grid-2">
        <div className="card">
          <div className="row-actions" style={{ justifyContent: "space-between", marginBottom: 10, flexWrap: "wrap" }}>
            <h3 style={{ margin: 0 }}>Deposit Requests ({filteredDeposits.length})</h3>
            <div className="row-actions">
              {(["all", "pending", "approved", "rejected"] as const).map((f) => (
                <button key={f} className={`btn ${depFilter === f ? "btn-primary" : ""}`} type="button" onClick={() => setDepFilter(f)}>
                  {f.toUpperCase()}
                </button>
              ))}
            </div>
          </div>
          <div className="table-wrap">
            <table>
              <thead><tr><th>Receipt / User</th><th>Provider</th><th>Amount</th><th>TrxID</th><th>Mode / Status</th><th>Action</th></tr></thead>
              <tbody>
                {filteredDeposits.map((d) => (
                  <tr key={d.id}>
                    <td>
                      <div>{d.userEmail || d.userId}</div>
                      <div className="mono metric-label">{d.receiptId || d.id.slice(0, 10)}</div>
                    </td>
                    <td>{d.provider}</td>
                    <td>৳{d.amount}</td>
                    <td className="mono">{d.trxId}</td>
                    <td>
                      <span className={`pill ${d.status === "approved" ? "ok" : d.status === "rejected" ? "bad" : "warn"}`}>{d.status}</span>
                      <div className="metric-label">{(d.modeAtSubmission || "auto").toUpperCase()}</div>
                    </td>
                    <td className="row-actions">
                      <button
                        className="btn"
                        type="button"
                        onClick={() =>
                          setSelectedReceipt({
                            receiptId: d.receiptId || `RCP-${String(d.id).slice(0, 8).toUpperCase()}`,
                            title: `Deposit Receipt (${String(d.provider || "").toUpperCase()})`,
                            provider: d.provider || "",
                            amount: Number(d.amount || 0),
                            trxId: d.trxId || "",
                            merchantNumber: d.merchantNumber || "",
                            senderNumber: d.senderNumber || d.userEmail || d.userId || "",
                            modeAtSubmission: d.modeAtSubmission || (d.autoVerified ? "auto" : "manual"),
                            verificationSource: d.verificationSource || (d.autoVerified ? "auto_pay" : "manual_admin"),
                            status: d.status || "pending",
                            adminNote: d.adminNote || "",
                            timestampText: formatFirestoreTime(d.createdAt),
                          })
                        }
                      >
                        Receipt
                      </button>
                      {d.status === "pending" && (
                        <>
                          <button className="btn btn-primary" disabled={busy} onClick={() => reviewDeposit(d.id, "approve")}>Approve</button>
                          <button className="btn btn-danger" disabled={busy} onClick={() => reviewDeposit(d.id, "reject")}>Reject</button>
                        </>
                      )}
                    </td>
                  </tr>
                ))}
                {filteredDeposits.length === 0 && <tr><td colSpan={6} className="metric-label">No deposit requests match filter.</td></tr>}
              </tbody>
            </table>
          </div>
        </div>

        <div className="card">
          <div className="row-actions" style={{ justifyContent: "space-between", marginBottom: 10, flexWrap: "wrap" }}>
            <h3 style={{ margin: 0 }}>Withdrawal Requests ({filteredWithdrawals.length})</h3>
            <div className="row-actions">
              {(["all", "pending", "approved", "rejected"] as const).map((f) => (
                <button key={f} className={`btn ${wdFilter === f ? "btn-primary" : ""}`} type="button" onClick={() => setWdFilter(f)}>
                  {f.toUpperCase()}
                </button>
              ))}
            </div>
          </div>
          <div className="table-wrap">
            <table>
              <thead><tr><th>User</th><th>Method</th><th>Account</th><th>Amount</th><th>Status</th><th>Action</th></tr></thead>
              <tbody>
                {filteredWithdrawals.map((w) => (
                  <tr key={w.id}>
                    <td>{w.userEmail || w.userId}</td>
                    <td>{w.provider}</td>
                    <td className="mono">{w.accountNumber || w.accountMasked}</td>
                    <td>৳{w.amount}</td>
                    <td><span className={`pill ${w.status === "approved" || w.status === "completed" ? "ok" : w.status === "rejected" ? "bad" : "warn"}`}>{w.status}</span></td>
                    <td className="row-actions">
                      <button
                        className="btn"
                        type="button"
                        onClick={() =>
                          setSelectedReceipt({
                            receiptId: `WD-${String(w.id).slice(0, 8).toUpperCase()}`,
                            title: `Withdrawal Receipt (${String(w.provider || "").toUpperCase()})`,
                            provider: w.provider || "",
                            amount: Number(w.amount || 0),
                            trxId: "",
                            merchantNumber: w.accountNumber || w.accountMasked || "",
                            senderNumber: w.userEmail || w.userId || "",
                            modeAtSubmission: "manual",
                            verificationSource: "payout",
                            status: w.status || "pending",
                            adminNote: w.adminNote || "",
                            timestampText: formatFirestoreTime(w.createdAt),
                          })
                        }
                      >
                        Receipt
                      </button>
                      {w.status === "pending" && (
                        <>
                          <button className="btn btn-primary" disabled={busy} onClick={() => reviewWithdrawal(w.id, "approve")}>Approve</button>
                          <button className="btn btn-danger" disabled={busy} onClick={() => reviewWithdrawal(w.id, "reject")}>Reject + Refund</button>
                        </>
                      )}
                    </td>
                  </tr>
                ))}
                {filteredWithdrawals.length === 0 && <tr><td colSpan={6} className="metric-label">No withdrawal requests match filter.</td></tr>}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  );
}
