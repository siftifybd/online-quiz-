import React, { useEffect, useState } from "react";
import { doc, serverTimestamp, setDoc } from "firebase/firestore";
import { httpsCallable } from "firebase/functions";
import { db, functions } from "../firebase";
import { AdminSharedProps } from "./OverviewAndUsers";

const ALL_HOME_SECTIONS = [
  { id: "hero_slider", label: "Hero Banner Slider" },
  { id: "quick_actions", label: "Quick Actions Row" },
  { id: "continue_learning", label: "Continue Learning Resume Cards" },
  { id: "study_progress", label: "Study Progress Summary" },
  { id: "subjects", label: "Subjects Carousel" },
  { id: "daily_challenge", label: "Daily Challenge Spotlight" },
  { id: "upcoming_exams", label: "Upcoming Scheduled Exams" },
  { id: "paid_packs", label: "Paid Educational Packs (৳)" },
  { id: "featured_quizzes", label: "Featured Quizzes" },
  { id: "newly_published", label: "Newly Published Quizzes" },
  { id: "latest_result", label: "Latest Result Card" },
  { id: "rewards_shortcut", label: "Learning Points & Benefits Card" },
  { id: "announcements", label: "Announcements" },
  { id: "support_footer", label: "Support Shortcut Footer" },
];

const ALL_THEMES = [
  { id: "midnight_navy", label: "Midnight Navy" },
  { id: "royal_indigo", label: "Royal Indigo" },
  { id: "emerald_focus", label: "Emerald Focus" },
  { id: "light_academic", label: "Light Academic" },
  { id: "sunset_coral", label: "Sunset Coral" },
  { id: "orange_pink", label: "Orange-Pink Modern" },
];

export function IntegrationsSection({ p }: { p: AdminSharedProps }) {
  const geminiStatus = p.integrations.find((i) => i.id === "gemini") || {};
  const imagebbStatus = p.integrations.find((i) => i.id === "imagebb") || {};

  const [geminiKey, setGeminiKey] = useState("");
  const [geminiModel, setGeminiModel] = useState(geminiStatus.modelName || "gemini-2.5-flash");
  const [imagebbKey, setImagebbKey] = useState("");
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (geminiStatus.modelName) {
      setGeminiModel(String(geminiStatus.modelName));
    }
  }, [geminiStatus.modelName]);

  async function testGemini() {
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "testGeminiConnection");
      const res: any = await fn({ apiKey: geminiKey.trim() || undefined, modelName: geminiModel });
      setGeminiKey("");
      p.notify(`Gemini status: ${res.data.status}`);
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Gemini test failed");
    } finally {
      setBusy(false);
    }
  }

  async function testImageBB() {
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "testImageBBConnection");
      const res: any = await fn({ apiKey: imagebbKey.trim() || undefined });
      setImagebbKey("");
      p.notify(`ImageBB status: ${res.data.status}`);
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "ImageBB test failed");
    } finally {
      setBusy(false);
    }
  }

  async function disconnectIntegration(provider: "gemini" | "imagebb") {
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "removeIntegrationSecret");
      await fn({ provider });
      p.notify(`Cleared ${provider} integration override`);
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Failed to disconnect integration (requires super_admin)");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="grid-2">
      <div className="card">
        <div className="row-actions" style={{ justifyContent: "space-between" }}>
          <h3>Gemini API (Server-Side Question Drafts)</h3>
          <span className={`pill ${geminiStatus.status === "connected" ? "ok" : geminiStatus.status === "error" ? "bad" : "warn"}`}>
            {geminiStatus.status === "connected"
              ? "Connected"
              : geminiStatus.status === "error"
              ? "Disconnected / Error"
              : "Not Configured"}
          </span>
        </div>
        {(geminiStatus.latencyMs > 0 || geminiStatus.lastMessage) && (
          <div className="metric-label" style={{ marginBottom: 8 }}>
            {geminiStatus.latencyMs > 0 && <span>Latency: <strong>{geminiStatus.latencyMs} ms</strong> • </span>}
            {geminiStatus.checkedAtMs > 0 && <span>Checked: {new Date(Number(geminiStatus.checkedAtMs)).toLocaleTimeString()} • </span>}
            <span>{geminiStatus.lastMessage || ""}</span>
          </div>
        )}
        <p className="metric-label">
          Raw keys are never stored in Firestore or shipped to mobile APKs. Production deployments read{" "}
          <code>GEMINI_API_KEY</code> from Firebase Secret Manager.
        </p>
        <div className="form-grid" style={{ marginBottom: 10 }}>
          <div>
            <label className="field-label">Model</label>
            <select className="select" value={geminiModel} onChange={(e) => setGeminiModel(e.target.value)}>
              <option value="gemini-2.5-flash">gemini-2.5-flash</option>
              <option value="gemini-2.5-pro">gemini-2.5-pro</option>
            </select>
          </div>
          <div>
            <label className="field-label">Masked Server Key / Save & Test Key</label>
            <input
              className="input mono"
              type="password"
              placeholder={geminiStatus.maskedKeyHint || "Enter Gemini API key to save & test"}
              value={geminiKey}
              onChange={(e) => setGeminiKey(e.target.value)}
            />
          </div>
        </div>
        <div className="row-actions" style={{ flexWrap: "wrap" }}>
          <button className="btn btn-primary" disabled={busy} onClick={testGemini}>Save & Test Signal</button>
          <button
            className="btn btn-danger"
            disabled={busy || p.actorRole !== "super_admin"}
            onClick={() => disconnectIntegration("gemini")}
          >
            Disconnect / Clear Key
          </button>
          <a className="btn" href="https://aistudio.google.com/app/apikey" target="_blank" rel="noreferrer">
            Get API Key
          </a>
        </div>
      </div>

      <div className="card">
        <div className="row-actions" style={{ justifyContent: "space-between" }}>
          <h3>ImageBB API (Banner & Support Upload)</h3>
          <span className={`pill ${imagebbStatus.status === "connected" ? "ok" : imagebbStatus.status === "error" ? "bad" : "warn"}`}>
            {imagebbStatus.status === "connected"
              ? "Connected"
              : imagebbStatus.status === "error"
              ? "Disconnected / Error"
              : "Not Configured"}
          </span>
        </div>
        {(imagebbStatus.latencyMs > 0 || imagebbStatus.lastMessage) && (
          <div className="metric-label" style={{ marginBottom: 8 }}>
            {imagebbStatus.latencyMs > 0 && <span>Latency: <strong>{imagebbStatus.latencyMs} ms</strong> • </span>}
            {imagebbStatus.checkedAtMs > 0 && <span>Checked: {new Date(Number(imagebbStatus.checkedAtMs)).toLocaleTimeString()} • </span>}
            <span>{imagebbStatus.lastMessage || ""}</span>
          </div>
        )}
        <p className="metric-label">
          Uploads are proxied through Cloud Functions (<code>uploadPublicBannerImage</code>) using{" "}
          <code>IMAGEBB_API_KEY</code>.
        </p>
        <div style={{ marginBottom: 10 }}>
          <label className="field-label">Masked Server Key / Save & Test Key</label>
          <input
            className="input mono"
            type="password"
            placeholder={imagebbStatus.maskedKeyHint || "Enter ImageBB API key to save & test"}
            value={imagebbKey}
            onChange={(e) => setImagebbKey(e.target.value)}
          />
        </div>
        <div className="row-actions" style={{ flexWrap: "wrap" }}>
          <button className="btn btn-primary" disabled={busy} onClick={testImageBB}>Save & Test Signal</button>
          <button
            className="btn btn-danger"
            disabled={busy || p.actorRole !== "super_admin"}
            onClick={() => disconnectIntegration("imagebb")}
          >
            Disconnect / Clear Key
          </button>
          <a className="btn" href="https://api.imgbb.com/" target="_blank" rel="noreferrer">
            Get API Key
          </a>
        </div>
      </div>

      <div className="card">
        <h3>Wallet & External Payment Methods (৳)</h3>
        <span className="pill ok">Wallet Auto / Manual Active</span>
        <p className="metric-label" style={{ marginTop: 8 }}>
          Students add funds and withdraw via verified bKash, Nagad, Rocket, and Upay flows configured in <strong>Wallet & Auto-Pay</strong>. External tokenized APIs (SSLCommerz / Play Billing) are optional add-ons requiring merchant secrets in Cloud Functions.
        </p>
        <ul className="metric-label">
          <li><strong>bKash / Nagad / Rocket / Upay Wallet:</strong> Controlled live via Deposit Mode (Auto TrxID match or Manual Admin review) and per-method switches.</li>
          <li><strong>Coupons & Learning Points:</strong> Always available for paid study pack access alongside Wallet balance.</li>
          <li><strong>SSLCommerz / Play Billing:</strong> Optional merchant checkout extensions via Firebase Secret Manager.</li>
        </ul>
      </div>

      <div className="card">
        <div className="row-actions" style={{ justifyContent: "space-between" }}>
          <h3>Firebase Backup Sync (Firestore Snapshot + RTDB)</h3>
          <span className={`pill ${p.publicConfig?.backupConnected ? "ok" : "warn"}`}>
            {p.publicConfig?.backupConnected ? "connected" : "disconnected"}
          </span>
        </div>
        <p className="metric-label">
          Connect or disconnect scheduled backup snapshots and trigger an immediate system backup of users, quizzes, questions, and wallet balances.
        </p>
        <div className="row-actions" style={{ flexWrap: "wrap", marginBottom: 12 }}>
          <button
            className="btn btn-primary"
            disabled={busy}
            onClick={async () => {
              setBusy(true);
              try {
                const fn = httpsCallable(functions, "configureFirebaseBackup");
                await fn({ connected: !p.publicConfig?.backupConnected, schedule: "daily" });
                p.notify(!p.publicConfig?.backupConnected ? "Firebase Backup connected" : "Firebase Backup disconnected");
                await p.refreshData();
              } catch (err: any) {
                p.notify(err?.message || "Backup configuration failed");
              } finally {
                setBusy(false);
              }
            }}
          >
            {p.publicConfig?.backupConnected ? "Disconnect Backup" : "Connect Firebase Backup"}
          </button>
          <button
            className="btn"
            disabled={busy || !p.publicConfig?.backupConnected}
            onClick={async () => {
              setBusy(true);
              try {
                const fn = httpsCallable(functions, "runFirebaseBackupSync");
                const res: any = await fn({});
                p.notify(`Backup synced (${res.data?.backupId || "OK"})`);
                await p.refreshData();
              } catch (err: any) {
                p.notify(err?.message || "Backup sync failed");
              } finally {
                setBusy(false);
              }
            }}
          >
            Sync Backup Now
          </button>
        </div>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Backup ID</th><th>Users / Quizzes</th><th>Wallet Total</th><th>By</th></tr></thead>
            <tbody>
              {p.systemBackups.slice(0, 6).map((bk) => (
                <tr key={bk.id}>
                  <td className="mono">{bk.id}</td>
                  <td>{bk.usersCount} / {bk.quizSheetsCount}</td>
                  <td>৳{bk.totalWalletBalanceBdt ?? 0}</td>
                  <td>{bk.triggeredBy}</td>
                </tr>
              ))}
              {p.systemBackups.length === 0 && <tr><td colSpan={4} className="metric-label">No backups recorded yet.</td></tr>}
            </tbody>
          </table>
        </div>
      </div>

      <div className="card">
        <h3>FCM Push, Email & SMS Boundaries</h3>
        <div className="row-actions" style={{ marginBottom: 8 }}>
          <span className="pill ok">FCM Admin SDK Ready</span>
          <span className="pill warn">SMS OTP Not Configured</span>
        </div>
        <p className="metric-label">
          Mobile installations register tokens into <code>fcm_installations</code>. Email Auth verification templates are managed in Firebase Console → Authentication → Templates. SMS OTP requires enabling Firebase Phone Auth (Blaze) or an external gateway secret; no simulated SMS is sent.
        </p>
      </div>
    </div>
  );
}

export function HomeLayoutBuilderSection({ p }: { p: AdminSharedProps }) {
  const initialOrder: string[] = Array.isArray(p.publicConfig.homeSectionOrder) && p.publicConfig.homeSectionOrder.length
    ? p.publicConfig.homeSectionOrder
    : ALL_HOME_SECTIONS.map((s) => s.id);
  const [order, setOrder] = useState<string[]>(initialOrder);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (Array.isArray(p.publicConfig.homeSectionOrder) && p.publicConfig.homeSectionOrder.length) {
      setOrder(p.publicConfig.homeSectionOrder);
    }
  }, [p.publicConfig.homeSectionOrder]);

  function toggleSection(id: string) {
    setOrder((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  }

  function moveSection(index: number, delta: number) {
    const next = [...order];
    const target = index + delta;
    if (target < 0 || target >= next.length) return;
    [next[index], next[target]] = [next[target], next[index]];
    setOrder(next);
  }

  async function publishLayout() {
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "publishHomeLayout");
      const res: any = await fn({ sectionOrder: order });
      p.notify(`Published Home Layout version ${res.data.versionId}`);
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Failed to publish home layout");
    } finally {
      setBusy(false);
    }
  }

  async function rollbackLayout(versionId: string) {
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "rollbackPublishedConfig");
      await fn({ configType: "home_layout", versionId });
      p.notify(`Rolled back Home Layout to ${versionId}`);
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Rollback failed");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="grid-2">
      <div className="card">
        <h3>Home Layout Builder (Safe Allowlisted Ordering)</h3>
        <p className="metric-label">
          Reorder or toggle allowlisted student Home sections. Changes publish atomically via <code>publishHomeLayout</code> into <code>home_layouts</code> and <code>app_config/public_settings</code>.
        </p>
        <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
          {order.map((id, idx) => {
            const def = ALL_HOME_SECTIONS.find((s) => s.id === id);
            return (
              <div key={id} className="row-actions" style={{ justifyContent: "space-between", padding: "6px 10px", border: "1px solid var(--border)", borderRadius: 8 }}>
                <span><strong>{idx + 1}.</strong> {def?.label || id} <code className="mono">({id})</code></span>
                <div className="row-actions">
                  <button className="btn" disabled={idx === 0} onClick={() => moveSection(idx, -1)}>Up</button>
                  <button className="btn" disabled={idx === order.length - 1} onClick={() => moveSection(idx, 1)}>Down</button>
                  <button className="btn btn-danger" onClick={() => toggleSection(id)}>Hide</button>
                </div>
              </div>
            );
          })}
        </div>
        <div style={{ marginTop: 12 }}>
          <button className="btn btn-primary" disabled={busy || order.length === 0} onClick={publishLayout}>
            {busy ? "Publishing..." : "Publish Home Layout"}
          </button>
        </div>
      </div>

      <div className="card">
        <h3>Mobile Preview & Version History ({p.homeLayouts.length})</h3>
        <div style={{ border: "2px solid var(--border)", borderRadius: 16, padding: 12, marginBottom: 14, maxWidth: 300 }}>
          <div className="metric-label" style={{ marginBottom: 6 }}>Student Home Wireframe</div>
          {order.map((id) => {
            const def = ALL_HOME_SECTIONS.find((s) => s.id === id);
            return (
              <div key={id} style={{ padding: "5px 8px", marginBottom: 4, borderRadius: 6, background: "rgba(99, 102, 241, 0.12)", fontSize: 12 }}>
                {def?.label || id}
              </div>
            );
          })}
        </div>
        <div className="row-actions" style={{ flexWrap: "wrap", gap: 8, marginBottom: 14 }}>
          {ALL_HOME_SECTIONS.filter((s) => !order.includes(s.id)).map((s) => (
            <button key={s.id} className="btn" onClick={() => toggleSection(s.id)}>
              + Enable {s.label}
            </button>
          ))}
        </div>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Version ID</th><th>Sections</th><th>Status</th><th>Action</th></tr></thead>
            <tbody>
              {p.homeLayouts.slice(0, 10).map((l) => (
                <tr key={l.id}>
                  <td className="mono">{l.id.slice(0, 10)}</td>
                  <td>{Array.isArray(l.sectionOrder) ? l.sectionOrder.length : 0} blocks</td>
                  <td><span className="pill ok">{l.status || "published"}</span></td>
                  <td>
                    <button className="btn" disabled={busy} onClick={() => rollbackLayout(l.id)}>Rollback</button>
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

export function ThemeBuilderSection({ p }: { p: AdminSharedProps }) {
  const [defaultTheme, setDefaultTheme] = useState(p.publicConfig.defaultTheme || "midnight_navy");
  const [enabledThemes, setEnabledThemes] = useState<string[]>(
    Array.isArray(p.publicConfig.enabledThemes) && p.publicConfig.enabledThemes.length
      ? p.publicConfig.enabledThemes
      : ALL_THEMES.map((t) => t.id)
  );
  const [accentPreset, setAccentPreset] = useState(p.publicConfig.accentPreset || "default");
  const [sliderEnabled, setSliderEnabled] = useState(p.publicConfig.sliderEnabled !== false);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    setDefaultTheme(p.publicConfig.defaultTheme || "midnight_navy");
    if (Array.isArray(p.publicConfig.enabledThemes) && p.publicConfig.enabledThemes.length) {
      setEnabledThemes(p.publicConfig.enabledThemes);
    }
    setAccentPreset(p.publicConfig.accentPreset || "default");
    setSliderEnabled(p.publicConfig.sliderEnabled !== false);
  }, [p.publicConfig]);

  function toggleTheme(id: string) {
    setEnabledThemes((prev) =>
      prev.includes(id) ? (prev.length > 1 ? prev.filter((x) => x !== id) : prev) : [...prev, id]
    );
  }

  async function saveTheme(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "publishThemeConfig");
      await fn({ defaultTheme, enabledThemes, accentPreset });
      await setDoc(
        doc(db, "app_config", "public_settings"),
        { sliderEnabled, updatedAt: serverTimestamp() },
        { merge: true }
      );
      p.notify("Theme & UI Builder configuration published");
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Theme publish failed");
    } finally {
      setBusy(false);
    }
  }

  async function rollbackTheme(versionId: string) {
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "rollbackPublishedConfig");
      await fn({ configType: "theme_config", versionId });
      p.notify(`Rolled back theme to ${versionId}`);
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Theme rollback failed");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="grid-2">
      <div className="card">
        <h3>Theme Manager & UI Builder ({p.themeConfigs.length} published versions)</h3>
        <form onSubmit={saveTheme} className="form-grid">
          <div>
            <label className="field-label">Default App Theme</label>
            <select className="select" value={defaultTheme} onChange={(e) => setDefaultTheme(e.target.value)}>
              {ALL_THEMES.map((t) => (
                <option key={t.id} value={t.id}>{t.label}</option>
              ))}
            </select>
          </div>
          <div>
            <label className="field-label">Accent Preset</label>
              <select className="select" value={accentPreset} onChange={(e) => setAccentPreset(e.target.value)}>
                <option value="default">Default Theme Accent</option>
                <option value="amber_gold">Amber Gold</option>
                <option value="sky_cyan">Sky Cyan</option>
                <option value="coral_rose">Coral Rose</option>
                <option value="emerald_mint">Emerald Mint</option>
              </select>
          </div>
          <div>
            <label className="field-label">Enabled Student Themes</label>
            <div className="row-actions" style={{ flexWrap: "wrap", gap: 10 }}>
              {ALL_THEMES.map((t) => (
                <label key={t.id}>
                  <input
                    type="checkbox"
                    checked={enabledThemes.includes(t.id)}
                    onChange={() => toggleTheme(t.id)}
                  />{" "}
                  {t.label}
                </label>
              ))}
            </div>
          </div>
          <div style={{ display: "flex", alignItems: "center" }}>
            <label><input type="checkbox" checked={sliderEnabled} onChange={(e) => setSliderEnabled(e.target.checked)} /> Enable Home Banner Slider</label>
          </div>
          <div>
            <button className="btn btn-primary" disabled={busy} type="submit">
              {busy ? "Publishing..." : "Publish Theme Config"}
            </button>
          </div>
        </form>
      </div>

      <div className="card">
        <h3>Published Theme Versions & Rollback</h3>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Version</th><th>Default</th><th>Accent</th><th>Action</th></tr></thead>
            <tbody>
              {p.themeConfigs.slice(0, 10).map((t) => (
                <tr key={t.id}>
                  <td className="mono">{t.id.slice(0, 10)}</td>
                  <td>{t.defaultTheme}</td>
                  <td>{t.accentPreset}</td>
                  <td>
                    <button className="btn" disabled={busy} onClick={() => rollbackTheme(t.id)}>Rollback</button>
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

export function NavigationBuilderSection({ p }: { p: AdminSharedProps }) {
  const [showWalletShortcut, setShowWalletShortcut] = useState(
    p.publicConfig.showWalletShortcut === true || p.publicConfig.rewardsEnabled === true
  );
  const [showLeaderboardShortcut, setShowLeaderboardShortcut] = useState(
    p.publicConfig.showLeaderboardShortcut !== false
  );
  const [rewardsEnabled, setRewardsEnabled] = useState(p.publicConfig.rewardsEnabled === true);
  const [learningPointsEnabled, setLearningPointsEnabled] = useState(p.publicConfig.learningPointsEnabled === true);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    setShowWalletShortcut(p.publicConfig.showWalletShortcut === true || p.publicConfig.rewardsEnabled === true);
    setShowLeaderboardShortcut(p.publicConfig.showLeaderboardShortcut !== false);
    setRewardsEnabled(p.publicConfig.rewardsEnabled === true);
    setLearningPointsEnabled(p.publicConfig.learningPointsEnabled === true);
  }, [p.publicConfig]);

  async function saveNav() {
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "publishNavigationConfig");
      await fn({ showWalletShortcut, showLeaderboardShortcut });
      await setDoc(
        doc(db, "app_config", "public_settings"),
        { rewardsEnabled, learningPointsEnabled, updatedAt: serverTimestamp() },
        { merge: true }
      );
      p.notify("Navigation visibility & shortcuts published");
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Failed to publish navigation config");
    } finally {
      setBusy(false);
    }
  }

  async function rollbackNav(versionId: string) {
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "rollbackPublishedConfig");
      await fn({ configType: "navigation_config", versionId });
      p.notify(`Rolled back navigation config to ${versionId}`);
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Navigation rollback failed");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="grid-2">
      <div className="card">
        <h3>Navigation Builder ({p.navConfigs.length} published versions)</h3>
        <p className="metric-label">Primary Student Tabs: Home, Explore, Results, Notifications, Profile.</p>
        <div className="form-grid" style={{ gap: 10 }}>
          <label><input type="checkbox" checked={showWalletShortcut} onChange={(e) => setShowWalletShortcut(e.target.checked)} /> Show Rewards / Learning Points Entry in Home & Profile</label>
          <label><input type="checkbox" checked={showLeaderboardShortcut} onChange={(e) => setShowLeaderboardShortcut(e.target.checked)} /> Show Leaderboard Shortcut in Home & Results</label>
          <label><input type="checkbox" checked={rewardsEnabled} onChange={(e) => setRewardsEnabled(e.target.checked)} /> Enable Non-Cash Rewards Module</label>
          <label><input type="checkbox" checked={learningPointsEnabled} onChange={(e) => setLearningPointsEnabled(e.target.checked)} /> Enable Learning Points Balance</label>
        </div>
        <div style={{ marginTop: 12 }}>
          <button className="btn btn-primary" disabled={busy} onClick={saveNav}>
            {busy ? "Publishing..." : "Publish Navigation Config"}
          </button>
        </div>
      </div>

      <div className="card">
        <h3>Published Navigation Versions & Rollback</h3>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Version</th><th>Wallet</th><th>Leaderboard</th><th>Action</th></tr></thead>
            <tbody>
              {p.navConfigs.slice(0, 10).map((n) => (
                <tr key={n.id}>
                  <td className="mono">{n.id.slice(0, 10)}</td>
                  <td>{String(n.showWalletShortcut)}</td>
                  <td>{String(n.showLeaderboardShortcut)}</td>
                  <td>
                    <button className="btn" disabled={busy} onClick={() => rollbackNav(n.id)}>Rollback</button>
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

export function DiagnosticsSection({ p }: { p: AdminSharedProps }) {
  const [liveCfg, setLiveCfg] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function fetchServerConfig() {
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "getPublicAppConfig");
      const res: any = await fn({});
      setLiveCfg(JSON.stringify(res.data?.config || {}, null, 2));
      p.notify("Fetched live server config");
    } catch (err: any) {
      p.notify(err?.message || "Diagnostics check failed");
    } finally {
      setBusy(false);
    }
  }

  const counts = [
    ["users", p.users.length],
    ["subjects", p.subjects.length],
    ["categories", p.categories.length],
    ["question_banks", p.banks.length],
    ["questions", p.questions.length],
    ["quiz_sheets", p.sheets.length],
    ["pack_unlocks", p.packUnlocks.length],
    ["educational_benefits", p.benefits.length],
    ["learning_points_ledger", p.pointsLedger.length],
    ["quiz_sessions", p.sessions.length],
    ["quiz_results", p.results.length],
    ["support_tickets", p.tickets.length],
    ["gemini_generation_jobs", p.aiJobs.length],
    ["admin_audit_logs", p.auditLogs.length],
  ];

  return (
    <div className="grid-2">
      <div className="card">
        <h3>Firebase & Cloud Functions Diagnostics</h3>
        <p className="metric-label">
          Project: <code>golden-ripsaw-449503-c9</code> • Named Firestore DB:{" "}
          <code>ai-studio-android-onlinequ-eef2f770-c77b-4b4f-a3ca-2813879b3374</code> • Region: <code>asia-southeast1</code>
        </p>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Collection</th><th>Loaded Docs</th></tr></thead>
            <tbody>
              {counts.map(([name, cnt]) => (
                <tr key={String(name)}>
                  <td className="mono">{name}</td>
                  <td>{cnt}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
      <div className="card">
        <h3>Live Callable Health Check (<code>getPublicAppConfig</code>)</h3>
        <button className="btn btn-primary" disabled={busy} onClick={fetchServerConfig}>
          {busy ? "Calling Cloud Function..." : "Ping getPublicAppConfig"}
        </button>
        {liveCfg && (
          <pre className="mono" style={{ overflowX: "auto", marginTop: 12 }}>{liveCfg}</pre>
        )}
      </div>
    </div>
  );
}

export function AppConfigSection({ p }: { p: AdminSharedProps }) {
  return (
    <div className="card">
      <h3>Remote Public App Configuration (<code>app_config/public_settings</code>)</h3>
      <pre className="mono" style={{ overflowX: "auto" }}>{JSON.stringify(p.publicConfig, null, 2)}</pre>
    </div>
  );
}

export function SecurityCenterSection() {
  return (
    <div className="card">
      <h3>Security Center & Zero-Trust Posture</h3>
      <ul>
        <li><span className="pill ok">Active</span> Answer keys isolated in <code>questions</code> & <code>quiz_session_keys</code> (student read denied).</li>
        <li><span className="pill ok">Active</span> Google Sign-In via Android Jetpack Credential Manager enforced.</li>
        <li><span className="pill ok">Active</span> Role escalation guarded by verified email bootstrap + <code>roles/&#123;uid&#125;</code> + custom claims.</li>
        <li><span className="pill ok">Active</span> Firebase App Check initialized in Android & API secrets strictly server-side.</li>
        <li><span className="pill ok">Active</span> Atomic Wallet transactions, PIN-protected withdrawals, and duplicate TrxID prevention enforced server-side.</li>
      </ul>
    </div>
  );
}

export function AuditLogsSection({ p }: { p: AdminSharedProps }) {
  return (
    <div className="card">
      <h3>Immutable Admin Audit Logs ({p.auditLogs.length})</h3>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Action</th><th>Actor</th><th>Target</th><th>Details</th></tr></thead>
          <tbody>
            {p.auditLogs.map((l) => (
              <tr key={l.id}>
                <td><span className="pill warn">{l.action}</span></td>
                <td>{l.actorEmail || l.actorUid}</td>
                <td className="mono">{l.targetType}:{l.targetId}</td>
                <td>{l.details}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function MaintenanceSection({ p }: { p: AdminSharedProps }) {
  const [maintenanceMode, setMaintenanceMode] = useState(p.publicConfig.maintenanceMode === true);
  const [msgEn, setMsgEn] = useState(p.publicConfig.maintenanceMessageEn || "Scheduled academic maintenance in progress.");
  const [msgBn, setMsgBn] = useState(p.publicConfig.maintenanceMessageBn || "নির্ধারিত রক্ষণাবেক্ষণ কাজ চলছে।");

  useEffect(() => {
    setMaintenanceMode(p.publicConfig.maintenanceMode === true);
    setMsgEn(p.publicConfig.maintenanceMessageEn || "Scheduled academic maintenance in progress.");
    setMsgBn(p.publicConfig.maintenanceMessageBn || "নির্ধারিত রক্ষণাবেক্ষণ কাজ চলছে।");
  }, [p.publicConfig]);

  async function save(e: React.FormEvent) {
    e.preventDefault();
    await setDoc(
      doc(db, "app_config", "public_settings"),
      { maintenanceMode, maintenanceMessageEn: msgEn, maintenanceMessageBn: msgBn, updatedAt: serverTimestamp() },
      { merge: true }
    );
    p.notify(`Maintenance mode ${maintenanceMode ? "ON" : "OFF"}`);
    await p.refreshData();
  }

  return (
    <div className="card">
      <h3>Maintenance Mode</h3>
      <form onSubmit={save} className="form-grid">
        <label><input type="checkbox" checked={maintenanceMode} onChange={(e) => setMaintenanceMode(e.target.checked)} /> Enable Maintenance Banner</label>
        <input className="input" placeholder="Message (EN)" value={msgEn} onChange={(e) => setMsgEn(e.target.value)} />
        <input className="input" placeholder="Message (BN)" value={msgBn} onChange={(e) => setMsgBn(e.target.value)} />
        <button className="btn btn-primary" type="submit">Update Maintenance State</button>
      </form>
    </div>
  );
}

export function LegalPagesSection({ p }: { p: AdminSharedProps }) {
  const [termsEn, setTermsEn] = useState(p.publicConfig.termsEn || "");
  const [privacyEn, setPrivacyEn] = useState(p.publicConfig.privacyEn || "");
  const [faqEn, setFaqEn] = useState(p.publicConfig.faqEn || "");

  async function save(e: React.FormEvent) {
    e.preventDefault();
    await setDoc(
      doc(db, "app_config", "public_settings"),
      { termsEn, privacyEn, faqEn, updatedAt: serverTimestamp() },
      { merge: true }
    );
    p.notify("Legal & FAQ content updated");
    await p.refreshData();
  }

  return (
    <div className="card">
      <h3>Legal & Content Pages (Terms / Privacy / FAQ)</h3>
      <form onSubmit={save}>
        <label className="field-label">Terms & Non-Wagering Policy</label>
        <textarea className="textarea" value={termsEn} onChange={(e) => setTermsEn(e.target.value)} />
        <label className="field-label" style={{ marginTop: 10 }}>Privacy & Data Export Policy</label>
        <textarea className="textarea" value={privacyEn} onChange={(e) => setPrivacyEn(e.target.value)} />
        <label className="field-label" style={{ marginTop: 10 }}>FAQ</label>
        <textarea className="textarea" value={faqEn} onChange={(e) => setFaqEn(e.target.value)} />
        <button className="btn btn-primary" style={{ marginTop: 10 }} type="submit">Save Pages</button>
      </form>
    </div>
  );
}

export function BrandingAndFlagsSection({ p }: { p: AdminSharedProps }) {
  const b = p.brandingConfig || {};
  const f = p.featureFlagsConfig || {};

  const [brandName, setBrandName] = useState(b.brandName || "Online Quiz");
  const [organizationName, setOrganizationName] = useState(b.organizationName || "Online Quiz Academy");
  const [ownerName, setOwnerName] = useState(b.ownerName || "");
  const [contactEmail, setContactEmail] = useState(b.contactEmail || "");
  const [contactPhone, setContactPhone] = useState(b.contactPhone || "");
  const [websiteUrl, setWebsiteUrl] = useState(b.websiteUrl || "");
  const [reportHeader, setReportHeader] = useState(b.reportHeader || "Official Examination Performance Report");
  const [reportFooter, setReportFooter] = useState(b.reportFooter || "Verified by Online Quiz System");

  const [requirePhoneOnRegister, setRequirePhoneOnRegister] = useState(f.requirePhoneOnRegister === true);
  const [manualPaymentEnabled, setManualPaymentEnabled] = useState(f.manualPaymentEnabled !== false);
  const [autoPaymentEnabled, setAutoPaymentEnabled] = useState(f.autoPaymentEnabled !== false);
  const [savedQuestionsEnabled, setSavedQuestionsEnabled] = useState(f.savedQuestionsEnabled !== false);
  const [achievementsEnabled, setAchievementsEnabled] = useState(f.achievementsEnabled !== false);
  const [minVersionCode, setMinVersionCode] = useState(Number(f.minVersionCode ?? 1));
  const [latestVersionCode, setLatestVersionCode] = useState(Number(f.latestVersionCode ?? 1));
  const [forceUpdate, setForceUpdate] = useState(f.forceUpdate === true);
  const [updateUrl, setUpdateUrl] = useState(f.updateUrl || "");
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    const nb = p.brandingConfig || {};
    setBrandName(nb.brandName || "Online Quiz");
    setOrganizationName(nb.organizationName || "Online Quiz Academy");
    setOwnerName(nb.ownerName || "");
    setContactEmail(nb.contactEmail || "");
    setContactPhone(nb.contactPhone || "");
    setWebsiteUrl(nb.websiteUrl || "");
    setReportHeader(nb.reportHeader || "Official Examination Performance Report");
    setReportFooter(nb.reportFooter || "Verified by Online Quiz System");
  }, [p.brandingConfig]);

  useEffect(() => {
    const nf = p.featureFlagsConfig || {};
    setRequirePhoneOnRegister(nf.requirePhoneOnRegister === true);
    setManualPaymentEnabled(nf.manualPaymentEnabled !== false);
    setAutoPaymentEnabled(nf.autoPaymentEnabled !== false);
    setSavedQuestionsEnabled(nf.savedQuestionsEnabled !== false);
    setAchievementsEnabled(nf.achievementsEnabled !== false);
    setMinVersionCode(Number(nf.minVersionCode ?? 1));
    setLatestVersionCode(Number(nf.latestVersionCode ?? 1));
    setForceUpdate(nf.forceUpdate === true);
    setUpdateUrl(nf.updateUrl || "");
  }, [p.featureFlagsConfig]);

  async function saveBranding(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "saveBrandingConfig");
      await fn({
        ...b,
        brandName: brandName.trim(),
        organizationName: organizationName.trim(),
        ownerName: ownerName.trim(),
        contactEmail: contactEmail.trim(),
        contactPhone: contactPhone.trim(),
        websiteUrl: websiteUrl.trim(),
        reportHeader: reportHeader.trim(),
        reportFooter: reportFooter.trim(),
      });
      p.notify("Branding & Contact saved");
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Failed to save branding");
    } finally {
      setBusy(false);
    }
  }

  async function saveFlags(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    try {
      const fn = httpsCallable(functions, "saveFeatureFlagsConfig");
      await fn({
        ...f,
        requirePhoneOnRegister,
        manualPaymentEnabled,
        autoPaymentEnabled,
        savedQuestionsEnabled,
        achievementsEnabled,
        minVersionCode: Number(minVersionCode) || 1,
        latestVersionCode: Number(latestVersionCode) || 1,
        forceUpdate,
        updateUrl: updateUrl.trim(),
      });
      p.notify("Feature flags & version policy saved");
      await p.refreshData();
    } catch (err: any) {
      p.notify(err?.message || "Failed to save feature flags");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="grid-2">
      <div className="card">
        <h3>Branding & Contact Identity (app_config/branding)</h3>
        <form onSubmit={saveBranding} className="form-grid">
          <input className="input" placeholder="Brand Name" value={brandName} onChange={(e) => setBrandName(e.target.value)} />
          <input className="input" placeholder="Organization Name" value={organizationName} onChange={(e) => setOrganizationName(e.target.value)} />
          <input className="input" placeholder="Owner / Instructor" value={ownerName} onChange={(e) => setOwnerName(e.target.value)} />
          <input className="input" placeholder="Contact Email" value={contactEmail} onChange={(e) => setContactEmail(e.target.value)} />
          <input className="input" placeholder="Contact Phone" value={contactPhone} onChange={(e) => setContactPhone(e.target.value)} />
          <input className="input" placeholder="Website URL" value={websiteUrl} onChange={(e) => setWebsiteUrl(e.target.value)} />
          <input className="input" placeholder="Report Header" value={reportHeader} onChange={(e) => setReportHeader(e.target.value)} />
          <input className="input" placeholder="Report Footer" value={reportFooter} onChange={(e) => setReportFooter(e.target.value)} />
          <button className="btn btn-primary" disabled={busy} type="submit">Save Branding</button>
        </form>
      </div>
      <div className="card">
        <h3>Feature Flags & Version Gate (app_config/feature_flags)</h3>
        <form onSubmit={saveFlags} className="form-grid">
          <label><input type="checkbox" checked={requirePhoneOnRegister} onChange={(e) => setRequirePhoneOnRegister(e.target.checked)} /> Require Phone on Register</label>
          <label><input type="checkbox" checked={manualPaymentEnabled} onChange={(e) => setManualPaymentEnabled(e.target.checked)} /> Enable Manual Payments</label>
          <label><input type="checkbox" checked={autoPaymentEnabled} onChange={(e) => setAutoPaymentEnabled(e.target.checked)} /> Enable Auto Payments</label>
          <label><input type="checkbox" checked={savedQuestionsEnabled} onChange={(e) => setSavedQuestionsEnabled(e.target.checked)} /> Enable Saved Questions</label>
          <label><input type="checkbox" checked={achievementsEnabled} onChange={(e) => setAchievementsEnabled(e.target.checked)} /> Enable Achievements</label>
          <label><input type="checkbox" checked={forceUpdate} onChange={(e) => setForceUpdate(e.target.checked)} /> Force Update Below Min Version</label>
          <input className="input" type="number" placeholder="Min Version Code" value={minVersionCode} onChange={(e) => setMinVersionCode(Number(e.target.value))} />
          <input className="input" type="number" placeholder="Latest Version Code" value={latestVersionCode} onChange={(e) => setLatestVersionCode(Number(e.target.value))} />
          <input className="input" placeholder="Update URL" value={updateUrl} onChange={(e) => setUpdateUrl(e.target.value)} />
          <button className="btn btn-primary" disabled={busy} type="submit">Save Feature Flags</button>
        </form>
      </div>
    </div>
  );
}
