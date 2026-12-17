package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.example.ads.AdMobManager
import com.example.ads.UnityAdsManager
import com.example.model.StreakRewardPolicy
import com.example.model.SubscriptionTier
import com.example.model.UserWallet
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantViolet

private val DASHBOARD_VIDEO_STYLE_PRESETS = listOf(
    "Real Woman Cinema",
    "Cinematic Realism",
    "Bollywood Dramatic",
    "4K Nature Drone",
    "Cyberpunk Neon"
)

private val DASHBOARD_VIDEO_OUTPUT_MODES = listOf(
    "Real-Time 1080p MP4 (3-Scene Cinema AI)",
    "Seedance 1.0 Cloud / 1080p Cinema MP4",
    "Seedance Pro + Seedream 3-Scene 1080p MP4",
    "Fast 1080p MP4 (Gemini Nano Banana Pro)",
    "Free 1080p MP4 (FLUX Realism Cinema)",
    "Free 1080p MP4 (FLUX 3D / Anime)",
    "Free 1080p MP4 (AI Horde Unlimited)",
    "Real MP4 Video (HF Wan 2.1/2.2)",
    "Director Prompt Blueprint"
)

/**
 * Compact Credits, Daily Streak & Live Ads Hub card integrated cleanly into the Main Dashboard.
 */
@Composable
fun DashboardWalletStripCard(
    userWallet: UserWallet?,
    tier: SubscriptionTier,
    onNavigateToPlans: () -> Unit,
    onClaimDailyCredits: () -> Unit,
    onClaimStreak: () -> Unit,
    onWatchAd: () -> Unit,
    onQuickWatchRewardedAd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val todayDate = StreakRewardPolicy.todayDateString()
    val yesterdayDate = StreakRewardPolicy.yesterdayDateString()
    val checkedInToday = StreakRewardPolicy.hasCheckedInToday(userWallet, todayDate)
    val activeStreak = StreakRewardPolicy.effectiveStreakCount(userWallet, todayDate, yesterdayDate)
    val nextStreakDay = StreakRewardPolicy.nextClaimableDay(userWallet, todayDate, yesterdayDate)
    val nextStreakReward = StreakRewardPolicy.rewardForStreakDay(
        if (checkedInToday) activeStreak.coerceAtLeast(1L) else nextStreakDay
    )
    val adInventory by AdMobManager.inventoryState.collectAsState()
    val unityInventory by UnityAdsManager.inventoryState.collectAsState()
    val combinedReady = adInventory.readyCount + unityInventory.readyCount
    val combinedTotal = adInventory.totalSlotsCount + unityInventory.totalSlotsCount

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(listOf(colorScheme.outline, colorScheme.primary.copy(alpha = 0.45f)))
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "Credits balance",
                        tint = AerovantAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        if (userWallet?.isOwner == true) {
                            Text(
                                text = "∞ UNLIMITED",
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                                fontWeight = FontWeight.ExtraBold
                            )
                        } else {
                            AnimatedRollingNumberText(
                                value = userWallet?.creditsBalance ?: 50,
                                suffix = " Credits",
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        if (activeStreak > 0L) {
                            AnimatedRollingNumberText(
                                value = activeStreak,
                                suffix = "-day streak active",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        } else {
                            Text(
                                text = "Claim daily bonus & streak",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (tier.isPro || userWallet?.isOwner == true) AerovantViolet.copy(alpha = 0.2f) else colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(AerovantViolet, AerovantCyan))),
                    modifier = Modifier.clickable { onNavigateToPlans() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = "Subscription plan",
                            tint = if (tier.isPro || userWallet?.isOwner == true) AerovantViolet else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (userWallet?.isOwner == true) "OWNER" else tier.displayName.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_streak_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onClaimStreak,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .testTag("dashboard_streak_button"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (checkedInToday) AerovantEmerald.copy(alpha = 0.2f) else AerovantViolet.copy(alpha = 0.24f),
                        contentColor = if (checkedInToday) AerovantEmerald else AerovantViolet
                    )
                ) {
                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    if (checkedInToday) {
                        Text(
                            text = "Streak ✓",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        AnimatedRollingNumberText(
                            value = nextStreakReward.credits,
                            prefix = "+",
                            suffix = " Cr",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Button(
                    onClick = onClaimDailyCredits,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AerovantCyan.copy(alpha = 0.2f),
                        contentColor = AerovantCyan
                    )
                ) {
                    Text("+50 Daily", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onQuickWatchRewardedAd,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .testTag("dashboard_watch_ad_button"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AerovantEmerald.copy(alpha = 0.2f),
                        contentColor = AerovantEmerald
                    )
                ) {
                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("+15 Ad", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(AerovantEmerald.copy(alpha = 0.1f))
                    .border(1.dp, AerovantEmerald.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                    .clickable { onWatchAd() }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("dashboard_admob_hub_card"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedRollingMetricText(
                    text = "Live Ads Hub • $combinedReady/$combinedTotal Ready • Passes: ${userWallet?.freeToolPasses ?: 0}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AerovantEmerald,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Open →",
                    style = MaterialTheme.typography.labelSmall,
                    color = AerovantCyan,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Expandable Quick Cinematic Video Studio launcher preserving 1-tap video generation on the Dashboard.
 */
@Composable
fun DashboardQuickVideoStudioCard(
    hasValidHfToken: Boolean,
    onQuickGenerateVideo: (prompt: String, stylePreset: String, outputMode: String) -> Unit,
    onOpenVideoEditor: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }
    var videoPrompt by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf(DASHBOARD_VIDEO_STYLE_PRESETS.first()) }
    var selectedMode by remember {
        mutableStateOf(
            if (hasValidHfToken) "Real MP4 Video (HF Wan 2.1/2.2)" else DASHBOARD_VIDEO_OUTPUT_MODES.first()
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(AerovantCyan.copy(alpha = 0.5f), AerovantViolet.copy(alpha = 0.5f)))
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 2.dp)
                    .testTag("dashboard_video_studio_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(AerovantCyan, AerovantViolet))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MovieCreation,
                            contentDescription = "Quick AI Video Studio",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Quick AI Video Studio",
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Seedance • Seedream • FLUX • Wan MP4",
                            style = MaterialTheme.typography.labelSmall,
                            color = AerovantCyan,
                            fontSize = 11.sp
                        )
                    }
                }

                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse video studio" else "Expand video studio",
                    tint = colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    OutlinedTextField(
                        value = videoPrompt,
                        onValueChange = { videoPrompt = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .testTag("home_video_prompt_input"),
                        placeholder = {
                            Text(
                                text = "Describe your video scene (e.g., Golden sunset drone shot, smooth slow-motion...)",
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colorScheme.surfaceVariant,
                            unfocusedContainerColor = colorScheme.surfaceVariant,
                            focusedBorderColor = AerovantCyan,
                            unfocusedBorderColor = colorScheme.outline
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DASHBOARD_VIDEO_STYLE_PRESETS) { style ->
                            FilterChip(
                                selected = selectedStyle == style,
                                onClick = { selectedStyle = style },
                                label = { Text(style, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AerovantElectricBlue,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DASHBOARD_VIDEO_OUTPUT_MODES) { mode ->
                            val shortLabel = when {
                                mode.contains("Seedance Pro", ignoreCase = true) -> "Seedance Pro"
                                mode.contains("Seedance", ignoreCase = true) -> "Seedance 1.0"
                                mode.contains("3-Scene") -> "3-Scene AI MP4"
                                mode.contains("Gemini Nano") -> "Gemini Pro MP4"
                                mode.contains("FLUX Realism") -> "FLUX Real"
                                mode.contains("FLUX 3D") -> "3D / Anime"
                                mode.contains("AI Horde") -> "AI Horde"
                                mode.contains("HF Wan") -> "HF Wan Cloud"
                                else -> "Director Script"
                            }
                            FilterChip(
                                selected = selectedMode == mode,
                                onClick = { selectedMode = mode },
                                label = { Text(shortLabel, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AerovantViolet,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            val effectivePrompt = videoPrompt.trim().ifEmpty {
                                "Cinematic scene in golden hour light, 85mm anamorphic lens, smooth dolly camera"
                            }
                            onQuickGenerateVideo(effectivePrompt, selectedStyle, selectedMode)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("home_generate_video_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AerovantElectricBlue,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate Cinema Video", fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    androidx.compose.material3.OutlinedButton(
                        onClick = onOpenVideoEditor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("dashboard_open_pro_video_editor_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.5f))
                    ) {
                        Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = AerovantCyan, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Pro Video Editor (Timeline & VFX)", color = AerovantCyan, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

/**
 * Compact Student Zone (55 AI Tools) entry card on the Main Dashboard.
 */
@Composable
fun DashboardStudentZoneCard(
    onOpenStudentZone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpenStudentZone() }
            .testTag("dashboard_student_zone_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(listOf(AerovantElectricBlue, AerovantCyan, AerovantViolet))
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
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
                        imageVector = Icons.Rounded.School,
                        contentDescription = "Student Zone",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Student Zone • 100 AI Tools",
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "10 categories: Math, Coding, Science, Exam Prep & Study Tracker",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onOpenStudentZone,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("dashboard_open_student_zone_button"),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AerovantViolet, contentColor = Color.White)
            ) {
                Text("Open →", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun DashboardSuitesQuickRow(
    onOpenSecuritySuite: () -> Unit,
    onOpenCollegeRights: () -> Unit,
    onOpenVideoEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            onClick = onOpenSecuritySuite,
            shape = RoundedCornerShape(14.dp),
            color = colorScheme.surface,
            border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.45f)),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dashboard_open_security_suite")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Security AI", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                Text("100 Tools", fontSize = 10.sp, color = AerovantEmerald, fontWeight = FontWeight.SemiBold)
            }
        }
        Surface(
            onClick = onOpenCollegeRights,
            shape = RoundedCornerShape(14.dp),
            color = colorScheme.surface,
            border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.45f)),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dashboard_open_college_rights")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Rights AI", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                Text("20 Legal Tools", fontSize = 10.sp, color = AerovantViolet, fontWeight = FontWeight.SemiBold)
            }
        }
        Surface(
            onClick = onOpenVideoEditor,
            shape = RoundedCornerShape(14.dp),
            color = colorScheme.surface,
            border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.45f)),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dashboard_open_video_editor")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Video Editor", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                Text("Timeline • VFX", fontSize = 10.sp, color = AerovantCyan, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
