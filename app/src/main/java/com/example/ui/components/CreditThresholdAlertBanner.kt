package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SubscriptionTier
import com.example.model.UserWallet
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantDeepNavy
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantTextPrimary
import com.example.ui.theme.AerovantTextSecondary

enum class CreditAlertLevel {
    NONE,
    WARNING_80,
    CRITICAL_95
}

data class CreditUsageAlertState(
    val level: CreditAlertLevel = CreditAlertLevel.NONE,
    val usagePercent: Int = 0,
    val creditsRemaining: Long = 0L,
    val totalCapacity: Long = 0L,
    val title: String = "",
    val message: String = "",
    val toastMessage: String = ""
)

object CreditAlertEvaluator {
    const val WARNING_THRESHOLD_PERCENT = 80
    const val CRITICAL_THRESHOLD_PERCENT = 95

    fun evaluate(wallet: UserWallet?): CreditUsageAlertState {
        if (wallet == null || wallet.isOwner) {
            return CreditUsageAlertState(level = CreditAlertLevel.NONE)
        }

        val tier = SubscriptionTier.fromId(wallet.planId)
        val totalCapacity = maxOf(
            tier.monthlyCredits.toLong(),
            wallet.lifetimeCreditsEarned,
            wallet.creditsBalance + wallet.lifetimeCreditsSpent
        ).coerceAtLeast(1L)

        val remaining = wallet.creditsBalance.coerceAtLeast(0L)
        val used = (totalCapacity - remaining).coerceAtLeast(0L)
        val usagePercent = ((used * 100L) / totalCapacity).toInt().coerceIn(0, 100)

        return when {
            usagePercent >= CRITICAL_THRESHOLD_PERCENT -> CreditUsageAlertState(
                level = CreditAlertLevel.CRITICAL_95,
                usagePercent = usagePercent,
                creditsRemaining = remaining,
                totalCapacity = totalCapacity,
                title = "Critical Credit Alert ($usagePercent% Used)",
                message = "Only $remaining of $totalCapacity credits remaining. Claim daily credits or upgrade your plan to avoid interruptions.",
                toastMessage = "Critical Credit Alert: $usagePercent% credits used ($remaining left)! Upgrade or claim daily credits."
            )

            usagePercent >= WARNING_THRESHOLD_PERCENT -> CreditUsageAlertState(
                level = CreditAlertLevel.WARNING_80,
                usagePercent = usagePercent,
                creditsRemaining = remaining,
                totalCapacity = totalCapacity,
                title = "Credit Usage Warning ($usagePercent% Used)",
                message = "You have $remaining of $totalCapacity credits left. Claim free daily credits or upgrade for uninterrupted studio runs.",
                toastMessage = "Credit Warning: $usagePercent% of your credits used ($remaining left)."
            )

            else -> CreditUsageAlertState(
                level = CreditAlertLevel.NONE,
                usagePercent = usagePercent,
                creditsRemaining = remaining,
                totalCapacity = totalCapacity
            )
        }
    }
}

@Composable
fun CreditThresholdAlertBanner(
    alertState: CreditUsageAlertState,
    onUpgradePlan: () -> Unit,
    onClaimDailyCredits: (() -> Unit)? = null,
    onWatchAd: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val visible = alertState.level != CreditAlertLevel.NONE

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        val isCritical = alertState.level == CreditAlertLevel.CRITICAL_95
        val accentColor = if (isCritical) Color(0xFFEF4444) else AerovantAmber
        val containerColor = if (isCritical) Color(0xFF2B1216) else Color(0xFF292112)
        val icon = if (isCritical) Icons.Default.ErrorOutline else Icons.Default.WarningAmber
        val fillFraction = (alertState.usagePercent / 100f).coerceIn(0.05f, 1f)

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("credit_threshold_alert_banner"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(
                1.dp,
                Brush.horizontalGradient(
                    listOf(accentColor.copy(alpha = 0.85f), accentColor.copy(alpha = 0.35f))
                )
            )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = alertState.title,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = alertState.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = accentColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "${alertState.usagePercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (onDismiss != null) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("dismiss_credit_alert_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss credit alert",
                                tint = AerovantTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = alertState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = AerovantTextPrimary,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Visual Threshold Progress Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fillFraction)
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(accentColor, accentColor.copy(alpha = 0.65f))
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onWatchAd != null) {
                        Button(
                            onClick = onWatchAd,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("alert_watch_ad_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AerovantEmerald,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Watch Ad +15", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }

                    if (onClaimDailyCredits != null) {
                        OutlinedButton(
                            onClick = onClaimDailyCredits,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("alert_claim_credits_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AerovantTextPrimary),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("+50 Daily", fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                        }
                    }

                    Button(
                        onClick = onUpgradePlan,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("alert_upgrade_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = if (isCritical) Color.White else AerovantDeepNavy
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Upgrade", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
