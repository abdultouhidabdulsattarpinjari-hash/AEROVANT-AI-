package com.example.ads

enum class AdFormat(
    val id: String,
    val displayName: String,
    val shortBadge: String,
    val description: String
) {
    APP_OPEN(
        id = "app_open",
        displayName = "App Open",
        shortBadge = "Launch",
        description = "Preloaded launch & resume full-screen test ad."
    ),
    BANNER(
        id = "banner",
        displayName = "Adaptive Banner",
        shortBadge = "Live Strip",
        description = "Real-time anchored adaptive banner & fixed 320x50 slot."
    ),
    INTERSTITIAL(
        id = "interstitial",
        displayName = "Interstitial",
        shortBadge = "Full Screen",
        description = "Instant full-screen transition test ad with auto-reload."
    ),
    REWARDED(
        id = "rewarded",
        displayName = "Rewarded Video",
        shortBadge = "+Extra Benefit",
        description = "Watch to earn +15 Credits or +3 Watermark-Free HD Passes."
    ),
    REWARDED_INTERSTITIAL(
        id = "rewarded_interstitial",
        displayName = "Rewarded Interstitial",
        shortBadge = "Mega Boost",
        description = "High-yield reward ad granting +25 Mega Credits or +2 Free Runs."
    ),
    NATIVE_ADVANCED(
        id = "native_advanced",
        displayName = "Native Advanced",
        shortBadge = "In-Feed",
        description = "Custom-styled Aerovant native card with live ad assets & CTA."
    )
}

data class AdSlotDescriptor(
    val format: AdFormat,
    val testUnitId: String,
    val secondaryTestUnitId: String? = null,
    val rewardSummary: String
)

object AdMobTestConfig {
    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"

    // Official Google AdMob Demo Test Ad Unit IDs (safe for testing, zero invalid traffic)
    const val TEST_APP_OPEN_UNIT_ID = "ca-app-pub-3940256099942544/9257395921"
    const val TEST_ADAPTIVE_BANNER_UNIT_ID = "ca-app-pub-3940256099942544/9214589741"
    const val TEST_FIXED_BANNER_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_INTERSTITIAL_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    const val TEST_REWARDED_INTERSTITIAL_UNIT_ID = "ca-app-pub-3940256099942544/5354046379"
    const val TEST_NATIVE_ADVANCED_UNIT_ID = "ca-app-pub-3940256099942544/2247696110"
    const val TEST_NATIVE_VIDEO_UNIT_ID = "ca-app-pub-3940256099942544/1044960115"

    val allSlots: List<AdSlotDescriptor> = listOf(
        AdSlotDescriptor(
            format = AdFormat.APP_OPEN,
            testUnitId = TEST_APP_OPEN_UNIT_ID,
            rewardSummary = "Instant cold-start & resume coverage"
        ),
        AdSlotDescriptor(
            format = AdFormat.BANNER,
            testUnitId = TEST_ADAPTIVE_BANNER_UNIT_ID,
            secondaryTestUnitId = TEST_FIXED_BANNER_UNIT_ID,
            rewardSummary = "Continuous real-time Studio strip"
        ),
        AdSlotDescriptor(
            format = AdFormat.INTERSTITIAL,
            testUnitId = TEST_INTERSTITIAL_UNIT_ID,
            rewardSummary = "Preloaded instant full-screen test ad"
        ),
        AdSlotDescriptor(
            format = AdFormat.REWARDED,
            testUnitId = TEST_REWARDED_UNIT_ID,
            rewardSummary = "+15 Credits or +3 Watermark-Free HD Passes"
        ),
        AdSlotDescriptor(
            format = AdFormat.REWARDED_INTERSTITIAL,
            testUnitId = TEST_REWARDED_INTERSTITIAL_UNIT_ID,
            rewardSummary = "+25 Mega Credits or +2 Free AI Tool Passes"
        ),
        AdSlotDescriptor(
            format = AdFormat.NATIVE_ADVANCED,
            testUnitId = TEST_NATIVE_ADVANCED_UNIT_ID,
            secondaryTestUnitId = TEST_NATIVE_VIDEO_UNIT_ID,
            rewardSummary = "Native card seamlessly integrated in Dashboard"
        )
    )
}
