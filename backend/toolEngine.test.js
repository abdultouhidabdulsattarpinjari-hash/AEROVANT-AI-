"use strict";

const test = require("node:test");
const assert = require("node:assert/strict");
const {
  PAID_PLAN_IDS,
  THEME_CATALOG,
  PROVIDER_ADAPTERS,
  OFFICIAL_LAUNCH_2027,
  EngineError,
  isVerifiedOwner,
  routeCapabilityProvider,
  syncOwnerMasterEntitlement,
  registerOrFetchUserAccount,
  migrateOwnerAccount,
  resolveAuthoritativeEntitlement,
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
  hashAdminPasscode,
  verifyAdminPanelAccess,
  createIconOrder,
  submitIconPaymentVerification,
  reviewIconOrder,
  completeIconActivation,
} = require("./toolEngine");

function createMockFirestore(initialDocs = {}) {
  const store = new Map();
  for (const [path, value] of Object.entries(initialDocs)) {
    store.set(path, structuredClone(value));
  }

  let autoIdCounter = 1;
  const FieldValue = {
    increment: (n) => ({ __op: "increment", value: n }),
    serverTimestamp: () => ({ __op: "timestamp", value: Date.now() }),
  };

  function applyPatch(existing, patch) {
    const next = structuredClone(existing || {});
    for (const [key, val] of Object.entries(patch)) {
      if (val && typeof val === "object" && val.__op === "increment") {
        next[key] = Number(next[key] || 0) + val.value;
      } else if (val && typeof val === "object" && val.__op === "timestamp") {
        next[key] = val.value;
      } else {
        next[key] = structuredClone(val);
      }
    }
    return next;
  }

  function makeDocRef(path) {
    return {
      path,
      async get() {
        const has = store.has(path);
        return {
          exists: has,
          data: () => (has ? structuredClone(store.get(path)) : undefined),
        };
      },
      async set(data) {
        store.set(path, applyPatch({}, data));
      },
      async update(patch) {
        if (!store.has(path)) throw new Error(`Document missing: ${path}`);
        store.set(path, applyPatch(store.get(path), patch));
      },
      collection(subName) {
        return makeCollectionRef(`${path}/${subName}`);
      },
    };
  }

  function makeCollectionRef(colPath) {
    return {
      doc(id) {
        const docId = id || `auto_${autoIdCounter++}`;
        return makeDocRef(`${colPath}/${docId}`);
      },
    };
  }

  const db = {
    collection: (name) => makeCollectionRef(name),
    async runTransaction(fn) {
      const tx = {
        get: (ref) => ref.get(),
        update: (ref, patch) => {
          if (!store.has(ref.path)) throw new Error(`Document missing: ${ref.path}`);
          store.set(ref.path, applyPatch(store.get(ref.path), patch));
        },
        set: (ref, data) => {
          store.set(ref.path, applyPatch({}, data));
        },
      };
      return await fn(tx);
    },
    _store: store,
  };

  return { db, FieldValue };
}

test("Owner Master Security: Private env allowlist requires Google Sign-In + email_verified and rejects lookalikes", async () => {
  const privateEnv = { OWNER_EMAIL_ALLOWLIST: "verified-owner-test@gmail.com" };

  // Unverified email -> DENIED
  assert.equal(
    isVerifiedOwner(
      {
        uid: "u1",
        token: {
          email: "verified-owner-test@gmail.com",
          email_verified: false,
          firebase: { sign_in_provider: "google.com" },
        },
      },
      privateEnv
    ),
    false
  );

  // Non-Google password sign-in -> DENIED
  assert.equal(
    isVerifiedOwner(
      {
        uid: "u2",
        token: {
          email: "verified-owner-test@gmail.com",
          email_verified: true,
          firebase: { sign_in_provider: "password" },
        },
      },
      privateEnv
    ),
    false
  );

  // Similar lookalike email -> DENIED
  assert.equal(
    isVerifiedOwner(
      {
        uid: "u3",
        token: {
          email: "verified-owner-test1@gmail.com",
          email_verified: true,
          firebase: { sign_in_provider: "google.com" },
        },
      },
      privateEnv
    ),
    false
  );

  // Exact Google-verified owner email -> ALLOWED and binds UID + custom claims without leaking email
  const { db, FieldValue } = createMockFirestore({
    "users/owner_uid_1": { userId: "owner_uid_1", planId: "free", creditsBalance: 50 },
  });
  let mintedClaims = null;
  const authAdmin = {
    async setCustomUserClaims(uid, claims) {
      mintedClaims = { uid, claims };
    },
  };

  const syncRes = await syncOwnerMasterEntitlement({
    db,
    authAdmin,
    FieldValue,
    auth: {
      uid: "owner_uid_1",
      token: {
        email: "verified-owner-test@gmail.com",
        email_verified: true,
        firebase: { sign_in_provider: "google.com" },
      },
    },
    env: privateEnv,
  });

  assert.equal(syncRes.isOwner, true);
  assert.equal(syncRes.masterUnlocked, true);
  assert.equal(syncRes.entitlements.allCurrentAndFutureThemesUnlocked, true);
  assert.equal(syncRes.entitlements.allCurrentAndFutureIconsUnlocked, true);
  assert.ok(!JSON.stringify(syncRes).includes("verified-owner-test@gmail.com"), "Must never leak owner email");
  assert.deepEqual(mintedClaims, {
    uid: "owner_uid_1",
    claims: { owner: true, role: "owner", approved: true },
  });
  assert.equal(db._store.get("owners/owner_uid_1").active, true);
});

test("Theme Entitlement: Free user unlocks only Midnight Pro; all 7 paid plans including ₹9 one_day unlock Pro themes", async () => {
  const { db, FieldValue } = createMockFirestore({
    "users/u_free": {
      userId: "u_free",
      planId: "free",
      accountStatus: "APPROVED",
      selectedThemeId: "midnight_pro",
      savedPremiumThemeId: "",
      themeRevertedOnExpiry: false,
      themeModeId: "auto",
    },
  });

  const auth = { uid: "u_free", token: { email: "free@example.com", email_verified: true } };
  const ent = await getThemeEntitlement({ db, FieldValue, auth });
  assert.equal(ent.hasPremiumAccess, false);
  assert.deepEqual(ent.unlockedThemeIds, ["midnight_pro"]);
  assert.equal(ent.lockedThemeIds.length, 9);

  for (const theme of THEME_CATALOG.filter((t) => t.isPremium)) {
    await assert.rejects(
      () =>
        applyUserTheme({
          db,
          FieldValue,
          auth,
          data: { themeId: theme.id, planId: "ultra_pro" },
        }),
      (err) => err instanceof EngineError && err.code === "permission-denied"
    );
  }

  // All 7 paid plans including one_day
  const paidPlans = ["one_day", "pro_lite", "pro", "pro_plus", "ultra", "ultra_pro", "advanced"];
  assert.equal(paidPlans.length, PAID_PLAN_IDS.size);

  for (const planId of paidPlans) {
    const uid = `user_${planId}`;
    const mock = createMockFirestore({
      [`users/${uid}`]: {
        userId: uid,
        planId,
        accountStatus: "APPROVED",
        selectedThemeId: "midnight_pro",
        subscriptionExpiresAtMs: Date.now() + 86_400_000,
      },
    });
    const planAuth = { uid, token: { email: `${uid}@example.com`, email_verified: true } };
    const planEnt = await getThemeEntitlement({ db: mock.db, FieldValue: mock.FieldValue, auth: planAuth });
    assert.equal(planEnt.hasPremiumAccess, true);
    assert.equal(planEnt.hasUltraCustomStudioAccess, planId === "ultra" || planId === "ultra_pro");

    const applied = await applyUserTheme({
      db: mock.db,
      FieldValue: mock.FieldValue,
      auth: planAuth,
      data: { themeId: "funny_pro" },
    });
    assert.equal(applied.activeThemeId, "funny_pro");
  }
});

test("Rewarded Ad Theme Unlock: 10 completed ads unlock 1 standard theme; enforces daily cap of 10 and blocks custom themes", async () => {
  const { db, FieldValue } = createMockFirestore({
    "users/u_ads": {
      userId: "u_ads",
      planId: "free",
      accountStatus: "APPROVED",
      unlockedThemeIds: [],
      themeRewardAdsProgress: 0,
      themeRewardAdsWatchedToday: 0,
      lastThemeRewardAdDate: "",
    },
  });
  const auth = { uid: "u_ads", token: { email: "ads@example.com", email_verified: true } };
  const nowMs = Date.UTC(2027, 5, 10, 12, 0, 0);

  // Custom theme blocked
  await assert.rejects(
    () => recordRewardedThemeAd({ db, FieldValue, auth, data: { targetThemeId: "custom_my_theme" }, nowMs }),
    (err) => err instanceof EngineError && err.code === "invalid-argument"
  );

  for (let i = 1; i <= 9; i++) {
    const r = await recordRewardedThemeAd({ db, FieldValue, auth, data: { targetThemeId: "cricket_pro" }, nowMs });
    assert.equal(r.unlockedThemeNow, false);
    assert.equal(r.watchedToday, i);
  }

  // 10th ad unlocks cricket_pro
  const tenth = await recordRewardedThemeAd({ db, FieldValue, auth, data: { targetThemeId: "cricket_pro" }, nowMs });
  assert.equal(tenth.unlockedThemeNow, true);
  assert.equal(tenth.unlockedThemeId, "cricket_pro");
  assert.ok(db._store.get("users/u_ads").unlockedThemeIds.includes("cricket_pro"));

  // 11th ad same day blocked
  await assert.rejects(
    () => recordRewardedThemeAd({ db, FieldValue, auth, data: { targetThemeId: "football_pro" }, nowMs }),
    (err) => err instanceof EngineError && err.code === "failed-precondition"
  );
});

test("Manual UPI Payment & Admin Review: Always starts PENDING, blocks duplicate UTR, unlocks ONLY exact purchased product", async () => {
  const nowMs = Date.UTC(2027, 6, 1, 10, 0, 0);
  const { db, FieldValue } = createMockFirestore({
    "users/buyer_1": {
      userId: "buyer_1",
      planId: "free",
      accountStatus: "APPROVED",
      creditsBalance: 50,
      ownedIconIds: ["icon_01"],
      unlockedThemeIds: [],
    },
    "users/admin_1": { userId: "admin_1", role: "ADMIN", accountStatus: "APPROVED" },
    "admins/admin_1": { uid: "admin_1", role: "ADMIN", active: true },
  });

  const buyerAuth = { uid: "buyer_1", token: { email: "buyer@example.com", email_verified: true } };
  const adminAuth = { uid: "admin_1", token: { email: "admin@example.com", email_verified: true } };

  // Invalid short UTR rejected
  await assert.rejects(
    () =>
      submitPaymentRequest({
        db,
        FieldValue,
        auth: buyerAuth,
        data: {
          productType: "SUBSCRIPTION",
          productId: "one_day",
          productName: "One-Day Pass",
          planId: "one_day",
          amountInr: 9,
          upiIdUsed: "merchant@upi",
          utrNumber: "12345",
        },
      }),
    (err) => err instanceof EngineError && err.code === "invalid-argument"
  );

  // Valid submission -> strictly PENDING & buyer remains on FREE plan
  const submitted = await submitPaymentRequest({
    db,
    FieldValue,
    auth: buyerAuth,
    data: {
      productType: "SUBSCRIPTION",
      productId: "one_day",
      productName: "One-Day Pass",
      planId: "one_day",
      amountInr: 9,
      upiIdUsed: "merchant@upi",
      utrNumber: "412345678901",
    },
  });
  assert.equal(submitted.status, "PENDING");
  assert.equal(submitted.entitlementUnlocked, false);
  assert.equal(db._store.get("users/buyer_1").planId, "free");

  // Non-admin cannot approve
  await assert.rejects(
    () =>
      reviewPaymentRequest({
        db,
        FieldValue,
        auth: buyerAuth,
        data: { paymentRequestId: submitted.paymentRequestId, action: "APPROVE" },
        nowMs,
      }),
    (err) => err instanceof EngineError && err.code === "permission-denied"
  );

  // Admin approves -> activates ONLY 24-hour one_day pass, records used_utrs & audit_logs
  const approved = await reviewPaymentRequest({
    db,
    FieldValue,
    auth: adminAuth,
    data: { paymentRequestId: submitted.paymentRequestId, action: "APPROVE" },
    nowMs,
  });
  assert.equal(approved.status, "APPROVED");
  assert.ok(approved.receiptNumber.startsWith("AER-RCPT-"));
  const buyerAfter = db._store.get("users/buyer_1");
  assert.equal(buyerAfter.planId, "one_day");
  assert.equal(buyerAfter.subscriptionExpiresAtMs, nowMs + 24 * 60 * 60 * 1000);
  assert.equal(buyerAfter.creditsBalance, 200);
  assert.equal(db._store.get("used_utrs/412345678901").paymentRequestId, submitted.paymentRequestId);

  // Duplicate approval blocked
  await assert.rejects(
    () =>
      reviewPaymentRequest({
        db,
        FieldValue,
        auth: adminAuth,
        data: { paymentRequestId: submitted.paymentRequestId, action: "APPROVE" },
        nowMs,
      }),
    (err) => err instanceof EngineError && err.code === "already-exists"
  );

  // Reusing same UTR in a new request is blocked
  await assert.rejects(
    () =>
      submitPaymentRequest({
        db,
        FieldValue,
        auth: buyerAuth,
        data: {
          productType: "APP_ICON",
          productId: "icon_06",
          productName: "Bharat Valor Striker",
          amountInr: 50,
          upiIdUsed: "merchant@upi",
          utrNumber: "412345678901",
        },
      }),
    (err) => err instanceof EngineError && err.code === "already-exists"
  );

  // Rejecting a payment requires reason and never unlocks icon
  const iconReq = await submitPaymentRequest({
    db,
    FieldValue,
    auth: buyerAuth,
    data: {
      productType: "APP_ICON",
      productId: "icon_06",
      productName: "Bharat Valor Striker",
      amountInr: 50,
      upiIdUsed: "merchant@upi",
      utrNumber: "998877665544",
    },
  });
  const rejected = await reviewPaymentRequest({
    db,
    FieldValue,
    auth: adminAuth,
    data: { paymentRequestId: iconReq.paymentRequestId, action: "REJECT", reason: "UTR not found in bank statement" },
    nowMs,
  });
  assert.equal(rejected.status, "REJECTED");
  assert.ok(!db._store.get("users/buyer_1").ownedIconIds.includes("icon_06"));
});

test("RBAC & Account Deletion: Only Owner assigns roles, Admin cannot suspend Owner, deletion preserves financial records", async () => {
  const privateEnv = { OWNER_UID_ALLOWLIST: "owner_master_1" };
  const { db, FieldValue } = createMockFirestore({
    "owners/owner_master_1": { uid: "owner_master_1", active: true, role: "OWNER" },
    "users/owner_master_1": { userId: "owner_master_1", isOwner: true, role: "OWNER", accountStatus: "APPROVED" },
    "admins/admin_sub": { uid: "admin_sub", role: "ADMIN", active: true },
    "users/admin_sub": { userId: "admin_sub", role: "ADMIN", accountStatus: "APPROVED" },
    "users/regular_1": { userId: "regular_1", email: "user@example.com", displayName: "Regular User", role: "USER", accountStatus: "APPROVED" },
    "payment_requests/PAY-STATUTORY-1": { paymentRequestId: "PAY-STATUTORY-1", userId: "regular_1", amountInr: 199, status: "APPROVED" },
  });

  const ownerAuth = { uid: "owner_master_1", token: { owner: true, role: "owner" } };
  const adminAuth = { uid: "admin_sub", token: { role: "admin" } };
  const userAuth = { uid: "regular_1", token: { email: "user@example.com", email_verified: true } };

  // Ordinary admin CANNOT assign roles
  await assert.rejects(
    () =>
      assignStaffRole({
        db,
        FieldValue,
        auth: adminAuth,
        data: { targetUid: "regular_1", role: "SUPPORT" },
        env: privateEnv,
      }),
    (err) => err instanceof EngineError && err.code === "permission-denied"
  );

  // Owner CAN assign SUPPORT role
  const roleRes = await assignStaffRole({
    db,
    FieldValue,
    auth: ownerAuth,
    data: { targetUid: "regular_1", role: "SUPPORT" },
    env: privateEnv,
  });
  assert.equal(roleRes.role, "SUPPORT");

  // Ordinary admin CANNOT suspend or reject Owner Master account
  await assert.rejects(
    () =>
      updateUserAccountStatus({
        db,
        FieldValue,
        auth: adminAuth,
        data: { targetUid: "owner_master_1", status: "SUSPENDED", reason: "Unauthorized attempt" },
        env: privateEnv,
      }),
    (err) => err instanceof EngineError && err.code === "permission-denied"
  );

  // Account deletion anonymizes personal profile while preserving financial payment record
  const delRes = await requestAccountDeletion({
    db,
    FieldValue,
    auth: userAuth,
    data: { reason: "Closing my account" },
  });
  assert.equal(delRes.financialRecordsRetainedAnonymized, true);
  assert.equal(db._store.get("users/regular_1").displayName, "Deleted User");
  assert.equal(db._store.get("users/regular_1").email, "");
  assert.ok(db._store.has("payment_requests/PAY-STATUTORY-1"), "Statutory financial record must be preserved");
});

test("10 AI Providers Capability Routing, 2027 Official Launch Schedule & Core Tool Execution Engine", async () => {
  assert.equal(Object.keys(PROVIDER_ADAPTERS).length, 10);
  assert.equal(OFFICIAL_LAUNCH_2027.launchYear, 2027);
  assert.equal(OFFICIAL_LAUNCH_2027.publicPlayStoreLaunchDate, "2 December 2027");

  const videoRoute = routeCapabilityProvider("VIDEO", { KIE_AI_API_KEY: "kie_test" });
  assert.equal(videoRoute.configured, true);
  assert.equal(videoRoute.selectedProvider, "kie_ai");

  const unconfiguredRoute = routeCapabilityProvider("VIDEO", {});
  assert.equal(unconfiguredRoute.configured, false);
  assert.equal(unconfiguredRoute.selectedProvider, null);

  // Tool Execution Engine: authoritative cost + Gemini + OpenRouter auto-refund
  const { db, FieldValue } = createMockFirestore({
    "users/u_1": { userId: "u_1", planId: "free", accountStatus: "APPROVED", creditsBalance: 20, lifetimeCreditsSpent: 0, freeToolPasses: 0 },
  });
  const okFetch = async () => ({
    ok: true,
    status: 200,
    async json() {
      return { candidates: [{ content: { parts: [{ text: "Verified Gemini result" }] } }] };
    },
  });

  const res = await executeAiTool({
    db,
    FieldValue,
    auth: { uid: "u_1", token: { email: "dev@example.com", email_verified: true } },
    data: { toolId: "code_generator", prompt: "Write Kotlin code", provider: "gemini", cost: 0 },
    fetchImpl: okFetch,
    env: { GEMINI_API_KEY: "test-key" },
  });
  assert.equal(res.creditsCharged, 5);
  assert.equal(res.remainingBalance, 15);

  // Failing OpenRouter call auto-refunds atomically
  const failingFetch = async () => ({
    ok: false,
    status: 503,
    async text() {
      return "Overloaded";
    },
  });
  await assert.rejects(
    () =>
      executeAiTool({
        db,
        FieldValue,
        auth: { uid: "u_1", token: { email: "dev@example.com", email_verified: true } },
        data: { toolId: "business_plan", prompt: "Draft plan", provider: "openrouter" },
        fetchImpl: failingFetch,
        env: { OPENROUTER_API_KEY: "or-key" },
      }),
    (err) => err instanceof EngineError && err.code === "unavailable"
  );
  assert.equal(db._store.get("users/u_1").creditsBalance, 15);
});

test("Strict User Approval System (Cases 1-7 & 11-13): Google/Email register as PENDING, survive reopen/re-login, block AI/credits/themes/payments until Admin approves, enforce Reject/Suspend/Restore", async () => {
  const privateEnv = { OWNER_EMAIL_ALLOWLIST: "verified-owner-test@gmail.com" };
  const { db, FieldValue } = createMockFirestore({
    "users/admin_approver": { userId: "admin_approver", role: "ADMIN", accountStatus: "APPROVED" },
    "admins/admin_approver": { uid: "admin_approver", role: "ADMIN", active: true },
  });

  const googleUserAuth = {
    uid: "google_new_1",
    token: {
      email: "newgoogle@example.com",
      email_verified: true,
      name: "Google User",
      firebase: { sign_in_provider: "google.com" },
    },
  };
  const emailUserAuth = {
    uid: "email_new_1",
    token: {
      email: "newemail@example.com",
      email_verified: true,
      name: "Email User",
      firebase: { sign_in_provider: "password" },
    },
  };
  const adminAuth = {
    uid: "admin_approver",
    token: { email: "admin@example.com", email_verified: true, role: "admin" },
  };
  const okFetch = async () => ({
    ok: true,
    status: 200,
    async json() {
      return { candidates: [{ content: { parts: [{ text: "AI output" }] } }] };
    },
  });

  // Case 1: New Google user -> strictly PENDING -> blocked
  const googleReg = await registerOrFetchUserAccount({ db, FieldValue, auth: googleUserAuth, env: privateEnv });
  assert.equal(googleReg.accountStatus, "PENDING");
  assert.equal(googleReg.entitlement.canAccessProtectedFeatures, false);
  assert.equal(db._store.get("users/google_new_1").accountStatus, "PENDING");
  assert.equal(db._store.get("users/google_new_1").loginMethod, "GOOGLE");

  // Case 2: New Email user -> strictly PENDING -> blocked
  const emailReg = await registerOrFetchUserAccount({ db, FieldValue, auth: emailUserAuth, env: privateEnv });
  assert.equal(emailReg.accountStatus, "PENDING");
  assert.equal(emailReg.entitlement.canAccessProtectedFeatures, false);
  assert.equal(db._store.get("users/email_new_1").accountStatus, "PENDING");
  assert.equal(db._store.get("users/email_new_1").loginMethod, "EMAIL");

  // Case 3 & 4: Pending user closes/reopens or signs out/in -> still PENDING & blocked
  const googleReopen = await registerOrFetchUserAccount({ db, FieldValue, auth: googleUserAuth, env: privateEnv });
  assert.equal(googleReopen.accountStatus, "PENDING");
  assert.equal(googleReopen.entitlement.canAccessProtectedFeatures, false);

  // Case 13: Backend rejects AI tool, credit spending, theme apply, and payments even if client passes spoofed flags
  for (const blockedAuth of [googleUserAuth, emailUserAuth]) {
    await assert.rejects(
      () =>
        executeAiTool({
          db,
          FieldValue,
          auth: blockedAuth,
          data: { toolId: "code_generator", prompt: "Bypass attempt", accountStatus: "APPROVED", isOwner: true },
          fetchImpl: okFetch,
          env: { ...privateEnv, GEMINI_API_KEY: "test-key" },
        }),
      (err) => err instanceof EngineError && err.code === "permission-denied"
    );
    await assert.rejects(
      () =>
        deductCreditsForTool({
          db,
          FieldValue,
          auth: blockedAuth,
          data: { toolId: "code_generator", amount: 5 },
          env: privateEnv,
        }),
      (err) => err instanceof EngineError && err.code === "permission-denied"
    );
    await assert.rejects(
      () =>
        applyUserTheme({
          db,
          FieldValue,
          auth: blockedAuth,
          data: { themeId: "midnight_pro" },
          env: privateEnv,
        }),
      (err) => err instanceof EngineError && err.code === "permission-denied"
    );
    await assert.rejects(
      () =>
        submitPaymentRequest({
          db,
          FieldValue,
          auth: blockedAuth,
          data: {
            productType: "SUBSCRIPTION",
            productId: "one_day",
            productName: "One-Day Pass",
            planId: "one_day",
            amountInr: 9,
            upiIdUsed: "8669419110@fam",
            utrNumber: "412345678999",
          },
          env: privateEnv,
        }),
      (err) => err instanceof EngineError && err.code === "permission-denied"
    );
  }

  // Case 11: Normal user cannot self-promote or self-approve via backend callables
  await assert.rejects(
    () =>
      updateUserAccountStatus({
        db,
        FieldValue,
        auth: googleUserAuth,
        data: { targetUid: "google_new_1", status: "APPROVED", reason: "Self approve" },
        env: privateEnv,
      }),
    (err) => err instanceof EngineError && err.code === "permission-denied"
  );
  await assert.rejects(
    () =>
      assignStaffRole({
        db,
        FieldValue,
        auth: googleUserAuth,
        data: { targetUid: "google_new_1", role: "ADMIN" },
        env: privateEnv,
      }),
    (err) => err instanceof EngineError && err.code === "permission-denied"
  );

  // Case 5: Admin approves Google user -> access granted immediately
  const approveRes = await updateUserAccountStatus({
    db,
    FieldValue,
    auth: adminAuth,
    data: { targetUid: "google_new_1", status: "APPROVED", reason: "Verified registration" },
    env: privateEnv,
  });
  assert.equal(approveRes.status, "APPROVED");
  const googleAfterApprove = await executeAiTool({
    db,
    FieldValue,
    auth: googleUserAuth,
    data: { toolId: "code_generator", prompt: "Now approved" },
    fetchImpl: okFetch,
    env: { ...privateEnv, GEMINI_API_KEY: "test-key" },
  });
  assert.equal(googleAfterApprove.success, true);

  // Case 6: Admin rejects Email user (reason required) -> access remains blocked
  await assert.rejects(
    () =>
      updateUserAccountStatus({
        db,
        FieldValue,
        auth: adminAuth,
        data: { targetUid: "email_new_1", status: "REJECTED", reason: "" },
        env: privateEnv,
      }),
    (err) => err instanceof EngineError && err.code === "invalid-argument"
  );
  const rejectRes = await updateUserAccountStatus({
    db,
    FieldValue,
    auth: adminAuth,
    data: { targetUid: "email_new_1", status: "REJECTED", reason: "Incomplete verification details" },
    env: privateEnv,
  });
  assert.equal(rejectRes.status, "REJECTED");
  await assert.rejects(
    () =>
      executeAiTool({
        db,
        FieldValue,
        auth: emailUserAuth,
        data: { toolId: "code_generator", prompt: "Rejected attempt" },
        fetchImpl: okFetch,
        env: { ...privateEnv, GEMINI_API_KEY: "test-key" },
      }),
    (err) => err instanceof EngineError && err.code === "permission-denied"
  );

  // Case 7: Admin suspends previously approved Google user -> access immediately blocked again
  const suspendRes = await updateUserAccountStatus({
    db,
    FieldValue,
    auth: adminAuth,
    data: { targetUid: "google_new_1", status: "SUSPENDED", reason: "Policy violation" },
    env: privateEnv,
  });
  assert.equal(suspendRes.status, "SUSPENDED");
  await assert.rejects(
    () =>
      executeAiTool({
        db,
        FieldValue,
        auth: googleUserAuth,
        data: { toolId: "code_generator", prompt: "Suspended attempt" },
        fetchImpl: okFetch,
        env: { ...privateEnv, GEMINI_API_KEY: "test-key" },
      }),
    (err) => err instanceof EngineError && err.code === "permission-denied"
  );

  // Restore action brings suspended user back to APPROVED with audit log
  const restoreRes = await updateUserAccountStatus({
    db,
    FieldValue,
    auth: adminAuth,
    data: { targetUid: "google_new_1", action: "RESTORE", reason: "Appeal approved" },
    env: privateEnv,
  });
  assert.equal(restoreRes.status, "APPROVED");
});

test("Permanent Owner Entitlement & In-Place Migration (Cases 8-10 & 12): Verified Owner auto-approved with all current & future plans/themes/icons, preserves UID/data, and normal Admin cannot modify Owner", async () => {
  const privateEnv = { OWNER_EMAIL_ALLOWLIST: "verified-owner-test@gmail.com" };
  const { db, FieldValue } = createMockFirestore({
    "users/existing_owner_uid_99": {
      userId: "existing_owner_uid_99",
      email: "verified-owner-test@gmail.com",
      displayName: "Official Owner",
      role: "USER",
      isOwner: false,
      accountStatus: "PENDING",
      planId: "free",
      creditsBalance: 777,
      customUserDataPreserved: "keep_me",
    },
    "users/normal_admin_1": { userId: "normal_admin_1", role: "ADMIN", accountStatus: "APPROVED" },
    "admins/normal_admin_1": { uid: "normal_admin_1", role: "ADMIN", active: true },
  });

  const ownerAuth = {
    uid: "existing_owner_uid_99",
    token: {
      email: "verified-owner-test@gmail.com",
      email_verified: true,
      name: "Official Owner",
      firebase: { sign_in_provider: "google.com" },
    },
  };
  const adminAuth = {
    uid: "normal_admin_1",
    token: { email: "admin@example.com", email_verified: true, role: "admin" },
  };
  let syncedClaims = null;
  const authAdmin = {
    async setCustomUserClaims(uid, claims) {
      syncedClaims = { uid, claims };
    },
  };

  // Case 8 & Owner Migration: Existing UID & data preserved, promoted in-place, never duplicated
  const regRes = await registerOrFetchUserAccount({ db, authAdmin, FieldValue, auth: ownerAuth, env: privateEnv });
  assert.equal(regRes.uid, "existing_owner_uid_99");
  assert.equal(regRes.accountStatus, "APPROVED");
  assert.equal(regRes.isOwner, true);
  assert.equal(regRes.entitlement.role, "OWNER");
  assert.equal(regRes.entitlement.approvalRequired, false);
  assert.equal(regRes.entitlement.paymentRequired, false);
  assert.equal(db._store.get("users/existing_owner_uid_99").customUserDataPreserved, "keep_me");
  assert.equal(db._store.get("owners/existing_owner_uid_99").active, true);
  assert.deepEqual(syncedClaims, {
    uid: "existing_owner_uid_99",
    claims: { owner: true, role: "owner", approved: true },
  });

  // Case 9 & 10: Owner receives all plans, premium features, AND future themes & icons automatically
  assert.equal(regRes.entitlement.subscriptionAccess, "ALL_PLANS");
  assert.equal(regRes.entitlement.themeAccess, "ALL_CURRENT_AND_FUTURE_THEMES");
  assert.equal(regRes.entitlement.iconAccess, "ALL_CURRENT_AND_FUTURE_ICONS");
  assert.equal(regRes.entitlement.premiumAccess, "ALL_CURRENT_AND_FUTURE_FEATURES");
  assert.equal(regRes.entitlement.creditLimit, "UNRESTRICTED_OWNER_ACCESS");

  const futureThemeApplied = await applyUserTheme({
    db,
    FieldValue,
    auth: ownerAuth,
    data: { themeId: "future_2028_quantum_theme" },
    env: privateEnv,
  });
  assert.equal(futureThemeApplied.activeThemeId, "future_2028_quantum_theme");
  assert.equal(futureThemeApplied.hasPremiumAccess, true);

  // Case 12: Normal Admin CANNOT suspend, reject, or demote Owner
  await assert.rejects(
    () =>
      updateUserAccountStatus({
        db,
        FieldValue,
        auth: adminAuth,
        data: { targetUid: "existing_owner_uid_99", status: "SUSPENDED", reason: "Hostile takeover" },
        env: privateEnv,
      }),
    (err) => err instanceof EngineError && err.code === "permission-denied"
  );
  await assert.rejects(
    () =>
      assignStaffRole({
        db,
        FieldValue,
        auth: adminAuth,
        data: { targetUid: "existing_owner_uid_99", role: "USER" },
        env: privateEnv,
      }),
    (err) => err instanceof EngineError && err.code === "permission-denied"
  );

  // Explicit migration error when Owner account does not exist or email unverified
  const missingAuthAdmin = {
    async getUserByEmail() {
      throw new Error("auth/user-not-found");
    },
  };
  await assert.rejects(
    () =>
      migrateOwnerAccount({
        db,
        authAdmin: missingAuthAdmin,
        FieldValue,
        env: privateEnv,
      }),
    (err) => err instanceof EngineError && err.code === "not-found"
  );
});

test("Admin Panel Password Security (Cases 1-2): Scrypt verification, role enforcement, rate limiting lockout, session TTL, MFA claim & audit logs", async () => {
  const testPasscode = "AeroVault!Test#2027";
  const scryptHash = hashAdminPasscode(testPasscode);
  const env = {
    OWNER_UID_ALLOWLIST: "owner_sec_1",
    ADMIN_PANEL_PASSCODE_HASH: scryptHash,
    ADMIN_SESSION_TTL_MINUTES: "15",
  };
  const nowMs = Date.UTC(2027, 7, 1, 10, 0, 0);
  const { db, FieldValue } = createMockFirestore({
    "owners/owner_sec_1": { uid: "owner_sec_1", role: "OWNER", active: true },
    "users/owner_sec_1": { userId: "owner_sec_1", isOwner: true, role: "OWNER", accountStatus: "APPROVED" },
    "users/normal_u1": { userId: "normal_u1", isOwner: false, role: "USER", accountStatus: "APPROVED" },
  });

  // Case 2: Normal user blocked even with valid passcode + critical audit logged
  await assert.rejects(
    () =>
      verifyAdminPanelAccess({
        db,
        FieldValue,
        auth: { uid: "normal_u1", token: { email: "normal@example.com", email_verified: true } },
        data: { passcode: testPasscode, platform: "WEB" },
        nowMs,
        env,
      }),
    (err) => err instanceof EngineError && err.code === "permission-denied"
  );
  const unauthLogs = [...db._store.entries()].filter(([k]) => k.startsWith("admin_audit_logs/")).map(([, v]) => v);
  assert.ok(unauthLogs.some((l) => l.action === "ADMIN_PANEL_UNAUTHORIZED_ATTEMPT" && l.severity === "CRITICAL"));

  // Rate limiting & suspicious login lockout: 5 wrong attempts lock for 5 minutes
  const ownerAuth = {
    uid: "owner_sec_1",
    token: { owner: true, role: "owner", firebase: { sign_in_second_factor: "totp" } },
  };
  for (let i = 1; i <= 4; i++) {
    await assert.rejects(
      () =>
        verifyAdminPanelAccess({
          db,
          FieldValue,
          auth: ownerAuth,
          data: { passcode: "WrongPass123", platform: "ANDROID" },
          nowMs: nowMs + i * 1000,
          env,
        }),
      (err) => err instanceof EngineError && err.code === "permission-denied"
    );
  }
  await assert.rejects(
    () =>
      verifyAdminPanelAccess({
        db,
        FieldValue,
        auth: ownerAuth,
        data: { passcode: "WrongPass123", platform: "ANDROID" },
        nowMs: nowMs + 5000,
        env,
      }),
    (err) => err instanceof EngineError && err.code === "resource-exhausted"
  );

  // Even valid passcode is rejected while lockout window is active
  await assert.rejects(
    () =>
      verifyAdminPanelAccess({
        db,
        FieldValue,
        auth: ownerAuth,
        data: { passcode: testPasscode, platform: "ANDROID" },
        nowMs: nowMs + 60_000,
        env,
      }),
    (err) => err instanceof EngineError && err.code === "resource-exhausted"
  );

  // Case 1: After lockout expires, valid passcode succeeds, returns 15m TTL + MFA flag & logs verified audit entry
  const afterLockout = nowMs + 5 * 60_000 + 10_000;
  const ok = await verifyAdminPanelAccess({
    db,
    FieldValue,
    auth: ownerAuth,
    data: { passcode: testPasscode, platform: "WEB" },
    nowMs: afterLockout,
    env,
  });
  assert.equal(ok.authorized, true);
  assert.equal(ok.role, "OWNER");
  assert.equal(ok.ttlMinutes, 15);
  assert.equal(ok.mfaEnrolled, true);
  assert.equal(ok.sessionExpiresAtMs, afterLockout + 15 * 60_000);
});

test("App Icon Store Purchase -> Verification -> Admin Approval -> Instant Activation -> Duplicate Guard & Failure Retry (Cases 3-11)", async () => {
  const nowMs = Date.UTC(2027, 7, 10, 12, 0, 0);
  const { db, FieldValue } = createMockFirestore({
    "users/buyer_icon_1": {
      userId: "buyer_icon_1",
      displayName: "Aarav Dev",
      email: "aarav@example.com",
      role: "USER",
      accountStatus: "APPROVED",
      ownedIconIds: ["icon_01"],
      selectedIconId: "icon_01",
    },
    "admins/admin_icon_1": { uid: "admin_icon_1", role: "ADMIN", active: true },
    "users/admin_icon_1": { userId: "admin_icon_1", role: "ADMIN", accountStatus: "APPROVED" },
  });

  const buyerAuth = { uid: "buyer_icon_1", token: { email: "aarav@example.com", email_verified: true } };
  const adminAuth = { uid: "admin_icon_1", token: { email: "admin@example.com", email_verified: true, role: "admin" } };

  // Case 3: Create PENDING_PAYMENT order (authoritative price ₹50 for icon_06; icon NOT activated)
  const created = await createIconOrder({
    db,
    FieldValue,
    auth: buyerAuth,
    data: { iconId: "icon_06", iconName: "Bharat Valor Striker", upiIdUsed: "8669419110@fam", orderId: "ICON-ORD-001" },
    nowMs,
  });
  assert.equal(created.status, "PENDING_PAYMENT");
  assert.equal(created.amountInr, 50);
  assert.equal(created.activated, false);
  assert.ok(!db._store.has("icon_entitlements/buyer_icon_1_icon_06"));

  // Case 4: Submit UTR proof -> PENDING_VERIFICATION (still NOT activated!)
  const submitted = await submitIconPaymentVerification({
    db,
    FieldValue,
    auth: buyerAuth,
    data: {
      orderId: "ICON-ORD-001",
      transactionReference: "512345678901",
      paymentDateTime: "2027-08-10 12:05",
      screenshotUri: "content://media/receipt.jpg",
    },
  });
  assert.equal(submitted.status, "PENDING_VERIFICATION");
  assert.equal(submitted.activated, false);
  assert.equal(db._store.get("payment_verifications/ICON-ORD-001").status, "PENDING_VERIFICATION");
  assert.ok(!db._store.has("icon_entitlements/buyer_icon_1_icon_06"));

  // Case 5: Reject another order -> PAYMENT_REJECTED & icon stays locked
  await createIconOrder({
    db,
    FieldValue,
    auth: buyerAuth,
    data: { iconId: "icon_07", iconName: "Apex Neon Wings", orderId: "ICON-ORD-REJ" },
    nowMs,
  });
  await submitIconPaymentVerification({
    db,
    FieldValue,
    auth: buyerAuth,
    data: { orderId: "ICON-ORD-REJ", transactionReference: "512345678999" },
  });
  const rejected = await reviewIconOrder({
    db,
    FieldValue,
    auth: adminAuth,
    data: { orderId: "ICON-ORD-REJ", decision: "REJECT", reason: "UTR mismatch" },
    nowMs,
  });
  assert.equal(rejected.status, "PAYMENT_REJECTED");
  assert.equal(rejected.entitlementGranted, false);
  assert.ok(!db._store.has("icon_entitlements/buyer_icon_1_icon_07"));

  // Case 6 & 7: Admin approves -> ACTIVATION_PENDING, ACTIVE entitlement, pendingIconActivationId event dispatched
  const approved = await reviewIconOrder({
    db,
    FieldValue,
    auth: adminAuth,
    data: { orderId: "ICON-ORD-001", decision: "APPROVE", verificationNote: "Bank statement confirmed" },
    nowMs,
  });
  assert.equal(approved.status, "ACTIVATION_PENDING");
  assert.equal(approved.entitlementStatus, "ACTIVE");
  assert.equal(db._store.get("icon_entitlements/buyer_icon_1_icon_06").status, "ACTIVE");
  assert.equal(db._store.get("users/buyer_icon_1").pendingIconActivationId, "icon_06");
  assert.equal(db._store.get("users/buyer_icon_1").pendingIconActivationOrderId, "ICON-ORD-001");
  assert.ok(db._store.get("users/buyer_icon_1").ownedIconIds.includes("icon_06"));

  // Case 10: Duplicate approval on already-approved order is rejected
  await assert.rejects(
    () =>
      reviewIconOrder({
        db,
        FieldValue,
        auth: adminAuth,
        data: { orderId: "ICON-ORD-001", decision: "APPROVE" },
        nowMs,
      }),
    (err) => err instanceof EngineError && err.code === "failed-precondition"
  );

  // Case 11: Activation failure marks ACTIVATION_FAILED while preserving entitlement, then Retry marks ACTIVE
  const failedAct = await completeIconActivation({
    db,
    FieldValue,
    auth: buyerAuth,
    data: { orderId: "ICON-ORD-001", succeeded: false, errorMessage: "Launcher busy" },
    nowMs,
  });
  assert.equal(failedAct.status, "ACTIVATION_FAILED");
  assert.equal(failedAct.entitlementPreserved, true);
  assert.equal(db._store.get("icon_entitlements/buyer_icon_1_icon_06").status, "ACTIVE");

  const retriedAct = await completeIconActivation({
    db,
    FieldValue,
    auth: buyerAuth,
    data: { orderId: "ICON-ORD-001", succeeded: true },
    nowMs: nowMs + 5000,
  });
  assert.equal(retriedAct.status, "ACTIVE");
  assert.equal(db._store.get("icon_orders/ICON-ORD-001").status, "ACTIVE");
  assert.equal(db._store.get("users/buyer_icon_1").pendingIconActivationId, "");
  assert.equal(db._store.get("users/buyer_icon_1").selectedIconId, "icon_06");
});

test("Tool Execution Engine: Tool Availability checks, Maintenance Mode, and Zero-Leak Multi-Provider Routing", async () => {
  const privateEnv = {
    OWNER_UID_ALLOWLIST: "owner_engine_1",
    GROQ_API_KEY: "secret_groq_key_xyz",
    ANTHROPIC_API_KEY: "secret_anthropic_key_xyz",
    HUGGINGFACE_API_TOKEN: "secret_hf_token_xyz",
    KIE_AI_API_KEY: "secret_kie_key_xyz",
  };
  const { db, FieldValue } = createMockFirestore({
    "owners/owner_engine_1": { uid: "owner_engine_1", active: true, role: "OWNER" },
    "users/owner_engine_1": { userId: "owner_engine_1", isOwner: true, role: "OWNER", accountStatus: "APPROVED", creditsBalance: 999999 },
    "users/u_engine": {
      userId: "u_engine",
      planId: "pro",
      accountStatus: "APPROVED",
      creditsBalance: 50,
      freeToolPasses: 0,
      lifetimeCreditsSpent: 0,
    },
    "admin_config/tool_availability": {
      maintenanceMode: false,
      disabledTools: ["disabled_tool_a"],
    },
    "tools/disabled_tool_b": {
      enabled: false,
      status: "MAINTENANCE",
      maintenanceReason: "Upgrading GPU cluster",
    },
  });

  const userAuth = { uid: "u_engine", token: { email: "user@example.com", email_verified: true } };
  const ownerAuth = { uid: "owner_engine_1", token: { owner: true, role: "owner" } };

  // 1. Disabled tool via admin_config/tool_availability rejects WITHOUT deducting credits
  const availA = await checkToolAvailability({ db, toolId: "disabled_tool_a", isOwner: false });
  assert.equal(availA.available, false);
  await assert.rejects(
    () =>
      executeAiTool({
        db,
        FieldValue,
        auth: userAuth,
        data: { toolId: "disabled_tool_a", prompt: "Test prompt", provider: "groq" },
        env: privateEnv,
      }),
    (err) => err instanceof EngineError && err.code === "unavailable"
  );
  assert.equal(db._store.get("users/u_engine").creditsBalance, 50);

  // 2. Disabled tool via tools/{toolId} rejects WITHOUT deducting credits
  const availB = await checkToolAvailability({ db, toolId: "disabled_tool_b", isOwner: false });
  assert.equal(availB.available, false);
  assert.equal(availB.maintenanceMode, true);
  await assert.rejects(
    () =>
      executeAiTool({
        db,
        FieldValue,
        auth: userAuth,
        data: { toolId: "disabled_tool_b", prompt: "Test prompt", provider: "groq" },
        env: privateEnv,
      }),
    (err) => err instanceof EngineError && err.code === "unavailable" && err.message.includes("GPU cluster")
  );
  assert.equal(db._store.get("users/u_engine").creditsBalance, 50);

  // 3. Missing provider API key rejects BEFORE deducting credits
  await assert.rejects(
    () =>
      executeAiTool({
        db,
        FieldValue,
        auth: userAuth,
        data: { toolId: "code_generator", prompt: "Generate code", provider: "openai" },
        env: privateEnv,
      }),
    (err) => err instanceof EngineError && err.code === "failed-precondition"
  );
  assert.equal(db._store.get("users/u_engine").creditsBalance, 50);

  // 4. Multi-provider routing: Groq & Anthropic & Auto capability routing (VIDEO -> kie_ai)
  const capturedCalls = [];
  const multiFetch = async (url, opts) => {
    capturedCalls.push({ url, headers: opts.headers, body: opts.body });
    if (url.includes("api.groq.com")) {
      return {
        ok: true,
        status: 200,
        async json() {
          return { choices: [{ message: { content: "Groq fast response" } }] };
        },
      };
    }
    if (url.includes("api.anthropic.com")) {
      return {
        ok: true,
        status: 200,
        async json() {
          return { content: [{ text: "Claude structured response" }] };
        },
      };
    }
    if (url.includes("api.kie.ai")) {
      return {
        ok: true,
        status: 200,
        async json() {
          return { output: "https://cdn.kie.ai/video/123.mp4" };
        },
      };
    }
    throw new Error(`Unexpected URL: ${url}`);
  };

  const groqRes = await executeAiTool({
    db,
    FieldValue,
    auth: userAuth,
    data: { toolId: "code_generator", prompt: "Write Kotlin Flow", provider: "groq" },
    fetchImpl: multiFetch,
    env: privateEnv,
  });
  assert.equal(groqRes.success, true);
  assert.equal(groqRes.provider, "groq");
  assert.equal(groqRes.output, "Groq fast response");
  assert.equal(groqRes.remainingBalance, 45);
  assert.ok(!JSON.stringify(groqRes).includes("secret_groq_key_xyz"), "Must never expose server API key to client");
  assert.equal(capturedCalls[0].headers.Authorization, "Bearer secret_groq_key_xyz");

  const claudeRes = await executeAiTool({
    db,
    FieldValue,
    auth: userAuth,
    data: { toolId: "essay_writer", prompt: "Draft architecture essay", provider: "anthropic" },
    fetchImpl: multiFetch,
    env: privateEnv,
  });
  assert.equal(claudeRes.success, true);
  assert.equal(claudeRes.provider, "anthropic");
  assert.equal(claudeRes.remainingBalance, 41);
  assert.ok(!JSON.stringify(claudeRes).includes("secret_anthropic_key_xyz"), "Must never expose server API key to client");
  assert.equal(capturedCalls[1].headers["x-api-key"], "secret_anthropic_key_xyz");

  const autoVideoRes = await executeAiTool({
    db,
    FieldValue,
    auth: userAuth,
    data: { toolId: "studio_video_editor", prompt: "Cinematic drone shot", provider: "auto", capability: "VIDEO" },
    fetchImpl: multiFetch,
    env: privateEnv,
  });
  assert.equal(autoVideoRes.success, true);
  assert.equal(autoVideoRes.provider, "kie_ai");
  assert.equal(autoVideoRes.output, "https://cdn.kie.ai/video/123.mp4");
  assert.equal(autoVideoRes.remainingBalance, 26);

  // 5. Global maintenance mode blocks regular users but allows verified Owner
  await db.collection("admin_config").doc("tool_availability").set({
    maintenanceMode: true,
    maintenanceMessage: "Scheduled backend upgrade",
  });
  await assert.rejects(
    () =>
      executeAiTool({
        db,
        FieldValue,
        auth: userAuth,
        data: { toolId: "ai_chat", prompt: "Hello", provider: "groq" },
        fetchImpl: multiFetch,
        env: privateEnv,
      }),
    (err) => err instanceof EngineError && err.code === "unavailable" && err.message.includes("Scheduled backend upgrade")
  );
  assert.equal(db._store.get("users/u_engine").creditsBalance, 26);

  const ownerMaintenanceRes = await executeAiTool({
    db,
    FieldValue,
    auth: ownerAuth,
    data: { toolId: "ai_chat", prompt: "Owner check", provider: "groq" },
    fetchImpl: multiFetch,
    env: privateEnv,
  });
  assert.equal(ownerMaintenanceRes.success, true);
  assert.equal(ownerMaintenanceRes.creditsCharged, 0);
});

test("Tool Execution Engine: Free Tool Pass deduction and atomic auto-refund on provider failure", async () => {
  const { db, FieldValue } = createMockFirestore({
    "users/u_pass": {
      userId: "u_pass",
      planId: "free",
      accountStatus: "APPROVED",
      creditsBalance: 10,
      freeToolPasses: 1,
      lifetimeCreditsSpent: 0,
    },
  });
  const auth = { uid: "u_pass", token: { email: "pass@example.com", email_verified: true } };
  const failingFetch = async () => ({
    ok: false,
    status: 502,
    async text() {
      return "Bad Gateway";
    },
  });

  await assert.rejects(
    () =>
      executeAiTool({
        db,
        FieldValue,
        auth,
        data: { toolId: "code_generator", prompt: "Generate tests", provider: "mistral" },
        fetchImpl: failingFetch,
        env: { MISTRAL_API_KEY: "secret_mistral_key" },
      }),
    (err) => err instanceof EngineError && err.code === "unavailable"
  );

  // Free tool pass must be restored and credits untouched
  const userAfter = db._store.get("users/u_pass");
  assert.equal(userAfter.freeToolPasses, 1);
  assert.equal(userAfter.creditsBalance, 10);
});


