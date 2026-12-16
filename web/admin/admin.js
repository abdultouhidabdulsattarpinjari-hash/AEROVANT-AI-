/**
 * AEROVANT AI Tools — Synchronized Web Admin Portal (/admin)
 *
 * Security Invariants:
 * - ZERO hardcoded passwords, hashes, or private Owner emails in client JavaScript.
 * - Requires Firebase Authentication + server-verified Owner/Admin role + backend `verifyAdminPanelAccess`
 *   (scrypt verification, rate limiting, suspicious-login lockout, session expiration, audit logging).
 * - Never prints passwords to UI or console logs.
 * - All icon approvals run atomically via backend Cloud Function `reviewIconOrder`, dispatching
 *   instant Android launcher icon activation events without client-side fake approvals.
 */

const MAX_CLIENT_ATTEMPTS = 5;
const LOCKOUT_MS = 5 * 60 * 1000;

const state = {
  user: null,
  role: "UNVERIFIED",
  mfaEnrolled: false,
  sessionExpiresAtMs: 0,
  failedAttempts: 0,
  lockedUntilMs: 0,
  timerHandle: null,
  firebaseReady: false,
  auth: null,
  db: null,
  functions: null,
};

const els = {
  statusAlert: document.getElementById("statusAlert"),
  roleBadge: document.getElementById("roleBadge"),
  mfaBadge: document.getElementById("mfaBadge"),
  sessionTimerBadge: document.getElementById("sessionTimerBadge"),
  lockSessionBtn: document.getElementById("lockSessionBtn"),
  signOutBtn: document.getElementById("signOutBtn"),
  authGateSection: document.getElementById("authGateSection"),
  adminWorkspaceSection: document.getElementById("adminWorkspaceSection"),
  firebaseNotReadyNotice: document.getElementById("firebaseNotReadyNotice"),
  googleSignInBtn: document.getElementById("googleSignInBtn"),
  adminUnlockForm: document.getElementById("adminUnlockForm"),
  adminPasscodeInput: document.getElementById("adminPasscodeInput"),
  rateLimitHint: document.getElementById("rateLimitHint"),
  metricPendingIcons: document.getElementById("metricPendingIcons"),
  metricActiveIcons: document.getElementById("metricActiveIcons"),
  metricPendingPayments: document.getElementById("metricPendingPayments"),
  metricSessionMinutes: document.getElementById("metricSessionMinutes"),
  paymentRequestsContainer: document.getElementById("paymentRequestsContainer"),
  iconOrdersContainer: document.getElementById("iconOrdersContainer"),
  auditLogsBody: document.getElementById("auditLogsBody"),
  refreshPaymentsBtn: document.getElementById("refreshPaymentsBtn"),
  refreshOrdersBtn: document.getElementById("refreshOrdersBtn"),
};

function showAlert(message, tone = "warn") {
  if (!els.statusAlert) return;
  els.statusAlert.textContent = message;
  els.statusAlert.classList.remove("hidden");
  els.statusAlert.style.borderColor =
    tone === "ok" ? "rgba(52,211,153,0.6)" : tone === "danger" ? "rgba(248,113,113,0.7)" : "rgba(251,191,36,0.6)";
}

function clearAlert() {
  if (els.statusAlert) els.statusAlert.classList.add("hidden");
}

function escapeText(value) {
  return String(value == null ? "" : value)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function animateAdminMetric(el, targetVal, suffix = "") {
  if (!el) return;
  const prefersReduced =
    typeof window.matchMedia === "function" &&
    window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  const target = Math.max(0, Math.round(Number(targetVal) || 0));
  if (el._metricTimer) {
    window.clearTimeout(el._metricTimer);
    el._metricTimer = null;
  }

  const prev = typeof el._metricValue === "number" ? el._metricValue : 0;
  el._metricValue = target;

  if (prefersReduced || prev === target) {
    el.textContent = `${target}${suffix}`;
    return;
  }

  const isUp = target >= prev;
  const dirClass = isUp ? "is-up" : "is-down";
  const steps = Math.min(12, Math.max(2, Math.abs(target - prev)));
  let step = 0;

  const renderDigits = (valStr) => {
    el.classList.add("roll-number");
    const prevStr = el._metricRendered || "";
    if (prevStr.length !== valStr.length || !el.querySelector(".roll-slot")) {
      el.replaceChildren();
      for (const ch of valStr) {
        const slot = document.createElement("span");
        slot.className = "roll-slot";
        const cur = document.createElement("span");
        cur.className = "roll-current";
        cur.textContent = ch;
        slot.appendChild(cur);
        el.appendChild(slot);
      }
      if (suffix) {
        const suf = document.createElement("span");
        suf.textContent = suffix;
        el.appendChild(suf);
      }
      el._metricRendered = valStr;
      return;
    }
    const slots = el.querySelectorAll(".roll-slot");
    for (let i = 0; i < valStr.length; i += 1) {
      if (prevStr[i] === valStr[i] || !slots[i]) continue;
      slots[i].replaceChildren();
      const outgoing = document.createElement("span");
      outgoing.className = `roll-outgoing ${dirClass}`;
      outgoing.setAttribute("aria-hidden", "true");
      outgoing.textContent = prevStr[i];
      const incoming = document.createElement("span");
      incoming.className = `roll-current ${dirClass}`;
      incoming.textContent = valStr[i];
      slots[i].append(outgoing, incoming);
      outgoing.addEventListener("animationend", () => outgoing.remove(), { once: true });
      incoming.addEventListener("animationend", () => incoming.classList.remove("is-up", "is-down"), { once: true });
    }
    el._metricRendered = valStr;
  };

  const tick = () => {
    step += 1;
    const t = step / steps;
    const eased = 1 - Math.pow(1 - t, 3);
    const nextVal = step >= steps ? target : Math.round(prev + (target - prev) * eased);
    renderDigits(String(nextVal));
    if (step < steps) {
      el._metricTimer = window.setTimeout(tick, Math.round(34 * (0.7 + 0.6 * t)));
    } else {
      el._metricTimer = null;
    }
  };
  el._metricTimer = window.setTimeout(tick, 18);
}

function isSessionActive(nowMs = Date.now()) {
  return state.sessionExpiresAtMs > nowMs && (state.role === "OWNER" || state.role === "ADMIN");
}

function updateSecurityBadges() {
  const now = Date.now();
  const active = isSessionActive(now);

  if (els.roleBadge) {
    els.roleBadge.textContent = `Role: ${state.role}`;
    els.roleBadge.className = `admin-badge ${active ? "badge-ok" : "badge-warn"}`;
  }
  if (els.mfaBadge) {
    els.mfaBadge.textContent = state.mfaEnrolled ? "MFA: Enrolled" : "MFA: Recommended";
    els.mfaBadge.className = `admin-badge ${state.mfaEnrolled ? "badge-ok" : "badge-warn"}`;
  }

  if (active) {
    const minsLeft = Math.max(1, Math.ceil((state.sessionExpiresAtMs - now) / 60000));
    if (els.sessionTimerBadge) {
      els.sessionTimerBadge.textContent = `Session Active (${minsLeft}m)`;
      els.sessionTimerBadge.className = "admin-badge badge-ok";
    }
    if (els.metricSessionMinutes) animateAdminMetric(els.metricSessionMinutes, minsLeft, "m");
    els.lockSessionBtn?.classList.remove("hidden");
    els.authGateSection?.classList.add("hidden");
    els.adminWorkspaceSection?.classList.remove("hidden");
  } else {
    if (state.sessionExpiresAtMs > 0 && state.sessionExpiresAtMs <= now) {
      state.sessionExpiresAtMs = 0;
      showAlert("Admin session expired for security. Please re-verify to continue.", "warn");
    }
    if (els.sessionTimerBadge) {
      els.sessionTimerBadge.textContent = "Session Locked";
      els.sessionTimerBadge.className = "admin-badge badge-warn";
    }
    els.lockSessionBtn?.classList.add("hidden");
    els.authGateSection?.classList.remove("hidden");
    els.adminWorkspaceSection?.classList.add("hidden");
  }
}

function lockSessionNow(reason = "Admin session locked.") {
  state.sessionExpiresAtMs = 0;
  if (els.adminPasscodeInput) els.adminPasscodeInput.value = "";
  updateSecurityBadges();
  showAlert(reason, "warn");
}

async function initFirebaseSdkIfConfigured() {
  const cfg = window.AEROVANT_FIREBASE_CONFIG;
  if (!cfg || !cfg.apiKey || !cfg.projectId) {
    state.firebaseReady = false;
    return;
  }
  try {
    const [{ initializeApp }, { getAuth, GoogleAuthProvider, signInWithPopup, signOut, onAuthStateChanged }, { getFirestore, collection, query, orderBy, limit, getDocs }, { getFunctions, httpsCallable }] =
      await Promise.all([
        import("https://www.gstatic.com/firebasejs/11.0.1/firebase-app.js"),
        import("https://www.gstatic.com/firebasejs/11.0.1/firebase-auth.js"),
        import("https://www.gstatic.com/firebasejs/11.0.1/firebase-firestore.js"),
        import("https://www.gstatic.com/firebasejs/11.0.1/firebase-functions.js"),
      ]);

    const app = initializeApp(cfg);
    state.auth = getAuth(app);
    state.db = cfg.firestoreDatabaseId ? getFirestore(app, cfg.firestoreDatabaseId) : getFirestore(app);
    state.functions = getFunctions(app);
    state.sdk = { GoogleAuthProvider, signInWithPopup, signOut, collection, query, orderBy, limit, getDocs, httpsCallable };
    state.firebaseReady = true;
    els.firebaseNotReadyNotice?.classList.add("hidden");

    onAuthStateChanged(state.auth, async (user) => {
      state.user = user;
      if (user) {
        els.signOutBtn?.classList.remove("hidden");
        const tokenResult = await user.getIdTokenResult(true);
        const claims = tokenResult.claims || {};
        state.role = claims.owner === true || claims.role === "owner"
          ? "OWNER"
          : claims.role === "admin"
            ? "ADMIN"
            : "USER";
        state.mfaEnrolled = Boolean(user.multiFactor && user.multiFactor.enrolledFactors && user.multiFactor.enrolledFactors.length > 0);
        if (state.role !== "OWNER" && state.role !== "ADMIN") {
          showAlert("Access Denied: Your signed-in account does not hold verified Owner or Admin privileges.", "danger");
        }
      } else {
        state.role = "UNVERIFIED";
        state.mfaEnrolled = false;
        state.sessionExpiresAtMs = 0;
        els.signOutBtn?.classList.add("hidden");
      }
      updateSecurityBadges();
    });
  } catch (err) {
    showAlert(`Firebase SDK initialization failed: ${err && err.message ? err.message : "check network & config"}`, "danger");
  }
}

async function handleGoogleSignIn() {
  if (!state.firebaseReady || !state.auth || !state.sdk) {
    showAlert(
      "Firebase web config (window.AEROVANT_FIREBASE_CONFIG) is not attached in this static preview. Deploy to Firebase Hosting to authenticate live.",
      "warn"
    );
    return;
  }
  clearAlert();
  try {
    const provider = new state.sdk.GoogleAuthProvider();
    await state.sdk.signInWithPopup(state.auth, provider);
    showAlert("Signed in with Google. Enter your server-verified Admin Passcode to unlock the session.", "ok");
  } catch (err) {
    showAlert(err && err.message ? err.message : "Google Sign-In cancelled.", "danger");
  }
}

async function handleUnlockSubmit(event) {
  event.preventDefault();
  const now = Date.now();
  if (state.lockedUntilMs > now) {
    const secs = Math.ceil((state.lockedUntilMs - now) / 1000);
    showAlert(`Suspicious login protection active. Try again in ${secs} seconds.`, "danger");
    return;
  }

  const passcode = (els.adminPasscodeInput && els.adminPasscodeInput.value) || "";
  if (els.adminPasscodeInput) els.adminPasscodeInput.value = ""; // Immediately clear from DOM

  if (!state.firebaseReady || !state.functions || !state.sdk) {
    showAlert("Backend Cloud Function verifyAdminPanelAccess requires live Firebase deployment. Never bypass authentication client-side.", "danger");
    return;
  }
  if (!state.user) {
    showAlert("Sign in with Google (Firebase Auth) first.", "warn");
    return;
  }

  try {
    const verifyFn = state.sdk.httpsCallable(state.functions, "verifyAdminPanelAccess");
    const response = await verifyFn({ passcode, platform: "WEB_ADMIN" });
    const data = (response && response.data) || {};
    if (data.authorized) {
      state.failedAttempts = 0;
      state.lockedUntilMs = 0;
      state.role = data.role || state.role;
      state.mfaEnrolled = Boolean(data.mfaEnrolled || state.mfaEnrolled);
      state.sessionExpiresAtMs = Number(data.sessionExpiresAtMs || (Date.now() + 15 * 60 * 1000));
      updateSecurityBadges();
      showAlert(`Admin session unlocked (${data.ttlMinutes || 15}m expiry).`, "ok");
      await loadAdminQueues();
    }
  } catch (err) {
    state.failedAttempts += 1;
    if (state.failedAttempts >= MAX_CLIENT_ATTEMPTS) {
      state.lockedUntilMs = Date.now() + LOCKOUT_MS;
    }
    if (els.rateLimitHint) {
      els.rateLimitHint.textContent = `Failed attempts: ${state.failedAttempts}/${MAX_CLIENT_ATTEMPTS}`;
    }
    showAlert(err && err.message ? err.message : "Admin verification rejected by server.", "danger");
  }
}

async function loadAdminQueues() {
  if (!isSessionActive() || !state.db || !state.sdk) return;
  try {
    const { collection, query, orderBy, limit, getDocs } = state.sdk;

    // 1. Fetch Payment Verification Requests (Custom Import, Themes, Icons)
    try {
      const paySnap = await getDocs(query(collection(state.db, "payment_requests"), orderBy("createdAt", "desc"), limit(100)));
      const payments = paySnap.docs.map((doc) => ({ id: doc.id, ...doc.data() }));
      renderPaymentRequests(payments);
    } catch (e) {
      console.warn("Could not load payment_requests:", e);
    }

    // 2. Fetch Icon Orders
    const ordersSnap = await getDocs(query(collection(state.db, "icon_orders"), orderBy("createdAt", "desc"), limit(100)));
    const orders = ordersSnap.docs.map((doc) => ({ id: doc.id, ...doc.data() }));
    renderIconOrders(orders);

    // 3. Fetch Audit Logs
    const logsSnap = await getDocs(query(collection(state.db, "admin_audit_logs"), orderBy("createdAt", "desc"), limit(50)));
    const logs = logsSnap.docs.map((doc) => ({ id: doc.id, ...doc.data() }));
    renderAuditLogs(logs);
  } catch (err) {
    showAlert(`Failed to load admin data: ${err && err.message ? err.message : "permission denied"}`, "danger");
  }
}

function renderPaymentRequests(requests) {
  const pendingCount = requests.filter((r) => String(r.status || "").toUpperCase() === "PENDING" || String(r.status || "").toUpperCase() === "PROCESSING").length;
  if (els.metricPendingPayments) animateAdminMetric(els.metricPendingPayments, pendingCount);

  if (!els.paymentRequestsContainer) return;
  if (!requests.length) {
    els.paymentRequestsContainer.innerHTML = `<p class="order-meta">No payment requests found.</p>`;
    return;
  }

  els.paymentRequestsContainer.innerHTML = requests
    .map((r) => {
      const reqId = escapeText(r.id || r.paymentRequestId);
      const rawStatus = String(r.status || "PENDING").toUpperCase();
      const isPending = rawStatus === "PENDING" || rawStatus === "PROCESSING" || rawStatus === "MORE_INFO_REQUIRED";
      const isApproved = rawStatus === "APPROVED";
      const isRejected = rawStatus === "REJECTED";
      const isCustomImport = (r.productType === "CUSTOM_IMPORT" || r.productType === "CUSTOM_ICON");

      const cardToneClass = isApproved ? "is-active" : isPending ? "is-pending" : "";
      const badgeToneClass = isApproved ? "badge-ok" : isPending ? "badge-warn" : "badge-danger";
      const pulseHtml = (isPending || isApproved) ? `<span class="live-pulse-dot" aria-hidden="true"></span>` : "";

      return `
        <div class="order-item ${cardToneClass}" data-payment-id="${reqId}">
          <div class="admin-header" style="margin-bottom:8px;">
            <div>
              <div class="admin-row" style="gap:8px; margin-bottom:4px;">
                <strong>${escapeText(r.productName || r.productType)}</strong>
                <span class="admin-badge ${badgeToneClass}">${pulseHtml}${escapeText(rawStatus)}</span>
                ${isCustomImport ? `<span class="admin-badge badge-info">Custom Import Entitlement</span>` : ""}
              </div>
              <div class="order-meta">
                User: <strong>${escapeText(r.userEmail || r.userId)}</strong> (UID: <code>${escapeText(r.userId)}</code>)<br/>
                Order ID: <strong>${escapeText(r.orderId || reqId)}</strong> &bull; Amount: <strong>&#8377;${escapeText(r.amountInr)}</strong> &bull; UTR: <strong>${escapeText(r.utr || "None")}</strong><br/>
                UPI ID: ${escapeText(r.upiIdUsed || "Default")} &bull; Date: ${escapeText(r.paymentDateTime || "Recent")}
                ${r.notes ? `<br/>User Note: <em>${escapeText(r.notes)}</em>` : ""}
                ${r.screenshotUri ? `<br/><a href="${escapeText(r.screenshotUri)}" target="_blank" rel="noopener" style="color:#38bdf8;">View Payment Screenshot &rarr;</a>` : ""}
              </div>
            </div>
            ${
              isPending
                ? `<div class="admin-row">
                    <button type="button" class="btn btn-primary btn-sm" data-action="APPROVE_PAYMENT" data-payment="${reqId}">Approve &amp; Activate</button>
                    <button type="button" class="btn btn-outline btn-sm" data-action="REJECT_PAYMENT" data-payment="${reqId}">Reject</button>
                  </div>`
                : ""
            }
          </div>
        </div>
      `;
    })
    .join("");

  els.paymentRequestsContainer.querySelectorAll("button[data-action]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const payId = btn.getAttribute("data-payment");
      const action = btn.getAttribute("data-action");
      const decision = action === "APPROVE_PAYMENT" ? "APPROVE" : "REJECT";
      await reviewPaymentRequestViaBackend(payId, decision);
    });
  });
}

async function reviewPaymentRequestViaBackend(requestId, decision) {
  if (!isSessionActive()) {
    lockSessionNow("Session expired. Re-verify before reviewing payments.");
    return;
  }
  let reason = "";
  if (decision === "REJECT") {
    reason = window.prompt("Enter rejection reason for customer:") || "";
    if (!reason.trim()) return;
  } else if (decision === "APPROVE") {
    if (!window.confirm(`Confirm real UPI bank settlement for Payment Request ${requestId}? This atomically unlocks the customer's entitlement and grants Custom Import access.`)) {
      return;
    }
  }

  try {
    const { doc, runTransaction, serverTimestamp } = state.sdk;
    await runTransaction(state.db, async (tx) => {
      const reqRef = doc(state.db, "payment_requests", requestId);
      const reqSnap = await tx.get(reqRef);
      if (!reqSnap.exists()) throw new Error("Payment request not found.");
      const reqData = reqSnap.data();
      const now = serverTimestamp();

      if (decision === "APPROVE") {
        tx.update(reqRef, {
          status: "APPROVED",
          approvedBy: state.user?.uid || "web_admin",
          reviewedAt: now,
          updatedAt: now
        });
        const targetUid = reqData.userId;
        if (targetUid) {
          const userRef = doc(state.db, "users", targetUid);
          const updates = { updatedAt: now };
          if (reqData.productType === "CUSTOM_IMPORT" || reqData.productType === "CUSTOM_ICON") {
            updates.hasCustomImportAccess = true;
            updates.customImportUnlockedAtMs = Date.now();
            const entRef = doc(state.db, "users", targetUid, "entitlements", "custom_import");
            tx.set(entRef, {
              active: true,
              productId: "custom_import",
              paymentStatus: "APPROVED",
              activatedAt: now,
              orderId: reqData.orderId || requestId,
              approvedBy: state.user?.uid || "web_admin"
            }, { merge: true });
          }
          tx.update(userRef, updates);
        }
      } else if (decision === "REJECT") {
        tx.update(reqRef, {
          status: "REJECTED",
          rejectionReason: reason,
          rejectedBy: state.user?.uid || "web_admin",
          reviewedAt: now,
          updatedAt: now
        });
      }
    });

    showAlert(`Payment request ${requestId} updated (${decision}).`, "ok");
    await loadAdminQueues();
  } catch (err) {
    showAlert(err && err.message ? err.message : "Payment review failed.", "danger");
  }
}

function renderIconOrders(orders) {
  const pendingCount = orders.filter((o) => o.status === "PENDING_VERIFICATION").length;
  const activeCount = orders.filter((o) => o.status === "ACTIVE").length;
  if (els.metricPendingIcons) animateAdminMetric(els.metricPendingIcons, pendingCount);
  if (els.metricActiveIcons) animateAdminMetric(els.metricActiveIcons, activeCount);

  if (!els.iconOrdersContainer) return;
  if (!orders.length) {
    els.iconOrdersContainer.innerHTML = `<p class="order-meta">No icon purchase requests found.</p>`;
    return;
  }

  els.iconOrdersContainer.innerHTML = orders
    .map((o) => {
      const orderId = escapeText(o.orderId || o.id);
      const rawStatus = String(o.status || "PENDING_PAYMENT").toUpperCase();
      const canReview = rawStatus === "PENDING_VERIFICATION" || rawStatus === "MORE_INFORMATION_REQUIRED";
      const isPendingState =
        rawStatus === "PENDING_PAYMENT" ||
        rawStatus === "PENDING_VERIFICATION" ||
        rawStatus === "MORE_INFORMATION_REQUIRED";
      const isSyncingState = rawStatus === "ACTIVATION_PENDING" || rawStatus === "APPROVED";
      const isActiveState = rawStatus === "ACTIVE";
      const isLivePulse = isPendingState || isSyncingState || isActiveState;

      const cardToneClass = isActiveState
        ? "is-active"
        : isSyncingState
          ? "is-syncing"
          : isPendingState
            ? "is-pending"
            : "";
      const badgeToneClass = isActiveState
        ? "badge-ok"
        : isSyncingState
          ? "badge-info"
          : isPendingState
            ? "badge-warn"
            : "badge-danger";
      const pulseHtml = isLivePulse ? `<span class="live-pulse-dot" aria-hidden="true"></span>` : "";

      return `
        <div class="order-item ${cardToneClass}" data-order-id="${orderId}">
          <div class="admin-header" style="margin-bottom:8px;">
            <div>
              <div class="admin-row" style="gap:8px; margin-bottom:4px;">
                <strong>Icon #${escapeText(o.iconNumber)}: ${escapeText(o.iconName)}</strong>
                <span class="admin-badge ${badgeToneClass}">${pulseHtml}${escapeText(rawStatus)}</span>
              </div>
              <div class="order-meta">
                User: ${escapeText(o.userName || o.userEmail || "Unknown")} (UID: ${escapeText(o.userId)})<br/>
                Order ID: <strong>${orderId}</strong> &bull; Amount: <strong>&#8377;${escapeText(o.amountInr)}</strong> &bull; UTR: <strong>${escapeText(o.transactionReference || "Not submitted")}</strong><br/>
                Payment: ${escapeText(o.paymentStatus)} &bull; Approval: ${escapeText(o.approvalStatus)} &bull; Lifecycle: <strong>${escapeText(rawStatus)}</strong>
              </div>
            </div>
            ${
              canReview
                ? `<div class="admin-row">
                    <button type="button" class="btn btn-primary btn-sm" data-action="APPROVE" data-order="${orderId}">Approve Payment &amp; Activate Icon</button>
                    <button type="button" class="btn btn-outline btn-sm" data-action="REJECT" data-order="${orderId}">Reject</button>
                    <button type="button" class="btn btn-outline btn-sm" data-action="MORE_INFO" data-order="${orderId}">Request Info</button>
                  </div>`
                : ""
            }
          </div>
        </div>
      `;
    })
    .join("");

  els.iconOrdersContainer.querySelectorAll("button[data-action]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const orderId = btn.getAttribute("data-order");
      const decision = btn.getAttribute("data-action");
      await reviewOrderViaBackend(orderId, decision);
    });
  });
}

async function reviewOrderViaBackend(orderId, decision) {
  if (!isSessionActive()) {
    lockSessionNow("Session expired. Re-verify before reviewing orders.");
    return;
  }
  let reason = "";
  let message = "";
  if (decision === "REJECT") {
    reason = window.prompt("Enter rejection reason for the user:") || "";
    if (!reason.trim()) return;
  } else if (decision === "MORE_INFO") {
    message = window.prompt("Enter additional verification request message:") || "";
    if (!message.trim()) return;
  } else if (decision === "APPROVE") {
    if (!window.confirm(`Confirm you verified actual UPI settlement for Order ${orderId}? This triggers instant Android launcher icon activation.`)) {
      return;
    }
  }
  try {
    const reviewFn = state.sdk.httpsCallable(state.functions, "reviewIconOrder");
    await reviewFn({ orderId, decision, reason, message, platform: "WEB_ADMIN" });
    showAlert(`Order ${orderId} updated (${decision}).`, "ok");
    await loadAdminQueues();
  } catch (err) {
    showAlert(err && err.message ? err.message : "Order review failed.", "danger");
  }
}

function renderAuditLogs(logs) {
  if (!els.auditLogsBody) return;
  if (!logs.length) {
    els.auditLogsBody.innerHTML = `<tr><td colspan="5" class="order-meta">No audit entries recorded yet.</td></tr>`;
    return;
  }
  els.auditLogsBody.innerHTML = logs
    .map(
      (log) => `
        <tr>
          <td><strong>${escapeText(log.action)}</strong></td>
          <td>${escapeText(log.actorRole)}</td>
          <td>${escapeText(log.targetId)}</td>
          <td>${escapeText(log.summary)}</td>
          <td>${escapeText(log.severity || "INFO")}</td>
        </tr>
      `
    )
    .join("");
}

els.googleSignInBtn?.addEventListener("click", handleGoogleSignIn);
els.adminUnlockForm?.addEventListener("submit", handleUnlockSubmit);
els.lockSessionBtn?.addEventListener("click", () => lockSessionNow("Session locked manually."));
els.refreshPaymentsBtn?.addEventListener("click", loadAdminQueues);
els.refreshOrdersBtn?.addEventListener("click", loadAdminQueues);
els.signOutBtn?.addEventListener("click", async () => {
  if (state.auth && state.sdk) {
    await state.sdk.signOut(state.auth);
  }
  lockSessionNow("Signed out cleanly.");
});

state.timerHandle = window.setInterval(() => {
  if (state.sessionExpiresAtMs > 0) {
    updateSecurityBadges();
  }
}, 15_000);

updateSecurityBadges();
initFirebaseSdkIfConfigured();
