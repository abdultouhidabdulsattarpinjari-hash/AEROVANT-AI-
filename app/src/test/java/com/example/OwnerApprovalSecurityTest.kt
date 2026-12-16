package com.example

import com.example.model.AccountApprovalStatus
import com.example.model.AdminRole
import com.example.model.AerovantThemeCatalog
import com.example.model.CreditLimitMode
import com.example.model.IconAccessLevel
import com.example.model.OwnerEntitlementPolicy
import com.example.model.PremiumAccessLevel
import com.example.model.SubscriptionAccessLevel
import com.example.model.SubscriptionTier
import com.example.model.ThemeAccessLevel
import com.example.model.UserEntitlementService
import com.example.model.UserWallet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Security & Entitlement Acceptance Tests for:
 *  - Strict User Approval System (PENDING, APPROVED, REJECTED, SUSPENDED, MORE_INFORMATION_REQUIRED)
 *  - Permanent Owner Account Master Entitlements (all current & future plans, themes, icons, features)
 *  - Client-side spoofing & privilege-escalation resistance
 *
 * Covers Android client-layer enforcement corresponding to Mandatory Test Cases 1–13.
 */
class OwnerApprovalSecurityTest {

    @Test
    fun case01_newGoogleUserDefaultsToPendingAndIsBlockedFromAllProtectedFeatures() {
        val newGoogleUser = UserWallet(
            userId = "google_user_101",
            email = "newgoogle@example.com",
            displayName = "New Google User",
            loginMethod = "Google"
        )
        assertEquals(AccountApprovalStatus.PENDING.id, newGoogleUser.accountStatus)

        val entitlement = UserEntitlementService.resolve(
            wallet = newGoogleUser,
            hasOwnerClaim = false,
            ownerRegistryVerified = false
        )
        assertEquals(AccountApprovalStatus.PENDING, entitlement.accountStatus)
        assertFalse(entitlement.canAccessProtectedFeatures)
        assertFalse(entitlement.canAccessAdminPanel)
        assertFalse(UserEntitlementService.canRunProtectedAi(newGoogleUser, isVerifiedOwner = false))
        assertFalse(UserEntitlementService.isFeatureUnlocked("ai_chat", entitlement))
        assertFalse(UserEntitlementService.isFeatureUnlocked("video_studio", entitlement))
        assertFalse(UserEntitlementService.isThemeUnlocked("midnight_pro", false, entitlement, newGoogleUser))
        assertFalse(UserEntitlementService.isIconUnlocked("icon_01", entitlement, newGoogleUser))
        assertFalse(UserEntitlementService.isPlanUnlocked(SubscriptionTier.PRO.id, entitlement, newGoogleUser))
    }

    @Test
    fun case02_newEmailUserDefaultsToPendingAndIsBlockedFromAllProtectedFeatures() {
        val newEmailUser = UserWallet(
            userId = "email_user_202",
            email = "newemail@example.com",
            displayName = "New Email User",
            loginMethod = "Email"
        )
        assertEquals(AccountApprovalStatus.PENDING.id, newEmailUser.accountStatus)

        val entitlement = UserEntitlementService.resolve(
            wallet = newEmailUser,
            hasOwnerClaim = false,
            ownerRegistryVerified = false
        )
        assertEquals(AccountApprovalStatus.PENDING, entitlement.accountStatus)
        assertFalse(entitlement.canAccessProtectedFeatures)
        assertFalse(UserEntitlementService.canRunProtectedAi(newEmailUser, isVerifiedOwner = false))
    }

    @Test
    fun case03And04_existingUnapprovedOrBlankStatusFailsClosedOnReopenAndRelogin() {
        val legacyBlankStatus = UserWallet(
            userId = "legacy_user_303",
            email = "legacy@example.com",
            accountStatus = ""
        )
        assertEquals(AccountApprovalStatus.PENDING, AccountApprovalStatus.fromId(legacyBlankStatus.accountStatus))
        assertEquals(AccountApprovalStatus.PENDING, AccountApprovalStatus.fromId("UNKNOWN_TAMPERED_VALUE"))

        val ent = UserEntitlementService.resolve(legacyBlankStatus, hasOwnerClaim = false)
        assertEquals(AccountApprovalStatus.PENDING, ent.accountStatus)
        assertFalse(ent.canAccessProtectedFeatures)
        assertFalse(UserEntitlementService.canRunProtectedAi(legacyBlankStatus, isVerifiedOwner = false))

        // Null wallet while session is re-initialized also fails closed
        val nullWalletEnt = UserEntitlementService.resolve(null, hasOwnerClaim = false)
        assertEquals(AccountApprovalStatus.PENDING, nullWalletEnt.accountStatus)
        assertFalse(nullWalletEnt.canAccessProtectedFeatures)
    }

    @Test
    fun case05_adminApprovedUserReceivesStandardProtectedAccess() {
        val approvedFree = UserWallet(
            userId = "approved_404",
            email = "approved@example.com",
            accountStatus = AccountApprovalStatus.APPROVED.id,
            planId = SubscriptionTier.FREE.id,
            creditsBalance = 50
        )
        val ent = UserEntitlementService.resolve(approvedFree, hasOwnerClaim = false)
        assertEquals(AccountApprovalStatus.APPROVED, ent.accountStatus)
        assertTrue(ent.canAccessProtectedFeatures)
        assertFalse(ent.canAccessAdminPanel)
        assertTrue(ent.paymentRequired)
        assertTrue(UserEntitlementService.canRunProtectedAi(approvedFree, isVerifiedOwner = false))
        assertTrue(UserEntitlementService.isThemeUnlocked(AerovantThemeCatalog.defaultTheme.id, false, ent, approvedFree))
        assertFalse(UserEntitlementService.isThemeUnlocked("funny_pro", false, ent, approvedFree))
        assertFalse(UserEntitlementService.isPlanUnlocked(SubscriptionTier.ULTRA_PRO.id, ent, approvedFree))
    }

    @Test
    fun case06And07_rejectedSuspendedAndMoreInfoUsersAreStrictlyBlocked() {
        val statuses = listOf(
            AccountApprovalStatus.REJECTED to "Registration rejected",
            AccountApprovalStatus.SUSPENDED to "Account suspended",
            AccountApprovalStatus.MORE_INFORMATION_REQUIRED to "Please submit verification"
        )
        statuses.forEach { (status, reason) ->
            val wallet = UserWallet(
                userId = "blocked_${status.id}",
                accountStatus = status.id,
                accountStatusReason = reason,
                planId = SubscriptionTier.ULTRA_PRO.id,
                role = AdminRole.ADMIN.id
            )
            val ent = UserEntitlementService.resolve(wallet, hasOwnerClaim = false, claimRole = "admin")
            assertEquals(status, ent.accountStatus)
            assertEquals(reason, ent.statusReason)
            assertFalse("$status user must be blocked from protected features", ent.canAccessProtectedFeatures)
            assertFalse("$status non-owner admin must lose Admin Panel access", ent.canAccessAdminPanel)
            assertFalse(UserEntitlementService.canRunProtectedAi(wallet, isVerifiedOwner = false))
        }
    }

    @Test
    fun case08_09_10_verifiedOwnerAutoApprovedWithAllCurrentAndFuturePlansThemesIconsAndFeatures() {
        // Even if the stale wallet document still says PENDING & FREE, server-verified Owner is ALWAYS APPROVED + Master Unlocked
        val staleOwnerWallet = UserWallet(
            userId = "owner_uid_verified",
            planId = SubscriptionTier.FREE.id,
            accountStatus = AccountApprovalStatus.PENDING.id,
            isOwner = false,
            creditsBalance = 0
        )
        val ownerEnt = UserEntitlementService.resolve(
            wallet = staleOwnerWallet,
            hasOwnerClaim = true,
            claimRole = "owner",
            ownerRegistryVerified = true
        )

        // Case 8: Automatically APPROVED
        assertTrue(ownerEnt.isVerifiedOwner)
        assertEquals(AdminRole.OWNER, ownerEnt.role)
        assertEquals(AccountApprovalStatus.APPROVED, ownerEnt.accountStatus)
        assertFalse(ownerEnt.approvalRequired)
        assertFalse(ownerEnt.paymentRequired)
        assertTrue(ownerEnt.canAccessProtectedFeatures)
        assertTrue(ownerEnt.canAccessAdminPanel)
        assertTrue(ownerEnt.cannotBeModifiedByNormalAdmin)

        // Case 9: All current & future subscription plans and premium features
        assertEquals(SubscriptionAccessLevel.ALL_PLANS, ownerEnt.subscriptionAccess)
        assertEquals(PremiumAccessLevel.ALL_CURRENT_AND_FUTURE_FEATURES, ownerEnt.premiumAccess)
        assertEquals(CreditLimitMode.UNRESTRICTED_OWNER_ACCESS, ownerEnt.creditLimit)
        SubscriptionTier.entries.forEach { tier ->
            assertTrue("Owner must unlock ${tier.id}", UserEntitlementService.isPlanUnlocked(tier.id, ownerEnt, staleOwnerWallet))
        }
        assertTrue(UserEntitlementService.isPlanUnlocked("future_2029_enterprise_max", ownerEnt, staleOwnerWallet))
        assertTrue(UserEntitlementService.isFeatureUnlocked("future_2029_holo_studio", ownerEnt))
        assertTrue(UserEntitlementService.canRunProtectedAi(staleOwnerWallet, isVerifiedOwner = true))

        // Case 10: Automatically unlocks ALL current AND future themes & icons without needing hardcoded lists
        assertEquals(ThemeAccessLevel.ALL_CURRENT_AND_FUTURE_THEMES, ownerEnt.themeAccess)
        assertEquals(IconAccessLevel.ALL_CURRENT_AND_FUTURE_ICONS, ownerEnt.iconAccess)
        assertTrue(UserEntitlementService.isThemeUnlocked("future_2028_quantum_obsidian_theme", false, ownerEnt, staleOwnerWallet))
        assertTrue(UserEntitlementService.isThemeUnlocked("custom_anything_2030", true, ownerEnt, staleOwnerWallet))
        assertTrue(UserEntitlementService.isIconUnlocked("icon_future_999", ownerEnt, staleOwnerWallet))
    }

    @Test
    fun case11And12_normalUserCannotSpoofOwnerRoleAndNormalAdminCannotManageOwnerPrivileges() {
        // Case 11: Normal user with PENDING status cannot get Owner or Admin access
        val normalWallet = UserWallet(
            userId = "normal_999",
            role = AdminRole.USER.id,
            isOwner = false,
            accountStatus = AccountApprovalStatus.PENDING.id
        )
        assertEquals(AdminRole.USER, OwnerEntitlementPolicy.resolveRole(normalWallet, hasOwnerClaim = false))
        assertFalse(OwnerEntitlementPolicy.hasMasterOwnerAccess(normalWallet, hasOwnerClaim = false))

        // Case 12: Normal ADMIN can never hold Owner-only privileges
        val adminWallet = UserWallet(
            userId = "admin_888",
            role = AdminRole.ADMIN.id,
            isOwner = false,
            accountStatus = AccountApprovalStatus.APPROVED.id
        )
        val resolvedAdminRole = OwnerEntitlementPolicy.resolveRole(adminWallet, hasOwnerClaim = false, claimRole = "admin")
        assertEquals(AdminRole.ADMIN, resolvedAdminRole)
        assertFalse("Normal ADMIN must never manage Owner privileges or assign staff roles", resolvedAdminRole.canManageRolesAndOwnerSettings())
        assertTrue("Verified OWNER can manage roles", AdminRole.OWNER.canManageRolesAndOwnerSettings())
    }
}
