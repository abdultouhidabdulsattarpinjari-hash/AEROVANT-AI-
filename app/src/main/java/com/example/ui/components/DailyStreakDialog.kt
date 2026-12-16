package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.StreakCheckInResult
import com.example.model.StreakRewardPolicy
import com.example.model.UserWallet
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantDeepNavy
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantNavyBorder
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary
import com.example.ui.theme.AerovantTextSecondary
import com.example.ui.theme.AerovantViolet

@Composable
fun DailyStreakDialog(
    userWallet: UserWallet?,
    justClaimedResult: StreakCheckInResult?,
    onClaimNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val today = StreakRewardPolicy.todayDateString()
    val yesterday = StreakRewardPolicy.yesterdayDateString()
    val hasClaimedToday = justClaimedResult != null || StreakRewardPolicy.hasCheckedInToday(userWallet, today)
    val effectiveStreak = justClaimedResult?.streakDay
        ?: StreakRewardPolicy.effectiveStreakCount(userWallet, today, yesterday)
    val nextDay = if (hasClaimedToday) effectiveStreak + 1L else StreakRewardPolicy.nextClaimableDay(userWallet, today, yesterday)
    val cycleWeekOffset = ((maxOf(effectiveStreak, 1L) - 1L) / 7L) * 7L
    val completedInCurrentCycle = when {
        effectiveStreak <= 0L -> 0
        else -> (((effectiveStreak - 1L) % 7L) + 1L).toInt()
    }
    val nextReward = StreakRewardPolicy.rewardForStreakDay(nextDay)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("daily_streak_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = AerovantNavyCard,
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(listOf(AerovantAmber, AerovantViolet, AerovantCyan))
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(AerovantAmber.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = "Streak flame",
                                tint = AerovantAmber,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "DAILY STREAK REWARDS",
                                style = MaterialTheme.typography.titleMedium,
                                color = AerovantTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (effectiveStreak > 0L) "$effectiveStreak Consecutive Day${if (effectiveStreak == 1L) "" else "s"}" else "Start your Day 1 streak today",
                                style = MaterialTheme.typography.labelSmall,
                                color = AerovantAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = AerovantTextMuted)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Hero Reward Banner (Celebration or Status)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (justClaimedResult != null) AerovantEmerald.copy(alpha = 0.14f) else AerovantNavySurface,
                    border = BorderStroke(
                        1.dp,
                        if (justClaimedResult != null) AerovantEmerald.copy(alpha = 0.5f) else AerovantNavyBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (hasClaimedToday) Icons.Default.CheckCircle else Icons.Default.CardGiftcard,
                            contentDescription = null,
                            tint = if (hasClaimedToday) AerovantEmerald else AerovantAmber,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    justClaimedResult != null -> "+${justClaimedResult.creditsAwarded} Bonus AI Credits Claimed!"
                                    hasClaimedToday -> "Today's Streak Bonus Claimed ✓"
                                    else -> "Claim Day $nextDay: +${nextReward.credits} AI Credits"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (hasClaimedToday) AerovantEmerald else AerovantTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    justClaimedResult != null -> justClaimedResult.message
                                    hasClaimedToday -> "Open Aerovant AI tomorrow for Day $nextDay (+${nextReward.credits} credits)."
                                    else -> "Open daily to earn escalating credits every consecutive day."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = AerovantTextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (cycleWeekOffset > 0L) {
                        "7-DAY CYCLE (WEEK ${(cycleWeekOffset / 7L) + 1} LOYALTY BOOST ACTIVE)"
                    } else {
                        "7-DAY CONSECUTIVE CHECK-IN LADDER"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = AerovantTextMuted,
                    letterSpacing = 0.8.sp,
                    fontSize = 10.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Row 1: Days 1-4
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..4).forEach { slot ->
                        val absoluteDay = cycleWeekOffset + slot.toLong()
                        val reward = StreakRewardPolicy.rewardForStreakDay(absoluteDay)
                        val isCompleted = slot <= completedInCurrentCycle && effectiveStreak > 0L
                        val isTodaySlot = hasClaimedToday && slot == completedInCurrentCycle
                        val isNextSlot = !hasClaimedToday && slot == (completedInCurrentCycle + 1)

                        StreakDayTile(
                            dayNumber = absoluteDay,
                            credits = reward.credits,
                            isCompleted = isCompleted,
                            isToday = isTodaySlot,
                            isNext = isNextSlot,
                            isVipDay = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Row 2: Days 5-7 (Day 7 slightly wider VIP Milestone card)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (5..7).forEach { slot ->
                        val absoluteDay = cycleWeekOffset + slot.toLong()
                        val reward = StreakRewardPolicy.rewardForStreakDay(absoluteDay)
                        val isCompleted = slot <= completedInCurrentCycle && effectiveStreak > 0L
                        val isTodaySlot = hasClaimedToday && slot == completedInCurrentCycle
                        val isNextSlot = !hasClaimedToday && slot == (completedInCurrentCycle + 1)

                        StreakDayTile(
                            dayNumber = absoluteDay,
                            credits = reward.credits,
                            isCompleted = isCompleted,
                            isToday = isTodaySlot,
                            isNext = isNextSlot,
                            isVipDay = (slot == 7),
                            modifier = Modifier.weight(if (slot == 7) 1.4f else 1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Tomorrow preview + Primary Action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = AerovantCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (hasClaimedToday) {
                                "Tomorrow: +${nextReward.credits} Cr" + if (nextReward.freeToolPasses > 0) " + Pass" else ""
                            } else {
                                "Reward Ready: +${nextReward.credits} Cr"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = AerovantCyan,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = if (hasClaimedToday) onDismiss else onClaimNow,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasClaimedToday) AerovantViolet else AerovantEmerald,
                            contentColor = if (hasClaimedToday) Color.White else AerovantDeepNavy
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("streak_dialog_primary_button")
                    ) {
                        Text(
                            text = if (hasClaimedToday) "Awesome!" else "Claim +${nextReward.credits} Cr",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakDayTile(
    dayNumber: Long,
    credits: Long,
    isCompleted: Boolean,
    isToday: Boolean,
    isNext: Boolean,
    isVipDay: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isToday -> AerovantEmerald.copy(alpha = 0.2f)
        isCompleted -> AerovantEmerald.copy(alpha = 0.1f)
        isNext -> AerovantAmber.copy(alpha = 0.16f)
        isVipDay -> AerovantViolet.copy(alpha = 0.14f)
        else -> AerovantDeepNavy
    }
    val borderColor = when {
        isToday -> AerovantEmerald
        isCompleted -> AerovantEmerald.copy(alpha = 0.45f)
        isNext -> AerovantAmber
        isVipDay -> AerovantViolet.copy(alpha = 0.6f)
        else -> AerovantNavyBorder
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = when {
                    isToday -> "TODAY"
                    isNext -> "READY"
                    isVipDay -> "DAY $dayNumber ★"
                    else -> "DAY $dayNumber"
                },
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    isToday || isCompleted -> AerovantEmerald
                    isNext -> AerovantAmber
                    isVipDay -> AerovantViolet
                    else -> AerovantTextMuted
                },
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                maxLines = 1
            )

            Text(
                text = "+$credits Cr",
                style = MaterialTheme.typography.labelMedium,
                color = AerovantTextPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )

            if (isVipDay) {
                Text(
                    text = "+1 Free Pass",
                    style = MaterialTheme.typography.labelSmall,
                    color = AerovantAmber,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold
                )
            } else if (isCompleted) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Claimed",
                    tint = AerovantEmerald,
                    modifier = Modifier.size(13.dp)
                )
            } else {
                Spacer(modifier = Modifier.height(13.dp))
            }
        }
    }
}
