package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Authoritative 8-stage App Icon Purchase, Verification & Activation Lifecycle
 * (+ MORE_INFORMATION_REQUIRED when admin requests clarification).
 */
enum class IconOrderStatus(val id: String, val label: String) {
    PENDING_PAYMENT("PENDING_PAYMENT", "Pending Payment"),
    PENDING_VERIFICATION("PENDING_VERIFICATION", "Pending Verification"),
    MORE_INFORMATION_REQUIRED("MORE_INFORMATION_REQUIRED", "More Info Required"),
    PAYMENT_REJECTED("PAYMENT_REJECTED", "Payment Rejected"),
    APPROVED("APPROVED", "Approved"),
    ACTIVATION_PENDING("ACTIVATION_PENDING", "Activation Pending"),
    ACTIVE("ACTIVE", "Active"),
    ACTIVATION_FAILED("ACTIVATION_FAILED", "Activation Failed"),
    REFUNDED("REFUNDED", "Refunded");

    fun isTerminalBlocked(): Boolean =
        this == PAYMENT_REJECTED || this == REFUNDED

    fun isPendingRealtime(): Boolean =
        this == PENDING_PAYMENT ||
            this == PENDING_VERIFICATION ||
            this == MORE_INFORMATION_REQUIRED ||
            this == ACTIVATION_PENDING ||
            this == APPROVED

    fun isActiveRealtime(): Boolean = this == ACTIVE

    fun isRealtimeLive(): Boolean = isPendingRealtime() || isActiveRealtime()

    fun isAlreadyApprovedOrBeyond(): Boolean =
        this == APPROVED || this == ACTIVATION_PENDING || this == ACTIVE || this == ACTIVATION_FAILED

    companion object {
        fun fromId(id: String?): IconOrderStatus =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: PENDING_PAYMENT
    }
}

/**
 * Stored in Firestore `icon_orders/{orderId}`.
 * Tracks full order lifecycle from PENDING_PAYMENT -> PENDING_VERIFICATION -> APPROVED -> ACTIVATION_PENDING -> ACTIVE/ACTIVATION_FAILED.
 */
@Keep
@IgnoreExtraProperties
data class IconOrder(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val iconId: String = "",
    val iconNumber: Int = 1,
    val iconName: String = "",
    val amountInr: Int = 0,
    val upiIdUsed: String = "",
    val transactionReference: String = "",
    val paymentDateTime: String = "",
    val screenshotUri: String = "",
    val notes: String = "",
    val paymentStatus: String = IconOrderStatus.PENDING_PAYMENT.id,
    val approvalStatus: String = IconOrderStatus.PENDING_PAYMENT.id,
    val status: String = IconOrderStatus.PENDING_PAYMENT.id,
    val rejectionReason: String = "",
    val moreInfoMessage: String = "",
    val activationError: String = "",
    val approvedBy: String = "",
    val approvedAtMs: Long = 0L,
    val activatedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Stored in Firestore `icon_entitlements/{userId}_{iconId}`.
 * Composite document ID enforces strict idempotency and prevents duplicate entitlements.
 */
@Keep
@IgnoreExtraProperties
data class IconEntitlement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val iconId: String = "",
    val iconNumber: Int = 1,
    val iconName: String = "",
    val orderId: String = "",
    val status: String = "ACTIVE", // ACTIVE, REVOKED, REFUNDED
    val verifiedBy: String = "",
    val grantedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Stored in Firestore `icon_catalog/{iconId}` for synchronized Android + Web metadata.
 */
@Keep
@IgnoreExtraProperties
data class IconCatalogEntry(
    @DocumentId val id: String = "",
    val iconId: String = "",
    val number: Int = 1,
    val name: String = "",
    val subtitle: String = "",
    val category: String = "",
    val priceInr: Int = 50,
    val aliasClassName: String = "",
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Stored in Firestore `payment_verifications/{orderId}`.
 * Keeps actual payment verification records separate from client order creation.
 */
@Keep
@IgnoreExtraProperties
data class PaymentVerificationRecord(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val productType: String = PaymentProductType.APP_ICON.id,
    val productId: String = "",
    val productName: String = "",
    val amountInr: Int = 0,
    val upiIdUsed: String = "",
    val transactionReference: String = "",
    val paymentDateTime: String = "",
    val screenshotAttached: Boolean = false,
    val status: String = IconOrderStatus.PENDING_VERIFICATION.id,
    val verifiedBy: String = "",
    val verificationNote: String = "",
    val verifiedAtMs: Long = 0L,
    @ServerTimestamp val submittedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Stored in Firestore `admin_audit_logs/{logId}`.
 * Immutable audit record for every admin login, re-auth, lockout, payment approval, rejection, and activation.
 */
@Keep
@IgnoreExtraProperties
data class AdminAuditLogEntry(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    val severity: String = "INFO", // INFO, WARNING, CRITICAL
    val clientPlatform: String = "ANDROID",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/**
 * Pure, testable Admin Panel security state & rate-limiting controller.
 * - Never stores, logs, or displays passwords.
 * - Enforces max 5 failed verification attempts -> 5-minute cooldown lockout.
 * - Enforces configurable session expiration (default 15 minutes).
 * - Tracks MFA enrollment state from Firebase Auth multiFactor.
 */
data class AdminSecurityGateState(
    val failedAttempts: Int = 0,
    val lockedUntilMs: Long = 0L,
    val sessionVerifiedAtMs: Long = 0L,
    val sessionTimeoutMinutes: Int = 15,
    val mfaEnrolledCount: Int = 0,
    val suspiciousActivityFlagged: Boolean = false
) {
    fun isLockedOut(nowMs: Long = System.currentTimeMillis()): Boolean =
        lockedUntilMs > nowMs

    fun lockoutRemainingSeconds(nowMs: Long = System.currentTimeMillis()): Long =
        ((lockedUntilMs - nowMs).coerceAtLeast(0L) + 999L) / 1000L

    fun isSessionActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (sessionVerifiedAtMs <= 0L || isLockedOut(nowMs)) return false
        val ttlMs = sessionTimeoutMinutes.coerceIn(5, 60) * 60_000L
        return (nowMs - sessionVerifiedAtMs) in 0L..ttlMs
    }

    fun remainingSessionMinutes(nowMs: Long = System.currentTimeMillis()): Int {
        if (!isSessionActive(nowMs)) return 0
        val ttlMs = sessionTimeoutMinutes.coerceIn(5, 60) * 60_000L
        val leftMs = (ttlMs - (nowMs - sessionVerifiedAtMs)).coerceAtLeast(0L)
        return ((leftMs + 59_999L) / 60_000L).toInt()
    }

    fun hasMfaEnrolled(): Boolean = mfaEnrolledCount > 0

    fun recordFailedAttempt(nowMs: Long = System.currentTimeMillis()): AdminSecurityGateState {
        val nextFails = failedAttempts + 1
        val lockoutMs = when {
            nextFails >= MAX_FAILED_ATTEMPTS -> LOCKOUT_DURATION_MS * ((nextFails - MAX_FAILED_ATTEMPTS + 1).coerceAtMost(4))
            else -> 0L
        }
        return copy(
            failedAttempts = nextFails,
            lockedUntilMs = if (lockoutMs > 0L) nowMs + lockoutMs else lockedUntilMs,
            suspiciousActivityFlagged = nextFails >= SUSPICIOUS_THRESHOLD
        )
    }

    fun recordVerifiedUnlock(nowMs: Long = System.currentTimeMillis()): AdminSecurityGateState =
        copy(
            failedAttempts = 0,
            lockedUntilMs = 0L,
            sessionVerifiedAtMs = nowMs,
            suspiciousActivityFlagged = false
        )

    fun lockSession(): AdminSecurityGateState =
        copy(sessionVerifiedAtMs = 0L)

    companion object {
        const val MAX_FAILED_ATTEMPTS = 5
        const val SUSPICIOUS_THRESHOLD = 3
        const val LOCKOUT_DURATION_MS = 5 * 60_000L // 5 minutes base cooldown
    }
}
