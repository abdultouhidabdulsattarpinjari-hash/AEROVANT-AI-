package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class SubscriptionTier(
    val id: String,
    val displayName: String,
    val priceMonthlyInr: Int,
    val priceYearlyInr: Int,
    val monthlyCredits: Int,
    val hasWatermark: Boolean,
    val isPro: Boolean,
    val durationHours: Int = 720,
    val isRecurring: Boolean = true,
    val playProductId: String = ""
) {
    FREE("free", "Free", 0, 0, 50, true, false, 0, false, ""),
    ONE_DAY("one_day", "One-Day Pass", 9, 9, 150, false, true, 24, false, "aerovant_one_day_9inr"),
    PRO_LITE("pro_lite", "Pro Lite", 99, 999, 2000, false, true, 720, true, "aerovant_pro_lite_monthly"),
    PRO("pro", "Pro", 199, 1999, 5000, false, true, 720, true, "aerovant_pro_monthly"),
    PRO_PLUS("pro_plus", "Pro Plus", 399, 3999, 12000, false, true, 720, true, "aerovant_pro_plus_monthly"),
    ULTRA("ultra", "Ultra", 699, 6999, 25000, false, true, 720, true, "aerovant_ultra_monthly"),
    ULTRA_PRO("ultra_pro", "Ultra Pro", 1299, 12999, 50000, false, true, 720, true, "aerovant_ultra_pro_monthly"),
    ADVANCED("advanced", "Advanced", 799, 7999, 15000, false, true, 720, true, "aerovant_advanced_monthly");

    companion object {
        fun fromId(id: String): SubscriptionTier =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FREE
    }
}

enum class AdFreeOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val creditCost: Long,
    val durationDays: Int
) {
    SEVEN_DAYS(
        id = "ad_free_7d",
        title = "7-Day Ad-Free Pass",
        subtitle = "Hide all banner ads across Aerovant AI for 7 days",
        creditCost = 150L,
        durationDays = 7
    ),
    LIFETIME(
        id = "ad_free_lifetime",
        title = "Lifetime Ad-Free Unlock",
        subtitle = "Permanently remove all Unity banner ads forever",
        creditCost = 500L,
        durationDays = 0
    )
}

@Keep
@IgnoreExtraProperties
data class UserWallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val displayName: String = "",
    val planId: String = SubscriptionTier.FREE.id,
    val creditsBalance: Long = 50L,
    val lifetimeCreditsEarned: Long = 50L,
    val lifetimeCreditsSpent: Long = 0L,
    val lastDailyClaimDate: String = "",
    val streakCount: Long = 0L,
    val lastCheckInDate: String = "",
    val adsWatchedToday: Long = 0L,
    val lastAdDate: String = "",
    val watermarkFreePasses: Long = 0L,
    val freeToolPasses: Long = 0L,
    val adsRemoved: Boolean = false,
    val adsRemovedUntilMs: Long = 0L,
    val isOwner: Boolean = false,
    val role: String = "user", // user, content_manager, support, admin, owner
    val selectedThemeId: String = "midnight_pro",
    val savedPremiumThemeId: String = "",
    val themeRevertedOnExpiry: Boolean = false,
    val themeModeId: String = "auto",
    val unlockedThemeIds: List<String> = emptyList(),
    val themeRewardAdsProgress: Long = 0L,
    val themeRewardAdsWatchedToday: Long = 0L,
    val lastThemeRewardAdDate: String = "",
    val ownedIconIds: List<String> = emptyList(),
    val selectedIconId: String = "icon_01",
    val pendingIconActivationId: String = "",
    val pendingIconActivationOrderId: String = "",
    val subscriptionExpiresAtMs: Long = 0L,
    val accountStatus: String = "PENDING", // PENDING, APPROVED, REJECTED, SUSPENDED, MORE_INFORMATION_REQUIRED
    val accountStatusReason: String = "",
    val loginMethod: String = "GOOGLE", // GOOGLE, EMAIL, PHONE, GUEST
    val termsAccepted: Boolean = false,
    val lastLoginAtMs: Long = 0L,
    val referralCode: String = "",
    val referredByUid: String = "",
    val successfulReferralsCount: Long = 0L,
    val claimedReferralMilestoneIds: List<String> = emptyList(),
    val dailyMissionDate: String = "",
    val dailyToolsRunCount: Long = 0L,
    val dailyStudentToolsRunCount: Long = 0L,
    val dailyInviteShared: Boolean = false,
    val claimedMissionIdsToday: List<String> = emptyList(),
    val hasCustomImportAccess: Boolean = false,
    val customImportUnlockedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun UserWallet?.hasAdFreeAccess(nowMs: Long = System.currentTimeMillis()): Boolean {
    if (this == null) return false
    if (isOwner) return true
    val expired = subscriptionExpiresAtMs > 0L && subscriptionExpiresAtMs <= nowMs
    if (SubscriptionTier.fromId(planId).isPro && !expired) return true
    if (adsRemoved) return true
    return adsRemovedUntilMs > nowMs
}

fun UserWallet?.shouldShowBannerAds(nowMs: Long = System.currentTimeMillis()): Boolean {
    return this != null && !hasAdFreeAccess(nowMs)
}

fun UserWallet?.adFreeStatusLabel(nowMs: Long = System.currentTimeMillis()): String {
    if (this == null) return "Free Tier • Banner Ads Active"
    if (isOwner) return "Owner VIP • Ad-Free"
    val tier = SubscriptionTier.fromId(planId)
    if (tier.isPro) return "${tier.displayName} • Ad-Free Included"
    if (adsRemoved) return "Lifetime Ad-Free Unlocked"
    if (adsRemovedUntilMs > nowMs) {
        val remainingMs = adsRemovedUntilMs - nowMs
        val daysLeft = ((remainingMs + 86_399_999L) / 86_400_000L).coerceAtLeast(1L)
        return "Ad-Free Pass Active (${daysLeft}d left)"
    }
    return "Banner Ads Active"
}

data class StreakDayReward(
    val dayInCycle: Int,
    val credits: Long,
    val freeToolPasses: Long = 0L,
    val label: String
)

data class StreakCheckInResult(
    val streakDay: Long,
    val creditsAwarded: Long,
    val freeToolPassesAwarded: Long,
    val wasStreakReset: Boolean,
    val isMilestone: Boolean,
    val message: String
)

object StreakRewardPolicy {
    val weeklySchedule: List<StreakDayReward> = listOf(
        StreakDayReward(dayInCycle = 1, credits = 5L, freeToolPasses = 0L, label = "Day 1"),
        StreakDayReward(dayInCycle = 2, credits = 10L, freeToolPasses = 0L, label = "Day 2"),
        StreakDayReward(dayInCycle = 3, credits = 15L, freeToolPasses = 0L, label = "Day 3"),
        StreakDayReward(dayInCycle = 4, credits = 20L, freeToolPasses = 0L, label = "Day 4"),
        StreakDayReward(dayInCycle = 5, credits = 25L, freeToolPasses = 0L, label = "Day 5"),
        StreakDayReward(dayInCycle = 6, credits = 35L, freeToolPasses = 0L, label = "Day 6"),
        StreakDayReward(dayInCycle = 7, credits = 50L, freeToolPasses = 1L, label = "Day 7 VIP")
    )

    fun formatDate(timeMs: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(timeMs))
    }

    fun todayDateString(nowMs: Long = System.currentTimeMillis()): String = formatDate(nowMs)

    fun yesterdayDateString(nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMs
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return formatDate(cal.timeInMillis)
    }

    /**
     * Resolves the new consecutive streak day when checking in on [todayDate].
     * - Returns null if already checked in today ([lastCheckInDate] == [todayDate]).
     * - Increments [currentStreak] by 1 if [lastCheckInDate] == [yesterdayDate] and [currentStreak] >= 1.
     * - Otherwise starts a fresh Day 1 streak (missed a day or first check-in).
     */
    fun resolveNextStreakDay(
        currentStreak: Long,
        lastCheckInDate: String,
        todayDate: String,
        yesterdayDate: String
    ): Long? {
        if (lastCheckInDate == todayDate) return null
        return if (lastCheckInDate == yesterdayDate && currentStreak >= 1L) {
            currentStreak + 1L
        } else {
            1L
        }
    }

    /**
     * Escalating bonus AI credits awarded on every consecutive day.
     * Cycle 1 (Days 1..7): +5, +10, +15, +20, +25, +35, +50 (+1 Free Tool Pass).
     * Each completed 7-day week adds +5 loyalty credits/day (up to +25 extra).
     */
    fun rewardForStreakDay(streakDay: Long): StreakDayReward {
        val safeDay = streakDay.coerceAtLeast(1L)
        val cycleIdx = ((safeDay - 1L) % 7L).toInt()
        val base = weeklySchedule[cycleIdx]
        val completedWeeks = ((safeDay - 1L) / 7L).coerceAtMost(5L)
        val loyaltyBonus = completedWeeks * 5L
        return base.copy(credits = base.credits + loyaltyBonus)
    }

    fun hasCheckedInToday(
        wallet: UserWallet?,
        todayDate: String = todayDateString()
    ): Boolean {
        return wallet != null && wallet.lastCheckInDate == todayDate
    }

    fun effectiveStreakCount(
        wallet: UserWallet?,
        todayDate: String = todayDateString(),
        yesterdayDate: String = yesterdayDateString()
    ): Long {
        if (wallet == null) return 0L
        return when (wallet.lastCheckInDate) {
            todayDate, yesterdayDate -> wallet.streakCount.coerceAtLeast(1L)
            else -> 0L
        }
    }

    fun nextClaimableDay(
        wallet: UserWallet?,
        todayDate: String = todayDateString(),
        yesterdayDate: String = yesterdayDateString()
    ): Long {
        if (wallet == null) return 1L
        val effective = effectiveStreakCount(wallet, todayDate, yesterdayDate)
        return if (wallet.lastCheckInDate == todayDate) {
            effective + 1L
        } else if (wallet.lastCheckInDate == yesterdayDate && effective >= 1L) {
            effective + 1L
        } else {
            1L
        }
    }
}

@Keep
@IgnoreExtraProperties
data class CreditTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val amount: Long = 0L,
    val type: String = "DAILY_FREE", // DAILY_FREE, STREAK_BONUS, AD_REWARD, TOOL_EXECUTION, SUBSCRIPTION, AD_FREE_UNLOCK
    val description: String = "",
    val toolId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkspaceItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val toolId: String = "",
    val toolName: String = "",
    val category: String = "",
    val title: String = "",
    val inputSummary: String = "",
    val content: String = "",
    val mediaUrl: String = "",
    val mediaType: String = "TEXT", // TEXT, IMAGE, CODE, AUDIO
    val isFavorite: Boolean = false,
    val hasWatermark: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
