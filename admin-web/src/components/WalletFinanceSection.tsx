import React, { useState } from "react";
import { httpsCallable } from "firebase/functions";
import { functions } from "../firebase";
import { AdminSharedProps } from "./OverviewAndUsers";

export function WalletFinanceSection({ p }: { p: AdminSharedProps }) {
  const cfg = p.walletConfig || {};
  const nums = cfg.providerNumbers || {};

  const [walletEnabled, setWalletEnabled] = useState(cfg.walletEnabled !== false);
  const [autoVerifyEnabled, setAutoVerifyEnabled] = useState(cfg.autoVerifyEnabled !== false);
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
  const [busy, setBusy] = useState(false);

  async function saveConfig(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "updateWalletConfig");
      await fn({
        walletEnabled,
        autoVerifyEnabled,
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
      p.notify("Wallet configuration updated");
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
      await fn({ requestId, action, note: action === "reject" ? "Rejected by Admin" : "" });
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
      await fn({ requestId, action, note: action === "reject" ? "Rejected & Refunded by Admin" : "" });
      p.notify(`Withdrawal ${action}d`);
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Withdrawal review failed");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div>
      <div className="grid-2">
        <div className="card">
          <h3>Wallet & Payment Method Settings (৳)</h3>
          <form onSubmit={saveConfig} className="form-grid">
            <label>
              <input type="checkbox" checked={walletEnabled} onChange={(e) => setWalletEnabled(e.target.checked)} /> Wallet Enabled
            </label>
            <label>
              <input type="checkbox" checked={autoVerifyEnabled} onChange={(e) => setAutoVerifyEnabled(e.target.checked)} /> Auto-Verify TrxID
            </label>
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
              <label className="field-label">bKash Number</label>
              <input className="input" value={bkashNum} onChange={(e) => setBkashNum(e.target.value)} />
            </div>
            <div>
              <label className="field-label">Nagad Number</label>
              <input className="input" value={nagadNum} onChange={(e) => setNagadNum(e.target.value)} />
            </div>
            <div>
              <label className="field-label">Rocket Number</label>
              <input className="input" value={rocketNum} onChange={(e) => setRocketNum(e.target.value)} />
            </div>
            <div>
              <label className="field-label">Upay Number</label>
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
                  <tr key={r.id}>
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

      <div className="grid-2">
        <div className="card">
          <h3>Deposit Requests ({p.depositRequests.length})</h3>
          <div className="table-wrap">
            <table>
              <thead><tr><th>User</th><th>Provider</th><th>Amount</th><th>TrxID</th><th>Status</th><th>Action</th></tr></thead>
              <tbody>
                {p.depositRequests.map((d) => (
                  <tr key={d.id}>
                    <td>{d.userEmail || d.userId}</td>
                    <td>{d.provider}</td>
                    <td>৳{d.amount}</td>
                    <td className="mono">{d.trxId}</td>
                    <td><span className={`pill ${d.status === "approved" ? "ok" : d.status === "rejected" ? "bad" : "warn"}`}>{d.status}</span></td>
                    <td className="row-actions">
                      {d.status === "pending" && (
                        <>
                          <button className="btn btn-primary" disabled={busy} onClick={() => reviewDeposit(d.id, "approve")}>Approve</button>
                          <button className="btn btn-danger" disabled={busy} onClick={() => reviewDeposit(d.id, "reject")}>Reject</button>
                        </>
                      )}
                    </td>
                  </tr>
                ))}
                {p.depositRequests.length === 0 && <tr><td colSpan={6} className="metric-label">No deposit requests yet.</td></tr>}
              </tbody>
            </table>
          </div>
        </div>

        <div className="card">
          <h3>Withdrawal Requests ({p.withdrawalRequests.length})</h3>
          <div className="table-wrap">
            <table>
              <thead><tr><th>User</th><th>Method</th><th>Account</th><th>Amount</th><th>Status</th><th>Action</th></tr></thead>
              <tbody>
                {p.withdrawalRequests.map((w) => (
                  <tr key={w.id}>
                    <td>{w.userEmail || w.userId}</td>
                    <td>{w.provider}</td>
                    <td className="mono">{w.accountNumber || w.accountMasked}</td>
                    <td>৳{w.amount}</td>
                    <td><span className={`pill ${w.status === "approved" ? "ok" : w.status === "rejected" ? "bad" : "warn"}`}>{w.status}</span></td>
                    <td className="row-actions">
                      {w.status === "pending" && (
                        <>
                          <button className="btn btn-primary" disabled={busy} onClick={() => reviewWithdrawal(w.id, "approve")}>Approve</button>
                          <button className="btn btn-danger" disabled={busy} onClick={() => reviewWithdrawal(w.id, "reject")}>Reject + Refund</button>
                        </>
                      )}
                    </td>
                  </tr>
                ))}
                {p.withdrawalRequests.length === 0 && <tr><td colSpan={6} className="metric-label">No withdrawal requests yet.</td></tr>}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  );
}
