package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AdminRole(val id: String, val label: String, val level: Int) {
    USER("user", "User", 0),
    CONTENT_MANAGER("content_manager", "Content Manager", 1),
    SUPPORT("support", "Support", 2),
    ADMIN("admin", "Admin", 3),
    OWNER("owner", "Owner Master", 4);

    fun canAccessAdminPanel(): Boolean = level >= CONTENT_MANAGER.level
    fun canApprovePayments(): Boolean = level >= ADMIN.level
    fun canManageUsers(): Boolean = level >= ADMIN.level
    fun canManageSupport(): Boolean = level >= SUPPORT.level
    fun canManageContent(): Boolean = level >= CONTENT_MANAGER.level
    fun canManageRolesAndOwnerSettings(): Boolean = this == OWNER

    companion object {
        fun fromId(id: String?): AdminRole =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: USER
    }
}

/**
 * Dynamic, future-proof Owner Master Access resolver.
 * Security rule: Never compares raw client-side email strings.
 * Relies ONLY on verified Firebase Auth custom claims + server-protected Firestore role/isOwner state.
 */
object OwnerEntitlementPolicy {
    fun resolveRole(wallet: UserWallet?, hasOwnerClaim: Boolean, claimRole: String? = null): AdminRole {
        if (hasOwnerClaim || claimRole.equals("owner", ignoreCase = true) || wallet?.isOwner == true || wallet?.role.equals("owner", ignoreCase = true)) {
            return AdminRole.OWNER
        }
        // Non-owner staff accounts must also have an explicitly APPROVED account status.
        if (wallet != null && AccountApprovalStatus.fromId(wallet.accountStatus) != AccountApprovalStatus.APPROVED) {
            return AdminRole.USER
        }
        val fromClaim = AdminRole.fromId(claimRole)
        val fromWallet = AdminRole.fromId(wallet?.role)
        val resolved = if (fromClaim.level >= fromWallet.level) fromClaim else fromWallet
        return if (resolved == AdminRole.OWNER) AdminRole.USER else resolved
    }

    /**
     * Permanent dynamic master entitlement check:
     * Returns true for ALL current and future plans, 108+ themes, custom studio,
     * 50+ icons, custom icon/import features, and future premium modules.
     */
    fun hasMasterOwnerAccess(wallet: UserWallet?, hasOwnerClaim: Boolean = false): Boolean {
        return hasOwnerClaim || wallet?.isOwner == true || wallet?.role.equals("owner", ignoreCase = true)
    }

    fun isIconUnlocked(
        iconId: String,
        wallet: UserWallet?,
        hasOwnerClaim: Boolean = false
    ): Boolean {
        if (hasMasterOwnerAccess(wallet, hasOwnerClaim)) return true
        return wallet?.ownedIconIds?.any { it.equals(iconId, ignoreCase = true) } == true
    }

    fun isCustomImportUnlocked(
        wallet: UserWallet?,
        hasCustomImportEntitlement: Boolean = false,
        hasOwnerClaim: Boolean = false
    ): Boolean {
        if (hasMasterOwnerAccess(wallet, hasOwnerClaim)) return true
        if (hasCustomImportEntitlement) return true
        return wallet?.hasCustomImportAccess == true
    }

    fun isFeatureUnlockedForOwner(wallet: UserWallet?, hasOwnerClaim: Boolean = false): Boolean =
        hasMasterOwnerAccess(wallet, hasOwnerClaim)
}

enum class PaymentProductType(val id: String, val label: String) {
    SUBSCRIPTION("subscription", "Subscription Plan"),
    THEME("theme", "Individual Theme"),
    APP_ICON("app_icon", "Premium App Icon"),
    CUSTOM_ICON("custom_icon", "Custom Icon Design"),
    CUSTOM_IMPORT("custom_import", "Custom Import Service");

    companion object {
        fun fromId(id: String?): PaymentProductType =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SUBSCRIPTION
    }
}

enum class PaymentRequestStatus(val id: String, val label: String) {
    PENDING("PENDING", "Pending Verification"),
    PROCESSING("PROCESSING", "Processing"),
    APPROVED("APPROVED", "Approved"),
    REJECTED("REJECTED", "Rejected"),
    MORE_INFO_REQUIRED("MORE_INFO_REQUIRED", "More Info Required"),
    REFUNDED("REFUNDED", "Refunded"),
    FAILED("FAILED", "Failed");

    companion object {
        fun fromId(id: String?): PaymentRequestStatus =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: PENDING
    }
}

data class CheckoutItemDraft(
    val productType: PaymentProductType,
    val productId: String,
    val productName: String,
    val planId: String = "",
    val amountInr: Int,
    val includedBenefits: List<String>,
    val policyDisclosure: String = "",
    val customMetadata: Map<String, String> = emptyMap()
)

@Keep
@IgnoreExtraProperties
data class PaymentRequest(
    @DocumentId val id: String = "",
    val paymentRequestId: String = "",
    val orderId: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val productType: String = PaymentProductType.SUBSCRIPTION.id,
    val productId: String = "",
    val productName: String = "",
    val planId: String = "",
    val amountInr: Int = 0,
    val paymentMethod: String = "UPI_MANUAL_VERIFICATION",
    val upiIdUsed: String = "",
    val utr: String = "",
    val paymentDateTime: String = "",
    val screenshotUri: String = "",
    val status: String = PaymentRequestStatus.PENDING.id,
    val rejectionReason: String = "",
    val moreInfoMessage: String = "",
    val approvedBy: String = "",
    val approvedAtMs: Long = 0L,
    val receiptNumber: String = "",
    val notes: String = "",
    @ServerTimestamp val submittedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentConfig(
    val upiId: String = "",
    val merchantDisplayName: String = "AEROVANT AI Tools",
    val upiInstructions: String = "Complete payment in your UPI app, then enter the exact 12-digit UTR / Reference ID below. Entitlement activates only after administrator verification.",
    val playBillingEnabled: Boolean = true,
    val manualUpiEnabled: Boolean = true,
    val refundHelpText: String = "Refunds & billing help: Contact support with your Order ID & Payment Request ID. Unverified or duplicate requests are automatically rejected.",
    val supportEmail: String = "support@aerovant.ai",
    val individualThemePriceInr: Int = 29,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class AccountApprovalStatus(val id: String, val label: String) {
    PENDING("PENDING", "Pending Approval"),
    APPROVED("APPROVED", "Approved"),
    REJECTED("REJECTED", "Rejected"),
    SUSPENDED("SUSPENDED", "Suspended"),
    MORE_INFORMATION_REQUIRED("MORE_INFORMATION_REQUIRED", "More Info Required");

    companion object {
        fun fromId(id: String?): AccountApprovalStatus =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class PlatformAdminConfig(
    val rewardedAdsPerTheme: Int = 10,
    val maxRewardedAdsPerDay: Int = 10,
    val rewardedAdsEnabled: Boolean = true,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "AEROVANT AI is undergoing scheduled maintenance. Please check back shortly.",
    val announcementBanner: String = "Official Google Play Public Launch Target: 2 December 2027 • All planned tools belong to the 2027 roadmap.",
    val minAppVersion: String = "1.0.0",
    val latestAppVersion: String = "2.0.0",
    val guestModeEnabled: Boolean = false,
    val customThemeStudioEnabled: Boolean = true,
    val iconStoreEnabled: Boolean = true,
    val requireNewUserApproval: Boolean = true,
    val officialLaunchYear: Int = 2027,
    val officialLaunchDate: String = "2 December 2027",
    val betaReleaseDate: String = "November 2027",
    val comingSoonAnnouncement: String = "120+ upcoming tools across 12 categories are planned for the 2027 roadmap. Target public Play Store launch: 2 December 2027 (subject to Google Play review).",
    val publicReleaseAnnouncement: String = "AEROVANT AI Tools — Official Public Launch Target: 2 December 2027.",
    val toolStatusOverrides: Map<String, String> = emptyMap(),
    val disabledCoreToolIds: List<String> = emptyList(),
    val disabledStudentToolIds: List<String> = emptyList(),
    val disabledSecurityToolIds: List<String> = emptyList(),
    val disabledThemeIds: List<String> = emptyList(),
    val disabledIconIds: List<String> = emptyList(),
    val disabledProviderIds: List<String> = emptyList(),
    val announcementActive: Boolean = true,
    val adminSessionTimeoutMinutes: Int = 15,
    val adPlacementsNote: String = "Test AdMob IDs active in development. No ads on tools, login, recovery, or payment flows.",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AccountDeletionRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val reason: String = "",
    val status: String = "PENDING", // PENDING, PROCESSING, COMPLETED, FAILED
    val retentionNote: String = "Personal profile, saved themes & eligible creations will be deleted/anonymized. Statutory payment/invoice records are retained anonymized as required by law.",
    val supportReference: String = "",
    val processedBy: String = "",
    @ServerTimestamp val requestedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ThemeRewardHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val themeId: String = "",
    val themeName: String = "",
    val adsCompleted: Int = 10,
    val rewardType: String = "REWARDED_AD_THEME_UNLOCK",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val subject: String = "",
    val message: String = "",
    val category: String = "BILLING", // BILLING, ACCOUNT_DELETION, BUG, REFUND
    val status: String = "OPEN", // OPEN, IN_PROGRESS, RESOLVED
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class GuestSessionState(
    val isActive: Boolean = false,
    val sessionId: String = "",
    val startedAtMs: Long = 0L,
    val favoriteToolIds: Set<String> = emptySet(),
    val previewedThemeId: String = "midnight_pro",
    val previewedIconId: String = "icon_01",
    val guestToolsUsedCount: Int = 0
) {
    companion object {
        const val MAX_GUEST_TOOL_USES = 3
        val GUEST_PERMITTED_TOOL_IDS: Set<String> = setOf(
            "chat_general",
            "writer_blog",
            "writer_email",
            "study_explainer",
            "code_explainer"
        )
    }
}

object PaymentValidation {
    private val UTR_REGEX = Regex("^[A-Za-z0-9]{10,30}$")
    private val UPI_ID_REGEX = Regex("^[a-zA-Z0-9._-]{2,64}@[a-zA-Z0-9]{2,32}$")

    fun normalizeUtr(raw: String): String = raw.trim().uppercase()

    fun isValidUtr(raw: String): Boolean {
        val cleaned = normalizeUtr(raw)
        return UTR_REGEX.matches(cleaned)
    }

    fun isValidUpiId(raw: String): Boolean = UPI_ID_REGEX.matches(raw.trim())

    fun generateOrderId(prefix: String = "AERO", nowMs: Long = System.currentTimeMillis()): String {
        val suffix = (nowMs % 1_000_000L).toString().padStart(6, '0')
        val rand = ((nowMs / 7L) % 9000L + 1000L).toString()
        return "${prefix}-${suffix}-${rand}"
    }
}

/**
 * Authoritative user-level entitlement record for Custom Import Studio.
 * Stored at: users/{uid}/entitlements/custom_import
 */
@Keep
@IgnoreExtraProperties
data class CustomImportEntitlement(
    @DocumentId val id: String = "custom_import",
    val active: Boolean = true,
    val productId: String = "custom_import",
    val productName: String = "Custom Import Service",
    val paymentStatus: String = "APPROVED",
    val orderId: String = "",
    val paymentRequestId: String = "",
    val amountInr: Int = 1000,
    val userId: String = "",
    val userEmail: String = "",
    val approvedBy: String = "",
    val activatedAtMs: Long = 0L,
    @ServerTimestamp val activatedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Custom imported emblem asset crafted, edited, and saved in the Custom Import Studio.
 * Persisted locally on device & synced to users/{uid}/custom_emblems/{emblemId}.
 */
@Keep
@IgnoreExtraProperties
data class CustomImportedEmblem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "Custom Emblem",
    val sourceUri: String = "",
    val localFilePath: String = "",
    val mimeType: String = "image/png",
    val format: String = "PNG",
    val width: Int = 512,
    val height: Int = 512,
    val sizeBytes: Long = 0L,
    val backgroundColorHex: Long = 0xFF070B19,
    val foregroundTintHex: Long = 0xFF38BDF8,
    val preserveTransparency: Boolean = true,
    val scaleFactor: Float = 1.0f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val previewBase64: String = "",
    val isActiveLauncherTarget: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
