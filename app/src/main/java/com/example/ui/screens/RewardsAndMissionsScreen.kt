package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DailyMissionProgressItem
import com.example.model.DailyMissionType
import com.example.model.DailyMissionsSummary
import com.example.model.ReferralMilestoneSpec
import com.example.model.ReferralRecord
import com.example.model.ReferralRewardsPolicy
import com.example.model.RewardsHubTab
import com.example.model.UserWallet
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantRose
import com.example.ui.theme.AerovantViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RewardsAndMissionsScreen(
    wallet: UserWallet?,
    isGuestMode: Boolean,
    initialTab: RewardsHubTab = RewardsHubTab.DAILY_MISSIONS,
    referralRecords: List<ReferralRecord> = emptyList(),
    isBusy: Boolean = false,
    onClaimMission: (DailyMissionType) -> Unit,
    onClaimStreak: () -> Unit,
    onOpenToolsCatalog: () -> Unit,
    onOpenStudentZone: () -> Unit,
    onShareInviteCompleted: () -> Unit,
    onRedeemReferralCode: (code: String, onDone: (Boolean, String) -> Unit) -> Unit,
    onClaimMilestone: (ReferralMilestoneSpec) -> Unit,
    onSignInFromGuest: () -> Unit,
    onOpenPlans: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    var selectedTab by rememberSaveable(initialTab) { mutableStateOf(initialTab) }

    val missionSummary = remember(wallet) {
        ReferralRewardsPolicy.evaluateDailyMissions(wallet)
    }
    val personalCode = remember(wallet?.referralCode, wallet?.userId) {
        when {
            !wallet?.referralCode.isNullOrBlank() -> wallet!!.referralCode
            !wallet?.userId.isNullOrBlank() -> ReferralRewardsPolicy.generatePersonalCode(wallet!!.userId)
            else -> "AERO-PREVIEW"
        }
    }
    val verifiedReferralCount = maxOf(
        referralRecords.size,
        wallet?.successfulReferralsCount?.toInt() ?: 0
    )

    fun triggerShareInvite() {
        if (isGuestMode || wallet == null) {
            onSignInFromGuest()
            return
        }
        val shareText = ReferralRewardsPolicy.buildShareMessage(personalCode)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Join AEROVANT AI Tools — Bonus Credits Inside")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share AEROVANT Invite Code"))
        onShareInviteCompleted()
    }

    fun copyInviteCode() {
        if (isGuestMode || wallet == null) {
            onSignInFromGuest()
            return
        }
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("AEROVANT Invite Code", personalCode))
        onShowMessage("Copied invite code: $personalCode")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("rewards_missions_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top Navigation Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("rewards_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Home Dashboard",
                        tint = colorScheme.onBackground
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "REWARDS & MISSIONS",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp,
                        color = colorScheme.onBackground
                    )
                    Text(
                        text = if (missionSummary.isVipUnlimitedTier) {
                            "Pro & Owner • Unlimited + 2x VIP Boost"
                        } else {
                            "Earn Free AI Credits Daily"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (missionSummary.isVipUnlimitedTier) AerovantAmber else colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.surface,
                    border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .clickable { onOpenPlans() }
                        .testTag("rewards_balance_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "AI Credits",
                            tint = AerovantAmber,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (wallet?.isOwner == true) "∞" else "${wallet?.creditsBalance ?: 50}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = colorScheme.onSurface
                        )
                    }
                }
            }

            // Segmented Tab Switcher
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.surface,
                border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RewardsHubTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        val badgeText = when (tab) {
                            RewardsHubTab.DAILY_MISSIONS ->
                                if (missionSummary.readyToClaimCount > 0) "${missionSummary.readyToClaimCount} Ready"
                                else "${missionSummary.completedCount}/${missionSummary.items.size}"
                            RewardsHubTab.REFERRALS ->
                                "$verifiedReferralCount Invited"
                        }
                        Surface(
                            onClick = { selectedTab = tab },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) colorScheme.primary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("rewards_tab_${tab.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (tab == RewardsHubTab.DAILY_MISSIONS) Icons.Rounded.EmojiEvents else Icons.Rounded.CardGiftcard,
                                    contentDescription = null,
                                    tint = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = tab.label,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(5.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) Color.White.copy(alpha = 0.22f) else colorScheme.primary.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = badgeText,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (selected) colorScheme.onPrimary else colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isGuestMode) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = AerovantAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, AerovantAmber.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Guest Preview Mode",
                                color = AerovantAmber,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Sign in with Google to generate your invite code and claim real AI credits.",
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onSignInFromGuest,
                            colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                            modifier = Modifier.testTag("rewards_guest_signin_btn")
                        ) {
                            Text("Sign In", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "rewards_hub_tab_content",
                modifier = Modifier.weight(1f)
            ) { activeTab ->
                when (activeTab) {
                    RewardsHubTab.DAILY_MISSIONS -> {
                        DailyMissionsTabContent(
                            summary = missionSummary,
                            isGuestMode = isGuestMode,
                            isBusy = isBusy,
                            onClaimMission = onClaimMission,
                            onActionTap = { mission ->
                                when (mission) {
                                    DailyMissionType.DAILY_CHECK_IN -> onClaimStreak()
                                    DailyMissionType.RUN_ONE_TOOL,
                                    DailyMissionType.RUN_THREE_TOOLS -> onOpenToolsCatalog()
                                    DailyMissionType.STUDENT_ZONE_RUN -> onOpenStudentZone()
                                    DailyMissionType.SHARE_INVITE -> {
                                        selectedTab = RewardsHubTab.REFERRALS
                                        triggerShareInvite()
                                    }
                                }
                            },
                            onSignInFromGuest = onSignInFromGuest,
                            onOpenPlans = onOpenPlans
                        )
                    }

                    RewardsHubTab.REFERRALS -> {
                        ReferralRewardsTabContent(
                            wallet = wallet,
                            personalCode = personalCode,
                            isGuestMode = isGuestMode,
                            isVipTier = missionSummary.isVipUnlimitedTier,
                            isBusy = isBusy,
                            referralRecords = referralRecords,
                            verifiedReferralCount = verifiedReferralCount,
                            onCopyCode = ::copyInviteCode,
                            onShareInvite = ::triggerShareInvite,
                            onRedeemReferralCode = onRedeemReferralCode,
                            onClaimMilestone = onClaimMilestone,
                            onSignInFromGuest = onSignInFromGuest
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyMissionsTabContent(
    summary: DailyMissionsSummary,
    isGuestMode: Boolean,
    isBusy: Boolean,
    onClaimMission: (DailyMissionType) -> Unit,
    onActionTap: (DailyMissionType) -> Unit,
    onSignInFromGuest: () -> Unit,
    onOpenPlans: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val animatedRing by animateFloatAsState(
        targetValue = summary.overallProgress,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "missions_ring_progress"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Progress Ring Card
        item(key = "missions_hero_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                border = BorderStroke(
                    1.2.dp,
                    Brush.horizontalGradient(
                        listOf(
                            colorScheme.primary.copy(alpha = 0.75f),
                            AerovantViolet.copy(alpha = 0.75f),
                            AerovantCyan.copy(alpha = 0.65f)
                        )
                    )
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    colorScheme.primary.copy(alpha = 0.12f),
                                    AerovantViolet.copy(alpha = 0.10f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier.size(82.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val trackColor = colorScheme.outline.copy(alpha = 0.35f)
                        val activeColor = if (summary.readyToClaimCount > 0) AerovantEmerald else colorScheme.primary
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = activeColor,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedRing,
                                useCenter = false,
                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${summary.completedCount}/${summary.items.size}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "DONE",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (summary.isVipUnlimitedTier) AerovantAmber.copy(alpha = 0.16f) else colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (summary.isVipUnlimitedTier) "PRO & OWNER • 2x VIP BONUS" else "DAILY POOL • +${summary.totalDailyCredits} CR",
                                color = if (summary.isVipUnlimitedTier) AerovantAmber else colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = if (summary.readyToClaimCount > 0) {
                                "+${summary.claimableCredits} Credits Ready!"
                            } else if (summary.claimedCount == summary.items.size) {
                                "All Daily Missions Claimed!"
                            } else {
                                "Complete Missions for Free Credits"
                            },
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "Progress updates automatically as you check in, run AI tools, study, or share your invite code.",
                            fontSize = 11.sp,
                            color = colorScheme.onSurfaceVariant,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }

        // Pro & Owner Tier Perk Strip (for Free users, shows upgrade benefit)
        if (!summary.isVipUnlimitedTier) {
            item(key = "missions_pro_boost_upsell") {
                Surface(
                    onClick = onOpenPlans,
                    shape = RoundedCornerShape(14.dp),
                    color = AerovantViolet.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = AerovantAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Upgrade to Pro for Unlimited AI Access + 2x VIP Mission Rewards",
                                color = colorScheme.onSurface,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Plans →",
                            color = AerovantCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // All 5 Real Daily Mission Cards
        items(summary.items, key = { it.mission.id }) { item ->
            DailyMissionCard(
                item = item,
                isGuestMode = isGuestMode,
                isBusy = isBusy,
                onClaim = { onClaimMission(item.mission) },
                onAction = { onActionTap(item.mission) },
                onSignIn = onSignInFromGuest
            )
        }
    }
}

@Composable
private fun DailyMissionCard(
    item: DailyMissionProgressItem,
    isGuestMode: Boolean,
    isBusy: Boolean,
    onClaim: () -> Unit,
    onAction: () -> Unit,
    onSignIn: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val icon: ImageVector = when (item.mission) {
        DailyMissionType.DAILY_CHECK_IN -> Icons.Rounded.LocalFireDepartment
        DailyMissionType.RUN_ONE_TOOL -> Icons.Rounded.AutoAwesome
        DailyMissionType.RUN_THREE_TOOLS -> Icons.Rounded.Bolt
        DailyMissionType.STUDENT_ZONE_RUN -> Icons.Rounded.School
        DailyMissionType.SHARE_INVITE -> Icons.Rounded.Share
    }
    val accent = when {
        item.isClaimed -> AerovantEmerald
        item.canClaim -> AerovantEmerald
        item.mission == DailyMissionType.DAILY_CHECK_IN -> AerovantAmber
        item.mission == DailyMissionType.STUDENT_ZONE_RUN -> AerovantViolet
        else -> colorScheme.primary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mission_card_${item.mission.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(
            width = if (item.canClaim) 1.5.dp else 1.dp,
            color = if (item.canClaim) AerovantEmerald.copy(alpha = 0.75f) else colorScheme.outline.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (item.isClaimed) Icons.Rounded.CheckCircle else icon,
                        contentDescription = item.mission.title,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.mission.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AerovantAmber.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "+${item.rewardCredits} Cr${if (item.isVipBoosted) " • 2x" else ""}",
                                color = AerovantAmber,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = item.mission.description,
                        fontSize = 11.sp,
                        color = colorScheme.onSurfaceVariant,
                        lineHeight = 15.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { item.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = accent,
                        trackColor = colorScheme.outline.copy(alpha = 0.25f)
                    )
                    Text(
                        text = "Progress: ${item.currentCount}/${item.targetCount}",
                        fontSize = 10.sp,
                        color = colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }

                when {
                    isGuestMode -> {
                        OutlinedButton(
                            onClick = onSignIn,
                            modifier = Modifier.height(40.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Sign In", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    item.isClaimed -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AerovantEmerald.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "CLAIMED ✓",
                                color = AerovantEmerald,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    item.canClaim -> {
                        Button(
                            onClick = onClaim,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = AerovantEmerald),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("claim_mission_${item.mission.id}")
                        ) {
                            Text(
                                text = "Claim +${item.rewardCredits} Cr",
                                color = Color(0xFF03231A),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                    else -> {
                        OutlinedButton(
                            onClick = onAction,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Text(
                                text = item.mission.actionHint,
                                color = colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferralRewardsTabContent(
    wallet: UserWallet?,
    personalCode: String,
    isGuestMode: Boolean,
    isVipTier: Boolean,
    isBusy: Boolean,
    referralRecords: List<ReferralRecord>,
    verifiedReferralCount: Int,
    onCopyCode: () -> Unit,
    onShareInvite: () -> Unit,
    onRedeemReferralCode: (code: String, onDone: (Boolean, String) -> Unit) -> Unit,
    onClaimMilestone: (ReferralMilestoneSpec) -> Unit,
    onSignInFromGuest: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var friendCodeInput by rememberSaveable { mutableStateOf("") }
    var redeemStatusMessage by remember { mutableStateOf<String?>(null) }
    var redeemSuccess by remember { mutableStateOf(false) }
    var isRedeeming by remember { mutableStateOf(false) }

    val alreadyRedeemed = !wallet?.referredByUid.isNullOrBlank()
    val claimedMilestones = remember(wallet?.claimedReferralMilestoneIds) {
        wallet?.claimedReferralMilestoneIds?.toSet().orEmpty()
    }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    fun submitCode() {
        if (isGuestMode || wallet == null) {
            onSignInFromGuest()
            return
        }
        val normalized = ReferralRewardsPolicy.normalizeCode(friendCodeInput)
        if (!ReferralRewardsPolicy.isValidCodeFormat(normalized)) {
            redeemSuccess = false
            redeemStatusMessage = "Enter a valid friend code in AERO-XXXXXX format."
            return
        }
        if (normalized.equals(personalCode, ignoreCase = true)) {
            redeemSuccess = false
            redeemStatusMessage = "You cannot redeem your own personal referral code."
            return
        }
        isRedeeming = true
        redeemStatusMessage = null
        onRedeemReferralCode(normalized) { ok, msg ->
            isRedeeming = false
            redeemSuccess = ok
            redeemStatusMessage = msg
            if (ok) friendCodeInput = ""
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Personal Referral Code & Share Card
        item(key = "referral_personal_code_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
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
                            Brush.verticalGradient(
                                listOf(
                                    AerovantElectricBlue.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(AerovantElectricBlue, AerovantViolet))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GroupAdd,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "INVITE FRIENDS • EARN BONUS CREDITS",
                                color = AerovantCyan,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Share Your Personal Code",
                                color = colorScheme.onSurface,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                        }
                    }

                    Text(
                        text = "Friends receive +${ReferralRewardsPolicy.INVITEE_SIGNUP_BONUS_CREDITS} AI credits instantly when they redeem your code, and every verified invite unlocks your referral milestone bonuses (2x for Pro & Owner).",
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )

                    // Code Display Box
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colorScheme.background.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "YOUR INVITE CODE",
                                    color = colorScheme.onSurfaceVariant,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.9.sp
                                )
                                Text(
                                    text = if (isGuestMode) "SIGN IN TO UNLOCK" else personalCode,
                                    color = colorScheme.onSurface,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 20.sp,
                                    letterSpacing = 1.5.sp,
                                    modifier = Modifier.testTag("referral_personal_code_text")
                                )
                            }
                            IconButton(
                                onClick = onCopyCode,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("referral_copy_code_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy personal referral code",
                                    tint = AerovantCyan
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCopyCode,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Code", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        Button(
                            onClick = onShareInvite,
                            colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("referral_share_invite_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Invite", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // 2. Redeem a Friend's Invite Code Card
        item(key = "referral_redeem_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Redeem,
                            contentDescription = null,
                            tint = AerovantEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Have a Friend's Invite Code?",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = colorScheme.onSurface
                        )
                    }

                    if (alreadyRedeemed) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AerovantEmerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = AerovantEmerald)
                                Text(
                                    text = "Welcome referral bonus already applied to your account ✓",
                                    color = AerovantEmerald,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = friendCodeInput,
                            onValueChange = { raw ->
                                friendCodeInput = raw.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(11)
                                redeemStatusMessage = null
                            },
                            label = { Text("Enter Code (e.g. AERO-7K4M2P)") },
                            singleLine = true,
                            enabled = !isRedeeming && !isGuestMode,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { submitCode() }),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AerovantCyan,
                                unfocusedBorderColor = colorScheme.outline.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("referral_redeem_input")
                        )

                        if (!redeemStatusMessage.isNullOrBlank()) {
                            Text(
                                text = redeemStatusMessage!!,
                                color = if (redeemSuccess) AerovantEmerald else AerovantRose,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(
                            onClick = ::submitCode,
                            enabled = !isRedeeming && !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = AerovantEmerald),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("referral_redeem_submit_button")
                        ) {
                            if (isRedeeming) {
                                CircularProgressIndicator(
                                    color = Color(0xFF03231A),
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                val bonus = if (isVipTier) {
                                    ReferralRewardsPolicy.INVITEE_SIGNUP_BONUS_CREDITS * 2
                                } else {
                                    ReferralRewardsPolicy.INVITEE_SIGNUP_BONUS_CREDITS
                                }
                                Text(
                                    text = if (isGuestMode) "Sign In to Redeem Code" else "Redeem Code for +$bonus Credits",
                                    color = Color(0xFF03231A),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Referral Milestone Ladder
        item(key = "referral_milestones_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "REFERRAL MILESTONES",
                    color = AerovantCyan,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "$verifiedReferralCount Verified Invites",
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        items(ReferralRewardsPolicy.milestones, key = { it.id }) { ms ->
            val reached = verifiedReferralCount >= ms.requiredReferrals
            val claimed = ms.id in claimedMilestones
            val reward = if (isVipTier) ms.rewardCredits * 2 else ms.rewardCredits
            val frac = (verifiedReferralCount.toFloat() / ms.requiredReferrals.toFloat()).coerceIn(0f, 1f)

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    if (reached && !claimed) AerovantAmber.copy(alpha = 0.7f) else colorScheme.outline.copy(alpha = 0.45f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = ms.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = AerovantViolet.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = ms.badgeTitle,
                                    color = AerovantViolet,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = if (reached) AerovantEmerald else colorScheme.primary,
                            trackColor = colorScheme.outline.copy(alpha = 0.25f)
                        )
                        Text(
                            text = "${verifiedReferralCount.coerceAtMost(ms.requiredReferrals)}/${ms.requiredReferrals} friends invited • Reward: +$reward Cr",
                            fontSize = 11.sp,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    when {
                        claimed -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = AerovantEmerald.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "UNLOCKED ✓",
                                    color = AerovantEmerald,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                        reached && !isGuestMode -> {
                            Button(
                                onClick = { onClaimMilestone(ms) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = AerovantAmber),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("claim_milestone_${ms.id}")
                            ) {
                                Text(
                                    text = "Claim +$reward",
                                    color = Color(0xFF1F1300),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        else -> {
                            Text(
                                text = "+$reward Cr",
                                color = colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // 4. Verified Referral History
        item(key = "referral_history_header") {
            Text(
                text = "INVITED FRIENDS HISTORY (${referralRecords.size})",
                color = AerovantCyan,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                letterSpacing = 1.sp
            )
        }

        if (referralRecords.isEmpty()) {
            item(key = "referral_history_empty") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No Invited Friends Yet",
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "Share your code $personalCode — every friend who redeems it appears here automatically.",
                            fontSize = 12.sp,
                            color = colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(referralRecords, key = { it.id.ifBlank { it.inviteeUid } }) { rec ->
                val dateLabel = rec.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Verified"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.surface,
                    border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rec.inviteeAlias.ifBlank { "AEROVANT Member" },
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "Joined via ${rec.referralCode} • $dateLabel",
                                fontSize = 11.sp,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AerovantEmerald.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "VERIFIED",
                                color = AerovantEmerald,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
