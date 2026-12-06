export type Lang = "en" | "bn";

export interface NavItemDef {
  id: string;
  group: "core" | "content" | "ops" | "system";
  labelEn: string;
  labelBn: string;
}

export const ADMIN_NAV_ITEMS: NavItemDef[] = [
  // Core (1-4)
  { id: "overview", group: "core", labelEn: "Overview Dashboard", labelBn: "ওভারভিউ ড্যাশবোর্ড" },
  { id: "users", group: "core", labelEn: "User Management", labelBn: "ব্যবহারকারী ব্যবস্থাপনা" },
  { id: "roles", group: "core", labelEn: "Admin & Roles", labelBn: "অ্যাডমিন ও রোল" },
  { id: "email_verification", group: "core", labelEn: "Email Verification Monitor", labelBn: "ইমেইল যাচাইকরণ মনিটর" },

  // Content & Assessment (5-12)
  { id: "subjects", group: "content", labelEn: "Subjects", labelBn: "বিষয়সমূহ" },
  { id: "categories", group: "content", labelEn: "Categories", labelBn: "ক্যাটাগরি" },
  { id: "question_bank", group: "content", labelEn: "Question Bank", labelBn: "প্রশ্ন ব্যাংক" },
  { id: "manual_question", group: "content", labelEn: "Manual Question Builder", labelBn: "ম্যানুয়াল প্রশ্ন তৈরি" },
  { id: "ai_generator", group: "content", labelEn: "Gemini AI Generator", labelBn: "জেমিনি এআই জেনারেটর" },
  { id: "ai_review_queue", group: "content", labelEn: "AI Review Queue", labelBn: "এআই রিভিউ কিউ" },
  { id: "quiz_sheets", group: "content", labelEn: "Quiz Sheets & Packs (৳)", labelBn: "কুইজ শিট ও প্যাক (৳)" },
  { id: "randomization", group: "content", labelEn: "Randomization Rules", labelBn: "র‍্যান্ডমাইজেশন নিয়ম" },

  // Operations & Engagement (13-20)
  { id: "live_monitor", group: "ops", labelEn: "Live Quiz Monitor", labelBn: "লাইভ কুইজ মনিটর" },
  { id: "quiz_sessions", group: "ops", labelEn: "Quiz Sessions", labelBn: "কুইজ সেশন" },
  { id: "results", group: "ops", labelEn: "Results Management", labelBn: "ফলাফল ব্যবস্থাপনা" },
  { id: "regrading", group: "ops", labelEn: "Answer Review & Regrading", labelBn: "উত্তর পর্যালোচনা ও রিগ্রেড" },
  { id: "leaderboard", group: "ops", labelEn: "Leaderboard Config", labelBn: "লিডারবোর্ড কনফিগ" },
  { id: "rewards", group: "ops", labelEn: "Learning Points & Packs", labelBn: "লার্নিং পয়েন্ট ও প্যাক" },
  { id: "wallet_finance", group: "ops", labelEn: "Wallet & Finance (৳)", labelBn: "ওয়ালেট ও ফিন্যান্স (৳)" },
  { id: "coupons", group: "ops", labelEn: "Coupon Management", labelBn: "কুপন ব্যবস্থাপনা" },
  { id: "lookup_moderation", group: "ops", labelEn: "Lookup & Moderation", labelBn: "লুকআপ ও মডারেশন" },
  { id: "banners", group: "ops", labelEn: "Sliders (Home & Auth)", labelBn: "স্লাইডার (হোম ও লগইন)" },

  // UI, Comms & System (21-34)
  { id: "home_layout", group: "system", labelEn: "Home Layout Builder", labelBn: "হোম লেআউট বিল্ডার" },
  { id: "nav_builder", group: "system", labelEn: "Navigation Builder", labelBn: "নেভিগেশন বিল্ডার" },
  { id: "theme_builder", group: "system", labelEn: "Theme Manager", labelBn: "থিম ম্যানেজার" },
  { id: "notifications", group: "system", labelEn: "Notification Centre", labelBn: "নোটিফিকেশন সেন্টার" },
  { id: "support", group: "system", labelEn: "Support Inbox", labelBn: "সাপোর্ট ইনবক্স" },
  { id: "analytics", group: "system", labelEn: "Reports & Analytics", labelBn: "রিপোর্ট ও অ্যানালিটিক্স" },
  { id: "integrations", group: "system", labelEn: "API & Integrations", labelBn: "এপিআই ও ইন্টিগ্রেশন" },
  { id: "diagnostics", group: "system", labelEn: "Firebase Diagnostics", labelBn: "ফায়ারবেস ডায়াগনস্টিকস" },
  { id: "security", group: "system", labelEn: "Security Centre", labelBn: "সিকিউরিটি সেন্টার" },
  { id: "audit_logs", group: "system", labelEn: "Audit Logs", labelBn: "অডিট লগ" },
  { id: "app_config", group: "system", labelEn: "App Configuration", labelBn: "অ্যাপ কনফিগারেশন" },
  { id: "branding_flags", group: "system", labelEn: "Branding & Feature Flags", labelBn: "ব্র্যান্ডিং ও ফিচার ফ্ল্যাগ" },
  { id: "legal", group: "system", labelEn: "Legal / Help Content", labelBn: "আইনগত / সহায়তা তথ্য" },
  { id: "maintenance", group: "system", labelEn: "Maintenance Mode", labelBn: "মেইনটেন্যান্স মোড" },
  { id: "admin_profile", group: "system", labelEn: "Admin Profile / Logout", labelBn: "অ্যাডমিন প্রোফাইল / লগআউট" },
];

export const UI_TEXT = {
  en: {
    brand: "ONLINE QUIZ",
    consoleTitle: "Admin Console",
    signInGoogle: "Sign in with Google",
    signOut: "Sign Out",
    unauthorizedTitle: "Staff Role Required",
    unauthorizedBody:
      "Your signed-in account does not hold an active admin or staff role. Contact a Super Admin to assign permissions.",
    loading: "Loading Firestore workspace...",
    save: "Save Changes",
    create: "Create",
    refresh: "Refresh",
    status: "Status",
    actions: "Actions",
    searchPlaceholder: "Search...",
  },
  bn: {
    brand: "অনলাইন কুইজ",
    consoleTitle: "অ্যাডমিন কনসোল",
    signInGoogle: "গুগল দিয়ে সাইন ইন করুন",
    signOut: "সাইন আউট",
    unauthorizedTitle: "অ্যাডমিন বা স্টাফ রোল প্রয়োজন",
    unauthorizedBody:
      "আপনার অ্যাকাউন্টে সক্রিয় অ্যাডমিন বা স্টাফ রোল নেই। অনুগ্রহ করে সুপার অ্যাডমিনের সাথে যোগাযোগ করুন।",
    loading: "ফায়ারস্টোর ওয়ার্কস্পেস লোড হচ্ছে...",
    save: "সংরক্ষণ করুন",
    create: "তৈরি করুন",
    refresh: "রিফ্রেশ",
    status: "অবস্থা",
    actions: "কার্যক্রম",
    searchPlaceholder: "অনুসন্ধান...",
  },
} as const;
