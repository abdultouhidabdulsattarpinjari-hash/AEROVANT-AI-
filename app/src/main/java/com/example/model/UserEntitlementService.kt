package com.example.model

enum class SubscriptionAccessLevel {
    ALL_PLANS,
    ACTIVE_PAID_PLAN,
    FREE_TIER,
    BLOCKED
}

enum class ThemeAccessLevel {
    ALL_CURRENT_AND_FUTURE_THEMES,
    ALL_THEMES_AND_STUDIO,
    STANDARD_PREMIUM_THEMES,
    FREE_AND_UNLOCKED_THEMES,
    BLOCKED
}

enum class IconAccessLevel {
    ALL_CURRENT_AND_FUTURE_ICONS,
    OWNED_ICONS,
    BLOCKED
}

enum class PremiumAccessLevel {
    ALL_CURRENT_AND_FUTURE_FEATURES,
    PAID_PLAN_FEATURES,
    FREE_FEATURES,
    BLOCKED
}

enum class CreditLimitMode {
    UNRESTRICTED_OWNER_ACCESS,
    CREDITS_BALANCE,
    BLOCKED
}

/**
 * Authoritative client-side projection of backend-enforced user entitlements.
 * Security invariant: Never compares hardcoded email addresses; relies solely on
 * verified Firebase Auth custom claims, server-protected `/owners/{uid}` binding,
 * and server-protected `/users/{uid}` documents.
 */
data class UserEntitlementSnapshot(
    val accountStatus: AccountApprovalStatus = AccountApprovalStatus.PENDING,
    val role: AdminRole = AdminRole.USER,
    val isVerifiedOwner: Boolean = false,
    val subscriptionAccess: SubscriptionAccessLevel = SubscriptionAccessLevel.BLOCKED,
    val themeAccess: ThemeAccessLevel = ThemeAccessLevel.BLOCKED,
    val iconAccess: IconAccessLevel = IconAccessLevel.BLOCKED,
    val premiumAccess: PremiumAccessLevel = PremiumAccessLevel.BLOCKED,
    val creditLimit: CreditLimitMode = CreditLimitMode.BLOCKED,
    val paymentRequired: Boolean = true,
    val approvalRequired: Boolean = true,
    val canAccessProtectedFeatures: Boolean = false,
    val canAccessAdminPanel: Boolean = false,
    val hasCustomImportAccess: Boolean = false,
    val cannotBeModifiedByNormalAdmin: Boolean = false,
    val statusReason: String = ""
)

object UserEntitlementService {

    /**
     * Resolves complete entitlement & approval access from verified server state.
     *
     * Rules:
     * 1. Verified OWNER always receives permanent APPROVED status, ALL_PLANS,
     *    ALL_CURRENT_AND_FUTURE_THEMES, ALL_CURRENT_AND_FUTURE_ICONS,
     *    ALL_CURRENT_AND_FUTURE_FEATURES, UNRESTRICTED_OWNER_ACCESS,
     *    paymentRequired = false, approvalRequired = false, and full Admin Panel control.
     * 2. Non-Owner users MUST have an explicit server `accountStatus == APPROVED`.
     *    Missing, PENDING, REJECTED, SUSPENDED, or MORE_INFORMATION_REQUIRED statuses
     *    remain completely blocked from all protected features.
     */
    fun resolve(
        wallet: UserWallet?,
        hasOwnerClaim: Boolean = false,
        claimRole: String? = null,
        ownerRegistryVerified: Boolean = false,
        nowMs: Long = System.currentTimeMillis()
    ): UserEntitlementSnapshot {
        val verifiedOwner = ownerRegistryVerified ||
            hasOwnerClaim ||
            claimRole.equals("owner", ignoreCase = true) ||
            wallet?.isOwner == true ||
            wallet?.role.equals("owner", ignoreCase = true)

        if (verifiedOwner) {
            return UserEntitlementSnapshot(
                accountStatus = AccountApprovalStatus.APPROVED,
                role = AdminRole.OWNER,
                isVerifiedOwner = true,
                subscriptionAccess = SubscriptionAccessLevel.ALL_PLANS,
                themeAccess = ThemeAccessLevel.ALL_CURRENT_AND_FUTURE_THEMES,
                iconAccess = IconAccessLevel.ALL_CURRENT_AND_FUTURE_ICONS,
                premiumAccess = PremiumAccessLevel.ALL_CURRENT_AND_FUTURE_FEATURES,
                creditLimit = CreditLimitMode.UNRESTRICTED_OWNER_ACCESS,
                paymentRequired = false,
                approvalRequired = false,
                canAccessProtectedFeatures = true,
                canAccessAdminPanel = true,
                hasCustomImportAccess = true,
                cannotBeModifiedByNormalAdmin = true,
                statusReason = ""
            )
        }

        if (wallet == null) {
            return UserEntitlementSnapshot(
                accountStatus = AccountApprovalStatus.PENDING,
                role = AdminRole.USER,
                isVerifiedOwner = false,
                subscriptionAccess = SubscriptionAccessLevel.BLOCKED,
                themeAccess = ThemeAccessLevel.BLOCKED,
                iconAccess = IconAccessLevel.BLOCKED,
                premiumAccess = PremiumAccessLevel.BLOCKED,
                creditLimit = CreditLimitMode.BLOCKED,
                paymentRequired = true,
                approvalRequired = true,
                canAccessProtectedFeatures = false,
                canAccessAdminPanel = false,
                hasCustomImportAccess = false,
                cannotBeModifiedByNormalAdmin = false,
                statusReason = ""
            )
        }

        val status = AccountApprovalStatus.fromId(wallet.accountStatus)
        if (status != AccountApprovalStatus.APPROVED) {
            return UserEntitlementSnapshot(
                accountStatus = status,
                role = AdminRole.USER,
                isVerifiedOwner = false,
                subscriptionAccess = SubscriptionAccessLevel.BLOCKED,
                themeAccess = ThemeAccessLevel.BLOCKED,
                iconAccess = IconAccessLevel.BLOCKED,
                premiumAccess = PremiumAccessLevel.BLOCKED,
                creditLimit = CreditLimitMode.BLOCKED,
                paymentRequired = true,
                approvalRequired = true,
                canAccessProtectedFeatures = false,
                canAccessAdminPanel = false,
                hasCustomImportAccess = false,
                cannotBeModifiedByNormalAdmin = false,
                statusReason = wallet.accountStatusReason
            )
        }

        val role = OwnerEntitlementPolicy.resolveRole(
            wallet = wallet,
            hasOwnerClaim = false,
            claimRole = claimRole
        )
        val tier = SubscriptionTier.fromId(wallet.planId)
        val expired = wallet.subscriptionExpiresAtMs > 0L && wallet.subscriptionExpiresAtMs <= nowMs
        val hasActivePaidPlan = tier.isPro && !expired
        val hasUltra = (tier == SubscriptionTier.ULTRA || tier == SubscriptionTier.ULTRA_PRO) && !expired

        return UserEntitlementSnapshot(
            accountStatus = AccountApprovalStatus.APPROVED,
            role = role,
            isVerifiedOwner = false,
            subscriptionAccess = if (hasActivePaidPlan) SubscriptionAccessLevel.ACTIVE_PAID_PLAN else SubscriptionAccessLevel.FREE_TIER,
            themeAccess = when {
                hasUltra -> ThemeAccessLevel.ALL_THEMES_AND_STUDIO
                hasActivePaidPlan -> ThemeAccessLevel.STANDARD_PREMIUM_THEMES
                else -> ThemeAccessLevel.FREE_AND_UNLOCKED_THEMES
            },
            iconAccess = IconAccessLevel.OWNED_ICONS,
            premiumAccess = if (hasActivePaidPlan) PremiumAccessLevel.PAID_PLAN_FEATURES else PremiumAccessLevel.FREE_FEATURES,
            creditLimit = CreditLimitMode.CREDITS_BALANCE,
            paymentRequired = !hasActivePaidPlan,
            approvalRequired = false,
            canAccessProtectedFeatures = true,
            canAccessAdminPanel = role.canAccessAdminPanel(),
            hasCustomImportAccess = wallet.hasCustomImportAccess,
            cannotBeModifiedByNormalAdmin = false,
            statusReason = ""
        )
    }

    /**
     * Dynamic plan check: Owner automatically unlocks every current and future plan ID.
     */
    fun isPlanUnlocked(
        planId: String,
        snapshot: UserEntitlementSnapshot,
        wallet: UserWallet?,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!snapshot.canAccessProtectedFeatures) return false
        if (snapshot.isVerifiedOwner || snapshot.subscriptionAccess == SubscriptionAccessLevel.ALL_PLANS) {
            return true
        }
        val activePlan = wallet?.planId.orEmpty()
        val expired = (wallet?.subscriptionExpiresAtMs ?: 0L) > 0L && (wallet?.subscriptionExpiresAtMs ?: 0L) <= nowMs
        if (expired) return planId.equals(SubscriptionTier.FREE.id, ignoreCase = true)
        return activePlan.equals(planId, ignoreCase = true)
    }

    /**
     * Dynamic theme check: Owner automatically unlocks every current and future theme ID (including future custom themes).
     */
    fun isThemeUnlocked(
        themeId: String,
        isCustomTheme: Boolean,
        snapshot: UserEntitlementSnapshot,
        wallet: UserWallet?
    ): Boolean {
        if (!snapshot.canAccessProtectedFeatures) return false
        if (snapshot.isVerifiedOwner || snapshot.themeAccess == ThemeAccessLevel.ALL_CURRENT_AND_FUTURE_THEMES) {
            return true
        }
        if (themeId.equals("midnight_pro", ignoreCase = true)) return true
        if (isCustomTheme) {
            return snapshot.themeAccess == ThemeAccessLevel.ALL_THEMES_AND_STUDIO
        }
        if (snapshot.themeAccess == ThemeAccessLevel.ALL_THEMES_AND_STUDIO ||
            snapshot.themeAccess == ThemeAccessLevel.STANDARD_PREMIUM_THEMES
        ) {
            return true
        }
        return wallet?.unlockedThemeIds?.any { it.equals(themeId, ignoreCase = true) } == true
    }

    /**
     * Dynamic icon check: Owner automatically unlocks every current and future icon ID.
     */
    fun isIconUnlocked(
        iconId: String,
        snapshot: UserEntitlementSnapshot,
        wallet: UserWallet?
    ): Boolean {
        if (!snapshot.canAccessProtectedFeatures) return false
        if (snapshot.isVerifiedOwner || snapshot.iconAccess == IconAccessLevel.ALL_CURRENT_AND_FUTURE_ICONS) {
            return true
        }
        return wallet?.ownedIconIds?.any { it.equals(iconId, ignoreCase = true) } == true
    }

    /**
     * Dynamic feature check: Owner automatically unlocks every current and future premium feature.
     */
    fun isFeatureUnlocked(
        @Suppress("UNUSED_PARAMETER") featureKey: String,
        snapshot: UserEntitlementSnapshot
    ): Boolean {
        if (!snapshot.canAccessProtectedFeatures) return false
        return snapshot.isVerifiedOwner ||
            snapshot.premiumAccess == PremiumAccessLevel.ALL_CURRENT_AND_FUTURE_FEATURES ||
            snapshot.premiumAccess == PremiumAccessLevel.PAID_PLAN_FEATURES
    }

    /**
     * Fail-closed guard for AI Chat, AI Tools, Student Zone, and Video Studio ViewModels.
     */
    fun canRunProtectedAi(wallet: UserWallet?, isVerifiedOwner: Boolean = false): Boolean {
        if (isVerifiedOwner) return true
        if (wallet == null) return false
        if (wallet.isOwner || wallet.role.equals("owner", ignoreCase = true)) return true
        return AccountApprovalStatus.fromId(wallet.accountStatus) == AccountApprovalStatus.APPROVED
    }
}
