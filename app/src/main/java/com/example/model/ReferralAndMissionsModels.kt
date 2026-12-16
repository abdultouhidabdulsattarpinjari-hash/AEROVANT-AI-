package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest

enum class RewardsHubTab(val id: String, val label: String) {
    DAILY_MISSIONS("daily_missions", "Daily Missions"),
    REFERRALS("referrals", "Referral Rewards")
}

enum class DailyMissionType(
    val id: String,
    val title: String,
    val description: String,
    val targetCount: Int,
    val baseRewardCredits: Int,
    val actionHint: String
) {
    DAILY_CHECK_IN(
        id = "mission_daily_checkin",
        title = "Daily Streak Check-In",
        description = "Claim your daily login streak check-in today.",
        targetCount = 1,
        baseRewardCredits = 10,
        actionHint = "Check In"
    ),
    RUN_ONE_TOOL(
        id = "mission_run_1_tool",
        title = "AI Explorer",
        description = "Run any 1 AI tool from the 88-tool dashboard.",
        targetCount = 1,
        baseRewardCredits = 15,
        actionHint = "Try a Tool"
    ),
    RUN_THREE_TOOLS(
        id = "mission_run_3_tools",
        title = "Power Creator",
        description = "Complete 3 AI tool generations in a single day.",
        targetCount = 3,
        baseRewardCredits = 30,
        actionHint = "Explore Tools"
    ),
    STUDENT_ZONE_RUN(
        id = "mission_student_zone",
        title = "Study Booster",
        description = "Run 1 AI study assistant inside the Student Zone.",
        targetCount = 1,
        baseRewardCredits = 20,
        actionHint = "Open Student Zone"
    ),
    SHARE_INVITE(
        id = "mission_share_invite",
        title = "Community Builder",
        description = "Share your personal AEROVANT invite code with a friend.",
        targetCount = 1,
        baseRewardCredits = 15,
        actionHint = "Share Code"
    )
}

data class DailyMissionProgressItem(
    val mission: DailyMissionType,
    val currentCount: Int,
    val targetCount: Int,
    val rewardCredits: Int,
    val isVipBoosted: Boolean,
    val isCompleted: Boolean,
    val isClaimed: Boolean
) {
    val progressFraction: Float
        get() = if (targetCount <= 0) 1f else (currentCount.toFloat() / targetCount.toFloat()).coerceIn(0f, 1f)

    val canClaim: Boolean
        get() = isCompleted && !isClaimed
}

data class DailyMissionsSummary(
    val todayDate: String,
    val items: List<DailyMissionProgressItem>,
    val isVipUnlimitedTier: Boolean,
    val multiplier: Int
) {
    val completedCount: Int get() = items.count { it.isCompleted }
    val claimedCount: Int get() = items.count { it.isClaimed }
    val readyToClaimCount: Int get() = items.count { it.canClaim }
    val claimableCredits: Int get() = items.filter { it.canClaim }.sumOf { it.rewardCredits }
    val totalDailyCredits: Int get() = items.sumOf { it.rewardCredits }
    val overallProgress: Float
        get() = if (items.isEmpty()) 0f else items.count { it.isCompleted }.toFloat() / items.size.toFloat()
}

data class ReferralMilestoneSpec(
    val id: String,
    val title: String,
    val requiredReferrals: Int,
    val rewardCredits: Int,
    val badgeTitle: String
)

@Keep
@IgnoreExtraProperties
data class ReferralCodeDoc(
    @DocumentId val id: String = "",
    val code: String = "",
    val ownerUid: String = "",
    val ownerAlias: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val inviteeUid: String = "",
    val inviterUid: String = "",
    val referralCode: String = "",
    val inviteeAlias: String = "",
    val inviterAlias: String = "",
    val rewardCredits: Int = ReferralRewardsPolicy.INVITEE_SIGNUP_BONUS_CREDITS,
    @ServerTimestamp val createdAt: Timestamp? = null
)

object ReferralRewardsPolicy {
    const val INVITEE_SIGNUP_BONUS_CREDITS = 50
    const val INVITER_PER_FRIEND_BONUS_CREDITS = 50
    private val CODE_REGEX = Regex("^AERO-[A-Z2-9]{6}$")
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    val milestones: List<ReferralMilestoneSpec> = listOf(
        ReferralMilestoneSpec("ref_ms_1", "First Spark", 1, 25, "Ambassador I"),
        ReferralMilestoneSpec("ref_ms_3", "Growth Squad", 3, 75, "Ambassador II"),
        ReferralMilestoneSpec("ref_ms_5", "Community Leader", 5, 150, "VIP Partner"),
        ReferralMilestoneSpec("ref_ms_10", "AEROVANT Legend", 10, 350, "Elite Partner")
    )

    fun normalizeCode(raw: String): String =
        raw.trim().uppercase().replace(" ", "")

    fun isValidCodeFormat(raw: String): Boolean =
        CODE_REGEX.matches(normalizeCode(raw))

    /**
     * Generates a deterministic, collision-resistant personal invite code (`AERO-XXXXXX`)
     * from the Firebase UID (excluding ambiguous 0/O/1/I characters).
     */
    fun generatePersonalCode(uid: String, salt: Int = 0): String {
        val seed = if (salt == 0) "aerovant_ref_$uid" else "aerovant_ref_${uid}_$salt"
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        val suffix = buildString(6) {
            for (i in 0 until 6) {
                val idx = (digest[i].toInt() and 0xFF) % ALPHABET.length
                append(ALPHABET[idx])
            }
        }
        return "AERO-$suffix"
    }

    fun hasVipUnlimitedTier(wallet: UserWallet?, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (wallet == null) return false
        if (wallet.isOwner) return true
        val expired = wallet.subscriptionExpiresAtMs > 0L && wallet.subscriptionExpiresAtMs <= nowMs
        return SubscriptionTier.fromId(wallet.planId).isPro && !expired
    }

    fun evaluateDailyMissions(
        wallet: UserWallet?,
        todayDate: String = StreakRewardPolicy.todayDateString(),
        nowMs: Long = System.currentTimeMillis()
    ): DailyMissionsSummary {
        val isVip = hasVipUnlimitedTier(wallet, nowMs)
        val multiplier = if (isVip) 2 else 1
        val isSameMissionDay = wallet != null && wallet.dailyMissionDate == todayDate
        val claimedSet = if (isSameMissionDay) wallet!!.claimedMissionIdsToday.toSet() else emptySet()

        val toolsToday = if (isSameMissionDay) wallet!!.dailyToolsRunCount.toInt().coerceAtLeast(0) else 0
        val studentToolsToday = if (isSameMissionDay) wallet!!.dailyStudentToolsRunCount.toInt().coerceAtLeast(0) else 0
        val inviteSharedToday = isSameMissionDay && wallet!!.dailyInviteShared
        val checkedInToday = wallet != null &&
            (wallet.lastCheckInDate == todayDate || wallet.lastDailyClaimDate == todayDate)

        val items = DailyMissionType.entries.map { mission ->
            val current = when (mission) {
                DailyMissionType.DAILY_CHECK_IN -> if (checkedInToday) 1 else 0
                DailyMissionType.RUN_ONE_TOOL -> toolsToday.coerceAtMost(mission.targetCount)
                DailyMissionType.RUN_THREE_TOOLS -> toolsToday.coerceAtMost(mission.targetCount)
                DailyMissionType.STUDENT_ZONE_RUN -> studentToolsToday.coerceAtMost(mission.targetCount)
                DailyMissionType.SHARE_INVITE -> if (inviteSharedToday) 1 else 0
            }
            DailyMissionProgressItem(
                mission = mission,
                currentCount = current,
                targetCount = mission.targetCount,
                rewardCredits = mission.baseRewardCredits * multiplier,
                isVipBoosted = isVip,
                isCompleted = current >= mission.targetCount,
                isClaimed = mission.id in claimedSet
            )
        }

        return DailyMissionsSummary(
            todayDate = todayDate,
            items = items,
            isVipUnlimitedTier = isVip,
            multiplier = multiplier
        )
    }

    fun buildShareMessage(code: String): String =
        "Join me on AEROVANT AI Tools (by AAHAD 07) — 88+ AI tools & 55 Student Zone assistants! Use my invite code $code to claim +$INVITEE_SIGNUP_BONUS_CREDITS bonus AI credits."
}
