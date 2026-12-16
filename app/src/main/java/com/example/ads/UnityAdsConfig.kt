package com.example.ads

/**
 * Unity Ads Configuration for Aerovant AI.
 * Game ID and Placement IDs from the user's Unity Cloud Monetization dashboard.
 */
object UnityAdsConfig {
    const val GAME_ID: String = "800527232"
    const val BANNER_PLACEMENT_ID: String = "BP_Banner_Android"
    const val INTERSTITIAL_PLACEMENT_ID: String = "BP_Interstitial_Android"
    const val REWARDED_PLACEMENT_ID: String = "BP_Rewarded_Android"
    const val ORGANIZATION_CORE_ID: String = "13470015181789"

    // Configured for live production dashboard ads; testMode fallback available
    var isTestMode: Boolean = false

    /**
     * Unity placements prefixed with "BP_" (Bidding Placement) are Header Bidding units
     * that require mediation-supplied adMarkup + objectId in UnityAdsLoadOptions.
     * Calling standalone UnityAds.load() without bid markup fails with:
     * "Header bidding load invocation failed: adMarkup is missing; objectId is missing".
     */
    fun isHeaderBiddingPlacement(placementId: String): Boolean {
        return placementId.startsWith("BP_", ignoreCase = true)
    }

    fun supportsDirectLoad(
        placementId: String,
        adMarkup: String? = null,
        objectId: String? = null
    ): Boolean {
        if (!isHeaderBiddingPlacement(placementId)) return true
        return !adMarkup.isNullOrBlank() && !objectId.isNullOrBlank()
    }
}
