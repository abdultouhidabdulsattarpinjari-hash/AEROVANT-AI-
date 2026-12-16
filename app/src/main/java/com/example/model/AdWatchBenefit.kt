package com.example.model

enum class AdWatchBenefit(
    val id: String,
    val title: String,
    val badgeText: String,
    val description: String,
    val creditsBonus: Long,
    val watermarkFreePassesBonus: Long,
    val freeToolPassesBonus: Long,
    val adFormatLabel: String,
    val usesRewardedInterstitial: Boolean
) {
    CREDITS_PACK(
        id = "credits_pack",
        title = "Studio Credits Pack",
        badgeText = "+15 Credits",
        description = "Instant +15 AI Studio credits usable on any text, image, or video tool.",
        creditsBonus = 15L,
        watermarkFreePassesBonus = 0L,
        freeToolPassesBonus = 0L,
        adFormatLabel = "Rewarded Video",
        usesRewardedInterstitial = false
    ),
    MEGA_CREDITS(
        id = "mega_credits",
        title = "Mega Boost Pack",
        badgeText = "+25 Mega Credits",
        description = "Watch a high-reward AdMob Rewarded Interstitial for +25 AI Studio credits.",
        creditsBonus = 25L,
        watermarkFreePassesBonus = 0L,
        freeToolPassesBonus = 0L,
        adFormatLabel = "Rewarded Interstitial",
        usesRewardedInterstitial = true
    ),
    WATERMARK_FREE_PASS(
        id = "watermark_free_pass",
        title = "Watermark-Free HD Pass",
        badgeText = "+3 Clean Exports + 5 Cr",
        description = "Export 3 AI documents or workspace items cleanly without watermarks, plus +5 credits.",
        creditsBonus = 5L,
        watermarkFreePassesBonus = 3L,
        freeToolPassesBonus = 0L,
        adFormatLabel = "Rewarded Video",
        usesRewardedInterstitial = false
    ),
    FREE_TOOL_PASS(
        id = "free_tool_pass",
        title = "Free AI Tool Run Pass",
        badgeText = "+2 Free Runs + 5 Cr",
        description = "Run your next 2 AI tools at 0 credit cost (even 10-credit Video Studio), plus +5 credits.",
        creditsBonus = 5L,
        watermarkFreePassesBonus = 0L,
        freeToolPassesBonus = 2L,
        adFormatLabel = "Rewarded Interstitial",
        usesRewardedInterstitial = true
    );

    companion object {
        fun fromId(id: String): AdWatchBenefit =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CREDITS_PACK
    }
}

data class AdMilestoneReward(
    val adCount: Int,
    val bonusCredits: Long,
    val bonusFreeToolPasses: Long,
    val label: String
)

data class AdRewardClaimResult(
    val benefit: AdWatchBenefit,
    val baseCreditsAwarded: Long,
    val milestoneCreditsAwarded: Long,
    val totalCreditsAwarded: Long,
    val freeToolPassesAwarded: Long,
    val watermarkFreePassesAwarded: Long,
    val newBalance: Long,
    val adsWatchedToday: Int,
    val dailyLimit: Int,
    val milestoneLabel: String? = null,
    val adNetworkSource: String = "Rewarded Ad",
    val message: String
)

object AdBenefitPolicy {
    const val DAILY_AD_LIMIT = 15

    fun milestoneBonusForAdCount(newAdCount: Int): AdMilestoneReward? = when (newAdCount) {
        3 -> AdMilestoneReward(
            adCount = 3,
            bonusCredits = 50L,
            bonusFreeToolPasses = 0L,
            label = "3-Ad Warmup Streak (+50 Bonus Credits)"
        )
        5 -> AdMilestoneReward(
            adCount = 5,
            bonusCredits = 100L,
            bonusFreeToolPasses = 1L,
            label = "5-Ad VIP Streak (+100 Credits & +1 Free Pass)"
        )
        10 -> AdMilestoneReward(
            adCount = 10,
            bonusCredits = 200L,
            bonusFreeToolPasses = 2L,
            label = "10-Ad Ultra Streak (+200 Credits & +2 Free Passes)"
        )
        else -> null
    }

    fun effectiveAdsWatchedToday(
        adsWatchedToday: Long,
        lastAdDate: String,
        todayDate: String
    ): Int {
        return if (lastAdDate == todayDate) adsWatchedToday.coerceAtLeast(0L).toInt() else 0
    }

    fun remainingAdsToday(
        adsWatchedToday: Long,
        lastAdDate: String,
        todayDate: String
    ): Int {
        val watched = effectiveAdsWatchedToday(adsWatchedToday, lastAdDate, todayDate)
        return (DAILY_AD_LIMIT - watched).coerceAtLeast(0)
    }

    fun computeAdRewardBreakdown(
        currentAdsToday: Int,
        benefit: AdWatchBenefit,
        previousBalance: Long,
        adNetworkSource: String = "Rewarded Ad"
    ): AdRewardClaimResult? {
        if (currentAdsToday >= DAILY_AD_LIMIT) return null
        val newAdCount = currentAdsToday + 1
        val milestone = milestoneBonusForAdCount(newAdCount)
        val milestoneCredits = milestone?.bonusCredits ?: 0L
        val totalCredits = benefit.creditsBonus + milestoneCredits
        val totalWatermarkPasses = benefit.watermarkFreePassesBonus
        val totalFreeToolPasses = benefit.freeToolPassesBonus + (milestone?.bonusFreeToolPasses ?: 0L)
        val newBalance = (previousBalance + totalCredits).coerceAtLeast(0L)

        val message = buildString {
            if (totalCredits > 0L) {
                append("+$totalCredits AI Credits added")
            } else {
                append("${benefit.title} unlocked")
            }
            if (totalFreeToolPasses > 0L) {
                append(" • +$totalFreeToolPasses Free Passes")
            }
            if (totalWatermarkPasses > 0L) {
                append(" • +$totalWatermarkPasses Clean HD")
            }
            if (milestone != null) {
                append(" • ${milestone.label}")
            }
            append(" ($newAdCount/$DAILY_AD_LIMIT today)")
        }

        return AdRewardClaimResult(
            benefit = benefit,
            baseCreditsAwarded = benefit.creditsBonus,
            milestoneCreditsAwarded = milestoneCredits,
            totalCreditsAwarded = totalCredits,
            freeToolPassesAwarded = totalFreeToolPasses,
            watermarkFreePassesAwarded = totalWatermarkPasses,
            newBalance = newBalance,
            adsWatchedToday = newAdCount,
            dailyLimit = DAILY_AD_LIMIT,
            milestoneLabel = milestone?.label,
            adNetworkSource = adNetworkSource,
            message = message
        )
    }
}
