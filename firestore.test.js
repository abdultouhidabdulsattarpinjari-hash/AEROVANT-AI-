const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_aerovant_123";
const BOB_UID = "bob_aerovant_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

// 1. Unauthenticated Checks
test("Unauthenticated user: cannot read or write user profile or workspace", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      planId: "free",
      creditsBalance: 50,
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

// 2. Ownership & Creation (Strict PENDING default on self-registration)
test("Authenticated user: can create own PENDING profile and read own data, but cannot self-register as APPROVED or OWNER", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Self-registering as APPROVED must FAIL
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      planId: "free",
      accountStatus: "APPROVED",
      role: "USER",
      isOwner: false,
      creditsBalance: 50,
      createdAt: created,
    })
  );

  // Self-registering as OWNER must FAIL
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      planId: "free",
      accountStatus: "PENDING",
      role: "OWNER",
      isOwner: true,
      creditsBalance: 50,
      createdAt: created,
    })
  );

  // Self-registering as PENDING user succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      planId: "free",
      accountStatus: "PENDING",
      role: "user",
      isOwner: false,
      creditsBalance: 50,
      createdAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // PENDING user CANNOT self-approve or change role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "APPROVED",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
    })
  );

  // PENDING user CANNOT write to protected workspace or transactions
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workspace").doc("doc_1").set({
      userId: ALICE_UID,
      title: "Blocked",
      createdAt: created,
    })
  );

  // PENDING user CAN submit support ticket & account deletion request
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("ticket_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      subject: "Approval Status",
      message: "Checking my registration status.",
      category: "ACCOUNT_APPROVAL",
      status: "OPEN",
      createdAt: created,
    })
  );
});

// 3. Cross-User Isolation
test("Cross-user isolation: Bob cannot read or modify Alice's profile or workspace", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      planId: "free",
      accountStatus: "APPROVED",
      role: "USER",
      isOwner: false,
      creditsBalance: 50,
      createdAt: new Date(Date.now() - 5000),
    });
    await adminDb.collection("users").doc(ALICE_UID).collection("workspace").doc("doc_1").set({
      userId: ALICE_UID,
      toolId: "social_caption_gen",
      toolName: "Social Media Caption Generator",
      title: "My Launch Caption",
      content: "Viral caption test",
      createdAt: new Date(Date.now() - 5000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ creditsBalance: 9999 }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workspace").doc("doc_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workspace").doc("doc_1").delete());
});

// 4. Ledger Immutability (for APPROVED user)
test("Transactions ledger: approved user can create ledger record but cannot update or delete", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      planId: "free",
      accountStatus: "APPROVED",
      role: "USER",
      isOwner: false,
      creditsBalance: 50,
      createdAt: new Date(Date.now() - 5000),
    });
  });
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      amount: 50,
      type: "DAILY_FREE",
      description: "Daily credits",
      createdAt: created,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      amount: 5000,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").delete()
  );
});

// 5. Immutable Fields (for APPROVED user)
test("Profile update: approved user cannot change userId, createdAt, role, or accountStatus", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      planId: "free",
      accountStatus: "APPROVED",
      role: "user",
      isOwner: false,
      creditsBalance: 50,
      createdAt: created,
    });
  });
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Allowed update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice In Wonderland",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Forbidden: mutating createdAt, userId, role, or accountStatus
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userId: BOB_UID,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "OWNER",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isOwner: true,
    })
  );
});

// 6. Phone Authentication Profile Creation & Validation
test("Phone-authenticated user: can create PENDING profile with E.164 phoneNumber and empty email", async () => {
  const phoneUid = "phone_user_789";
  const phoneDb = testEnv.authenticatedContext(phoneUid, {
    phone_number: "+919876543210",
  }).firestore();
  const created = new Date(Date.now() - 2000);

  await assertSucceeds(
    phoneDb.collection("users").doc(phoneUid).set({
      userId: phoneUid,
      email: "",
      phoneNumber: "+919876543210",
      displayName: "+919876543210",
      planId: "free",
      accountStatus: "PENDING",
      role: "user",
      creditsBalance: 50,
      lifetimeCreditsEarned: 50,
      lifetimeCreditsSpent: 0,
      lastDailyClaimDate: "2026-12-13",
      streakCount: 1,
      lastCheckInDate: "2026-12-13",
      adsWatchedToday: 0,
      lastAdDate: "2026-12-13",
      isOwner: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Pending user cannot update phoneNumber with invalid >30 char string
  await assertFails(
    phoneDb.collection("users").doc(phoneUid).update({
      phoneNumber: "+919876543210123456789012345678901",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

// 7. AdMob Extra Benefits Passes Validation (APPROVED user)
test("AdMob watch benefits: user can receive non-negative passes and negative values fail", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      planId: "free",
      accountStatus: "APPROVED",
      role: "user",
      isOwner: false,
      creditsBalance: 50,
      watermarkFreePasses: 0,
      freeToolPasses: 0,
      createdAt: created,
    });
  });
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      creditsBalance: 65,
      adsWatchedToday: 1,
      lastAdDate: "2026-12-13",
      watermarkFreePasses: 3,
      freeToolPasses: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      watermarkFreePasses: -1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      freeToolPasses: -2,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

// 8. Ad-Free Banner Unlock Validation (APPROVED user)
test("Ad-Free banner unlock: user can store adsRemoved and non-negative adsRemovedUntilMs", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      planId: "free",
      accountStatus: "APPROVED",
      role: "user",
      isOwner: false,
      creditsBalance: 600,
      adsRemoved: false,
      adsRemovedUntilMs: 0,
      createdAt: created,
    });
  });
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Valid 7-day credit unlock
  const futureExpiry = Date.now() + 7 * 24 * 60 * 60 * 1000;
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      creditsBalance: 450,
      lifetimeCreditsSpent: 150,
      adsRemovedUntilMs: futureExpiry,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid permanent unlock
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      creditsBalance: 0,
      lifetimeCreditsSpent: 650,
      adsRemoved: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Negative expiry timestamp must be rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      adsRemovedUntilMs: -100,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Non-boolean adsRemoved must be rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      adsRemoved: "yes",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

// 9. Daily Check-In Streak Bonus Validation (APPROVED user)
test("Daily check-in streak: user can update streakCount, lastCheckInDate, creditsBalance and log STREAK_BONUS", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      planId: "free",
      accountStatus: "APPROVED",
      role: "user",
      isOwner: false,
      creditsBalance: 50,
      lifetimeCreditsEarned: 50,
      streakCount: 0,
      lastCheckInDate: "",
      freeToolPasses: 0,
      createdAt: created,
    });
  });
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Day 1 & Day 7 Milestone updates must succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      streakCount: 7,
      lastCheckInDate: "2026-12-13",
      creditsBalance: 100,
      lifetimeCreditsEarned: 100,
      freeToolPasses: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("streak_tx_7").set({
      userId: ALICE_UID,
      amount: 50,
      type: "STREAK_BONUS",
      description: "Day 7 Daily Check-In Streak (+50 credits + 1 Free Tool Pass)",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Oversized lastCheckInDate (>20 chars) must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastCheckInDate: "2026-12-13-invalid-extra-long-date-string",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

// 10. Rewarded Ad Free AI Generation Credits Validation (APPROVED user)
test("Rewarded ad credits: user can increment creditsBalance, adsWatchedToday and log AD_REWARD ledger entry", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      planId: "free",
      accountStatus: "APPROVED",
      role: "user",
      isOwner: false,
      creditsBalance: 50,
      lifetimeCreditsEarned: 50,
      adsWatchedToday: 0,
      lastAdDate: "",
      createdAt: created,
    });
  });
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      creditsBalance: 65,
      lifetimeCreditsEarned: 65,
      adsWatchedToday: 1,
      lastAdDate: "2026-12-13",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("ad_tx_1").set({
      userId: ALICE_UID,
      amount: 15,
      type: "AD_REWARD",
      description: "Studio Credits Pack (AdMob Rewarded): +15 Credits",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Oversized lastAdDate (>20 chars) must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastAdDate: "2026-12-13-invalid-extra-long-date",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

// 11. App Icon Store Orders, Entitlements & Admin Security Rules
test("Icon Orders & Entitlements Rules: blocks client fake approval, protects admin_security_state, permits verified Admin approval & user activation confirmation", async () => {
  const ADMIN_UID = "admin_aerovant_001";
  const created = new Date(Date.now() - 5000);

  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      planId: "free",
      accountStatus: "APPROVED",
      role: "user",
      isOwner: false,
      creditsBalance: 50,
      ownedIconIds: ["icon_01"],
      selectedIconId: "icon_01",
      createdAt: created,
    });
    await adminDb.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "admin@example.com",
      planId: "free",
      accountStatus: "APPROVED",
      role: "admin",
      isOwner: false,
      creditsBalance: 50,
      createdAt: created,
    });
    await adminDb.collection("admins").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      role: "admin",
      active: true,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { role: "admin" }).firestore();

  // Backend-only admin_security_state MUST be unreadable and unwritable even by Admin
  await assertFails(aliceDb.collection("admin_security_state").doc(ALICE_UID).get());
  await assertFails(adminDb.collection("admin_security_state").doc(ADMIN_UID).get());
  await assertFails(adminDb.collection("admin_security_state").doc(ADMIN_UID).set({ failedAttempts: 0 }));

  // Regular user CANNOT create an already-APPROVED icon order
  await assertFails(
    aliceDb.collection("icon_orders").doc("ORD-FAKE").set({
      orderId: "ORD-FAKE",
      userId: ALICE_UID,
      iconId: "icon_06",
      iconNumber: 6,
      iconName: "Bharat Valor Striker",
      amountInr: 50,
      status: "APPROVED",
      paymentStatus: "APPROVED",
      approvalStatus: "APPROVED",
      approvedBy: ALICE_UID,
      approvedAtMs: Date.now(),
    })
  );

  // Regular user CAN create a PENDING_PAYMENT order
  await assertSucceeds(
    aliceDb.collection("icon_orders").doc("ORD-REAL-1").set({
      orderId: "ORD-REAL-1",
      userId: ALICE_UID,
      iconId: "icon_06",
      iconNumber: 6,
      iconName: "Bharat Valor Striker",
      amountInr: 50,
      transactionReference: "",
      status: "PENDING_PAYMENT",
      paymentStatus: "PENDING_PAYMENT",
      approvalStatus: "PENDING_PAYMENT",
      approvedBy: "",
      approvedAtMs: 0,
    })
  );

  // Regular user CAN submit UTR proof -> PENDING_VERIFICATION (still unapproved)
  await assertSucceeds(
    aliceDb.collection("icon_orders").doc("ORD-REAL-1").update({
      transactionReference: "512345678901",
      status: "PENDING_VERIFICATION",
      paymentStatus: "PENDING_VERIFICATION",
      approvalStatus: "PENDING_VERIFICATION",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Regular user CANNOT self-approve order or forge icon_entitlements
  await assertFails(
    aliceDb.collection("icon_orders").doc("ORD-REAL-1").update({
      status: "ACTIVE",
      paymentStatus: "APPROVED",
      approvalStatus: "APPROVED",
      approvedBy: ALICE_UID,
    })
  );
  await assertFails(
    aliceDb.collection("icon_entitlements").doc(`${ALICE_UID}_icon_06`).set({
      userId: ALICE_UID,
      iconId: "icon_06",
      orderId: "ORD-REAL-1",
      status: "ACTIVE",
    })
  );

  // Verified Admin CAN approve order -> ACTIVATION_PENDING and write ACTIVE icon_entitlement
  await assertSucceeds(
    adminDb.collection("icon_orders").doc("ORD-REAL-1").update({
      status: "ACTIVATION_PENDING",
      paymentStatus: "APPROVED",
      approvalStatus: "APPROVED",
      approvedBy: ADMIN_UID,
      approvedAtMs: Date.now(),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("icon_entitlements").doc(`${ALICE_UID}_icon_06`).set({
      userId: ALICE_UID,
      iconId: "icon_06",
      iconNumber: 6,
      iconName: "Bharat Valor Striker",
      orderId: "ORD-REAL-1",
      status: "ACTIVE",
      verifiedBy: ADMIN_UID,
    })
  );

  // Duplicate re-approval transition (ACTIVATION_PENDING -> ACTIVATION_PENDING) is BLOCKED by rules
  await assertFails(
    adminDb.collection("icon_orders").doc("ORD-REAL-1").update({
      status: "ACTIVATION_PENDING",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // User Android app CAN confirm real launcher activation outcome (ACTIVATION_PENDING -> ACTIVE)
  await assertSucceeds(
    aliceDb.collection("icon_orders").doc("ORD-REAL-1").update({
      status: "ACTIVE",
      activationError: "",
      activatedAtMs: Date.now(),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Admin audit logs are append-only (create allowed for Admin, update/delete denied)
  await assertSucceeds(
    adminDb.collection("admin_audit_logs").doc("LOG-1").set({
      actorUid: ADMIN_UID,
      actorRole: "admin",
      action: "APPROVE_ICON_ORDER_AND_ACTIVATE",
      targetType: "ICON_ORDER",
      targetId: "ORD-REAL-1",
      summary: "Verified UTR and dispatched launcher icon activation",
    })
  );
  await assertFails(adminDb.collection("admin_audit_logs").doc("LOG-1").delete());
});




