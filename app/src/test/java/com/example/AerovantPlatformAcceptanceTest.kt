package com.example

import com.example.model.AahadSplashContent
import com.example.model.AdminDashboardSection
import com.example.model.AdminRole
import com.example.model.AdminSessionState
import com.example.model.AerovantThemeCatalog
import com.example.model.AerovantThemeCollection
import com.example.model.AiCapability
import com.example.model.AiProviderRegistry
import com.example.model.AppIconCatalog
import com.example.model.AppStartupPhase
import com.example.model.AppStartupState
import com.example.model.ComingSoonCatalog
import com.example.model.ComingSoonCategory
import com.example.model.DashboardCatalog
import com.example.model.DashboardToolCategory
import com.example.model.DailyMissionType
import com.example.model.ExtendedThemeEntitlementPolicy
import com.example.model.GuestSessionState
import com.example.model.IconStoreServiceType
import com.example.model.OfficialLaunchSchedule2027
import com.example.model.OwnerEntitlementPolicy
import com.example.model.PaymentValidation
import com.example.model.ReferenceImageLibrary
import com.example.model.ReferralRewardsPolicy
import com.example.model.SubscriptionTier
import com.example.model.ToolLifecycleStatus
import com.example.model.UserWallet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AerovantPlatformAcceptanceTest {

    @Test
    fun test108UniqueThemesAndAllMandatoryProCollections() {
        val themes = AerovantThemeCatalog.allThemes
        assertTrue("Theme catalog must contain at least 100 themes (found ${themes.size})", themes.size >= 108)
        assertEquals("Every theme ID must be unique", themes.size, themes.map { it.id }.toSet().size)

        // Verify all 10 flagship themes exist
        val flagship = AerovantThemeCatalog.themesInCollection(AerovantThemeCollection.FLAGSHIP)
        assertEquals(10, flagship.size)
        assertEquals("midnight_pro", flagship.first().id)
        assertFalse(flagship.first().isPremium)
        assertTrue(flagship.drop(1).all { it.isPremium })

        // Verify Funny Pro, Fashion Pro, Cricket Pro, Football Pro collections (8+ themes each)
        val requiredCollections = listOf(
            AerovantThemeCollection.FUNNY_PRO,
            AerovantThemeCollection.FASHION_PRO,
            AerovantThemeCollection.CRICKET_PRO,
            AerovantThemeCollection.FOOTBALL_PRO
        )
        requiredCollections.forEach { col ->
            val items = AerovantThemeCatalog.themesInCollection(col)
            assertTrue("${col.displayName} must contain at least 8 unique themes", items.size >= 8)
            val distinctPalettes = items.map { it.darkTokens.primary.value to it.darkTokens.accent.value }.toSet()
            assertEquals("${col.displayName} themes must have distinct palettes", items.size, distinctPalettes.size)
        }
    }

    @Test
    fun testThemeEntitlementsOneDayPlanAndUltraCustomStudio() {
        val nowMs = 2_000_000_000_000L
        val oneDayMs = 24L * 60L * 60L * 1000L
        val freeWallet = UserWallet(userId = "free_1", planId = SubscriptionTier.FREE.id)
        val funnyTheme = AerovantThemeCatalog.findById("funny_pro")

        assertTrue(ExtendedThemeEntitlementPolicy.isThemeUnlocked(AerovantThemeCatalog.defaultTheme, freeWallet, nowMs))
        assertFalse(ExtendedThemeEntitlementPolicy.isThemeUnlocked(funnyTheme, freeWallet, nowMs))
        assertFalse(ExtendedThemeEntitlementPolicy.hasUltraCustomStudioAccess(freeWallet, nowMs))

        // ₹9 One-Day Plan (24 hours non-recurring)
        assertEquals(9, SubscriptionTier.ONE_DAY.priceMonthlyInr)
        val oneDayActive = UserWallet(
            userId = "day_1",
            planId = SubscriptionTier.ONE_DAY.id,
            subscriptionExpiresAtMs = nowMs + oneDayMs
        )
        assertTrue(ExtendedThemeEntitlementPolicy.isThemeUnlocked(funnyTheme, oneDayActive, nowMs))
        assertFalse("One-Day plan must not unlock Ultra Custom Studio", ExtendedThemeEntitlementPolicy.hasUltraCustomStudioAccess(oneDayActive, nowMs))

        // Expired One-Day Plan automatically locks Pro themes again
        assertFalse(
            ExtendedThemeEntitlementPolicy.isThemeUnlocked(
                funnyTheme,
                oneDayActive,
                nowMs + oneDayMs + 1_000L
            )
        )

        // Ultra & Ultra Pro unlock Custom Theme Studio
        val ultraWallet = UserWallet(userId = "ultra_1", planId = SubscriptionTier.ULTRA.id)
        val ultraProWallet = UserWallet(userId = "ultra_pro_1", planId = SubscriptionTier.ULTRA_PRO.id)
        assertTrue(ExtendedThemeEntitlementPolicy.hasUltraCustomStudioAccess(ultraWallet, nowMs))
        assertTrue(ExtendedThemeEntitlementPolicy.hasUltraCustomStudioAccess(ultraProWallet, nowMs))

        // Rewarded ad single-theme unlock works without unlocking other Pro themes
        val rewardWallet = freeWallet.copy(unlockedThemeIds = listOf("cricket_pro"))
        assertTrue(ExtendedThemeEntitlementPolicy.isThemeUnlocked(AerovantThemeCatalog.findById("cricket_pro"), rewardWallet, nowMs))
        assertFalse(ExtendedThemeEntitlementPolicy.isThemeUnlocked(AerovantThemeCatalog.findById("football_pro"), rewardWallet, nowMs))
    }

    @Test
    fun test50OriginalIconsExactInrPricingAndReferenceLibrary() {
        val icons = AppIconCatalog.allIcons
        assertEquals("App Icon Store must have exactly 50 original icons", 50, icons.size)
        assertEquals(50, icons.map { it.id }.toSet().size)

        // Exact pricing: ₹9, ₹19, ₹29, ₹39, ₹49, and ₹50 for Icons 6–50
        assertEquals(9, icons[0].priceInr)
        assertEquals(19, icons[1].priceInr)
        assertEquals(29, icons[2].priceInr)
        assertEquals(39, icons[3].priceInr)
        assertEquals(49, icons[4].priceInr)
        for (idx in 5 until 50) {
            assertEquals("Icon #${idx + 1} must be ₹50", 50, icons[idx].priceInr)
        }

        // Icon 6: original copyright-safe Indian gaming crest (no copied trademarked IP)
        val icon6 = icons[5]
        assertEquals("icon_06", icon6.id)
        assertEquals("Bharat Valor Striker", icon6.name)
        assertFalse(icon6.name.contains("Free Fire", ignoreCase = true))

        // Custom Services exact INR pricing
        assertEquals(100, IconStoreServiceType.CUSTOM_ICON_DESIGN.priceInr)
        assertEquals(1000, IconStoreServiceType.CUSTOM_IMPORT_SERVICE.priceInr)
        assertTrue(IconStoreServiceType.CUSTOM_IMPORT_SERVICE.scopeDisclaimer.isNotBlank())

        // Reference Image Library covers all 108 themes + 50 icons = 158 copyright-safe records
        assertEquals(AerovantThemeCatalog.allThemes.size + 50, ReferenceImageLibrary.builtInRecords.size)
        assertTrue(ReferenceImageLibrary.builtInRecords.all { it.approvedForPublish && it.licenseStatus.startsWith("OWNER_ORIGINAL_") })
    }

    @Test
    fun test120ComingSoonTools2027LaunchScheduleAnd10AiProviders() {
        val comingSoon = ComingSoonCatalog.allTools
        assertEquals("Roadmap must list exactly 120 Coming Soon tools", 120, comingSoon.size)
        assertEquals(12, ComingSoonCategory.entries.size)
        ComingSoonCategory.entries.forEach { cat ->
            assertEquals("${cat.displayName} must have 10 tools", 10, ComingSoonCatalog.byCategory(cat).size)
        }
        assertTrue(
            "Every unbuilt roadmap tool must strictly stay COMING_SOON for 2027",
            comingSoon.all { it.status == ToolLifecycleStatus.COMING_SOON && it.plannedLaunchYear == 2027 }
        )

        // Official 2027 Launch Schedule rules
        assertEquals(2027, OfficialLaunchSchedule2027.OFFICIAL_LAUNCH_YEAR)
        assertEquals("2 December 2027", OfficialLaunchSchedule2027.OFFICIAL_PUBLIC_LAUNCH_DATE)
        assertEquals(7, OfficialLaunchSchedule2027.timeline.size)

        // 10 AI Providers & capability routing
        assertEquals(10, AiProviderRegistry.allProviders.size)
        AiCapability.entries.forEach { cap ->
            assertTrue("Capability $cap must have at least one provider adapter", AiProviderRegistry.selectCompatibleProviders(cap).isNotEmpty())
        }
    }

    @Test
    fun testUtrValidationGuestRestrictionsAndOwnerMasterRbac() {
        // UTR Validation
        assertTrue(PaymentValidation.isValidUtr("412345678901"))
        assertTrue(PaymentValidation.isValidUtr("UPI2027ABCD998811"))
        assertFalse(PaymentValidation.isValidUtr("12345"))
        assertFalse(PaymentValidation.isValidUtr("INVALID@UTR#123"))

        // Guest Mode restrictions
        val guest = GuestSessionState(isActive = true, sessionId = "GUEST-1")
        assertTrue(guest.isActive)
        assertTrue(GuestSessionState.GUEST_PERMITTED_TOOL_IDS.isNotEmpty())
        assertFalse(OwnerEntitlementPolicy.hasMasterOwnerAccess(null, hasOwnerClaim = false))

        // RBAC hierarchy & Owner Master dynamic entitlement (no client email comparison!)
        assertEquals(AdminRole.OWNER, OwnerEntitlementPolicy.resolveRole(null, hasOwnerClaim = true, claimRole = "owner"))
        assertTrue(AdminRole.OWNER.canManageRolesAndOwnerSettings())
        assertFalse(AdminRole.ADMIN.canManageRolesAndOwnerSettings())
        assertTrue(AdminRole.ADMIN.canApprovePayments())
        assertFalse(AdminRole.SUPPORT.canApprovePayments())
        assertTrue(AdminRole.SUPPORT.canAccessAdminPanel())
        assertFalse(AdminRole.USER.canAccessAdminPanel())
    }

    @Test
    fun testAahad07SplashContentAndForbiddenTerms() {
        // Exact required AAHAD 07 brand copy
        assertEquals("AAHAD 07", AahadSplashContent.COMPANY_NAME)
        assertEquals("Innovation Beyond Limits", AahadSplashContent.TAGLINE)
        assertEquals("COMING SOON", AahadSplashContent.COMING_SOON_BADGE)
        assertEquals("OFFICIAL LAUNCH DATE", AahadSplashContent.LAUNCH_DATE_LABEL)
        assertEquals("2 DECEMBER 2027", AahadSplashContent.DEFAULT_LAUNCH_DATE)
        assertEquals("Explore the Future of AI", AahadSplashContent.SHOWCASE_SUBTITLE)
        assertEquals("Preparing Your AI Experience...", AahadSplashContent.LOADING_TEXT)

        // All 15 exact planned tool categories must be present and honestly marked as planned showcase items
        val expectedTools = listOf(
            "AI Chat Assistant",
            "AI Image Generator",
            "AI Video Generator",
            "AI Music Studio",
            "AI Photo Editor",
            "YouTube SEO Tools",
            "AI Story & Script Writer",
            "Social Media Tools",
            "Business AI Tools",
            "Student Zone – 55+ Tools",
            "Productivity AI",
            "Developer AI",
            "AI Document & PDF Tools",
            "AI Research Assistant",
            "AI Presentation Builder"
        )
        assertEquals(15, AahadSplashContent.showcaseTools.size)
        assertEquals(expectedTools, AahadSplashContent.showcaseTools.map { it.title })
        assertTrue(
            "Every showcase tile must be marked as a planned feature",
            AahadSplashContent.showcaseTools.all { it.isPlannedShowcase }
        )

        // CRITICAL: Forbidden quality descriptor words must never appear on the splash screen
        val displayedStrings = AahadSplashContent.allDisplayedStrings()
        AahadSplashContent.FORBIDDEN_DISPLAY_TERMS.forEach { forbidden ->
            displayedStrings.forEach { text ->
                assertFalse(
                    "Forbidden term '$forbidden' must never appear in splash UI text: '$text'",
                    text.contains(forbidden, ignoreCase = true)
                )
            }
        }

        // Initial startup state starts in INITIALIZING with non-empty status
        val initial = AppStartupState()
        assertEquals(AppStartupPhase.INITIALIZING, initial.phase)
        assertEquals("Preparing Your AI Experience...", initial.statusText)
    }

    @Test
    fun testDashboard191AiToolsAcross4Categories() {
        val allTools = DashboardCatalog.all88Tools
        assertEquals("Main dashboard must feature exactly 191 AI tools", 191, allTools.size)
        assertEquals("All 191 dashboard tools must have unique IDs", 191, allTools.map { it.id }.toSet().size)

        val expectedCategories = listOf("Productivity", "Creator", "Business", "Studio")
        assertEquals(expectedCategories, DashboardToolCategory.entries.map { it.displayName })

        val productivity = DashboardCatalog.toolsForCategory(DashboardToolCategory.PRODUCTIVITY)
        val creator = DashboardCatalog.toolsForCategory(DashboardToolCategory.CREATOR)
        val business = DashboardCatalog.toolsForCategory(DashboardToolCategory.BUSINESS)
        val studio = DashboardCatalog.toolsForCategory(DashboardToolCategory.STUDIO)

        assertEquals(191, productivity.size + creator.size + business.size + studio.size)

        // Category + search filtering works accurately
        assertTrue(DashboardCatalog.searchTools("YouTube", DashboardToolCategory.CREATOR).isNotEmpty())
        assertTrue(DashboardCatalog.searchTools("Cinematography", DashboardToolCategory.STUDIO).isNotEmpty())
        assertTrue(DashboardCatalog.searchTools("Market Trend", DashboardToolCategory.BUSINESS).isNotEmpty())
        assertTrue(DashboardCatalog.searchTools("Code", DashboardToolCategory.PRODUCTIVITY).isNotEmpty())
    }

    @Test
    fun testAahad07Integrated20SectionAdminPanelAndSecurity() {
        val sections = AdminDashboardSection.all20Sections
        assertEquals("Integrated Admin Panel must include all 21 required sections (including Icon Purchase Requests)", 21, sections.size)
        assertEquals((1..21).toList(), sections.map { it.number })
        assertEquals("Dashboard Overview", sections.first().title)
        assertEquals("App Settings", sections.last().title)
        assertTrue(sections.any { it == AdminDashboardSection.ICON_PURCHASE_REQUESTS })

        // RBAC checks: normal USER has zero access to any admin section
        assertTrue("Normal USER must never access any admin section", sections.none { it.isAccessibleBy(AdminRole.USER) })

        // Verified OWNER has full access to all 21 sections
        assertTrue("Verified OWNER must access all 21 sections", sections.all { it.isAccessibleBy(AdminRole.OWNER) })

        // Ordinary ADMIN cannot access Owner-exclusive sections (AI Providers, Launch Date, App Settings)
        assertFalse(AdminDashboardSection.AI_PROVIDERS.isAccessibleBy(AdminRole.ADMIN))
        assertFalse(AdminDashboardSection.LAUNCH_DATE.isAccessibleBy(AdminRole.ADMIN))
        assertFalse(AdminDashboardSection.APP_SETTINGS.isAccessibleBy(AdminRole.ADMIN))
        assertTrue(AdminDashboardSection.PAYMENT_VERIFICATION.isAccessibleBy(AdminRole.ADMIN))
        assertTrue(AdminDashboardSection.ICON_PURCHASE_REQUESTS.isAccessibleBy(AdminRole.ADMIN))

        // Admin session re-authentication window logic
        val now = 1_700_000_000_000L
        val freshSession = AdminSessionState(actorUid = "owner_1", role = AdminRole.OWNER, lastVerifiedAtMs = now - 60_000L, sessionTimeoutMinutes = 15)
        assertTrue(freshSession.isElevatedWindowValid(now))
        assertEquals(14, freshSession.remainingMinutes(now))

        val expiredSession = freshSession.copy(lastVerifiedAtMs = now - 20 * 60_000L)
        assertFalse(expiredSession.isElevatedWindowValid(now))
        assertEquals(0, expiredSession.remainingMinutes(now))

        val normalUserSession = AdminSessionState(actorUid = "user_1", role = AdminRole.USER, lastVerifiedAtMs = now)
        assertFalse(normalUserSession.isElevatedWindowValid(now))
    }

    @Test
    fun testAahad07AdminControlCenterAccessScreenAndRoleGating() {
        val modules = com.example.ui.screens.AdminControlCenterCatalog.modules
        assertEquals("Admin Control Center must expose all 15 core dashboard modules", 15, modules.size)

        val expectedTitles = listOf(
            "Users & Approvals",
            "Payments",
            "Plans & Subscriptions",
            "Credits",
            "AI Tools",
            "Coming Soon Tools",
            "Student Zone",
            "Icon Purchase Requests",
            "Themes & Icons",
            "API Providers",
            "Analytics",
            "Notifications",
            "Launch Date",
            "Admin Settings",
            "Security & Audit Logs"
        )
        assertEquals(expectedTitles, modules.map { it.title })

        // Role badge labels match required OWNER / ADMIN designations
        assertEquals("OWNER", com.example.ui.screens.AdminControlCenterCatalog.roleBadgeLabel(AdminRole.OWNER))
        assertEquals("ADMIN", com.example.ui.screens.AdminControlCenterCatalog.roleBadgeLabel(AdminRole.ADMIN))
        assertEquals("UNAUTHORIZED", com.example.ui.screens.AdminControlCenterCatalog.roleBadgeLabel(AdminRole.USER))

        // Normal USER is denied every single module even if manually reaching the screen
        assertTrue("Normal USER must have zero accessible modules", modules.none { it.isAccessibleBy(AdminRole.USER) })

        // Verified OWNER has full access to all 15 modules
        assertTrue("Verified OWNER must have full access to all 15 modules", modules.all { it.isAccessibleBy(AdminRole.OWNER) })

        // Authorized ADMIN gets assigned admin modules (12) while Owner-exclusive modules (3) stay locked
        val adminUnlocked = modules.filter { it.isAccessibleBy(AdminRole.ADMIN) }
        val adminLocked = modules.filterNot { it.isAccessibleBy(AdminRole.ADMIN) }
        assertEquals(12, adminUnlocked.size)
        assertEquals(listOf("API Providers", "Launch Date", "Admin Settings"), adminLocked.map { it.title })
    }

    @Test
    fun testReferralRewardsAndDailyMissionsPolicy() {
        // Deterministic AERO-XXXXXX code generation & format validation
        val codeA = ReferralRewardsPolicy.generatePersonalCode("uid_creator_101")
        val codeA2 = ReferralRewardsPolicy.generatePersonalCode("uid_creator_101")
        val codeB = ReferralRewardsPolicy.generatePersonalCode("uid_creator_202")
        assertEquals(codeA, codeA2)
        assertTrue(codeA != codeB)
        assertTrue(ReferralRewardsPolicy.isValidCodeFormat(codeA))
        assertTrue(ReferralRewardsPolicy.isValidCodeFormat("  ${codeA.lowercase()}  "))
        assertFalse(ReferralRewardsPolicy.isValidCodeFormat("INVALID-123"))
        assertFalse(ReferralRewardsPolicy.isValidCodeFormat("AERO-000OOO")) // ambiguous 0/O excluded

        val today = "2027-12-02"
        val freeWallet = UserWallet(
            userId = "u_free",
            planId = SubscriptionTier.FREE.id,
            lastCheckInDate = today,
            dailyMissionDate = today,
            dailyToolsRunCount = 3L,
            dailyStudentToolsRunCount = 1L,
            dailyInviteShared = true,
            claimedMissionIdsToday = listOf(DailyMissionType.DAILY_CHECK_IN.id)
        )
        val freeSummary = ReferralRewardsPolicy.evaluateDailyMissions(freeWallet, todayDate = today)
        assertFalse(freeSummary.isVipUnlimitedTier)
        assertEquals(1, freeSummary.multiplier)
        assertEquals(5, freeSummary.completedCount)
        assertEquals(1, freeSummary.claimedCount)
        assertEquals(4, freeSummary.readyToClaimCount)
        assertEquals(90, freeSummary.totalDailyCredits) // 10 + 15 + 30 + 20 + 15
        assertEquals(80, freeSummary.claimableCredits) // 90 - 10 already claimed

        // Pro & Owner Master receive 2x VIP Boost & Unlimited Tier badge
        val ownerWallet = freeWallet.copy(isOwner = true, claimedMissionIdsToday = emptyList())
        val ownerSummary = ReferralRewardsPolicy.evaluateDailyMissions(ownerWallet, todayDate = today)
        assertTrue(ownerSummary.isVipUnlimitedTier)
        assertEquals(2, ownerSummary.multiplier)
        assertEquals(180, ownerSummary.totalDailyCredits)
        assertEquals(5, ownerSummary.readyToClaimCount)

        // New day resets daily activity counters cleanly
        val nextDaySummary = ReferralRewardsPolicy.evaluateDailyMissions(freeWallet, todayDate = "2027-12-03")
        assertEquals(0, nextDaySummary.completedCount)
        assertEquals(0, nextDaySummary.claimedCount)

        // 4 Referral milestones defined in ascending order
        assertEquals(listOf(1, 3, 5, 10), ReferralRewardsPolicy.milestones.map { it.requiredReferrals })
        assertTrue(ReferralRewardsPolicy.buildShareMessage(codeA).contains(codeA))
    }
}
