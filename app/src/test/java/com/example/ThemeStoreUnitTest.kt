package com.example

import com.example.model.AerovantPremiumTheme
import com.example.model.AerovantThemeAppearanceMode
import com.example.model.SubscriptionTier
import com.example.model.ThemeEntitlementPolicy
import com.example.model.UserWallet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeStoreUnitTest {

    @Test
    fun allTenThemes_existWithDistinctPalettesAndCorrectFreePremiumSplit() {
        val themes = AerovantPremiumTheme.allThemes
        assertEquals(10, themes.size)

        // Unique IDs, display names, surface styles, and distinct background/primary visual palettes
        assertEquals(10, themes.map { it.id }.toSet().size)
        assertEquals(10, themes.map { it.displayName }.toSet().size)
        assertEquals(10, themes.map { it.surfaceStyle }.toSet().size)
        assertEquals(10, themes.map { it.darkTokens.background }.toSet().size)
        assertEquals(10, themes.map { it.darkTokens.primary }.toSet().size)

        // Exact 1 FREE theme (Midnight Pro) + 9 PREMIUM themes
        val freeThemes = themes.filter { !it.isPremium }
        val premiumThemes = themes.filter { it.isPremium }
        assertEquals(listOf(AerovantPremiumTheme.MIDNIGHT_PRO), freeThemes)
        assertEquals(9, premiumThemes.size)

        // Every theme supports both Dark and Light tokens with distinct background colors
        themes.forEach { theme ->
            val dark = theme.resolveTokens(AerovantThemeAppearanceMode.DARK)
            val light = theme.resolveTokens(AerovantThemeAppearanceMode.LIGHT)
            assertTrue(dark.isDark)
            assertFalse(light.isDark)
            assertNotEquals(dark.background, light.background)
            assertEquals(4, dark.swatches.size)
        }
    }

    @Test
    fun freePlan_unlocksOnlyMidnightPro_andLocksOtherNineThemes() {
        val freeWallet = UserWallet(
            userId = "free_user",
            planId = SubscriptionTier.FREE.id,
            selectedThemeId = AerovantPremiumTheme.MIDNIGHT_PRO.id
        )

        assertFalse(ThemeEntitlementPolicy.hasPremiumThemeAccess(freeWallet))
        assertEquals(1, ThemeEntitlementPolicy.unlockedThemeCount(freeWallet))
        assertTrue(ThemeEntitlementPolicy.isThemeUnlocked(AerovantPremiumTheme.MIDNIGHT_PRO, freeWallet))

        AerovantPremiumTheme.allThemes
            .filter { it.isPremium }
            .forEach { premiumTheme ->
                assertFalse(
                    "Free user must NOT unlock ${premiumTheme.displayName}",
                    ThemeEntitlementPolicy.isThemeUnlocked(premiumTheme, freeWallet)
                )
            }
    }

    @Test
    fun allSixPaidPlans_automaticallyUnlockAllTenThemes() {
        val paidTiers = listOf(
            SubscriptionTier.PRO_LITE,
            SubscriptionTier.PRO,
            SubscriptionTier.PRO_PLUS,
            SubscriptionTier.ULTRA,
            SubscriptionTier.ULTRA_PRO,
            SubscriptionTier.ADVANCED
        )
        assertEquals(6, paidTiers.size)

        val futureExpiry = 2_500_000_000_000L
        paidTiers.forEach { tier ->
            val paidWallet = UserWallet(
                userId = "paid_${tier.id}",
                planId = tier.id,
                subscriptionExpiresAtMs = futureExpiry
            )
            assertTrue("${tier.displayName} must grant premium access", ThemeEntitlementPolicy.hasPremiumThemeAccess(paidWallet, nowMs = 2_000_000_000_000L))
            assertEquals(10, ThemeEntitlementPolicy.unlockedThemeCount(paidWallet, nowMs = 2_000_000_000_000L))
            AerovantPremiumTheme.allThemes.forEach { theme ->
                assertTrue(
                    "${tier.displayName} must unlock ${theme.displayName}",
                    ThemeEntitlementPolicy.isThemeUnlocked(theme, paidWallet, nowMs = 2_000_000_000_000L)
                )
            }
        }
    }

    @Test
    fun subscriptionExpiry_fallsBackToMidnightPro_andPreservesSavedThemeForRenewal() {
        val nowMs = 2_000_000_000_000L
        val expiredWallet = UserWallet(
            userId = "expiring_user",
            planId = SubscriptionTier.PRO_PLUS.id,
            selectedThemeId = AerovantPremiumTheme.ROYAL_VIOLET.id,
            savedPremiumThemeId = AerovantPremiumTheme.ROYAL_VIOLET.id,
            themeRevertedOnExpiry = false,
            subscriptionExpiresAtMs = nowMs - 5_000L
        )

        // 1. Expiry triggers immediate fallback to Midnight Pro while preserving Royal Violet
        val expiredResolution = ThemeEntitlementPolicy.resolveThemeForWallet(expiredWallet, nowMs = nowMs)
        assertEquals(AerovantPremiumTheme.MIDNIGHT_PRO, expiredResolution.effectiveTheme)
        assertEquals(AerovantPremiumTheme.ROYAL_VIOLET, expiredResolution.savedPremiumTheme)
        assertTrue(expiredResolution.isSubscriptionExpired)
        assertTrue(expiredResolution.didFallbackToFree)
        assertFalse(expiredResolution.hasPremiumAccess)

        // 2. After valid subscription renewal, saved Royal Violet restores automatically
        val renewedWallet = expiredWallet.copy(
            selectedThemeId = AerovantPremiumTheme.MIDNIGHT_PRO.id,
            savedPremiumThemeId = AerovantPremiumTheme.ROYAL_VIOLET.id,
            themeRevertedOnExpiry = true,
            subscriptionExpiresAtMs = nowMs + 30L * 86_400_000L
        )
        val renewedResolution = ThemeEntitlementPolicy.resolveThemeForWallet(renewedWallet, nowMs = nowMs + 1_000L)
        assertEquals(AerovantPremiumTheme.ROYAL_VIOLET, renewedResolution.effectiveTheme)
        assertTrue(renewedResolution.hasPremiumAccess)
        assertTrue(renewedResolution.didRestorePremiumTheme)
        assertFalse(renewedResolution.didFallbackToFree)
    }

    @Test
    fun loggedOutNullWallet_alwaysDefaultsToMidnightProWithoutPremiumAccess() {
        val resolution = ThemeEntitlementPolicy.resolveThemeForWallet(null)
        assertEquals(AerovantPremiumTheme.MIDNIGHT_PRO, resolution.effectiveTheme)
        assertNull(resolution.savedPremiumTheme)
        assertFalse(resolution.hasPremiumAccess)
        assertEquals(1, ThemeEntitlementPolicy.unlockedThemeCount(null))
    }
}
