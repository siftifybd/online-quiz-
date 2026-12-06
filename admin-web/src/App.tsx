import React, { useCallback, useEffect, useState } from "react";
import { onAuthStateChanged, signInWithPopup, signOut, User } from "firebase/auth";
import { collection, doc, getDoc, getDocs, limit, query } from "firebase/firestore";
import { Menu, PanelLeftClose, PanelLeftOpen, RefreshCw } from "lucide-react";
import {
  auth,
  BOOTSTRAP_SUPER_ADMIN_EMAIL,
  db,
  googleProvider,
  listenForegroundWebPush,
} from "./firebase";
import { ADMIN_NAV_ITEMS, Lang, UI_TEXT } from "./i18n";
import {
  AdminProfileSection,
  AdminSharedProps,
  EmailVerificationMonitorSection,
  OverviewSection,
  RolesSection,
  UsersSection,
} from "./components/OverviewAndUsers";
import {
  AiGeneratorSection,
  AiReviewQueueSection,
  CategoriesSection,
  ManualQuestionBuilderSection,
  QuestionBankSection,
  QuizSheetsSection,
  RandomizationRulesSection,
  SubjectsSection,
} from "./components/ContentAndQuizSections";
import {
  AnalyticsSection,
  BannersSection,
  CouponsSection,
  LeaderboardSection,
  LiveMonitorSection,
  LookupAndModerationSection,
  NotificationsSection,
  RegradingSection,
  ResultsAndRegradeSection,
  RewardsSection,
  SessionsSection,
  SupportSection,
} from "./components/OperationsAndCommsSections";
import {
  AppConfigSection,
  AuditLogsSection,
  BrandingAndFlagsSection,
  DiagnosticsSection,
  HomeLayoutBuilderSection,
  IntegrationsSection,
  LegalPagesSection,
  MaintenanceSection,
  NavigationBuilderSection,
  SecurityCenterSection,
  ThemeBuilderSection,
} from "./components/SystemAndIntegrationsSections";
import { WalletFinanceSection } from "./components/WalletFinanceSection";

const STAFF_ROLES = new Set([
  "super_admin",
  "admin",
  "quiz_editor",
  "support_agent",
  "moderator",
  "finance_viewer",
]);

export default function App() {
  const [user, setUser] = useState<User | null>(null);
  const [authReady, setAuthReady] = useState(false);
  const [actorRole, setActorRole] = useState<string>("user");
  const [roleChecked, setRoleChecked] = useState(false);

  const [lang, setLang] = useState<Lang>("en");
  const [theme, setTheme] = useState("midnight_navy");
  const [activeSection, setActiveSection] = useState("overview");
  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [toast, setToast] = useState<string | null>(null);

  const [users, setUsers] = useState<Record<string, any>[]>([]);
  const [roles, setRoles] = useState<Record<string, any>[]>([]);
  const [subjects, setSubjects] = useState<Record<string, any>[]>([]);
  const [categories, setCategories] = useState<Record<string, any>[]>([]);
  const [banks, setBanks] = useState<Record<string, any>[]>([]);
  const [questions, setQuestions] = useState<Record<string, any>[]>([]);
  const [sheets, setSheets] = useState<Record<string, any>[]>([]);
  const [packUnlocks, setPackUnlocks] = useState<Record<string, any>[]>([]);
  const [sessions, setSessions] = useState<Record<string, any>[]>([]);
  const [results, setResults] = useState<Record<string, any>[]>([]);
  const [tickets, setTickets] = useState<Record<string, any>[]>([]);
  const [banners, setBanners] = useState<Record<string, any>[]>([]);
  const [coupons, setCoupons] = useState<Record<string, any>[]>([]);
  const [benefits, setBenefits] = useState<Record<string, any>[]>([]);
  const [pointsAccounts, setPointsAccounts] = useState<Record<string, any>[]>([]);
  const [pointsLedger, setPointsLedger] = useState<Record<string, any>[]>([]);
  const [aiJobs, setAiJobs] = useState<Record<string, any>[]>([]);
  const [notifications, setNotifications] = useState<Record<string, any>[]>([]);
  const [fcmInstallations, setFcmInstallations] = useState<Record<string, any>[]>([]);
  const [pushConfig, setPushConfig] = useState<Record<string, any>>({});
  const [reports, setReports] = useState<Record<string, any>[]>([]);
  const [auditLogs, setAuditLogs] = useState<Record<string, any>[]>([]);
  const [integrations, setIntegrations] = useState<Record<string, any>[]>([]);
  const [homeLayouts, setHomeLayouts] = useState<Record<string, any>[]>([]);
  const [navConfigs, setNavConfigs] = useState<Record<string, any>[]>([]);
  const [themeConfigs, setThemeConfigs] = useState<Record<string, any>[]>([]);
  const [publicConfig, setPublicConfig] = useState<Record<string, any>>({});
  const [walletConfig, setWalletConfig] = useState<Record<string, any>>({});
  const [loginSliderSettings, setLoginSliderSettings] = useState<Record<string, any>>({});
  const [depositRequests, setDepositRequests] = useState<Record<string, any>[]>([]);
  const [withdrawalRequests, setWithdrawalRequests] = useState<Record<string, any>[]>([]);
  const [autoPaymentRecords, setAutoPaymentRecords] = useState<Record<string, any>[]>([]);
  const [systemBackups, setSystemBackups] = useState<Record<string, any>[]>([]);
  const [brandingConfig, setBrandingConfig] = useState<Record<string, any>>({});
  const [featureFlagsConfig, setFeatureFlagsConfig] = useState<Record<string, any>>({});
  const [loadErrors, setLoadErrors] = useState<string[]>([]);

  useEffect(() => {
    document.documentElement.setAttribute("data-theme", theme);
  }, [theme]);

  const notify = useCallback((msg: string) => {
    setToast(msg);
    setTimeout(() => setToast(null), 4000);
  }, []);

  const loadAll = useCallback(async () => {
    const errors: string[] = [];
    const safeFetch = async (col: string) => {
      try {
        const snap = await getDocs(query(collection(db, col), limit(200)));
        return snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      } catch (err: any) {
        errors.push(`${col}: ${err?.message || "read failed"}`);
        return [];
      }
    };
    const safeFetchDoc = async (path: string) => {
      try {
        const [colName, docId] = path.split("/");
        return await getDoc(doc(db, colName, docId));
      } catch (err: any) {
        errors.push(`${path}: ${err?.message || "read failed"}`);
        return null;
      }
    };
    const [
      u, r, s, cat, b, q, sh, pu, se, re, t, bn, c, eb, lpa, lpl, aj, n, fcmInst, rp, al, ig, hl, nc, tc, dep, wd, ap, sb, cfgSnap, walletSnap, pushCfgSnap, loginSliderSnap, brandingSnap, flagsSnap,
    ] = await Promise.all([
      safeFetch("users"),
      safeFetch("roles"),
      safeFetch("subjects"),
      safeFetch("categories"),
      safeFetch("question_banks"),
      safeFetch("questions"),
      safeFetch("quiz_sheets"),
      safeFetch("pack_unlocks"),
      safeFetch("quiz_sessions"),
      safeFetch("quiz_results"),
      safeFetch("support_tickets"),
      safeFetch("banners"),
      safeFetch("coupons"),
      safeFetch("educational_benefits"),
      safeFetch("learning_points_accounts"),
      safeFetch("learning_points_ledger"),
      safeFetch("gemini_generation_jobs"),
      safeFetch("notifications"),
      safeFetch("fcm_installations"),
      safeFetch("question_reports"),
      safeFetch("admin_audit_logs"),
      safeFetch("integration_status"),
      safeFetch("home_layouts"),
      safeFetch("navigation_configs"),
      safeFetch("theme_configs"),
      safeFetch("deposit_requests"),
      safeFetch("withdrawal_requests"),
      safeFetch("auto_payment_records"),
      safeFetch("system_backups"),
      safeFetchDoc("app_config/public_settings"),
      safeFetchDoc("app_config/wallet_settings"),
      safeFetchDoc("app_config/push_settings"),
      safeFetchDoc("app_config/login_slider_settings"),
      safeFetchDoc("app_config/branding"),
      safeFetchDoc("app_config/feature_flags"),
    ]);
    setUsers(u);
    setRoles(r);
    setSubjects(s);
    setCategories(cat);
    setBanks(b);
    setQuestions(q);
    setSheets(sh);
    setPackUnlocks(pu);
    setSessions(se);
    setResults(re);
    setTickets(t);
    setBanners(bn);
    setCoupons(c);
    setBenefits(eb);
    setPointsAccounts(lpa);
    setPointsLedger(lpl);
    setAiJobs(aj);
    setNotifications(n);
    setFcmInstallations(fcmInst);
    setReports(rp);
    setAuditLogs(al);
    setIntegrations(ig);
    setHomeLayouts(hl);
    setNavConfigs(nc);
    setThemeConfigs(tc);
    setDepositRequests(dep);
    setWithdrawalRequests(wd);
    setAutoPaymentRecords(ap);
    setSystemBackups(sb);
    setPublicConfig(cfgSnap && cfgSnap.exists() ? cfgSnap.data() : {});
    setWalletConfig(walletSnap && walletSnap.exists() ? walletSnap.data() : {});
    setPushConfig(pushCfgSnap && pushCfgSnap.exists() ? pushCfgSnap.data() : {});
    setLoginSliderSettings(loginSliderSnap && loginSliderSnap.exists() ? loginSliderSnap.data() : {});
    setBrandingConfig(brandingSnap && brandingSnap.exists() ? brandingSnap.data() : {});
    setFeatureFlagsConfig(flagsSnap && flagsSnap.exists() ? flagsSnap.data() : {});
    setLoadErrors(errors);
  }, []);

  useEffect(() => {
    if (!user || !STAFF_ROLES.has(actorRole)) return;
    let unsubscribe: (() => void) | undefined;
    listenForegroundWebPush((title, body) => {
      notify(`${title}${body ? `: ${body}` : ""}`);
      loadAll();
    }).then((unsub) => {
      unsubscribe = unsub;
    });
    return () => {
      if (unsubscribe) unsubscribe();
    };
  }, [user, actorRole, notify, loadAll]);

  useEffect(() => {
    return onAuthStateChanged(auth, async (u) => {
      setUser(u);
      setAuthReady(true);
      setRoleChecked(false);
      if (!u) {
        setActorRole("user");
        setRoleChecked(true);
        return;
      }
      if (u.email === BOOTSTRAP_SUPER_ADMIN_EMAIL && u.emailVerified) {
        setActorRole("super_admin");
        setRoleChecked(true);
        await loadAll();
        return;
      }
      const roleSnap = await getDoc(doc(db, "roles", u.uid)).catch(() => null);
      if (roleSnap && roleSnap.exists() && roleSnap.data().active === true) {
        const r = String(roleSnap.data().role || "user");
        setActorRole(r);
        setRoleChecked(true);
        if (STAFF_ROLES.has(r)) await loadAll();
        return;
      }
      const adminSnap = await getDoc(doc(db, "admins", u.uid)).catch(() => null);
      if (adminSnap && adminSnap.exists()) {
        setActorRole("admin");
        setRoleChecked(true);
        await loadAll();
        return;
      }
      setActorRole("user");
      setRoleChecked(true);
    });
  }, [loadAll]);

  const t = UI_TEXT[lang];

  if (!authReady || (user && !roleChecked)) {
    return <div className="content-area">{t.loading}</div>;
  }

  if (!user) {
    return (
      <div className="content-area" style={{ maxWidth: 480, marginTop: 80 }}>
        <div className="card">
          <h2>{t.brand} — {t.consoleTitle}</h2>
          <p className="metric-label">
            Firebase Project <code>golden-ripsaw-449503-c9</code> • Named Firestore RBAC
          </p>
          <button
            className="btn btn-primary"
            onClick={() => signInWithPopup(auth, googleProvider).catch((e) => notify(e.message))}
          >
            {t.signInGoogle}
          </button>
        </div>
      </div>
    );
  }

  if (!STAFF_ROLES.has(actorRole)) {
    return (
      <div className="content-area" style={{ maxWidth: 520, marginTop: 80 }}>
        <div className="card">
          <h3>{t.unauthorizedTitle}</h3>
          <p className="metric-label">{t.unauthorizedBody}</p>
          <p className="mono">Signed in: {user.email} ({user.uid})</p>
          <button className="btn" onClick={() => signOut(auth)}>{t.signOut}</button>
        </div>
      </div>
    );
  }

  const shared: AdminSharedProps = {
    lang,
    actorUid: user.uid,
    actorEmail: user.email || "",
    actorRole,
    notify,
    refreshData: loadAll,
    users,
    roles,
    subjects,
    categories,
    banks,
    questions,
    sheets,
    packUnlocks,
    sessions,
    results,
    tickets,
    banners,
    coupons,
    benefits,
    pointsAccounts,
    pointsLedger,
    aiJobs,
    notifications,
    fcmInstallations,
    pushConfig,
    reports,
    auditLogs,
    integrations,
    homeLayouts,
    navConfigs,
    themeConfigs,
    publicConfig,
    walletConfig,
    loginSliderSettings,
    onNavigate: setActiveSection,
    depositRequests,
    withdrawalRequests,
    autoPaymentRecords,
    systemBackups,
    brandingConfig,
    featureFlagsConfig,
  };

  const renderSection = () => {
    switch (activeSection) {
      case "overview": return <OverviewSection p={shared} />;
      case "users": return <UsersSection p={shared} />;
      case "roles": return <RolesSection p={shared} />;
      case "email_verification": return <EmailVerificationMonitorSection p={shared} />;
      case "subjects": return <SubjectsSection p={shared} />;
      case "categories": return <CategoriesSection p={shared} />;
      case "question_bank": return <QuestionBankSection p={shared} />;
      case "manual_question": return <ManualQuestionBuilderSection p={shared} />;
      case "ai_generator": return <AiGeneratorSection p={shared} />;
      case "ai_review_queue": return <AiReviewQueueSection p={shared} />;
      case "quiz_sheets": return <QuizSheetsSection p={shared} />;
      case "randomization": return <RandomizationRulesSection p={shared} />;
      case "live_monitor": return <LiveMonitorSection p={shared} />;
      case "quiz_sessions": return <SessionsSection p={shared} />;
      case "results": return <ResultsAndRegradeSection p={shared} />;
      case "regrading": return <RegradingSection p={shared} />;
      case "leaderboard": return <LeaderboardSection p={shared} />;
      case "rewards": return <RewardsSection p={shared} />;
      case "wallet_finance": return <WalletFinanceSection p={shared} />;
      case "coupons": return <CouponsSection p={shared} />;
      case "lookup_moderation": return <LookupAndModerationSection p={shared} />;
      case "banners": return <BannersSection p={shared} />;
      case "home_layout": return <HomeLayoutBuilderSection p={shared} />;
      case "nav_builder": return <NavigationBuilderSection p={shared} />;
      case "theme_builder": return <ThemeBuilderSection p={shared} />;
      case "notifications": return <NotificationsSection p={shared} />;
      case "support": return <SupportSection p={shared} />;
      case "analytics": return <AnalyticsSection p={shared} />;
      case "integrations": return <IntegrationsSection p={shared} />;
      case "diagnostics": return <DiagnosticsSection p={shared} />;
      case "security": return <SecurityCenterSection />;
      case "audit_logs": return <AuditLogsSection p={shared} />;
      case "app_config": return <AppConfigSection p={shared} />;
      case "branding_flags": return <BrandingAndFlagsSection p={shared} />;
      case "legal": return <LegalPagesSection p={shared} />;
      case "maintenance": return <MaintenanceSection p={shared} />;
      case "admin_profile": return <AdminProfileSection p={shared} />;
      default: return <OverviewSection p={shared} />;
    }
  };

  return (
    <div className="admin-shell">
      <aside className={`sidebar ${collapsed ? "collapsed" : ""} ${mobileOpen ? "mobile-open" : ""}`}>
        <div className="sidebar-header">
          {!collapsed && <span className="brand-title">{t.brand}</span>}
          <button className="btn" onClick={() => setCollapsed(!collapsed)} title="Toggle sidebar">
            {collapsed ? <PanelLeftOpen size={16} /> : <PanelLeftClose size={16} />}
          </button>
        </div>
        <div className="nav-scroll">
          {(["core", "content", "ops", "system"] as const).map((grp) => (
            <div key={grp}>
              {!collapsed && <div className="nav-group-label">{grp}</div>}
              {ADMIN_NAV_ITEMS.filter((i) => i.group === grp).map((item) => (
                <button
                  key={item.id}
                  className={`nav-btn ${activeSection === item.id ? "active" : ""}`}
                  onClick={() => {
                    setActiveSection(item.id);
                    setMobileOpen(false);
                  }}
                >
                  <span>{collapsed ? item.labelEn.slice(0, 2).toUpperCase() : lang === "bn" ? item.labelBn : item.labelEn}</span>
                </button>
              ))}
            </div>
          ))}
        </div>
      </aside>

      <div className="main-pane">
        <header className="topbar">
          <div className="row-actions">
            <button className="btn mobile-menu-btn" onClick={() => setMobileOpen(!mobileOpen)}>
              <Menu size={16} />
            </button>
            <strong>
              {lang === "bn"
                ? ADMIN_NAV_ITEMS.find((n) => n.id === activeSection)?.labelBn
                : ADMIN_NAV_ITEMS.find((n) => n.id === activeSection)?.labelEn}
            </strong>
            <span className="pill warn">{actorRole}</span>
          </div>
          <div className="topbar-actions">
            <select className="select" style={{ width: 150 }} value={theme} onChange={(e) => setTheme(e.target.value)}>
              <option value="midnight_navy">Midnight Navy</option>
              <option value="royal_indigo">Royal Indigo</option>
              <option value="emerald_focus">Emerald Focus</option>
              <option value="light_academic">Light Academic</option>
              <option value="sunset_coral">Sunset Coral</option>
              <option value="orange_pink">Orange-Pink Modern</option>
            </select>
            <button className="btn" onClick={() => setLang(lang === "en" ? "bn" : "en")}>
              {lang === "en" ? "বাংলা" : "EN"}
            </button>
            <button className="btn" onClick={() => loadAll().then(() => notify("Refreshed"))}>
              <RefreshCw size={14} /> {t.refresh}
            </button>
            <button className="btn" onClick={() => signOut(auth)}>{t.signOut}</button>
          </div>
        </header>

        <main className="content-area">
          {loadErrors.length > 0 && (
            <div className="card" style={{ borderColor: "#ef4444", marginBottom: 14 }}>
              <div className="row-actions" style={{ justifyContent: "space-between", alignItems: "center" }}>
                <div>
                  <strong style={{ color: "#ef4444" }}>Firestore Sync Errors ({loadErrors.length})</strong>
                  <div className="metric-label mono" style={{ marginTop: 4 }}>
                    {loadErrors.slice(0, 3).join(" | ")}
                  </div>
                </div>
                <button className="btn btn-primary" onClick={() => loadAll()}>
                  Retry Sync
                </button>
              </div>
            </div>
          )}
          {renderSection()}
        </main>
      </div>

      {toast && <div className="toast">{toast}</div>}
    </div>
  );
}
