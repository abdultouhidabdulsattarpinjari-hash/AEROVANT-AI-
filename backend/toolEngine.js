"use strict";

const crypto = require("crypto");

// ZERO hardcoded owner emails in source code!
// Owner identity is configured ONLY via private server-side environment variables:
//   OWNER_EMAIL_ALLOWLIST (exact verified Gmail) and/or OWNER_UID_ALLOWLIST.

const PAID_PLAN_IDS = new Set([
  "one_day",
  "pro_lite",
  "pro",
  "pro_plus",
  "ultra",
  "ultra_pro",
  "advanced",
]);

const ULTRA_STUDIO_PLAN_IDS = new Set(["ultra", "ultra_pro"]);

const PLAN_MONTHLY_CREDITS = Object.freeze({
  one_day: 150,
  pro_lite: 2000,
  pro: 5000,
  pro_plus: 12000,
  ultra: 25000,
  ultra_pro: 50000,
  advanced: 15000,
});

const PLAN_DURATION_MS = Object.freeze({
  one_day: 24 * 60 * 60 * 1000, // Strictly 24 hours non-recurring
  pro_lite: 30 * 24 * 60 * 60 * 1000,
  pro: 30 * 24 * 60 * 60 * 1000,
  pro_plus: 30 * 24 * 60 * 60 * 1000,
  ultra: 30 * 24 * 60 * 60 * 1000,
  ultra_pro: 30 * 24 * 60 * 60 * 1000,
  advanced: 30 * 24 * 60 * 60 * 1000,
});

const THEME_CATALOG = Object.freeze([
  { id: "midnight_pro", name: "Midnight Pro", isPremium: false },
  { id: "royal_violet", name: "Royal Violet", isPremium: true },
  { id: "luxury_gold", name: "Luxury Gold", isPremium: true },
  { id: "platinum_white", name: "Platinum White", isPremium: true },
  { id: "emerald_elite", name: "Emerald Elite", isPremium: true },
  { id: "ocean_glass", name: "Ocean Glass", isPremium: true },
  { id: "rose_neon", name: "Rose Neon", isPremium: true },
  { id: "crimson_shadow", name: "Crimson Shadow", isPremium: true },
  { id: "lavender_dream", name: "Lavender Dream", isPremium: true },
  { id: "holographic_x", name: "Holographic X", isPremium: true },
]);

const THEME_BY_ID = new Map(THEME_CATALOG.map((t) => [t.id, t]));
const VALID_THEME_ID_REGEX = /^[a-z0-9_]{3,64}$/;
const VALID_THEME_MODES = new Set(["auto", "dark", "light", "system"]);
const VALID_UTR_REGEX = /^[A-Z0-9]{10,30}$/;
const STAFF_ROLES = new Set(["OWNER", "ADMIN", "SUPPORT", "CONTENT_MANAGER", "USER"]);
const ASSIGNABLE_STAFF_ROLES = new Set(["ADMIN", "SUPPORT", "CONTENT_MANAGER", "USER"]);
const ACCOUNT_STATUSES = new Set([
  "PENDING",
  "APPROVED",
  "REJECTED",
  "SUSPENDED",
  "MORE_INFORMATION_REQUIRED",
]);

const PROVIDER_ADAPTERS = Object.freeze({
  gemini: { id: "gemini", envKey: "GEMINI_API_KEY", capabilities: ["TEXT", "VISION", "IMAGE", "AUDIO"] },
  openrouter: { id: "openrouter", envKey: "OPENROUTER_API_KEY", capabilities: ["TEXT", "VISION"] },
  kie_ai: { id: "kie_ai", envKey: "KIE_AI_API_KEY", capabilities: ["IMAGE", "VIDEO"] },
  groq: { id: "groq", envKey: "GROQ_API_KEY", capabilities: ["TEXT", "AUDIO"] },
  mistral: { id: "mistral", envKey: "MISTRAL_API_KEY", capabilities: ["TEXT", "VISION"] },
  huggingface: { id: "huggingface", envKey: "HUGGINGFACE_API_TOKEN", capabilities: ["TEXT", "IMAGE", "VIDEO", "AUDIO"] },
  cerebras: { id: "cerebras", envKey: "CEREBRAS_API_KEY", capabilities: ["TEXT"] },
  openai: { id: "openai", envKey: "OPENAI_API_KEY", capabilities: ["TEXT", "VISION", "IMAGE", "AUDIO"] },
  anthropic: { id: "anthropic", envKey: "ANTHROPIC_API_KEY", capabilities: ["TEXT", "VISION"] },
  deepseek: { id: "deepseek", envKey: "DEEPSEEK_API_KEY", capabilities: ["TEXT"] },
});

const ALLOWED_PROVIDERS = new Set([
  ...Object.keys(PROVIDER_ADAPTERS),
  "auto",
]);

const DEFAULT_MODELS = Object.freeze({
  gemini: "gemini-2.5-flash",
  openrouter: "google/gemini-2.0-flash-001",
  groq: "llama-3.3-70b-versatile",
  mistral: "mistral-small-latest",
  cerebras: "llama3.1-70b",
  deepseek: "deepseek-chat",
  openai: "gpt-4o-mini",
  anthropic: "claude-3-5-sonnet-20241022",
  huggingface: "meta-llama/Llama-3.2-3B-Instruct",
  kie_ai: "kie-media-v1",
});

const DEFAULT_TOOL_COSTS = Object.freeze({
  ai_chat: 2,
  code_generator: 5,
  code_debugger: 5,
  essay_writer: 4,
  resume_builder: 6,
  business_plan: 8,
  seo_optimizer: 5,
  youtube_script: 5,
  image_prompt: 3,
  studio_video_editor: 15,
  studio_cinematic_woman_video: 15,
  studio_flux_realistic_image: 10,
  student_math_solver: 3,
  student_notes_maker: 3,
  student_quiz_generator: 4,
});

const OFFICIAL_LAUNCH_2027 = Object.freeze({
  launchYear: 2027,
  publicPlayStoreLaunchDate: "2 December 2027",
  releaseType: "Public Android App Launch (subject to Google Play review & approval)",
});

const TOOL_ID_REGEX = /^[a-zA-Z0-9_-]{1,100}$/;
const MODEL_NAME_REGEX = /^[a-zA-Z0-9._:/-]{2,120}$/;
const MAX_PROMPT_LENGTH = 32000;
const PROVIDER_TIMEOUT_MS = 30000;

class EngineError extends Error {
  constructor(code, message) {
    super(message);
    this.name = "EngineError";
    this.code = code;
  }
}

function parseAllowlist(raw) {
  return new Set(
    String(raw || "")
      .split(",")
      .map((s) => s.trim().toLowerCase())
      .filter(Boolean)
  );
}

/**
 * Private server-side Owner verification.
 * Accepts ONLY:
 * 1) Verified Firebase custom claim (`token.owner === true` or `token.role === "owner"`), OR
 * 2) Exact UID in private `OWNER_UID_ALLOWLIST`, OR
 * 3) Exact email in private `OWNER_EMAIL_ALLOWLIST` with BOTH `email_verified === true`
 *    AND Google Sign-In provider (`firebase.sign_in_provider === "google.com"`).
 * Rejects unverified accounts, similar emails, and non-Google spoofed email sign-ins.
 */
function isVerifiedOwner(auth, env = process.env) {
  if (!auth || !auth.uid || !auth.token) return false;
  const token = auth.token;
  if (token.owner === true || String(token.role || "").toLowerCase() === "owner") {
    return true;
  }

  const uidAllowlist = parseAllowlist(env && env.OWNER_UID_ALLOWLIST);
  if (uidAllowlist.size > 0 && uidAllowlist.has(String(auth.uid).trim().toLowerCase())) {
    return true;
  }

  const emailAllowlist = parseAllowlist(env && env.OWNER_EMAIL_ALLOWLIST);
  if (emailAllowlist.size === 0) return false;

  const email = String(token.email || "").trim().toLowerCase();
  const provider = String(
    (token.firebase && token.firebase.sign_in_provider) || token.sign_in_provider || ""
  ).toLowerCase();

  return (
    email.length > 0 &&
    token.email_verified === true &&
    provider === "google.com" &&
    emailAllowlist.has(email)
  );
}

async function isBoundOwnerUid(db, uid) {
  if (!uid) return false;
  const ownerDoc = await db.collection("owners").doc(uid).get();
  return Boolean(ownerDoc.exists && ownerDoc.data() && ownerDoc.data().active === true);
}

async function resolveVerifiedOwnerStatus({ db, auth, env = process.env }) {
  if (!auth || !auth.uid) return false;
  if (isVerifiedOwner(auth, env)) return true;
  return await isBoundOwnerUid(db, auth.uid);
}

async function resolveActorRole({ db, auth, env = process.env }) {
  if (!auth || !auth.uid) return "USER";
  if (await resolveVerifiedOwnerStatus({ db, auth, env })) return "OWNER";

  // Non-owner staff accounts MUST have an explicitly APPROVED account status.
  const userDoc = await db.collection("users").doc(auth.uid).get();
  const userData = userDoc.exists ? (userDoc.data() || {}) : null;
  const accountStatus = String((userData && userData.accountStatus) || "PENDING").trim().toUpperCase();
  if (accountStatus !== "APPROVED") {
    return "USER";
  }

  const claimRole = String((auth.token && auth.token.role) || "").toUpperCase();
  if (STAFF_ROLES.has(claimRole) && claimRole !== "USER" && claimRole !== "OWNER") return claimRole;

  const adminDoc = await db.collection("admins").doc(auth.uid).get();
  if (adminDoc.exists && adminDoc.data() && adminDoc.data().active === true) {
    const r = String(adminDoc.data().role || "ADMIN").toUpperCase();
    if (r === "OWNER") return "ADMIN"; // Only /owners/{uid} or verified allowlist grants OWNER
    return STAFF_ROLES.has(r) ? r : "ADMIN";
  }
  return "USER";
}

function normalizeAccountStatus(rawStatus, isOwner = false) {
  if (isOwner) return "APPROVED";
  const normalized = String(rawStatus || "").trim().toUpperCase();
  return ACCOUNT_STATUSES.has(normalized) ? normalized : "PENDING";
}

/**
 * Centralized server-side entitlement resolver.
 * Enforces:
 * - Verified OWNER receives permanent APPROVED status, all current & future plans, themes, icons,
 *   features, unrestricted credits, zero payment/approval gates, and full Admin access.
 * - Non-OWNER accounts fail closed to PENDING unless explicitly APPROVED by backend/admin.
 */
function resolveAuthoritativeEntitlement({ userData = {}, isOwner = false, role = "USER", nowMs = Date.now() } = {}) {
  const safeUser = userData || {};
  const verifiedOwner = Boolean(isOwner);

  if (verifiedOwner) {
    return {
      isOwner: true,
      role: "OWNER",
      accountStatus: "APPROVED",
      subscriptionAccess: "ALL_PLANS",
      themeAccess: "ALL_CURRENT_AND_FUTURE_THEMES",
      iconAccess: "ALL_CURRENT_AND_FUTURE_ICONS",
      premiumAccess: "ALL_CURRENT_AND_FUTURE_FEATURES",
      creditLimit: "UNRESTRICTED_OWNER_ACCESS",
      paymentRequired: false,
      approvalRequired: false,
      canAccessProtectedFeatures: true,
      canAccessAdminPanel: true,
      cannotBeModifiedByNormalAdmin: true,
      planId: "ultra_pro",
      hasWatermark: false,
    };
  }

  const accountStatus = normalizeAccountStatus(safeUser.accountStatus, false);
  const approved = accountStatus === "APPROVED";
  const safeRoleRaw = String(role || "USER").trim().toUpperCase();
  const safeRole = approved && ASSIGNABLE_STAFF_ROLES.has(safeRoleRaw) ? safeRoleRaw : "USER";

  if (!approved) {
    return {
      isOwner: false,
      role: "USER",
      accountStatus,
      subscriptionAccess: "BLOCKED",
      themeAccess: "BLOCKED",
      iconAccess: "BLOCKED",
      premiumAccess: "BLOCKED",
      creditLimit: "BLOCKED",
      paymentRequired: true,
      approvalRequired: true,
      canAccessProtectedFeatures: false,
      canAccessAdminPanel: false,
      cannotBeModifiedByNormalAdmin: false,
      planId: "free",
      hasWatermark: true,
    };
  }

  const planId = String(safeUser.planId || "free").toLowerCase();
  const expired = isSubscriptionExpired(safeUser, nowMs, false);
  const hasActivePaidPlan = isPaidPlan(planId) && !expired;
  const hasUltra = ULTRA_STUDIO_PLAN_IDS.has(planId) && !expired;

  return {
    isOwner: false,
    role: safeRole,
    accountStatus: "APPROVED",
    subscriptionAccess: hasActivePaidPlan ? `PLAN_${planId.toUpperCase()}` : "FREE_TIER",
    themeAccess: hasUltra ? "ALL_THEMES_AND_STUDIO" : hasActivePaidPlan ? "STANDARD_PREMIUM_THEMES" : "FREE_AND_UNLOCKED_THEMES",
    iconAccess: hasActivePaidPlan ? "OWNED_AND_PLAN_ICONS" : "OWNED_ICONS",
    premiumAccess: hasActivePaidPlan ? "PLAN_FEATURES" : "FREE_FEATURES",
    creditLimit: "CREDITS_BALANCE",
    paymentRequired: !hasActivePaidPlan,
    approvalRequired: false,
    canAccessProtectedFeatures: true,
    canAccessAdminPanel: safeRole !== "USER",
    cannotBeModifiedByNormalAdmin: false,
    planId: hasActivePaidPlan ? planId : "free",
    hasWatermark: !hasActivePaidPlan,
  };
}

/**
 * Strict backend authorization guard for protected user operations.
 * Firebase Authentication != Application Authorization.
 */
function assertApprovedAccount({ userData, isOwner = false }) {
  if (isOwner) return "APPROVED";
  const status = normalizeAccountStatus(userData && userData.accountStatus, false);
  if (status !== "APPROVED") {
    throw new EngineError(
      "permission-denied",
      `Account access blocked: current status is ${status}. Administrator approval is required.`
    );
  }
  return status;
}

function isPaidPlan(planId) {
  return typeof planId === "string" && PAID_PLAN_IDS.has(planId.toLowerCase());
}

function isSubscriptionExpired(userData, nowMs = Date.now(), isOwner = false) {
  if (isOwner || (userData && userData.isOwner === true)) return false;
  const expiresAt = Number(userData && userData.subscriptionExpiresAtMs ? userData.subscriptionExpiresAtMs : 0);
  return Number.isFinite(expiresAt) && expiresAt > 0 && expiresAt <= nowMs;
}

function normalizeUtr(raw) {
  return String(raw || "").trim().replace(/[\s-]+/g, "").toUpperCase();
}

function isValidUtr(raw) {
  return VALID_UTR_REGEX.test(normalizeUtr(raw));
}

function routeCapabilityProvider(capability, env = process.env) {
  const cap = String(capability || "TEXT").toUpperCase();
  const candidates = Object.values(PROVIDER_ADAPTERS).filter((p) => p.capabilities.includes(cap));
  const configured = candidates.find((p) => Boolean(String((env && env[p.envKey]) || "").trim()));
  return {
    capability: cap,
    selectedProvider: configured ? configured.id : null,
    configured: Boolean(configured),
    candidates: candidates.map((c) => c.id),
  };
}

/**
 * Permanent Owner Master Entitlement Bootstrap & Sync.
 * Never returns or logs the allowlist email.
 */
async function syncOwnerMasterEntitlement({ db, authAdmin = null, FieldValue, auth, env = process.env }) {
  if (!auth || !auth.uid) {
    throw new EngineError("unauthenticated", "Authentication required.");
  }

  const verifiedOwner = isVerifiedOwner(auth, env);
  const ownerDocRef = db.collection("owners").doc(auth.uid);
  const existingOwnerDoc = await ownerDocRef.get();
  const isBoundOwner = verifiedOwner || (existingOwnerDoc.exists && existingOwnerDoc.data().active === true);

  if (!isBoundOwner) {
    return {
      isOwner: false,
      role: "USER",
      masterUnlocked: false,
      entitlements: null,
    };
  }

  await ownerDocRef.set({
    uid: auth.uid,
    active: true,
    role: "OWNER",
    permanent: true,
    verifiedViaGoogle: true,
    updatedAt: FieldValue.serverTimestamp(),
  });

  const userRef = db.collection("users").doc(auth.uid);
  const userSnap = await userRef.get();
  const ownerPatch = {
    isOwner: true,
    role: "OWNER",
    planId: "ultra_pro",
    accountStatus: "APPROVED",
    adsRemoved: true,
    subscriptionExpiresAtMs: 0,
    updatedAt: FieldValue.serverTimestamp(),
  };
  if (userSnap.exists) {
    await userRef.update(ownerPatch);
  } else {
    await userRef.set({
      userId: auth.uid,
      creditsBalance: 999999,
      selectedThemeId: "midnight_pro",
      ...ownerPatch,
      createdAt: FieldValue.serverTimestamp(),
    });
  }

  if (authAdmin && typeof authAdmin.setCustomUserClaims === "function") {
    await authAdmin.setCustomUserClaims(auth.uid, {
      owner: true,
      role: "owner",
      approved: true,
    });
  }

  await db.collection("audit_logs").doc().set({
    actorUid: auth.uid,
    actorRole: "OWNER",
    action: "OWNER_MASTER_SYNC",
    targetType: "OWNER",
    targetId: auth.uid,
    summary: "Verified Owner Master Entitlement synced via private server policy.",
    createdAt: FieldValue.serverTimestamp(),
  });

  return {
    isOwner: true,
    role: "OWNER",
    masterUnlocked: true,
    entitlement: resolveAuthoritativeEntitlement({ userData: ownerPatch, isOwner: true, role: "OWNER" }),
    entitlements: {
      permanentAccountApproval: true,
      allPlansUnlocked: true,
      allCurrentAndFutureThemesUnlocked: true,
      ultraCustomThemeStudioUnlocked: true,
      allCurrentAndFutureIconsUnlocked: true,
      customIconAndImportUnlocked: true,
      adminPanelFullControl: true,
      cannotBeRevokedByAdmin: true,
    },
  };
}

/**
 * Registers a newly authenticated user (Google or Email) strictly as PENDING,
 * or repairs/auto-approves the verified Owner account in place.
 * Existing users missing `accountStatus` are normalized fail-closed to PENDING.
 */
async function registerOrFetchUserAccount({ db, authAdmin = null, FieldValue, auth, data = {}, env = process.env }) {
  if (!auth || !auth.uid) {
    throw new EngineError("unauthenticated", "Authentication required.");
  }

  const uid = auth.uid;
  const verifiedOwner = await resolveVerifiedOwnerStatus({ db, auth, env });
  if (verifiedOwner) {
    const ownerSync = await syncOwnerMasterEntitlement({ db, authAdmin, FieldValue, auth, env });
    return {
      created: false,
      uid,
      accountStatus: "APPROVED",
      isOwner: true,
      role: "OWNER",
      entitlement: ownerSync.entitlement,
    };
  }

  const provider = String(
    (auth.token && auth.token.firebase && auth.token.firebase.sign_in_provider) ||
    (auth.token && auth.token.sign_in_provider) ||
    ""
  ).toLowerCase();
  const loginMethod = provider === "google.com" ? "GOOGLE" : provider === "phone" ? "PHONE" : "EMAIL";
  const email = String((auth.token && auth.token.email) || "").trim();
  const displayName = String((data && data.displayName) || (auth.token && auth.token.name) || "").trim().slice(0, 100);

  const userRef = db.collection("users").doc(uid);
  const existing = await userRef.get();
  if (!existing.exists) {
    const freshDoc = {
      userId: uid,
      email,
      displayName,
      phoneNumber: "",
      planId: "free",
      creditsBalance: 50,
      lifetimeCreditsEarned: 50,
      lifetimeCreditsSpent: 0,
      streakCount: 0,
      adsRemoved: false,
      isOwner: false,
      role: "USER",
      accountStatus: "PENDING",
      accountStatusReason: "",
      loginMethod,
      selectedThemeId: "midnight_pro",
      selectedIconId: "icon_01",
      ownedIconIds: ["icon_01"],
      unlockedThemeIds: [],
      subscriptionExpiresAtMs: 0,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    };
    await userRef.set(freshDoc);
    return {
      created: true,
      uid,
      accountStatus: "PENDING",
      isOwner: false,
      role: "USER",
      entitlement: resolveAuthoritativeEntitlement({ userData: freshDoc, isOwner: false, role: "USER" }),
    };
  }

  const existingData = existing.data() || {};
  const normalizedStatus = normalizeAccountStatus(existingData.accountStatus, false);
  if (!existingData.accountStatus) {
    await userRef.update({
      accountStatus: "PENDING",
      updatedAt: FieldValue.serverTimestamp(),
    });
  }

  const actorRole = await resolveActorRole({ db, auth, env });
  return {
    created: false,
    uid,
    accountStatus: normalizedStatus,
    isOwner: false,
    role: actorRole,
    entitlement: resolveAuthoritativeEntitlement({
      userData: { ...existingData, accountStatus: normalizedStatus },
      isOwner: false,
      role: actorRole,
    }),
  };
}

/**
 * Owner Identity Verification & In-Place Account Migration.
 * Verifies the configured Owner identity via Firebase Auth Admin before updating
 * `/owners/{uid}` and `/users/{uid}` in place (preserves UID and existing data; never duplicates).
 * Stops with an explicit error if the Owner identity cannot be verified.
 */
async function migrateOwnerAccount({ db, authAdmin, FieldValue, env = process.env }) {
  if (!authAdmin || (typeof authAdmin.getUserByEmail !== "function" && typeof authAdmin.getUser !== "function")) {
    throw new EngineError(
      "failed-precondition",
      "Owner migration stopped: Firebase Auth Admin SDK is required to verify the designated Owner identity."
    );
  }

  const uidAllowlist = [...parseAllowlist(env && env.OWNER_UID_ALLOWLIST)];
  const emailAllowlist = [...parseAllowlist(env && env.OWNER_EMAIL_ALLOWLIST)];
  if (uidAllowlist.length === 0 && emailAllowlist.length === 0) {
    throw new EngineError(
      "failed-precondition",
      "Owner migration stopped: private OWNER_EMAIL_ALLOWLIST or OWNER_UID_ALLOWLIST is not configured."
    );
  }

  let ownerRecord = null;
  if (uidAllowlist.length > 0 && typeof authAdmin.getUser === "function") {
    try {
      ownerRecord = await authAdmin.getUser(uidAllowlist[0]);
    } catch (_) {
      ownerRecord = null;
    }
  }
  if (!ownerRecord && emailAllowlist.length > 0 && typeof authAdmin.getUserByEmail === "function") {
    try {
      ownerRecord = await authAdmin.getUserByEmail(emailAllowlist[0]);
    } catch (_) {
      ownerRecord = null;
    }
  }

  if (!ownerRecord || !ownerRecord.uid) {
    throw new EngineError(
      "not-found",
      "Owner migration stopped: designated Owner account was not found in Firebase Auth."
    );
  }

  const providers = Array.isArray(ownerRecord.providerData)
    ? ownerRecord.providerData.map((p) => String((p && p.providerId) || "").toLowerCase())
    : [];
  const hasVerifiedGoogle = ownerRecord.emailVerified === true && providers.includes("google.com");
  if (!hasVerifiedGoogle) {
    throw new EngineError(
      "failed-precondition",
      "Owner migration stopped: designated Owner account must have a verified Google Sign-In identity."
    );
  }

  const ownerUid = ownerRecord.uid;
  const ownerRef = db.collection("owners").doc(ownerUid);
  await ownerRef.set({
    uid: ownerUid,
    active: true,
    role: "OWNER",
    permanent: true,
    verifiedViaGoogle: true,
    updatedAt: FieldValue.serverTimestamp(),
  });

  const userRef = db.collection("users").doc(ownerUid);
  const existingUser = await userRef.get();
  const ownerPatch = {
    isOwner: true,
    role: "OWNER",
    accountStatus: "APPROVED",
    accountStatusReason: "",
    planId: "ultra_pro",
    adsRemoved: true,
    subscriptionExpiresAtMs: 0,
    updatedAt: FieldValue.serverTimestamp(),
  };

  if (existingUser.exists) {
    await userRef.update(ownerPatch);
  } else {
    await userRef.set({
      userId: ownerUid,
      displayName: ownerRecord.displayName || "AEROVANT Owner",
      creditsBalance: 999999,
      selectedThemeId: "midnight_pro",
      selectedIconId: "icon_01",
      ownedIconIds: ["icon_01"],
      ...ownerPatch,
      createdAt: FieldValue.serverTimestamp(),
    });
  }

  if (typeof authAdmin.setCustomUserClaims === "function") {
    await authAdmin.setCustomUserClaims(ownerUid, {
      owner: true,
      role: "owner",
      approved: true,
    });
  }

  await db.collection("audit_logs").doc().set({
    actorUid: ownerUid,
    actorRole: "OWNER",
    action: "OWNER_ACCOUNT_MIGRATED",
    targetType: "OWNER",
    targetId: ownerUid,
    summary: "Verified Owner identity migrated and repaired in place preserving UID and existing data.",
    createdAt: FieldValue.serverTimestamp(),
  });

  return {
    success: true,
    uid: ownerUid,
    preservedExistingAccount: existingUser.exists,
    entitlement: resolveAuthoritativeEntitlement({ userData: ownerPatch, isOwner: true, role: "OWNER" }),
  };
}

/**
 * Pure authoritative theme entitlement resolver (supports 10 flagship + 108+ catalog + custom presets + per-theme unlocks + Owner Master).
 */
function resolveThemeEntitlement(userData, { isOwner = false, nowMs = Date.now() } = {}) {
  const safeUser = userData || {};
  const ownerFlag = Boolean(isOwner || safeUser.isOwner === true || String(safeUser.role || "").toUpperCase() === "OWNER");
  const planId = ownerFlag ? "ultra_pro" : String(safeUser.planId || "free").toLowerCase();
  const expired = isSubscriptionExpired(safeUser, nowMs, ownerFlag);
  const hasPremiumAccess = ownerFlag || (isPaidPlan(planId) && !expired);
  const hasUltraCustomStudioAccess = ownerFlag || (ULTRA_STUDIO_PLAN_IDS.has(planId) && !expired);

  const individuallyUnlocked = Array.isArray(safeUser.unlockedThemeIds)
    ? safeUser.unlockedThemeIds.map((id) => String(id).toLowerCase())
    : [];
  const individualSet = new Set(["midnight_pro", ...individuallyUnlocked]);

  const rawSelected = String(safeUser.selectedThemeId || "midnight_pro").toLowerCase();
  const isCustomSelected = rawSelected.startsWith("custom_");
  const selectedTheme = THEME_BY_ID.get(rawSelected) || (
    VALID_THEME_ID_REGEX.test(rawSelected)
      ? { id: rawSelected, name: rawSelected, isPremium: rawSelected !== "midnight_pro", isCustom: isCustomSelected }
      : THEME_BY_ID.get("midnight_pro")
  );

  const rawSaved = String(safeUser.savedPremiumThemeId || "").toLowerCase();
  const savedPremium = THEME_BY_ID.has(rawSaved) && THEME_BY_ID.get(rawSaved).isPremium
    ? THEME_BY_ID.get(rawSaved)
    : (rawSaved && rawSaved !== "midnight_pro" && VALID_THEME_ID_REGEX.test(rawSaved)
      ? { id: rawSaved, name: rawSaved, isPremium: true }
      : null);

  const revertedOnExpiry = Boolean(safeUser.themeRevertedOnExpiry);
  const appearanceMode = VALID_THEME_MODES.has(String(safeUser.themeModeId || "").toLowerCase())
    ? String(safeUser.themeModeId).toLowerCase()
    : "auto";

  const selectedIsCurrentlyUnlocked =
    ownerFlag ||
    selectedTheme.id === "midnight_pro" ||
    (isCustomSelected ? hasUltraCustomStudioAccess : (hasPremiumAccess || individualSet.has(selectedTheme.id)));

  let activeThemeId = selectedTheme.id;
  let nextSavedPremiumThemeId = savedPremium ? savedPremium.id : "";
  let didFallbackToFree = false;
  let didRestorePremiumTheme = false;
  let statusMessage = null;

  if (hasPremiumAccess) {
    if (revertedOnExpiry && selectedTheme.id === "midnight_pro" && savedPremium) {
      activeThemeId = savedPremium.id;
      nextSavedPremiumThemeId = savedPremium.id;
      didRestorePremiumTheme = true;
      statusMessage = `Subscription renewed! Restored your saved ${savedPremium.name} theme.`;
    } else if (selectedTheme.isPremium) {
      nextSavedPremiumThemeId = selectedTheme.id;
    }
  } else if (!selectedIsCurrentlyUnlocked) {
    activeThemeId = "midnight_pro";
    nextSavedPremiumThemeId = selectedTheme.id;
    didFallbackToFree = true;
    statusMessage = `Subscription expired. Switched to Midnight Pro — ${selectedTheme.name} is saved for renewal.`;
  } else {
    activeThemeId = selectedTheme.id;
  }

  const unlockedThemeIds = hasPremiumAccess
    ? THEME_CATALOG.map((t) => t.id)
    : THEME_CATALOG.filter((t) => individualSet.has(t.id)).map((t) => t.id);
  const lockedThemeIds = THEME_CATALOG.filter((t) => !unlockedThemeIds.includes(t.id)).map((t) => t.id);

  return {
    planId,
    isOwner: ownerFlag,
    hasPremiumAccess,
    hasUltraCustomStudioAccess,
    isSubscriptionExpired: expired,
    activeThemeId,
    savedPremiumThemeId: nextSavedPremiumThemeId,
    appearanceMode,
    unlockedThemeIds,
    lockedThemeIds,
    didFallbackToFree,
    didRestorePremiumTheme,
    statusMessage,
  };
}

async function getThemeEntitlement({ db, FieldValue, auth, nowMs = Date.now(), env = process.env }) {
  if (!auth || !auth.uid) {
    throw new EngineError("unauthenticated", "Authentication required.");
  }

  const uid = auth.uid;
  const ownerFlag = await resolveVerifiedOwnerStatus({ db, auth, env });
  const userRef = db.collection("users").doc(uid);
  const snapshot = await userRef.get();
  if (!snapshot.exists) {
    throw new EngineError("not-found", "User profile not found.");
  }

  const userData = snapshot.data() || {};
  assertApprovedAccount({ userData, isOwner: ownerFlag });
  const resolution = resolveThemeEntitlement(userData, { isOwner: ownerFlag, nowMs });

  if (resolution.didFallbackToFree || resolution.didRestorePremiumTheme) {
    await userRef.update({
      selectedThemeId: resolution.activeThemeId,
      savedPremiumThemeId: resolution.savedPremiumThemeId,
      themeRevertedOnExpiry: resolution.didFallbackToFree,
      updatedAt: FieldValue.serverTimestamp(),
    });
  }

  return resolution;
}

async function applyUserTheme({ db, FieldValue, auth, data, nowMs = Date.now(), env = process.env }) {
  if (!auth || !auth.uid) {
    throw new EngineError("unauthenticated", "Authentication required.");
  }

  const payload = data || {};
  const requestedThemeId = String(payload.themeId || "").trim().toLowerCase();
  const knownFlagship = THEME_BY_ID.get(requestedThemeId);
  if (!knownFlagship && !VALID_THEME_ID_REGEX.test(requestedThemeId)) {
    throw new EngineError("invalid-argument", `Unknown themeId: ${requestedThemeId || "(empty)"}`);
  }
  const isCustom = requestedThemeId.startsWith("custom_");
  const themeEntry = knownFlagship || {
    id: requestedThemeId,
    name: String(payload.themeName || requestedThemeId).slice(0, 60),
    isPremium: requestedThemeId !== "midnight_pro",
    isCustom,
  };

  const requestedMode = payload.appearanceMode != null
    ? String(payload.appearanceMode).trim().toLowerCase()
    : null;
  if (requestedMode !== null && !VALID_THEME_MODES.has(requestedMode)) {
    throw new EngineError("invalid-argument", `Invalid appearanceMode: ${requestedMode}`);
  }

  const uid = auth.uid;
  const ownerFlag = await resolveVerifiedOwnerStatus({ db, auth, env });
  const userRef = db.collection("users").doc(uid);

  return await db.runTransaction(async (transaction) => {
    const snapshot = await transaction.get(userRef);
    if (!snapshot.exists) {
      throw new EngineError("not-found", "User profile not found.");
    }

    const userData = snapshot.data() || {};
    assertApprovedAccount({ userData, isOwner: ownerFlag });
    const resolution = resolveThemeEntitlement(userData, { isOwner: ownerFlag, nowMs });
    const unlockedSet = new Set(
      Array.isArray(userData.unlockedThemeIds)
        ? userData.unlockedThemeIds.map((x) => String(x).toLowerCase())
        : []
    );

    if (isCustom && !resolution.hasUltraCustomStudioAccess) {
      throw new EngineError(
        "permission-denied",
        "Custom Studio themes require an active Ultra, Ultra Pro, or Owner Master entitlement."
      );
    }

    if (themeEntry.isPremium && !resolution.hasPremiumAccess && !unlockedSet.has(themeEntry.id)) {
      throw new EngineError(
        "permission-denied",
        `${themeEntry.name} is locked. Unlock via paid subscription, individual theme purchase, or 10 rewarded ads.`
      );
    }

    const updates = {
      selectedThemeId: themeEntry.id,
      themeRevertedOnExpiry: false,
      updatedAt: FieldValue.serverTimestamp(),
    };
    if (themeEntry.isPremium) {
      updates.savedPremiumThemeId = themeEntry.id;
    }
    if (requestedMode !== null) {
      updates.themeModeId = requestedMode;
    }

    transaction.update(userRef, updates);

    return {
      success: true,
      activeThemeId: themeEntry.id,
      activeThemeName: themeEntry.name,
      savedPremiumThemeId: themeEntry.isPremium ? themeEntry.id : resolution.savedPremiumThemeId,
      appearanceMode: requestedMode !== null ? requestedMode : resolution.appearanceMode,
      hasPremiumAccess: resolution.hasPremiumAccess,
      planId: resolution.planId,
    };
  });
}

/**
 * Rewarded Ads Theme Unlock: 10 completed rewarded ads unlock 1 eligible standard theme.
 * Max 10 ads per user per day. Never unlocks Ultra Custom Studio.
 */
async function recordRewardedThemeAd({ db, FieldValue, auth, data, nowMs = Date.now(), env = process.env }) {
  if (!auth || !auth.uid) {
    throw new EngineError("unauthenticated", "Authentication required.");
  }
  const ownerFlag = await resolveVerifiedOwnerStatus({ db, auth, env });
  const payload = data || {};
  const targetThemeId = String(payload.targetThemeId || "").trim().toLowerCase();
  if (!VALID_THEME_ID_REGEX.test(targetThemeId) || targetThemeId === "midnight_pro" || targetThemeId.startsWith("custom_")) {
    throw new EngineError("invalid-argument", "Target theme is not eligible for rewarded ad unlock.");
  }

  const adsRequired = Math.max(1, Math.min(50, Number(payload.adsRequired || 10)));
  const dailyMax = Math.max(1, Math.min(50, Number(payload.dailyMaxAds || 10)));
  const todayStr = new Date(nowMs).toISOString().slice(0, 10);
  const userRef = db.collection("users").doc(auth.uid);

  return await db.runTransaction(async (transaction) => {
    const snap = await transaction.get(userRef);
    if (!snap.exists) throw new EngineError("not-found", "User profile not found.");
    const u = snap.data() || {};
    assertApprovedAccount({ userData: u, isOwner: ownerFlag });

    const watchedToday = u.lastThemeRewardAdDate === todayStr ? Number(u.themeRewardAdsWatchedToday || 0) : 0;
    if (watchedToday >= dailyMax) {
      throw new EngineError("failed-precondition", `Daily cap of ${dailyMax} rewarded theme ads reached.`);
    }

    const nextWatchedToday = watchedToday + 1;
    const prevProgress = Number(u.themeRewardAdsProgress || 0);
    const nextProgress = prevProgress + 1;
    const unlocked = nextProgress >= adsRequired;
    const finalProgress = unlocked ? 0 : nextProgress;

    const currentUnlocked = Array.isArray(u.unlockedThemeIds) ? [...u.unlockedThemeIds] : [];
    if (unlocked && !currentUnlocked.includes(targetThemeId)) {
      currentUnlocked.push(targetThemeId);
    }

    transaction.update(userRef, {
      themeRewardAdsWatchedToday: nextWatchedToday,
      lastThemeRewardAdDate: todayStr,
      themeRewardAdsProgress: finalProgress,
      unlockedThemeIds: currentUnlocked,
      updatedAt: FieldValue.serverTimestamp(),
    });

    const histRef = db.collection("theme_reward_history").doc();
    transaction.set(histRef, {
      userId: auth.uid,
      themeId: targetThemeId,
      adsCountAfter: unlocked ? adsRequired : finalProgress,
      unlockedTheme: unlocked,
      createdAt: FieldValue.serverTimestamp(),
    });

    return {
      success: true,
      watchedToday: nextWatchedToday,
      progressAfter: unlocked ? adsRequired : finalProgress,
      adsRequired,
      unlockedThemeNow: unlocked,
      unlockedThemeId: unlocked ? targetThemeId : null,
    };
  });
}

/**
 * Manual UPI Payment Submission — ALWAYS saves strictly as PENDING and NEVER unlocks entitlements.
 */
async function submitPaymentRequest({ db, FieldValue, auth, data, env = process.env }) {
  if (!auth || !auth.uid) {
    throw new EngineError("unauthenticated", "Authentication required.");
  }
  const ownerFlag = await resolveVerifiedOwnerStatus({ db, auth, env });
  const buyerSnap = await db.collection("users").doc(auth.uid).get();
  assertApprovedAccount({ userData: buyerSnap.exists ? buyerSnap.data() : null, isOwner: ownerFlag });

  const p = data || {};
  const productType = String(p.productType || "").trim().toUpperCase();
  const allowedTypes = new Set(["SUBSCRIPTION", "THEME", "APP_ICON", "CUSTOM_ICON", "CUSTOM_IMPORT"]);
  if (!allowedTypes.has(productType)) {
    throw new EngineError("invalid-argument", `Unsupported productType: ${productType}`);
  }

  const productId = String(p.productId || "").trim();
  const productName = String(p.productName || "").trim();
  const amountInr = Number(p.amountInr || 0);
  const upiIdUsed = String(p.upiIdUsed || "").trim();
  const normalizedUtr = normalizeUtr(p.utrNumber);

  if (!productId || !productName) {
    throw new EngineError("invalid-argument", "Product ID and name are required.");
  }
  if (!Number.isInteger(amountInr) || amountInr <= 0 || amountInr > 100000) {
    throw new EngineError("invalid-argument", "Invalid INR amount.");
  }
  if (!upiIdUsed || !upiIdUsed.includes("@")) {
    throw new EngineError("failed-precondition", "Admin UPI ID is not configured.");
  }
  if (!isValidUtr(normalizedUtr)) {
    throw new EngineError("invalid-argument", "UTR / Transaction Reference must be 10–30 alphanumeric characters.");
  }

  const usedUtrSnap = await db.collection("used_utrs").doc(normalizedUtr).get();
  if (usedUtrSnap.exists) {
    throw new EngineError("already-exists", "This UTR has already been used for a verified purchase.");
  }

  const paymentRequestId = `PAY-${Date.now()}-${Math.floor(Math.random() * 9000 + 1000)}`;
  const orderId = String(p.orderId || `ORD-${Date.now()}`).trim();
  const record = {
    paymentRequestId,
    orderId,
    userId: auth.uid,
    userEmail: String((auth.token && auth.token.email) || ""),
    productType,
    productId,
    productName,
    planId: String(p.planId || ""),
    amountInr,
    upiIdUsed,
    utrNumber: normalizedUtr,
    paymentDateTime: String(p.paymentDateTime || new Date().toISOString()),
    screenshotUri: String(p.screenshotUri || ""),
    notes: String(p.notes || "").slice(0, 500),
    status: "PENDING", // Strict invariant: never auto-approved!
    adminReason: "",
    reviewedByUid: "",
    receiptNumber: "",
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  };

  await db.collection("payment_requests").doc(paymentRequestId).set(record);
  return {
    success: true,
    paymentRequestId,
    orderId,
    status: "PENDING",
    entitlementUnlocked: false,
  };
}

/**
 * Atomic Admin/Owner Payment Verification:
 * - action: "APPROVE" | "REJECT" | "REQUEST_MORE_INFO" | "REFUND"
 * - On APPROVE: checks duplicate approval, atomically claims used_utrs/{utr}, unlocks ONLY purchased product,
 *   issues receipt & immutable audit log.
 * - On REJECT/MORE_INFO/REFUND: requires mandatory reason and never unlocks product.
 */
async function reviewPaymentRequest({ db, FieldValue, auth, data, env = process.env, nowMs = Date.now() }) {
  if (!auth || !auth.uid) {
    throw new EngineError("unauthenticated", "Authentication required.");
  }
  const role = await resolveActorRole({ db, auth, env });
  if (role !== "OWNER" && role !== "ADMIN") {
    throw new EngineError("permission-denied", "Only verified Admins or Owner can review payments.");
  }

  const p = data || {};
  const paymentRequestId = String(p.paymentRequestId || "").trim();
  const action = String(p.action || "").trim().toUpperCase();
  const reason = String(p.reason || "").trim();

  if (!paymentRequestId) {
    throw new EngineError("invalid-argument", "paymentRequestId is required.");
  }
  if (!["APPROVE", "REJECT", "REQUEST_MORE_INFO", "REFUND"].includes(action)) {
    throw new EngineError("invalid-argument", `Invalid review action: ${action}`);
  }
  if (action !== "APPROVE" && !reason) {
    throw new EngineError("invalid-argument", "A clear reason is mandatory for reject, more-info, or refund actions.");
  }

  const reqRef = db.collection("payment_requests").doc(paymentRequestId);

  return await db.runTransaction(async (transaction) => {
    const reqSnap = await transaction.get(reqRef);
    if (!reqSnap.exists) throw new EngineError("not-found", "Payment request not found.");
    const req = reqSnap.data() || {};

    if (action === "APPROVE") {
      if (req.status === "APPROVED") {
        throw new EngineError("already-exists", "Duplicate approval prevented: payment is already APPROVED.");
      }
      if (req.status !== "PENDING" && req.status !== "MORE_INFO_REQUIRED") {
        throw new EngineError("failed-precondition", `Cannot approve request in status ${req.status}.`);
      }

      const utrKey = normalizeUtr(req.utrNumber);
      if (!isValidUtr(utrKey)) {
        throw new EngineError("invalid-argument", "Invalid UTR on payment request.");
      }

      const utrRef = db.collection("used_utrs").doc(utrKey);
      const utrSnap = await transaction.get(utrRef);
      if (utrSnap.exists) {
        throw new EngineError("already-exists", `Duplicate UTR ${utrKey} already redeemed.`);
      }

      const userRef = db.collection("users").doc(req.userId);
      const userSnap = await transaction.get(userRef);
      if (!userSnap.exists) throw new EngineError("not-found", "Buyer profile not found.");
      const userData = userSnap.data() || {};

      const receiptNumber = `AER-RCPT-${nowMs % 10000000}`;
      const userPatch = { updatedAt: FieldValue.serverTimestamp() };

      // Activate ONLY the exact product purchased
      if (req.productType === "SUBSCRIPTION") {
        const planId = String(req.planId || req.productId).toLowerCase();
        if (!PAID_PLAN_IDS.has(planId)) {
          throw new EngineError("invalid-argument", `Invalid subscription planId: ${planId}`);
        }
        const credits = PLAN_MONTHLY_CREDITS[planId] || 0;
        const duration = PLAN_DURATION_MS[planId] || 30 * 86400000;
        userPatch.planId = planId;
        userPatch.subscriptionExpiresAtMs = nowMs + duration;
        userPatch.creditsBalance = FieldValue.increment(credits);
        userPatch.lifetimeCreditsEarned = FieldValue.increment(credits);
        if (planId !== "one_day") {
          userPatch.adsRemoved = true;
        }
      } else if (req.productType === "THEME") {
        const unlocked = new Set(Array.isArray(userData.unlockedThemeIds) ? userData.unlockedThemeIds : []);
        unlocked.add(String(req.productId).toLowerCase());
        userPatch.unlockedThemeIds = [...unlocked];
      } else if (req.productType === "APP_ICON") {
        const icons = new Set(Array.isArray(userData.ownedIconIds) ? userData.ownedIconIds : ["icon_01"]);
        icons.add(String(req.productId));
        userPatch.ownedIconIds = [...icons];
      }

      transaction.set(utrRef, {
        utr: utrKey,
        paymentRequestId,
        userId: req.userId,
        amountInr: req.amountInr,
        approvedByUid: auth.uid,
        approvedAt: FieldValue.serverTimestamp(),
      });
      transaction.update(userRef, userPatch);
      transaction.update(reqRef, {
        status: "APPROVED",
        reviewedByUid: auth.uid,
        adminReason: reason || "Verified and approved.",
        receiptNumber,
        updatedAt: FieldValue.serverTimestamp(),
      });
      transaction.set(db.collection("audit_logs").doc(), {
        actorUid: auth.uid,
        actorRole: role,
        action: "PAYMENT_APPROVED",
        targetType: "PAYMENT_REQUEST",
        targetId: paymentRequestId,
        summary: `Approved ₹${req.amountInr} for ${req.productType}:${req.productId} (UTR ${utrKey}, Receipt ${receiptNumber})`,
        createdAt: FieldValue.serverTimestamp(),
      });

      return {
        success: true,
        status: "APPROVED",
        receiptNumber,
        unlockedProductType: req.productType,
        unlockedProductId: req.productId,
      };
    }

    const nextStatus =
      action === "REJECT" ? "REJECTED" : action === "REQUEST_MORE_INFO" ? "MORE_INFO_REQUIRED" : "REFUNDED";

    transaction.update(reqRef, {
      status: nextStatus,
      reviewedByUid: auth.uid,
      adminReason: reason,
      updatedAt: FieldValue.serverTimestamp(),
    });
    transaction.set(db.collection("audit_logs").doc(), {
      actorUid: auth.uid,
      actorRole: role,
      action: `PAYMENT_${nextStatus}`,
      targetType: "PAYMENT_REQUEST",
      targetId: paymentRequestId,
      summary: `Marked payment ${paymentRequestId} as ${nextStatus}: ${reason}`,
      createdAt: FieldValue.serverTimestamp(),
    });

    return { success: true, status: nextStatus, entitlementUnlocked: false };
  });
}

/**
 * Account Deletion Request — removes/anonymizes personal profile data while preserving
 * legally required anonymized financial/payment records.
 */
async function requestAccountDeletion({ db, FieldValue, auth, data }) {
  if (!auth || !auth.uid) {
    throw new EngineError("unauthenticated", "Authentication required.");
  }
  const uid = auth.uid;
  const reason = String((data && data.reason) || "User requested account deletion").slice(0, 500);
  const requestId = `DEL-${Date.now()}`;
  const supportReference = `SUP-${requestId.slice(-6)}`;

  await db.collection("account_deletion_requests").doc(requestId).set({
    requestId,
    userId: uid,
    reason,
    status: "PROCESSING",
    supportReference,
    financialRecordsRetainedAnonymized: true,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });

  // Anonymize personal profile fields in users/{uid} (never deletes payment_requests / used_utrs)
  const userRef = db.collection("users").doc(uid);
  const userSnap = await userRef.get();
  if (userSnap.exists) {
    await userRef.update({
      email: "",
      displayName: "Deleted User",
      phoneNumber: "",
      selectedThemeId: "midnight_pro",
      savedPremiumThemeId: "",
      accountStatus: "DELETED",
      updatedAt: FieldValue.serverTimestamp(),
    });
  }

  return {
    success: true,
    requestId,
    supportReference,
    status: "PROCESSING",
    financialRecordsRetainedAnonymized: true,
  };
}

/**
 * Owner-only Staff Role Assignment (OWNER > ADMIN > SUPPORT > CONTENT_MANAGER > USER).
 */
async function assignStaffRole({ db, authAdmin = null, FieldValue, auth, data, env = process.env }) {
  if (!auth || !auth.uid) {
    throw new EngineError("unauthenticated", "Authentication required.");
  }
  const actorRole = await resolveActorRole({ db, auth, env });
  if (actorRole !== "OWNER") {
    throw new EngineError("permission-denied", "Only the verified Owner can assign or revoke staff roles.");
  }

  const targetUid = String((data && data.targetUid) || "").trim();
  const nextRole = String((data && data.role) || "").trim().toUpperCase();
  if (!targetUid || targetUid === auth.uid) {
    throw new EngineError("invalid-argument", "Provide a valid targetUid different from the Owner UID.");
  }
  if (!ASSIGNABLE_STAFF_ROLES.has(nextRole)) {
    throw new EngineError("invalid-argument", `Invalid assignable role: ${nextRole}`);
  }

  const targetOwnerDoc = await db.collection("owners").doc(targetUid).get();
  if (targetOwnerDoc.exists && targetOwnerDoc.data() && targetOwnerDoc.data().active === true) {
    throw new EngineError("permission-denied", "Verified Owner privileges cannot be modified through staff role assignment.");
  }

  const adminRef = db.collection("admins").doc(targetUid);
  await adminRef.set({
    uid: targetUid,
    role: nextRole,
    active: nextRole !== "USER",
    assignedByUid: auth.uid,
    updatedAt: FieldValue.serverTimestamp(),
  });

  const userRef = db.collection("users").doc(targetUid);
  const userSnap = await userRef.get();
  if (userSnap.exists) {
    await userRef.update({ role: nextRole, updatedAt: FieldValue.serverTimestamp() });
  }

  if (authAdmin && typeof authAdmin.setCustomUserClaims === "function") {
    await authAdmin.setCustomUserClaims(targetUid, {
      role: nextRole.toLowerCase(),
      admin: nextRole === "ADMIN",
    });
  }

  await db.collection("audit_logs").doc().set({
    actorUid: auth.uid,
    actorRole: "OWNER",
    action: "STAFF_ROLE_UPDATED",
    targetType: "USER",
    targetId: targetUid,
    summary: `Assigned role ${nextRole} to user ${targetUid}`,
    createdAt: FieldValue.serverTimestamp(),
  });

  return { success: true, targetUid, role: nextRole };
}

/**
 * Admin/Owner User Account Approval & Suspension — protects Owner from demotion/rejection.
 */
async function updateUserAccountStatus({ db, FieldValue, auth, data, env = process.env }) {
  if (!auth || !auth.uid) {
    throw new EngineError("unauthenticated", "Authentication required.");
  }
  const actorRole = await resolveActorRole({ db, auth, env });
  if (actorRole !== "OWNER" && actorRole !== "ADMIN") {
    throw new EngineError("permission-denied", "Admin or Owner privileges required.");
  }

  const targetUid = String((data && data.targetUid) || "").trim();
  const rawAction = String((data && data.action) || "").trim().toUpperCase();
  const status = rawAction === "RESTORE"
    ? "APPROVED"
    : String((data && data.status) || "").trim().toUpperCase();
  const reason = String((data && data.reason) || "").trim();
  if (!targetUid || !ACCOUNT_STATUSES.has(status)) {
    throw new EngineError("invalid-argument", "Valid targetUid and account status are required.");
  }
  if ((status === "REJECTED" || status === "SUSPENDED" || status === "MORE_INFORMATION_REQUIRED") && !reason) {
    throw new EngineError("invalid-argument", `A clear reason is required when setting account status to ${status}.`);
  }

  const targetOwnerDoc = await db.collection("owners").doc(targetUid).get();
  const userRef = db.collection("users").doc(targetUid);
  const userSnap = await userRef.get();
  if (!userSnap.exists) throw new EngineError("not-found", "Target user not found.");

  const targetIsOwner =
    (targetOwnerDoc.exists && targetOwnerDoc.data().active === true) ||
    userSnap.data().isOwner === true ||
    String(userSnap.data().role || "").toUpperCase() === "OWNER";

  if (targetIsOwner) {
    throw new EngineError("permission-denied", "Owner Master account has permanent approval and cannot be modified by admin status controls.");
  }

  const previousStatus = normalizeAccountStatus(userSnap.data().accountStatus, false);
  await userRef.update({
    accountStatus: status,
    accountStatusReason: status === "APPROVED" ? "" : reason,
    updatedAt: FieldValue.serverTimestamp(),
  });

  const auditAction = rawAction === "RESTORE" ? "ACCOUNT_RESTORED" : `ACCOUNT_${status}`;
  await db.collection("audit_logs").doc().set({
    actorUid: auth.uid,
    actorRole,
    action: auditAction,
    targetType: "USER",
    targetId: targetUid,
    summary: `Updated account ${targetUid} from ${previousStatus} to ${status}${reason ? `: ${reason}` : ""}`,
    createdAt: FieldValue.serverTimestamp(),
  });

  return { success: true, targetUid, previousStatus, status };
}

async function resolveAuthoritativeToolCost({ db, toolId }) {
  try {
    const configDoc = await db.collection("admin_config").doc("student_tool_costs").get();
    if (configDoc.exists) {
      const costsMap = configDoc.data() && configDoc.data().costs;
      if (costsMap && Object.prototype.hasOwnProperty.call(costsMap, toolId)) {
        const parsed = Number(costsMap[toolId]);
        if (Number.isInteger(parsed) && parsed >= 1 && parsed <= 100) {
          return parsed;
        }
      }
    }
  } catch (_) {
    // Fall back safely to default catalog when admin_config is absent
  }

  if (Object.prototype.hasOwnProperty.call(DEFAULT_TOOL_COSTS, toolId)) {
    return DEFAULT_TOOL_COSTS[toolId];
  }
  return 5;
}

async function checkToolAvailability({ db, toolId, isOwner = false }) {
  const cleanId = String(toolId || "").trim();
  if (!cleanId || !TOOL_ID_REGEX.test(cleanId)) {
    return {
      available: false,
      reason: "Invalid or missing tool identifier.",
      toolId: cleanId,
      maintenanceMode: false,
    };
  }

  // 1. Check admin_config/tool_availability for maintenance mode or disabled list
  try {
    const availDoc = await db.collection("admin_config").doc("tool_availability").get();
    if (availDoc && availDoc.exists) {
      const availData = availDoc.data() || {};

      // Global maintenance mode blocks non-owners
      if (availData.maintenanceMode === true && !isOwner) {
        return {
          available: false,
          reason: String(
            availData.maintenanceMessage ||
              "AEROVANT AI tool engine is currently in maintenance mode. Please try again shortly."
          ),
          toolId: cleanId,
          maintenanceMode: true,
        };
      }

      // Check disabled tools (supports array, boolean map, or detailed object)
      const disabled = availData.disabledTools;
      if (Array.isArray(disabled) && disabled.includes(cleanId)) {
        return {
          available: false,
          reason: `Tool '${cleanId}' is temporarily disabled by administrators.`,
          toolId: cleanId,
          maintenanceMode: false,
        };
      } else if (disabled && typeof disabled === "object") {
        const entry = disabled[cleanId];
        if (entry === true) {
          return {
            available: false,
            reason: `Tool '${cleanId}' is temporarily disabled by administrators.`,
            toolId: cleanId,
            maintenanceMode: false,
          };
        } else if (entry && typeof entry === "object" && entry.disabled === true) {
          return {
            available: false,
            reason: String(entry.reason || `Tool '${cleanId}' is temporarily disabled.`),
            toolId: cleanId,
            maintenanceMode: false,
          };
        }
      }

      // If an explicit enabledTools allowlist is provided and non-empty
      const enabledList = availData.enabledTools;
      if (Array.isArray(enabledList) && enabledList.length > 0 && !enabledList.includes(cleanId) && !isOwner) {
        return {
          available: false,
          reason: `Tool '${cleanId}' is not enabled in this release.`,
          toolId: cleanId,
          maintenanceMode: false,
        };
      }
    }
  } catch (_) {
    // Non-blocking fallback if admin_config collection is unpopulated
  }

  // 2. Check individual tools/{toolId} document
  try {
    const toolDoc = await db.collection("tools").doc(cleanId).get();
    if (toolDoc && toolDoc.exists) {
      const tData = toolDoc.data() || {};
      const status = String(tData.status || "").toUpperCase();
      if (tData.enabled === false || tData.disabled === true || status === "DISABLED" || status === "MAINTENANCE") {
        return {
          available: false,
          reason: String(
            tData.maintenanceReason || tData.statusReason || `Tool '${cleanId}' is currently unavailable.`
          ),
          toolId: cleanId,
          maintenanceMode: status === "MAINTENANCE",
        };
      }
    }
  } catch (_) {
    // Non-blocking fallback
  }

  return {
    available: true,
    reason: "",
    toolId: cleanId,
    maintenanceMode: false,
  };
}

async function fetchWithTimeout(fetchImpl, url, options, timeoutMs = PROVIDER_TIMEOUT_MS) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    return await fetchImpl(url, { ...options, signal: controller.signal });
  } finally {
    clearTimeout(timer);
  }
}

async function callGeminiProvider({ fetchImpl, env, modelName, prompt, systemInstruction }) {
  const apiKey = String((env && env.GEMINI_API_KEY) || "").trim();
  if (!apiKey) {
    throw new EngineError("failed-precondition", "Server GEMINI_API_KEY is not configured.");
  }

  const safeModel = modelName || "gemini-2.5-flash";
  const url = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(safeModel)}:generateContent`;
  const body = {
    contents: [{ role: "user", parts: [{ text: prompt }] }],
  };
  if (systemInstruction) {
    body.systemInstruction = { parts: [{ text: systemInstruction }] };
  }

  const res = await fetchWithTimeout(fetchImpl, url, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "x-goog-api-key": apiKey,
    },
    body: JSON.stringify(body),
  });

  if (!res.ok) {
    const errText = await res.text().catch(() => "");
    throw new EngineError("unavailable", `Gemini upstream error (${res.status}): ${errText.slice(0, 200)}`);
  }

  const json = await res.json();
  const parts = json && json.candidates && json.candidates[0] && json.candidates[0].content && json.candidates[0].content.parts;
  const text = Array.isArray(parts) ? parts.map((p) => p.text || "").join("").trim() : "";
  if (!text) {
    throw new EngineError("unavailable", "Gemini returned an empty response.");
  }
  return text;
}

async function callOpenRouterProvider({ fetchImpl, env, modelName, prompt, systemInstruction }) {
  const apiKey = String((env && env.OPENROUTER_API_KEY) || "").trim();
  if (!apiKey) {
    throw new EngineError("failed-precondition", "Server OPENROUTER_API_KEY is not configured.");
  }

  const safeModel = modelName || "google/gemini-2.0-flash-001";
  const messages = [];
  if (systemInstruction) {
    messages.push({ role: "system", content: systemInstruction });
  }
  messages.push({ role: "user", content: prompt });

  const res = await fetchWithTimeout(fetchImpl, "https://openrouter.ai/api/v1/chat/completions", {
    method: "POST",
    headers: {
      Authorization: `Bearer ${apiKey}`,
      "Content-Type": "application/json",
      "HTTP-Referer": "https://aerovant.ai",
      "X-Title": "AEROVANT AI Tools",
    },
    body: JSON.stringify({
      model: safeModel,
      messages,
    }),
  });

  if (!res.ok) {
    const errText = await res.text().catch(() => "");
    throw new EngineError("unavailable", `OpenRouter upstream error (${res.status}): ${errText.slice(0, 200)}`);
  }

  const json = await res.json();
  const text = String(
    (json && json.choices && json.choices[0] && json.choices[0].message && json.choices[0].message.content) || ""
  ).trim();
  if (!text) {
    throw new EngineError("unavailable", "OpenRouter returned an empty response.");
  }
  return text;
}

async function callOpenAiCompatibleProvider({
  fetchImpl,
  apiKey,
  url,
  model,
  prompt,
  systemInstruction,
  providerName,
  extraHeaders = {},
}) {
  const messages = [];
  if (systemInstruction) {
    messages.push({ role: "system", content: systemInstruction });
  }
  messages.push({ role: "user", content: prompt });

  const res = await fetchWithTimeout(fetchImpl, url, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${apiKey}`,
      "Content-Type": "application/json",
      ...extraHeaders,
    },
    body: JSON.stringify({
      model,
      messages,
    }),
  });

  if (!res.ok) {
    const errText = await res.text().catch(() => "");
    throw new EngineError("unavailable", `${providerName} upstream error (${res.status}): ${errText.slice(0, 200)}`);
  }

  const json = await res.json();
  const text = String(
    (json && json.choices && json.choices[0] && json.choices[0].message && json.choices[0].message.content) || ""
  ).trim();
  if (!text) {
    throw new EngineError("unavailable", `${providerName} returned an empty response.`);
  }
  return text;
}

async function callGroqProvider({ fetchImpl, env, modelName, prompt, systemInstruction }) {
  const apiKey = String((env && env.GROQ_API_KEY) || "").trim();
  if (!apiKey) {
    throw new EngineError("failed-precondition", "Server GROQ_API_KEY is not configured.");
  }
  return await callOpenAiCompatibleProvider({
    fetchImpl,
    apiKey,
    url: "https://api.groq.com/openai/v1/chat/completions",
    model: modelName || "llama-3.3-70b-versatile",
    prompt,
    systemInstruction,
    providerName: "Groq",
  });
}

async function callMistralProvider({ fetchImpl, env, modelName, prompt, systemInstruction }) {
  const apiKey = String((env && env.MISTRAL_API_KEY) || "").trim();
  if (!apiKey) {
    throw new EngineError("failed-precondition", "Server MISTRAL_API_KEY is not configured.");
  }
  return await callOpenAiCompatibleProvider({
    fetchImpl,
    apiKey,
    url: "https://api.mistral.ai/v1/chat/completions",
    model: modelName || "mistral-small-latest",
    prompt,
    systemInstruction,
    providerName: "Mistral",
  });
}

async function callCerebrasProvider({ fetchImpl, env, modelName, prompt, systemInstruction }) {
  const apiKey = String((env && env.CEREBRAS_API_KEY) || "").trim();
  if (!apiKey) {
    throw new EngineError("failed-precondition", "Server CEREBRAS_API_KEY is not configured.");
  }
  return await callOpenAiCompatibleProvider({
    fetchImpl,
    apiKey,
    url: "https://api.cerebras.ai/v1/chat/completions",
    model: modelName || "llama3.1-70b",
    prompt,
    systemInstruction,
    providerName: "Cerebras",
  });
}

async function callDeepSeekProvider({ fetchImpl, env, modelName, prompt, systemInstruction }) {
  const apiKey = String((env && env.DEEPSEEK_API_KEY) || "").trim();
  if (!apiKey) {
    throw new EngineError("failed-precondition", "Server DEEPSEEK_API_KEY is not configured.");
  }
  return await callOpenAiCompatibleProvider({
    fetchImpl,
    apiKey,
    url: "https://api.deepseek.com/chat/completions",
    model: modelName || "deepseek-chat",
    prompt,
    systemInstruction,
    providerName: "DeepSeek",
  });
}

async function callOpenAiProvider({ fetchImpl, env, modelName, prompt, systemInstruction }) {
  const apiKey = String((env && env.OPENAI_API_KEY) || "").trim();
  if (!apiKey) {
    throw new EngineError("failed-precondition", "Server OPENAI_API_KEY is not configured.");
  }
  return await callOpenAiCompatibleProvider({
    fetchImpl,
    apiKey,
    url: "https://api.openai.com/v1/chat/completions",
    model: modelName || "gpt-4o-mini",
    prompt,
    systemInstruction,
    providerName: "OpenAI",
  });
}

async function callAnthropicProvider({ fetchImpl, env, modelName, prompt, systemInstruction }) {
  const apiKey = String((env && env.ANTHROPIC_API_KEY) || "").trim();
  if (!apiKey) {
    throw new EngineError("failed-precondition", "Server ANTHROPIC_API_KEY is not configured.");
  }
  const safeModel = modelName || "claude-3-5-sonnet-20241022";
  const body = {
    model: safeModel,
    max_tokens: 4096,
    messages: [{ role: "user", content: prompt }],
  };
  if (systemInstruction) {
    body.system = systemInstruction;
  }
  const res = await fetchWithTimeout(fetchImpl, "https://api.anthropic.com/v1/messages", {
    method: "POST",
    headers: {
      "x-api-key": apiKey,
      "anthropic-version": "2023-06-01",
      "Content-Type": "application/json",
    },
    body: JSON.stringify(body),
  });
  if (!res.ok) {
    const errText = await res.text().catch(() => "");
    throw new EngineError("unavailable", `Anthropic upstream error (${res.status}): ${errText.slice(0, 200)}`);
  }
  const json = await res.json();
  const parts = json && json.content;
  const text = Array.isArray(parts) ? parts.map((p) => p.text || "").join("").trim() : "";
  if (!text) {
    throw new EngineError("unavailable", "Anthropic returned an empty response.");
  }
  return text;
}

async function callHuggingFaceProvider({ fetchImpl, env, modelName, prompt, systemInstruction }) {
  const apiKey = String((env && env.HUGGINGFACE_API_TOKEN) || "").trim();
  if (!apiKey) {
    throw new EngineError("failed-precondition", "Server HUGGINGFACE_API_TOKEN is not configured.");
  }
  const safeModel = modelName || "meta-llama/Llama-3.2-3B-Instruct";
  const url = `https://api-inference.huggingface.co/models/${encodeURIComponent(safeModel)}`;
  const inputPrompt = systemInstruction ? `${systemInstruction}\n\n${prompt}` : prompt;
  const res = await fetchWithTimeout(fetchImpl, url, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${apiKey}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      inputs: inputPrompt,
      parameters: { max_new_tokens: 1024, return_full_text: false },
    }),
  });
  if (!res.ok) {
    const errText = await res.text().catch(() => "");
    throw new EngineError("unavailable", `HuggingFace upstream error (${res.status}): ${errText.slice(0, 200)}`);
  }
  const json = await res.json();
  let text = "";
  if (Array.isArray(json) && json[0]) {
    text = String(json[0].generated_text || "").trim();
  } else if (json && json.generated_text) {
    text = String(json.generated_text || "").trim();
  }
  if (!text) {
    throw new EngineError("unavailable", "HuggingFace returned an empty response.");
  }
  return text;
}

async function callKieAiProvider({ fetchImpl, env, modelName, prompt, systemInstruction }) {
  const apiKey = String((env && env.KIE_AI_API_KEY) || "").trim();
  if (!apiKey) {
    throw new EngineError("failed-precondition", "Server KIE_AI_API_KEY is not configured.");
  }
  const safeModel = modelName || "kie-media-v1";
  const res = await fetchWithTimeout(fetchImpl, "https://api.kie.ai/v1/generation", {
    method: "POST",
    headers: {
      Authorization: `Bearer ${apiKey}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      model: safeModel,
      prompt,
      systemInstruction: systemInstruction || undefined,
    }),
  });
  if (!res.ok) {
    const errText = await res.text().catch(() => "");
    throw new EngineError("unavailable", `Kie AI upstream error (${res.status}): ${errText.slice(0, 200)}`);
  }
  const json = await res.json();
  const text = String((json && (json.output || json.result || (json.data && json.data.url))) || "").trim();
  if (!text) {
    throw new EngineError("unavailable", "Kie AI returned an empty response.");
  }
  return text;
}

async function callAiProvider({ provider, fetchImpl, env, modelName, prompt, systemInstruction }) {
  switch (provider) {
    case "gemini":
      return await callGeminiProvider({ fetchImpl, env, modelName, prompt, systemInstruction });
    case "openrouter":
      return await callOpenRouterProvider({ fetchImpl, env, modelName, prompt, systemInstruction });
    case "groq":
      return await callGroqProvider({ fetchImpl, env, modelName, prompt, systemInstruction });
    case "mistral":
      return await callMistralProvider({ fetchImpl, env, modelName, prompt, systemInstruction });
    case "cerebras":
      return await callCerebrasProvider({ fetchImpl, env, modelName, prompt, systemInstruction });
    case "deepseek":
      return await callDeepSeekProvider({ fetchImpl, env, modelName, prompt, systemInstruction });
    case "openai":
      return await callOpenAiProvider({ fetchImpl, env, modelName, prompt, systemInstruction });
    case "anthropic":
      return await callAnthropicProvider({ fetchImpl, env, modelName, prompt, systemInstruction });
    case "huggingface":
      return await callHuggingFaceProvider({ fetchImpl, env, modelName, prompt, systemInstruction });
    case "kie_ai":
      return await callKieAiProvider({ fetchImpl, env, modelName, prompt, systemInstruction });
    default:
      throw new EngineError("invalid-argument", `No runner implementation for provider '${provider}'.`);
  }
}

async function executeAiTool({
  db,
  FieldValue,
  auth,
  data,
  fetchImpl = globalThis.fetch,
  env = process.env,
}) {
  if (!auth || !auth.uid) {
    throw new EngineError("unauthenticated", "Authentication required.");
  }

  const payload = data || {};
  const toolId = String(payload.toolId || "").trim();
  const prompt = String(payload.prompt || "").trim();
  const systemInstruction = payload.systemInstruction
    ? String(payload.systemInstruction).trim().slice(0, 4000)
    : "";
  const requestedProvider = String(payload.provider || "gemini").trim().toLowerCase();
  const modelName = payload.modelName ? String(payload.modelName).trim() : "";
  const capability = String(payload.capability || "TEXT").trim().toUpperCase();

  if (!TOOL_ID_REGEX.test(toolId)) {
    throw new EngineError("invalid-argument", "Invalid or missing toolId.");
  }
  if (!prompt || prompt.length > MAX_PROMPT_LENGTH) {
    throw new EngineError("invalid-argument", `Prompt must be between 1 and ${MAX_PROMPT_LENGTH} characters.`);
  }
  if (!ALLOWED_PROVIDERS.has(requestedProvider)) {
    throw new EngineError("invalid-argument", `Unsupported provider: ${requestedProvider}.`);
  }
  if (modelName && !MODEL_NAME_REGEX.test(modelName)) {
    throw new EngineError("invalid-argument", "Invalid modelName format.");
  }

  const uid = auth.uid;
  const ownerFlag = await resolveVerifiedOwnerStatus({ db, auth, env });

  // 1. Tool availability check (rejects disabled / maintenance tools BEFORE deducting credits)
  const availability = await checkToolAvailability({ db, toolId, isOwner: ownerFlag });
  if (!availability.available) {
    throw new EngineError("unavailable", availability.reason || `Tool '${toolId}' is currently unavailable.`);
  }

  // 2. Provider routing & configuration check (verifies server secrets exist BEFORE deducting credits)
  let activeProvider = requestedProvider;
  if (activeProvider === "auto") {
    const route = routeCapabilityProvider(capability, env);
    if (!route.configured || !route.selectedProvider) {
      throw new EngineError("failed-precondition", `No configured AI provider available for capability: ${capability}.`);
    }
    activeProvider = route.selectedProvider;
  }

  const adapter = PROVIDER_ADAPTERS[activeProvider];
  if (!adapter) {
    throw new EngineError("invalid-argument", `Unsupported provider adapter: ${activeProvider}.`);
  }

  const configuredKey = String((env && env[adapter.envKey]) || "").trim();
  if (!configuredKey) {
    throw new EngineError("failed-precondition", `Server ${adapter.envKey} is not configured.`);
  }

  const authoritativeCost = await resolveAuthoritativeToolCost({ db, toolId });
  const userRef = db.collection("users").doc(uid);

  // 3. User credit validation and atomic deduction in Firestore transaction
  const billing = await db.runTransaction(async (transaction) => {
    const userDoc = await transaction.get(userRef);
    if (!userDoc.exists) {
      throw new EngineError("not-found", "User profile not found.");
    }

    const userData = userDoc.data() || {};
    assertApprovedAccount({ userData, isOwner: ownerFlag });

    if (ownerFlag) {
      transaction.update(userRef, {
        lifetimeCreditsSpent: FieldValue.increment(authoritativeCost),
        updatedAt: FieldValue.serverTimestamp(),
      });
      const txRef = userRef.collection("transactions").doc();
      transaction.set(txRef, {
        userId: uid,
        amount: -authoritativeCost,
        type: "TOOL_EXECUTION",
        toolId,
        description: `Owner execution: ${toolId} via ${activeProvider}`,
        createdAt: FieldValue.serverTimestamp(),
      });
      return { mode: "owner", charged: 0, remainingBalance: userData.creditsBalance || 999999 };
    }

    const freePasses = Number(userData.freeToolPasses || 0);
    if (freePasses > 0) {
      transaction.update(userRef, {
        freeToolPasses: FieldValue.increment(-1),
        updatedAt: FieldValue.serverTimestamp(),
      });
      const txRef = userRef.collection("transactions").doc();
      transaction.set(txRef, {
        userId: uid,
        amount: 0,
        type: "TOOL_EXECUTION",
        toolId,
        description: `Executed ${toolId} via ${activeProvider} (Free Tool Pass • saved ${authoritativeCost} cr)`,
        createdAt: FieldValue.serverTimestamp(),
      });
      return { mode: "free_pass", charged: 0, remainingBalance: Number(userData.creditsBalance || 0) };
    }

    const currentBalance = Number(userData.creditsBalance || 0);
    if (currentBalance < authoritativeCost) {
      throw new EngineError(
        "failed-precondition",
        `Insufficient credits (Balance: ${currentBalance}, Required: ${authoritativeCost}).`
      );
    }

    const newBalance = currentBalance - authoritativeCost;
    transaction.update(userRef, {
      creditsBalance: newBalance,
      lifetimeCreditsSpent: FieldValue.increment(authoritativeCost),
      updatedAt: FieldValue.serverTimestamp(),
    });
    const txRef = userRef.collection("transactions").doc();
    transaction.set(txRef, {
      userId: uid,
      amount: -authoritativeCost,
      type: "TOOL_EXECUTION",
      toolId,
      description: `Executed ${toolId} via ${activeProvider}`,
      createdAt: FieldValue.serverTimestamp(),
    });
    return { mode: "credits", charged: authoritativeCost, remainingBalance: newBalance };
  });

  // 4. Secure AI Provider Execution
  const startedAt = Date.now();
  const effectiveModel = modelName || DEFAULT_MODELS[activeProvider] || "gemini-2.5-flash";

  try {
    const output = await callAiProvider({
      provider: activeProvider,
      fetchImpl,
      env,
      modelName: effectiveModel,
      prompt,
      systemInstruction,
    });

    const durationMs = Date.now() - startedAt;

    try {
      await userRef.collection("tool_executions").doc().set({
        userId: uid,
        toolId,
        provider: activeProvider,
        modelName: effectiveModel,
        creditsCharged: billing.charged,
        billingMode: billing.mode,
        durationMs,
        status: "SUCCESS",
        createdAt: FieldValue.serverTimestamp(),
      });
    } catch (_) {
      // Non-blocking telemetry
    }

    return {
      success: true,
      toolId,
      provider: activeProvider,
      modelName: effectiveModel,
      creditsCharged: billing.charged,
      billingMode: billing.mode,
      remainingBalance: billing.remainingBalance,
      durationMs,
      output,
    };
  } catch (providerErr) {
    // 5. Automatic atomic refund on provider failure or timeout
    if (billing.mode === "credits" && billing.charged > 0) {
      await db.runTransaction(async (transaction) => {
        transaction.update(userRef, {
          creditsBalance: FieldValue.increment(billing.charged),
          lifetimeCreditsSpent: FieldValue.increment(-billing.charged),
          updatedAt: FieldValue.serverTimestamp(),
        });
        const refundTxRef = userRef.collection("transactions").doc();
        transaction.set(refundTxRef, {
          userId: uid,
          amount: billing.charged,
          type: "TOOL_REFUND",
          toolId,
          description: `Auto-refund for failed ${toolId} execution via ${activeProvider}`,
          createdAt: FieldValue.serverTimestamp(),
        });
      });
    } else if (billing.mode === "free_pass") {
      await db.runTransaction(async (transaction) => {
        transaction.update(userRef, {
          freeToolPasses: FieldValue.increment(1),
          updatedAt: FieldValue.serverTimestamp(),
        });
        const refundTxRef = userRef.collection("transactions").doc();
        transaction.set(refundTxRef, {
          userId: uid,
          amount: 0,
          type: "TOOL_REFUND",
          toolId,
          description: `Restored Free Tool Pass after failed ${toolId} execution`,
          createdAt: FieldValue.serverTimestamp(),
        });
      });
    }

    if (providerErr instanceof EngineError) {
      throw providerErr;
    }
    throw new EngineError("unavailable", `AI provider error: ${providerErr.message || "Unknown failure"}`);
  }
}


async function deductCreditsForTool({ db, FieldValue, auth, data, env = process.env }) {
  if (!auth || !auth.uid) {
    throw new EngineError("unauthenticated", "Authentication required.");
  }

  const uid = auth.uid;
  const toolId = String((data && data.toolId) || "").trim();
  if (!TOOL_ID_REGEX.test(toolId)) {
    throw new EngineError("invalid-argument", "Invalid toolId.");
  }

  const ownerFlag = await resolveVerifiedOwnerStatus({ db, auth, env });
  if (ownerFlag) {
    return { success: true, balance: 999999, ownerOverride: true };
  }

  const authoritativeCost = await resolveAuthoritativeToolCost({ db, toolId });
  const userRef = db.collection("users").doc(uid);

  return await db.runTransaction(async (transaction) => {
    const userDoc = await transaction.get(userRef);
    if (!userDoc.exists) {
      throw new EngineError("not-found", "User profile not found.");
    }

    const userData = userDoc.data() || {};
    assertApprovedAccount({ userData, isOwner: false });

    const currentBalance = Number(userData.creditsBalance || 0);
    if (currentBalance < authoritativeCost) {
      throw new EngineError("failed-precondition", "Insufficient credits balance.");
    }

    const newBalance = currentBalance - authoritativeCost;
    transaction.update(userRef, {
      creditsBalance: newBalance,
      lifetimeCreditsSpent: FieldValue.increment(authoritativeCost),
      updatedAt: FieldValue.serverTimestamp(),
    });

    const txRef = userRef.collection("transactions").doc();
    transaction.set(txRef, {
      userId: uid,
      amount: -authoritativeCost,
      type: "TOOL_EXECUTION",
      toolId,
      description: `Execution of tool: ${toolId}`,
      createdAt: FieldValue.serverTimestamp(),
    });

    return { success: true, balance: newBalance, cost: authoritativeCost };
  });
}

// =========================================================================
// ADMIN PANEL PASSWORD SECURITY (SCRYPT + RATE LIMITING + SESSION TTL + MFA)
// =========================================================================

const ICON_ORDER_STATUSES = new Set([
  "PENDING_PAYMENT",
  "PENDING_VERIFICATION",
  "MORE_INFORMATION_REQUIRED",
  "PAYMENT_REJECTED",
  "APPROVED",
  "ACTIVATION_PENDING",
  "ACTIVE",
  "ACTIVATION_FAILED",
  "REFUNDED",
]);

const ICON_ID_REGEX = /^icon_(0[1-9]|[1-4][0-9]|50)$/;

function hashAdminPasscode(passcode, saltHex = crypto.randomBytes(16).toString("hex")) {
  const clean = String(passcode || "");
  if (clean.length < 8) {
    throw new EngineError("invalid-argument", "Admin passcode must be at least 8 characters.");
  }
  const derived = crypto.scryptSync(clean, saltHex, 64).toString("hex");
  return `scrypt$${saltHex}$${derived}`;
}

function verifyScryptHash(passcode, storedHash) {
  const parts = String(storedHash || "").split("$");
  if (parts.length !== 3 || parts[0] !== "scrypt") return false;
  const [, saltHex, expectedHex] = parts;
  if (!saltHex || !expectedHex) return false;
  try {
    const derivedBuf = crypto.scryptSync(String(passcode || ""), saltHex, 64);
    const expectedBuf = Buffer.from(expectedHex, "hex");
    if (derivedBuf.length !== expectedBuf.length) return false;
    return crypto.timingSafeEqual(derivedBuf, expectedBuf);
  } catch (_) {
    return false;
  }
}

/**
 * Server-side Admin Panel verification with:
 * - Verified Firebase Auth + Admin/Owner role check
 * - Scrypt password/passcode check against server-only env hash (NEVER hardcoded or logged)
 * - Rate limiting & suspicious login lockout (5 failed attempts -> 5m cooldown)
 * - Session expiration timestamp + MFA enrollment status check
 * - Immutable `admin_audit_logs` record on every attempt
 */
async function verifyAdminPanelAccess({
  db,
  FieldValue,
  auth,
  data,
  nowMs = Date.now(),
  env = process.env,
}) {
  if (!auth || !auth.uid) {
    throw new EngineError("unauthenticated", "Firebase Authentication is required.");
  }
  const uid = auth.uid;
  const actorRole = await resolveActorRole({ db, auth, env });
  if (actorRole !== "OWNER" && actorRole !== "ADMIN") {
    await db.collection("admin_audit_logs").doc().set({
      actorUid: uid,
      actorRole,
      action: "ADMIN_PANEL_UNAUTHORIZED_ATTEMPT",
      targetType: "ADMIN_SECURITY",
      targetId: uid,
      summary: "Non-admin user attempted to open Admin Panel.",
      severity: "CRITICAL",
      clientPlatform: String((data && data.platform) || "WEB"),
      createdAt: FieldValue.serverTimestamp(),
    });
    throw new EngineError("permission-denied", "Only verified Owner or Admin accounts can access the Admin Panel.");
  }

  const securityRef = db.collection("admin_security_state").doc(uid);
  const secSnap = await securityRef.get();
  const secData = secSnap.exists ? (secSnap.data() || {}) : {};
  const lockedUntilMs = Number(secData.lockedUntilMs || 0);
  if (lockedUntilMs > nowMs) {
    const waitSec = Math.ceil((lockedUntilMs - nowMs) / 1000);
    throw new EngineError(
      "resource-exhausted",
      `Too many failed admin login attempts. Account locked for ${waitSec} seconds.`
    );
  }

  const configuredHash = String((env && env.ADMIN_PANEL_PASSCODE_HASH) || "").trim();
  if (!configuredHash) {
    throw new EngineError(
      "failed-precondition",
      "Server ADMIN_PANEL_PASSCODE_HASH is not configured. Configure it securely via Firebase Functions Secrets."
    );
  }

  const suppliedPasscode = String((data && data.passcode) || "");
  const isPasscodeValid = suppliedPasscode.length > 0 && verifyScryptHash(suppliedPasscode, configuredHash);

  if (!isPasscodeValid) {
    const nextFails = Number(secData.failedAttempts || 0) + 1;
    const isLockout = nextFails >= 5;
    const nextLockedUntil = isLockout ? nowMs + 5 * 60 * 1000 : 0;
    await securityRef.set({
      uid,
      failedAttempts: nextFails,
      lockedUntilMs: nextLockedUntil,
      lastFailedAtMs: nowMs,
      updatedAt: FieldValue.serverTimestamp(),
    });
    await db.collection("admin_audit_logs").doc().set({
      actorUid: uid,
      actorRole,
      action: isLockout ? "ADMIN_LOGIN_LOCKOUT" : "ADMIN_LOGIN_FAILED",
      targetType: "ADMIN_SECURITY",
      targetId: uid,
      summary: `Failed admin passcode verification attempt #${nextFails}. Locked: ${isLockout}.`,
      severity: isLockout ? "CRITICAL" : "WARNING",
      clientPlatform: String((data && data.platform) || "WEB"),
      createdAt: FieldValue.serverTimestamp(),
    });
    throw new EngineError(
      isLockout ? "resource-exhausted" : "permission-denied",
      isLockout
        ? "Suspicious login protection triggered: Admin login locked for 5 minutes."
        : `Invalid admin credentials (${nextFails}/5 attempts).`
    );
  }

  const ttlMinutes = Math.max(5, Math.min(60, Number((env && env.ADMIN_SESSION_TTL_MINUTES) || 15)));
  const sessionExpiresAtMs = nowMs + ttlMinutes * 60 * 1000;
  const tokenClaims = (auth && auth.token) || {};
  const mfaEnrolled = Boolean(
    tokenClaims.firebase &&
    tokenClaims.firebase.sign_in_second_factor
  );

  await securityRef.set({
    uid,
    failedAttempts: 0,
    lockedUntilMs: 0,
    lastVerifiedAtMs: nowMs,
    sessionExpiresAtMs,
    updatedAt: FieldValue.serverTimestamp(),
  });

  await db.collection("admin_audit_logs").doc().set({
    actorUid: uid,
    actorRole,
    action: "ADMIN_PANEL_SESSION_VERIFIED",
    targetType: "ADMIN_SECURITY",
    targetId: uid,
    summary: `Admin session verified (${ttlMinutes}m expiry, MFA second factor: ${mfaEnrolled}).`,
    severity: "INFO",
    clientPlatform: String((data && data.platform) || "WEB"),
    createdAt: FieldValue.serverTimestamp(),
  });

  return {
    authorized: true,
    uid,
    role: actorRole,
    sessionExpiresAtMs,
    ttlMinutes,
    mfaEnrolled,
  };
}

// =========================================================================
// APP ICON STORE – ATOMIC PURCHASE, VERIFICATION & INSTANT ACTIVATION
// =========================================================================

function priceForIconId(iconId) {
  const match = ICON_ID_REGEX.exec(String(iconId || "").trim().toLowerCase());
  if (!match) return null;
  const num = Number(match[1]);
  if (num === 1) return 9;
  if (num === 2) return 19;
  if (num === 3) return 29;
  if (num === 4) return 39;
  if (num === 5) return 49;
  return 50;
}

async function createIconOrder({ db, FieldValue, auth, data, nowMs = Date.now(), env = process.env }) {
  if (!auth || !auth.uid) throw new EngineError("unauthenticated", "Authentication required.");
  const uid = auth.uid;
  const ownerFlag = await resolveVerifiedOwnerStatus({ db, auth, env });
  const userSnap = await db.collection("users").doc(uid).get();
  if (!userSnap.exists) throw new EngineError("not-found", "User profile not found.");
  const userData = userSnap.data() || {};
  assertApprovedAccount({ userData, isOwner: ownerFlag });

  const payload = data || {};
  const iconId = String(payload.iconId || "").trim().toLowerCase();
  const authoritativePrice = priceForIconId(iconId);
  if (authoritativePrice == null) {
    throw new EngineError("invalid-argument", `Unsupported iconId: ${iconId}`);
  }
  const iconNumber = Number(iconId.slice(5));
  const iconName = String(payload.iconName || `Icon #${iconNumber}`).trim().slice(0, 80);
  const orderId = String(payload.orderId || `ICON-${nowMs % 1000000}-${Math.floor(1000 + (nowMs % 9000))}`).trim();

  await db.collection("icon_orders").doc(orderId).set({
    orderId,
    userId: uid,
    userName: String(userData.displayName || "").slice(0, 100),
    userEmail: String(userData.email || "").slice(0, 200),
    iconId,
    iconNumber,
    iconName,
    amountInr: authoritativePrice,
    upiIdUsed: String(payload.upiIdUsed || "").trim().slice(0, 80),
    transactionReference: "",
    paymentDateTime: "",
    screenshotUri: "",
    notes: "",
    paymentStatus: "PENDING_PAYMENT",
    approvalStatus: "PENDING_PAYMENT",
    status: "PENDING_PAYMENT",
    rejectionReason: "",
    moreInfoMessage: "",
    activationError: "",
    approvedBy: "",
    approvedAtMs: 0,
    activatedAtMs: 0,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });

  return {
    orderId,
    userId: uid,
    iconId,
    amountInr: authoritativePrice,
    status: "PENDING_PAYMENT",
    activated: false,
  };
}

async function submitIconPaymentVerification({ db, FieldValue, auth, data, env = process.env }) {
  if (!auth || !auth.uid) throw new EngineError("unauthenticated", "Authentication required.");
  const uid = auth.uid;
  const ownerFlag = await resolveVerifiedOwnerStatus({ db, auth, env });
  const userSnap = await db.collection("users").doc(uid).get();
  if (!userSnap.exists) throw new EngineError("not-found", "User profile not found.");
  const userData = userSnap.data() || {};
  assertApprovedAccount({ userData, isOwner: ownerFlag });

  const payload = data || {};
  const orderId = String(payload.orderId || "").trim();
  const normalizedUtr = normalizeUtr(payload.transactionReference || payload.utr || "");
  if (!orderId) throw new EngineError("invalid-argument", "orderId is required.");
  if (!isValidUtr(normalizedUtr)) {
    throw new EngineError("invalid-argument", "Valid 10–30 character alphanumeric UTR is required.");
  }

  const orderRef = db.collection("icon_orders").doc(orderId);
  const verifRef = db.collection("payment_verifications").doc(orderId);
  const usedUtrRef = db.collection("used_utrs").doc(normalizedUtr);

  return await db.runTransaction(async (tx) => {
    const orderSnap = await tx.get(orderRef);
    if (!orderSnap.exists) throw new EngineError("not-found", "Icon order not found.");
    const order = orderSnap.data() || {};
    if (order.userId !== uid) throw new EngineError("permission-denied", "Order belongs to another user.");
    if (["APPROVED", "ACTIVATION_PENDING", "ACTIVE"].includes(order.status)) {
      throw new EngineError("failed-precondition", "Order is already approved.");
    }

    const usedSnap = await tx.get(usedUtrRef);
    if (usedSnap.exists) {
      throw new EngineError("already-exists", `Duplicate UTR ${normalizedUtr} has already been used.`);
    }

    tx.update(orderRef, {
      transactionReference: normalizedUtr,
      paymentDateTime: String(payload.paymentDateTime || "").trim().slice(0, 40),
      screenshotUri: String(payload.screenshotUri || "").trim().slice(0, 500),
      notes: String(payload.notes || "").trim().slice(0, 240),
      paymentStatus: "PENDING_VERIFICATION",
      approvalStatus: "PENDING_VERIFICATION",
      status: "PENDING_VERIFICATION",
      updatedAt: FieldValue.serverTimestamp(),
    });

    tx.set(verifRef, {
      orderId,
      userId: uid,
      userName: order.userName || "",
      userEmail: order.userEmail || "",
      productType: "app_icon",
      productId: order.iconId,
      productName: `Icon #${order.iconNumber}: ${order.iconName}`,
      amountInr: order.amountInr,
      upiIdUsed: order.upiIdUsed || "",
      transactionReference: normalizedUtr,
      paymentDateTime: String(payload.paymentDateTime || "").trim().slice(0, 40),
      screenshotAttached: Boolean(payload.screenshotUri),
      status: "PENDING_VERIFICATION",
      verifiedBy: "",
      verificationNote: "",
      verifiedAtMs: 0,
      submittedAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    return {
      orderId,
      status: "PENDING_VERIFICATION",
      transactionReference: normalizedUtr,
      activated: false,
    };
  });
}

async function reviewIconOrder({ db, FieldValue, auth, data, nowMs = Date.now(), env = process.env }) {
  if (!auth || !auth.uid) throw new EngineError("unauthenticated", "Authentication required.");
  const actorRole = await resolveActorRole({ db, auth, env });
  if (actorRole !== "OWNER" && actorRole !== "ADMIN") {
    throw new EngineError("permission-denied", "Only verified Admin or Owner accounts can review icon orders.");
  }

  const payload = data || {};
  const orderId = String(payload.orderId || "").trim();
  const decision = String(payload.decision || "").trim().toUpperCase();
  if (!orderId) throw new EngineError("invalid-argument", "orderId is required.");
  if (!["APPROVE", "REJECT", "MORE_INFO", "REFUND"].includes(decision)) {
    throw new EngineError("invalid-argument", "Decision must be APPROVE, REJECT, MORE_INFO, or REFUND.");
  }

  const orderRef = db.collection("icon_orders").doc(orderId);
  const verifRef = db.collection("payment_verifications").doc(orderId);

  return await db.runTransaction(async (tx) => {
    const orderSnap = await tx.get(orderRef);
    if (!orderSnap.exists) throw new EngineError("not-found", "Icon order not found.");
    const order = orderSnap.data() || {};

    if (decision === "APPROVE") {
      if (["APPROVED", "ACTIVATION_PENDING", "ACTIVE", "ACTIVATION_FAILED"].includes(order.status)) {
        throw new EngineError("failed-precondition", `Duplicate approval prevented: Order ${orderId} is already ${order.status}.`);
      }
      if (!["PENDING_VERIFICATION", "MORE_INFORMATION_REQUIRED"].includes(order.status)) {
        throw new EngineError("failed-precondition", `Order ${orderId} cannot be approved from status ${order.status}.`);
      }
      const normalizedUtr = normalizeUtr(order.transactionReference || "");
      if (!isValidUtr(normalizedUtr)) {
        throw new EngineError("failed-precondition", "Cannot approve order without a valid submitted UTR.");
      }

      const usedUtrRef = db.collection("used_utrs").doc(normalizedUtr);
      const usedSnap = await tx.get(usedUtrRef);
      if (usedSnap.exists) {
        throw new EngineError("already-exists", `UTR ${normalizedUtr} was already approved for another order.`);
      }

      const userRef = db.collection("users").doc(order.userId);
      const userSnap = await tx.get(userRef);
      if (!userSnap.exists) throw new EngineError("not-found", "Target user not found.");
      const userData = userSnap.data() || {};

      const entitlementId = `${order.userId}_${order.iconId}`;
      const entitlementRef = db.collection("icon_entitlements").doc(entitlementId);

      tx.set(usedUtrRef, {
        utr: normalizedUtr,
        orderId,
        userId: order.userId,
        iconId: order.iconId,
        amountInr: order.amountInr,
        approvedBy: auth.uid,
        approvedAt: FieldValue.serverTimestamp(),
      });

      tx.update(orderRef, {
        paymentStatus: "APPROVED",
        approvalStatus: "APPROVED",
        status: "ACTIVATION_PENDING",
        approvedBy: auth.uid,
        approvedAtMs: nowMs,
        rejectionReason: "",
        moreInfoMessage: "",
        activationError: "",
        updatedAt: FieldValue.serverTimestamp(),
      });

      tx.set(verifRef, {
        orderId,
        userId: order.userId,
        productType: "app_icon",
        productId: order.iconId,
        amountInr: order.amountInr,
        transactionReference: normalizedUtr,
        status: "APPROVED",
        verifiedBy: auth.uid,
        verificationNote: String(payload.verificationNote || "Verified by Admin").slice(0, 240),
        verifiedAtMs: nowMs,
        updatedAt: FieldValue.serverTimestamp(),
      });

      tx.set(entitlementRef, {
        userId: order.userId,
        iconId: order.iconId,
        iconNumber: order.iconNumber,
        iconName: order.iconName,
        orderId,
        status: "ACTIVE",
        verifiedBy: auth.uid,
        grantedAtMs: nowMs,
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });

      const currentOwned = Array.isArray(userData.ownedIconIds) ? [...userData.ownedIconIds] : [];
      if (!currentOwned.includes(order.iconId)) currentOwned.push(order.iconId);

      tx.update(userRef, {
        ownedIconIds: currentOwned,
        selectedIconId: order.iconId,
        pendingIconActivationId: order.iconId,
        pendingIconActivationOrderId: orderId,
        updatedAt: FieldValue.serverTimestamp(),
      });

      tx.set(db.collection("admin_audit_logs").doc(), {
        actorUid: auth.uid,
        actorRole,
        action: "APPROVE_ICON_ORDER_AND_ACTIVATE",
        targetType: "ICON_ORDER",
        targetId: orderId,
        summary: `Approved ${order.iconId} (₹${order.amountInr}, UTR ${normalizedUtr}) for ${order.userId}. Activation dispatched.`,
        severity: "INFO",
        clientPlatform: String(payload.platform || "BACKEND"),
        createdAt: FieldValue.serverTimestamp(),
      });

      return {
        success: true,
        orderId,
        iconId: order.iconId,
        status: "ACTIVATION_PENDING",
        entitlementStatus: "ACTIVE",
      };
    }

    if (decision === "REJECT") {
      if (["APPROVED", "ACTIVATION_PENDING", "ACTIVE"].includes(order.status)) {
        throw new EngineError("failed-precondition", "Approved orders cannot be rejected — use REFUND instead.");
      }
      const reason = String(payload.reason || "Payment could not be verified.").trim().slice(0, 300);
      tx.update(orderRef, {
        paymentStatus: "PAYMENT_REJECTED",
        approvalStatus: "PAYMENT_REJECTED",
        status: "PAYMENT_REJECTED",
        rejectionReason: reason,
        approvedBy: auth.uid,
        updatedAt: FieldValue.serverTimestamp(),
      });
      tx.set(db.collection("admin_audit_logs").doc(), {
        actorUid: auth.uid,
        actorRole,
        action: "REJECT_ICON_ORDER",
        targetType: "ICON_ORDER",
        targetId: orderId,
        summary: `Rejected ${order.iconId} order ${orderId}: ${reason}`,
        severity: "WARNING",
        clientPlatform: String(payload.platform || "BACKEND"),
        createdAt: FieldValue.serverTimestamp(),
      });
      return { success: true, orderId, status: "PAYMENT_REJECTED", entitlementGranted: false };
    }

    if (decision === "MORE_INFO") {
      const msg = String(payload.message || "Please verify UTR & timestamp.").trim().slice(0, 300);
      tx.update(orderRef, {
        approvalStatus: "MORE_INFORMATION_REQUIRED",
        status: "MORE_INFORMATION_REQUIRED",
        moreInfoMessage: msg,
        updatedAt: FieldValue.serverTimestamp(),
      });
      return { success: true, orderId, status: "MORE_INFORMATION_REQUIRED" };
    }

    // REFUND
    const reason = String(payload.reason || "Refunded by administrator.").trim().slice(0, 300);
    tx.update(orderRef, {
      paymentStatus: "REFUNDED",
      status: "REFUNDED",
      rejectionReason: reason,
      updatedAt: FieldValue.serverTimestamp(),
    });
    tx.set(db.collection("icon_entitlements").doc(`${order.userId}_${order.iconId}`), {
      userId: order.userId,
      iconId: order.iconId,
      orderId,
      status: "REFUNDED",
      updatedAt: FieldValue.serverTimestamp(),
    });
    return { success: true, orderId, status: "REFUNDED" };
  });
}

async function completeIconActivation({ db, FieldValue, auth, data, nowMs = Date.now() }) {
  if (!auth || !auth.uid) throw new EngineError("unauthenticated", "Authentication required.");
  const uid = auth.uid;
  const payload = data || {};
  const orderId = String(payload.orderId || "").trim();
  const succeeded = Boolean(payload.succeeded);
  const errorMessage = String(payload.errorMessage || "").trim().slice(0, 300);
  if (!orderId) throw new EngineError("invalid-argument", "orderId is required.");

  const orderRef = db.collection("icon_orders").doc(orderId);
  const userRef = db.collection("users").doc(uid);

  return await db.runTransaction(async (tx) => {
    const orderSnap = await tx.get(orderRef);
    if (!orderSnap.exists) throw new EngineError("not-found", "Icon order not found.");
    const order = orderSnap.data() || {};
    if (order.userId !== uid) throw new EngineError("permission-denied", "Order belongs to another user.");
    if (!["ACTIVATION_PENDING", "APPROVED", "ACTIVATION_FAILED"].includes(order.status)) {
      throw new EngineError("failed-precondition", `Cannot record activation outcome from status ${order.status}.`);
    }

    const nextStatus = succeeded ? "ACTIVE" : "ACTIVATION_FAILED";
    tx.update(orderRef, {
      status: nextStatus,
      activationError: succeeded ? "" : errorMessage,
      activatedAtMs: succeeded ? nowMs : 0,
      updatedAt: FieldValue.serverTimestamp(),
    });
    if (succeeded) {
      tx.update(userRef, {
        selectedIconId: order.iconId,
        pendingIconActivationId: "",
        pendingIconActivationOrderId: "",
        updatedAt: FieldValue.serverTimestamp(),
      });
    }
    return {
      success: true,
      orderId,
      iconId: order.iconId,
      status: nextStatus,
      entitlementPreserved: true,
    };
  });
}

module.exports = {
  PAID_PLAN_IDS,
  ULTRA_STUDIO_PLAN_IDS,
  PLAN_MONTHLY_CREDITS,
  PLAN_DURATION_MS,
  THEME_CATALOG,
  VALID_THEME_MODES,
  ACCOUNT_STATUSES,
  ICON_ORDER_STATUSES,
  DEFAULT_TOOL_COSTS,
  PROVIDER_ADAPTERS,
  OFFICIAL_LAUNCH_2027,
  EngineError,
  isVerifiedOwner,
  resolveVerifiedOwnerStatus,
  resolveActorRole,
  normalizeAccountStatus,
  resolveAuthoritativeEntitlement,
  assertApprovedAccount,
  isPaidPlan,
  isSubscriptionExpired,
  normalizeUtr,
  isValidUtr,
  hashAdminPasscode,
  verifyScryptHash,
  verifyAdminPanelAccess,
  priceForIconId,
  createIconOrder,
  submitIconPaymentVerification,
  reviewIconOrder,
  completeIconActivation,
  routeCapabilityProvider,
  syncOwnerMasterEntitlement,
  registerOrFetchUserAccount,
  migrateOwnerAccount,
  resolveThemeEntitlement,
  getThemeEntitlement,
  applyUserTheme,
  recordRewardedThemeAd,
  submitPaymentRequest,
  reviewPaymentRequest,
  requestAccountDeletion,
  assignStaffRole,
  updateUserAccountStatus,
  resolveAuthoritativeToolCost,
  checkToolAvailability,
  callAiProvider,
  ALLOWED_PROVIDERS,
  DEFAULT_MODELS,
  deductCreditsForTool,
  executeAiTool,
};
