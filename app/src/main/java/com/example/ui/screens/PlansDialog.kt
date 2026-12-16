package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayCircle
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.AdFreeOption
import com.example.model.SubscriptionTier
import com.example.model.UserWallet
import com.example.model.adFreeStatusLabel
import com.example.model.hasAdFreeAccess
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantDeepNavy
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantNavyBorder
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary
import com.example.ui.theme.AerovantTextSecondary
import com.example.ui.theme.AerovantViolet

@Composable
fun PlansDialog(
    currentPlanId: String,
    userWallet: UserWallet? = null,
    onSelectPlan: (SubscriptionTier) -> Unit,
    onUnlockAdFree: (AdFreeOption) -> Unit = {},
    onWatchAdForCredits: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var billingCycleIndex by remember { mutableIntStateOf(0) } // 0 = Monthly, 1 = Yearly
    val isYearly = billingCycleIndex == 1
    val isAdFree = userWallet.hasAdFreeAccess()
    val hasLifetimeUnlock = userWallet?.adsRemoved == true ||
        userWallet?.isOwner == true ||
        SubscriptionTier.fromId(currentPlanId).isPro
    val balance = userWallet?.creditsBalance ?: 0L

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 700.dp)
                .testTag("plans_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = AerovantNavyCard,
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(listOf(AerovantCyan, AerovantViolet))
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = AerovantAmber,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "PLANS & AD-FREE ACCESS",
                            style = MaterialTheme.typography.titleMedium,
                            color = AerovantTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = AerovantTextMuted)
                    }
                }

                Text(
                    text = "Upgrade to any Pro tier for automatic Ad-Free access & no watermark, or spend credits to remove banner ads.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AerovantTextSecondary
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Billing Toggle Tab
                TabRow(
                    selectedTabIndex = billingCycleIndex,
                    containerColor = AerovantNavySurface,
                    contentColor = AerovantCyan,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[billingCycleIndex]),
                            color = AerovantCyan
                        )
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, AerovantNavyBorder, RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = (billingCycleIndex == 0),
                        onClick = { billingCycleIndex = 0 },
                        text = { Text("Monthly", fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
                    )
                    Tab(
                        selected = (billingCycleIndex == 1),
                        onClick = { billingCycleIndex = 1 },
                        text = { Text("Yearly (Best Value)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Credits Ad-Free Section + Plans List
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "ad_free_credit_unlock_section") {
                        AdFreeCreditUnlockCard(
                            isAdFree = isAdFree,
                            hasLifetimeUnlock = hasLifetimeUnlock,
                            statusLabel = userWallet.adFreeStatusLabel(),
                            creditBalance = balance,
                            onUnlockOption = { option ->
                                onUnlockAdFree(option)
                            },
                            onWatchAdForCredits = onWatchAdForCredits
                        )
                    }

                    items(SubscriptionTier.entries, key = { it.id }) { tier ->
                        PlanCard(
                            tier = tier,
                            isYearly = isYearly,
                            isCurrentPlan = tier.id.equals(currentPlanId, ignoreCase = true),
                            onSelect = {
                                onSelectPlan(tier)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdFreeCreditUnlockCard(
    isAdFree: Boolean,
    hasLifetimeUnlock: Boolean,
    statusLabel: String,
    creditBalance: Long,
    onUnlockOption: (AdFreeOption) -> Unit,
    onWatchAdForCredits: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ad_free_credit_unlock_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AerovantNavySurface),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                if (isAdFree) listOf(AerovantEmerald, AerovantCyan)
                else listOf(AerovantAmber, AerovantCyan)
            )
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isAdFree) Icons.Default.CheckCircle else Icons.Default.Bolt,
                        contentDescription = null,
                        tint = if (isAdFree) AerovantEmerald else AerovantAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isAdFree) "AD-FREE ACTIVE" else "REMOVE BANNER ADS",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isAdFree) AerovantEmerald else AerovantAmber,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = AerovantAmber.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "$creditBalance Credits",
                        style = MaterialTheme.typography.labelSmall,
                        color = AerovantAmber,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (isAdFree) {
                    "$statusLabel — all Unity banner ads are hidden across Aerovant AI."
                } else {
                    "Redeem your earned credits to hide banner ads immediately, or earn free credits via Rewarded Ads."
                },
                style = MaterialTheme.typography.bodySmall,
                color = AerovantTextSecondary,
                fontSize = 11.sp
            )

            if (!hasLifetimeUnlock) {
                Spacer(modifier = Modifier.height(10.dp))

                AdFreeOption.entries.forEach { option ->
                    val canAfford = creditBalance >= option.creditCost
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AerovantDeepNavy,
                        border = BorderStroke(1.dp, AerovantNavyBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AerovantTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = option.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AerovantTextSecondary,
                                    fontSize = 10.sp
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            if (canAfford) {
                                Button(
                                    onClick = { onUnlockOption(option) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AerovantEmerald,
                                        contentColor = AerovantDeepNavy
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("unlock_${option.id}_button")
                                ) {
                                    Text(
                                        text = "${option.creditCost} Cr",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onWatchAdForCredits,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, AerovantAmber.copy(alpha = 0.6f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("earn_credits_for_${option.id}_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayCircle,
                                        contentDescription = null,
                                        tint = AerovantAmber,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Need ${option.creditCost} Cr",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AerovantAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanCard(
    tier: SubscriptionTier,
    isYearly: Boolean,
    isCurrentPlan: Boolean,
    onSelect: () -> Unit
) {
    val priceText = when {
        tier == SubscriptionTier.FREE -> "₹0 / Free"
        tier == SubscriptionTier.ONE_DAY -> "₹9 / 24 Hours (Non-recurring)"
        isYearly && tier.priceYearlyInr > 0 -> "₹${tier.priceYearlyInr}/year"
        else -> "₹${tier.priceMonthlyInr}/month"
    }

    val perksText = when (tier) {
        SubscriptionTier.FREE -> "50 daily credits • Midnight Pro theme • Banner ads"
        SubscriptionTier.ONE_DAY -> "150 credits • 24h Pro themes & Ad-Free • Auto-expires after 24h"
        SubscriptionTier.ULTRA, SubscriptionTier.ULTRA_PRO -> "${tier.monthlyCredits} cr/mo • All 108+ Themes + Ultra Custom Studio • Ad-Free"
        else -> "${tier.monthlyCredits} cr/mo • All 108+ Pro Themes • No watermark • Ad-Free"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("plan_card_${tier.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrentPlan) AerovantNavySurface else AerovantDeepNavy
        ),
        border = if (isCurrentPlan) {
            BorderStroke(1.dp, Brush.horizontalGradient(listOf(AerovantEmerald, AerovantCyan)))
        } else {
            BorderStroke(1.dp, AerovantNavyBorder)
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = tier.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = AerovantTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    if (isCurrentPlan) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = AerovantEmerald.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "ACTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = AerovantEmerald,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = priceText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AerovantCyan,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = perksText,
                    style = MaterialTheme.typography.bodySmall,
                    color = AerovantTextSecondary,
                    fontSize = 11.sp
                )
                if (tier.isPro && !isCurrentPlan) {
                    Text(
                        text = "Activates after UPI payment verification (stays PENDING until approved)",
                        color = AerovantAmber,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Button(
                onClick = onSelect,
                enabled = !isCurrentPlan,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (tier.isPro) AerovantViolet else AerovantElectricBlue
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier
                    .height(36.dp)
                    .testTag("select_plan_${tier.id}")
            ) {
                Text(
                    text = if (isCurrentPlan) "Current" else if (tier == SubscriptionTier.FREE) "Free" else "Pay via UPI",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
