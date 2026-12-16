"use strict";

const functions = require("firebase-functions");
const admin = require("firebase-admin");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const {
  PLAN_MONTHLY_CREDITS,
  PLAN_DURATION_MS,
  OFFICIAL_LAUNCH_2027,
  EngineError,
  resolveVerifiedOwnerStatus,
  resolveActorRole,
  resolveAuthoritativeEntitlement,
  assertApprovedAccount,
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
  deductCreditsForTool,
  executeAiTool,
  checkToolAvailability,
  verifyAdminPanelAccess,
  createIconOrder,
  submitIconPaymentVerification,
  reviewIconOrder,
  completeIconActivation,
} = require("./toolEngine");

const app = admin.apps.length ? admin.app() : admin.initializeApp();
const DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-aerovant-0c71df59-07ec-4596-8a6e-d203e47787d6";
const db = getFirestore(app, DATABASE_ID);
const authAdmin = admin.auth(app);

function rethrowAsHttpsError(err) {
  if (err instanceof functions.https.HttpsError) {
    throw err;
  }
  if (err instanceof EngineError) {
    throw new functions.https.HttpsError(err.code, err.message);
  }
  console.error("Unhandled backend function error:", err && err.message ? err.message : "unknown");
  throw new functions.https.HttpsError("internal", err && err.message ? err.message : "Internal server error.");
}

/**
 * 1. Permanent Owner Master Entitlement Sync (Private Env Allowlist + Google + email_verified)
 */
exports.syncOwnerMasterEntitlement = functions.https.onCall(async (_data, context) => {
  try {
    return await syncOwnerMasterEntitlement({
      db,
      authAdmin,
      FieldValue,
      auth: context.auth,
      env: process.env,
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 1b. Strict Registration & Account Status Bootstrap (PENDING for non-owners, APPROVED for verified Owner)
 */
exports.registerOrFetchUserAccount = functions.https.onCall(async (data, context) => {
  try {
    return await registerOrFetchUserAccount({
      db,
      authAdmin,
      FieldValue,
      auth: context.auth,
      data,
      env: process.env,
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 1c. Owner Identity Verification & In-Place Account Migration (Owner-only)
 */
exports.migrateOwnerAccount = functions.https.onCall(async (_data, context) => {
  try {
    const actorRole = await resolveActorRole({ db, auth: context.auth, env: process.env });
    if (actorRole !== "OWNER") {
      throw new EngineError("permission-denied", "Only the verified Owner can execute Owner migration.");
    }
    return await migrateOwnerAccount({
      db,
      authAdmin,
      FieldValue,
      env: process.env,
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 2. Verify User Entitlement, Approval State, Watermark Policy, Themes & Launch Metadata
 */
exports.checkUserEntitlement = functions.https.onCall(async (_data, context) => {
  try {
    if (!context.auth) {
      throw new EngineError("unauthenticated", "User must be authenticated.");
    }
    const uid = context.auth.uid;
    const isOwner = await resolveVerifiedOwnerStatus({ db, auth: context.auth, env: process.env });
    const role = await resolveActorRole({ db, auth: context.auth, env: process.env });

    const userDoc = await db.collection("users").doc(uid).get();
    const userData = userDoc.exists ? (userDoc.data() || {}) : {};
    const entitlement = resolveAuthoritativeEntitlement({ userData, isOwner, role });
    const themeState = entitlement.canAccessProtectedFeatures
      ? resolveThemeEntitlement(userData, { isOwner })
      : null;
    const credits = isOwner ? 999999 : entitlement.canAccessProtectedFeatures ? Number(userData.creditsBalance || 0) : 0;

    return {
      isOwner: entitlement.isOwner,
      role: entitlement.role,
      accountStatus: entitlement.accountStatus,
      accountStatusReason: String(userData.accountStatusReason || ""),
      entitlement,
      planId: entitlement.planId,
      credits,
      hasWatermark: entitlement.hasWatermark,
      watermarkText: entitlement.hasWatermark ? "Generated with AEROVANT AI (Free Plan)" : null,
      themeEntitlement: themeState,
      launchSchedule: OFFICIAL_LAUNCH_2027,
    };
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 3. Authoritative Theme Entitlement Check & Expiry/Renewal Sync
 */
exports.getThemeEntitlement = functions.https.onCall(async (_data, context) => {
  try {
    return await getThemeEntitlement({
      db,
      FieldValue,
      auth: context.auth,
      env: process.env,
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 4. Server-Verified Theme Application (108+ Catalog + Ultra Custom Studio)
 */
exports.applyUserTheme = functions.https.onCall(async (data, context) => {
  try {
    return await applyUserTheme({
      db,
      FieldValue,
      auth: context.auth,
      data,
      env: process.env,
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 5. Rewarded Ad Theme Unlock Progress (10 ads = 1 standard theme, max 10/day)
 */
exports.recordRewardedThemeAd = functions.https.onCall(async (data, context) => {
  try {
    return await recordRewardedThemeAd({
      db,
      FieldValue,
      auth: context.auth,
      data,
      env: process.env,
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 6. Manual UPI Payment Submission (Always PENDING — zero auto-unlock; requires APPROVED account)
 */
exports.submitPaymentRequest = functions.https.onCall(async (data, context) => {
  try {
    return await submitPaymentRequest({
      db,
      FieldValue,
      auth: context.auth,
      data,
      env: process.env,
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 7. Atomic Admin/Owner Payment Review (UTR uniqueness, exact-product unlock, audit log)
 */
exports.reviewPaymentRequest = functions.https.onCall(async (data, context) => {
  try {
    return await reviewPaymentRequest({
      db,
      FieldValue,
      auth: context.auth,
      data,
      env: process.env,
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 8. Account Deletion Request (Anonymizes personal profile, retains statutory financial records)
 */
exports.requestAccountDeletion = functions.https.onCall(async (data, context) => {
  try {
    return await requestAccountDeletion({
      db,
      FieldValue,
      auth: context.auth,
      data,
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 9. Owner-Only Staff Role Assignment (ADMIN / SUPPORT / CONTENT_MANAGER / USER)
 */
exports.assignStaffRole = functions.https.onCall(async (data, context) => {
  try {
    return await assignStaffRole({
      db,
      authAdmin,
      FieldValue,
      auth: context.auth,
      data,
      env: process.env,
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 10. Admin/Owner Account Approval & Suspension (Protects Owner Master account)
 */
exports.updateUserAccountStatus = functions.https.onCall(async (data, context) => {
  try {
    return await updateUserAccountStatus({
      db,
      FieldValue,
      auth: context.auth,
      data,
      env: process.env,
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 11. Hardened Atomic Credit Deduction Hook (Strictly requires APPROVED account or verified Owner)
 */
exports.deductCredits = functions.https.onCall(async (data, context) => {
  try {
    return await deductCreditsForTool({
      db,
      FieldValue,
      auth: context.auth,
      data,
      env: process.env,
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 12. Server-Side Google Play Billing Subscription Verification
 */
exports.verifyPlayPurchase = functions.https.onCall(async (data, context) => {
  try {
    if (!context.auth) {
      throw new EngineError("unauthenticated", "Authentication required.");
    }

    const uid = context.auth.uid;
    const purchaseToken = String((data && data.purchaseToken) || "").trim();
    const planId = String((data && data.planId) || "").trim().toLowerCase();

    if (!purchaseToken || purchaseToken.length < 16 || purchaseToken.length > 512) {
      throw new EngineError("invalid-argument", "Invalid purchaseToken.");
    }
    if (!Object.prototype.hasOwnProperty.call(PLAN_MONTHLY_CREDITS, planId)) {
      throw new EngineError("invalid-argument", "Invalid paid planId.");
    }

    const playVerificationEnabled = process.env.GOOGLE_PLAY_VERIFICATION_ENABLED === "true";
    if (!playVerificationEnabled) {
      throw new EngineError(
        "failed-precondition",
        "Google Play server receipt verification is not yet configured on this backend. Do not simulate purchases."
      );
    }

    const monthlyCredits = PLAN_MONTHLY_CREDITS[planId];
    const durationMs = PLAN_DURATION_MS[planId] || 30 * 24 * 60 * 60 * 1000;
    const tokenDocRef = db.collection("verified_purchase_tokens").doc(purchaseToken);
    const userRef = db.collection("users").doc(uid);

    return await db.runTransaction(async (transaction) => {
      const existingToken = await transaction.get(tokenDocRef);
      if (existingToken.exists) {
        throw new EngineError("already-exists", "This purchase token has already been redeemed.");
      }

      const userDoc = await transaction.get(userRef);
      if (!userDoc.exists) {
        throw new EngineError("not-found", "User profile not found.");
      }

      const userData = userDoc.data() || {};
      const isOwner = await resolveVerifiedOwnerStatus({ db, auth: context.auth, env: process.env });
      assertApprovedAccount({ userData, isOwner });
      const nextExpiryMs = Date.now() + durationMs;
      const updates = {
        planId,
        subscriptionExpiresAtMs: nextExpiryMs,
        creditsBalance: FieldValue.increment(monthlyCredits),
        lifetimeCreditsEarned: FieldValue.increment(monthlyCredits),
        updatedAt: FieldValue.serverTimestamp(),
      };

      let restoredThemeId = null;
      if (userData.themeRevertedOnExpiry && userData.savedPremiumThemeId) {
        updates.selectedThemeId = userData.savedPremiumThemeId;
        updates.themeRevertedOnExpiry = false;
        restoredThemeId = userData.savedPremiumThemeId;
      }

      transaction.set(tokenDocRef, {
        userId: uid,
        planId,
        createdAt: FieldValue.serverTimestamp(),
      });
      transaction.update(userRef, updates);

      const txRef = userRef.collection("transactions").doc();
      transaction.set(txRef, {
        userId: uid,
        amount: monthlyCredits,
        type: "SUBSCRIPTION",
        description: `Verified Play Subscription: ${planId} (+${monthlyCredits} credits)`,
        createdAt: FieldValue.serverTimestamp(),
      });

      return {
        success: true,
        planId,
        creditsAdded: monthlyCredits,
        subscriptionExpiresAtMs: nextExpiryMs,
        restoredThemeId,
      };
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 13. Core Tool Execution Engine (Auth + Authoritative Cost + Gemini/OpenRouter + Atomic Deduction & Auto-Refund)
 */
exports.executeAiTool = functions.https.onCall(async (data, context) => {
  try {
    return await executeAiTool({
      db,
      FieldValue,
      auth: context.auth,
      data,
      env: process.env,
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 13b. Check Tool Availability & Maintenance Status
 */
exports.checkToolAvailability = functions.https.onCall(async (data, context) => {
  try {
    const toolId = String((data && data.toolId) || "").trim();
    const isOwner = await resolveVerifiedOwnerStatus({ db, auth: context.auth, env: process.env });
    return await checkToolAvailability({ db, toolId, isOwner });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 14. Admin Panel Secure Re-Auth & Rate-Limited Access Verification
 */
exports.verifyAdminPanelAccess = functions.https.onCall(async (data, context) => {
  try {
    return await verifyAdminPanelAccess({
      db,
      FieldValue,
      auth: context.auth,
      data,
      env: process.env,
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 15. App Icon Store – Create PENDING_PAYMENT Order
 */
exports.createIconOrder = functions.https.onCall(async (data, context) => {
  try {
    return await createIconOrder({
      db,
      FieldValue,
      auth: context.auth,
      data,
      env: process.env,
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 16. App Icon Store – Submit UPI Payment Verification (PENDING_VERIFICATION)
 */
exports.submitIconPaymentVerification = functions.https.onCall(async (data, context) => {
  try {
    return await submitIconPaymentVerification({
      db,
      FieldValue,
      auth: context.auth,
      data,
      env: process.env,
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 17. App Icon Store – Atomic Admin Review & Instant Launcher Icon Activation Trigger
 */
exports.reviewIconOrder = functions.https.onCall(async (data, context) => {
  try {
    return await reviewIconOrder({
      db,
      FieldValue,
      auth: context.auth,
      data,
      env: process.env,
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});

/**
 * 18. App Icon Store – Confirm Client Launcher Activation Outcome (ACTIVE / ACTIVATION_FAILED)
 */
exports.completeIconActivation = functions.https.onCall(async (data, context) => {
  try {
    return await completeIconActivation({
      db,
      FieldValue,
      auth: context.auth,
      data,
    });
  } catch (err) {
    rethrowAsHttpsError(err);
  }
});
