package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ReferralRewardsPolicy
import com.example.model.RewardsHubTab
import com.example.model.UserWallet
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantViolet

/**
 * Home Dashboard Featured Banner + 2 Quick Cards for the Referral Rewards & Daily Missions Center.
 */
@Composable
fun DashboardRewardsAndMissionsSection(
    userWallet: UserWallet?,
    isGuestMode: Boolean,
    verifiedReferralCount: Int = 0,
    onOpenRewardsHub: (RewardsHubTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val summary = remember(userWallet) {
        ReferralRewardsPolicy.evaluateDailyMissions(userWallet)
    }
    val codePreview = remember(userWallet?.referralCode, userWallet?.userId, isGuestMode) {
        when {
            isGuestMode || userWallet == null -> "Sign in to unlock"
            userWallet.referralCode.isNotBlank() -> userWallet.referralCode
            else -> ReferralRewardsPolicy.generatePersonalCode(userWallet.userId)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Featured Referral & Daily Missions Banner
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    val targetTab = if (summary.readyToClaimCount > 0) RewardsHubTab.DAILY_MISSIONS else RewardsHubTab.DAILY_MISSIONS
                    onOpenRewardsHub(targetTab)
                }
                .testTag("dashboard_rewards_featured_banner"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
            border = BorderStroke(
                1.2.dp,
                Brush.horizontalGradient(listOf(AerovantElectricBlue, AerovantViolet, AerovantCyan))
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                AerovantElectricBlue.copy(alpha = 0.16f),
                                AerovantViolet.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(AerovantElectricBlue, AerovantViolet))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (summary.isVipUnlimitedTier) Icons.Rounded.WorkspacePremium else Icons.Rounded.EmojiEvents,
                                contentDescription = "Referral Rewards and Daily Missions",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "REWARDS & MISSIONS",
                                    color = AerovantCyan,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp,
                                    letterSpacing = 1.sp
                                )
                                if (summary.readyToClaimCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = AerovantEmerald.copy(alpha = 0.2f)
                                    ) {
                                        AnimatedRollingNumberText(
                                            value = summary.claimableCredits,
                                            prefix = "+",
                                            suffix = " CR READY",
                                            color = AerovantEmerald,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 9.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                } else if (summary.isVipUnlimitedTier) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = AerovantAmber.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = "2x VIP BOOST",
                                            color = AerovantAmber,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 9.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Earn AI Credits & Invite Friends",
                                color = colorScheme.onSurface,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colorScheme.primary.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Open",
                                color = colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open Rewards Center",
                                tint = colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // Live mission progress strip
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { summary.overallProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = if (summary.readyToClaimCount > 0) AerovantEmerald else colorScheme.primary,
                        trackColor = colorScheme.outline.copy(alpha = 0.28f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AnimatedRollingMetricText(
                            text = "${summary.completedCount}/${summary.items.size} daily missions completed",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                        AnimatedRollingNumberText(
                            value = summary.totalDailyCredits,
                            prefix = "Up to +",
                            suffix = " Cr/day",
                            color = AerovantAmber,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // 2. Two Quick Action Cards (Daily Missions + Invite & Earn)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onOpenRewardsHub(RewardsHubTab.DAILY_MISSIONS) }
                    .testTag("dashboard_quick_daily_missions"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    if (summary.readyToClaimCount > 0) AerovantEmerald.copy(alpha = 0.65f) else colorScheme.outline.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "Daily Missions",
                            tint = AerovantAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (summary.readyToClaimCount > 0) AerovantEmerald.copy(alpha = 0.16f) else colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            AnimatedRollingMetricText(
                                text = if (summary.readyToClaimCount > 0) "${summary.readyToClaimCount} Ready" else "${summary.completedCount}/${summary.items.size}",
                                color = if (summary.readyToClaimCount > 0) AerovantEmerald else colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "Daily Missions",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    AnimatedRollingNumberText(
                        value = summary.totalDailyCredits,
                        prefix = "Claim +",
                        suffix = " daily credits",
                        fontSize = 11.sp,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onOpenRewardsHub(RewardsHubTab.REFERRALS) }
                    .testTag("dashboard_quick_invite_earn"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = "Invite and Earn",
                            tint = AerovantCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AerovantViolet.copy(alpha = 0.16f)
                        ) {
                            AnimatedRollingMetricText(
                                text = if (verifiedReferralCount > 0) "$verifiedReferralCount Invited" else "+50 Cr",
                                color = AerovantCyan,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "Invite & Earn",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = codePreview,
                        fontSize = 11.sp,
                        fontFamily = if (!isGuestMode && userWallet != null) FontFamily.Monospace else FontFamily.Default,
                        fontWeight = FontWeight.SemiBold,
                        color = AerovantCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
