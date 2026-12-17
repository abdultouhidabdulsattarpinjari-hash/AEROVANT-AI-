package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HuggingFaceMediaRepository
import com.example.model.DashboardCatalog
import com.example.model.DashboardToolCategory
import com.example.model.RewardsHubTab
import com.example.model.SubscriptionTier
import com.example.model.ToolDefinition
import com.example.model.UserWallet
import com.example.model.shouldShowBannerAds
import com.example.ui.components.AnimatedRollingMetricText
import com.example.ui.components.AnimatedRollingNumberText
import com.example.ui.components.CreditAlertLevel
import com.example.ui.components.CreditThresholdAlertBanner
import com.example.ui.components.CreditUsageAlertState
import com.example.ui.components.DashboardCategoryBentoGrid
import com.example.ui.components.DashboardEmptySearchCard
import com.example.ui.components.DashboardQuickVideoStudioCard
import com.example.ui.components.DashboardRewardsAndMissionsSection
import com.example.ui.components.DashboardStudentZoneCard
import com.example.ui.components.DashboardSuitesQuickRow
import com.example.ui.components.DashboardToolGridRow
import com.example.ui.components.DashboardToolsSearchAndFilterBar
import com.example.ui.components.DashboardWalletStripCard
import com.example.ui.components.ToolMotionSpecs
import com.example.ui.components.UnityBannerStrip
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantViolet

/**
 * Main Dashboard Screen featuring all 88 AI Tools categorized into:
 * - Productivity (15)
 * - Creator (40)
 * - Business (16)
 * - Studio (17)
 *
 * Uses adaptive responsive columns (2-column portrait phone, 3-column tablet/foldable)
 * and virtualized LazyColumn rows for buttery 60 FPS scrolling across all 88 tools.
 */
@Composable
fun DashboardScreen(
    userWallet: UserWallet?,
    creditAlertState: CreditUsageAlertState = CreditUsageAlertState(),
    onDismissCreditAlert: () -> Unit = {},
    onOpenTool: (ToolDefinition) -> Unit,
    onQuickGenerateVideo: (prompt: String, stylePreset: String, outputMode: String) -> Unit,
    onOpenStudentZone: () -> Unit = {},
    onOpenSecuritySuite: () -> Unit = {},
    onOpenCollegeRights: () -> Unit = {},
    onOpenVideoEditor: () -> Unit = {},
    onOpenAdvancedAiLab: () -> Unit = {},
    onNavigateToTools: () -> Unit,
    onNavigateToChat: () -> Unit,
    onNavigateToPlans: () -> Unit,
    onOpenThemeStore: () -> Unit = {},
    onOpenIconStore: () -> Unit = {},
    onOpenRoadmap: () -> Unit = {},
    verifiedReferralCount: Int = 0,
    onOpenRewardsHub: (RewardsHubTab) -> Unit = {},
    isGuestMode: Boolean = false,
    announcementBanner: String = "",
    onSignInFromGuest: () -> Unit = {},
    onClaimDailyCredits: () -> Unit,
    onClaimStreak: () -> Unit,
    onWatchAd: () -> Unit,
    onQuickWatchRewardedAd: () -> Unit = onWatchAd
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val hasValidHfToken = remember(context) { HuggingFaceMediaRepository.hasValidToken(context) }
    val tier = SubscriptionTier.fromId(userWallet?.planId ?: "free")

    var selectedCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val selectedCategory: DashboardToolCategory? = remember(selectedCategoryId) {
        DashboardToolCategory.entries.firstOrNull { it.id == selectedCategoryId }
    }

    val filteredTools by remember(searchQuery, selectedCategory) {
        derivedStateOf {
            DashboardCatalog.searchTools(
                query = searchQuery,
                selectedCategory = selectedCategory
            )
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .testTag("main_dashboard_screen")
    ) {
        val isWideScreen = maxWidth >= 600.dp
        val toolColumns = if (isWideScreen) 3 else 2
        val toolRows = remember(filteredTools, toolColumns) {
            filteredTools.chunked(toolColumns)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(bottom = 104.dp)
        ) {
            // 1. Atmospheric Branded Header & Action Pills
            item(key = "dashboard_hero_header") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    colorScheme.primary.copy(alpha = 0.14f),
                                    colorScheme.background
                                )
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(colorScheme.primary.copy(alpha = 0.15f))
                                    .border(
                                        1.dp,
                                        colorScheme.primary.copy(alpha = 0.4f),
                                        RoundedCornerShape(50)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(AerovantCyan)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                AnimatedRollingMetricText(
                                    text = "${DashboardCatalog.TOTAL_DASHBOARD_TOOLS} AI TOOLS • 4 CATEGORIES",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.primary,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.7.sp
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colorScheme.surface,
                                    border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .clickable { onNavigateToChat() }
                                        .testTag("dashboard_quick_chat_button")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ChatBubbleOutline,
                                            contentDescription = "Open AI Chat",
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colorScheme.surface,
                                    border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .clickable { onOpenThemeStore() }
                                        .testTag("dashboard_theme_store_button")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Palette,
                                            contentDescription = "Open Theme Store",
                                            tint = AerovantCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colorScheme.surface,
                                    border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .clickable { onNavigateToPlans() }
                                        .testTag("dashboard_credits_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bolt,
                                            contentDescription = "Credits",
                                            tint = AerovantAmber,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        if (userWallet?.isOwner == true) {
                                            Text(
                                                text = "∞",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                        } else {
                                            AnimatedRollingNumberText(
                                                value = userWallet?.creditsBalance ?: 50,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "AEROVANT AI Hub",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colorScheme.onBackground,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "88 specialized AI tools across Productivity, Creator, Business, and Studio.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Quick Ecosystem Strip (Themes, Icons, Roadmap, Full Directory)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickShortcutChip(
                                label = "108+ Themes",
                                accent = AerovantViolet,
                                onClick = onOpenThemeStore,
                                testTag = "dashboard_quick_themes",
                                modifier = Modifier.weight(1f)
                            )
                            QuickShortcutChip(
                                label = "50 Icons",
                                accent = AerovantCyan,
                                onClick = onOpenIconStore,
                                testTag = "dashboard_quick_icons",
                                modifier = Modifier.weight(1f)
                            )
                            QuickShortcutChip(
                                label = "2027 Plan",
                                accent = AerovantAmber,
                                onClick = onOpenRoadmap,
                                testTag = "dashboard_quick_roadmap",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 2. Contextual Banners (Guest Mode / Announcement / Credit Threshold Alert)
            if (isGuestMode) {
                item(key = "dashboard_guest_banner") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .testTag("dashboard_guest_banner"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        border = BorderStroke(1.dp, AerovantAmber.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Guest Preview Mode", color = AerovantAmber, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(
                                    "Explore all 88 tools & preview themes. Sign in to save & unlock.",
                                    color = colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = onSignInFromGuest,
                                colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Sign In", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else if (announcementBanner.isNotBlank()) {
                item(key = "dashboard_announcement_banner") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .clickable { onOpenRoadmap() },
                        shape = RoundedCornerShape(12.dp),
                        color = colorScheme.surface,
                        border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = announcementBanner,
                            color = AerovantCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            if (creditAlertState.level != CreditAlertLevel.NONE) {
                item(key = "dashboard_credit_alert") {
                    CreditThresholdAlertBanner(
                        alertState = creditAlertState,
                        onUpgradePlan = onNavigateToPlans,
                        onClaimDailyCredits = onClaimDailyCredits,
                        onWatchAd = onQuickWatchRewardedAd,
                        onDismiss = onDismissCreditAlert,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    )
                }
            }

            // 2b. Featured Referral Rewards & Daily Missions Banner + Quick Cards
            item(key = "dashboard_rewards_and_missions_section") {
                DashboardRewardsAndMissionsSection(
                    userWallet = userWallet,
                    isGuestMode = isGuestMode,
                    verifiedReferralCount = verifiedReferralCount,
                    onOpenRewardsHub = onOpenRewardsHub,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
            }

            // 2c. Featured AI Advanced Lab Card (35 Pro & Frontier AI Tools)
            item(key = "dashboard_advanced_ai_lab_banner") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .clickable { onOpenAdvancedAiLab() }
                        .testTag("dashboard_advanced_ai_lab_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        AerovantViolet.copy(alpha = 0.18f),
                                        AerovantElectricBlue.copy(alpha = 0.12f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AnimatedRollingMetricText(
                                text = "AI ADVANCED LAB • 35 PRO TOOLS",
                                color = AerovantCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = "Deep Reasoning, Architecture & Prompt Lab",
                                color = colorScheme.onSurface,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "System Architect, Code Debugger, SQL Optimizer, Security Audits & Multi-Agent workflows.",
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = onOpenAdvancedAiLab,
                            colors = ButtonDefaults.buttonColors(containerColor = AerovantViolet),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("dashboard_open_advanced_lab_button")
                        ) {
                            Text("Open Lab", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }

            // 3. 4-Category Interactive Bento Grid (Productivity, Creator, Business, Studio)
            item(key = "dashboard_4_category_bento") {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "CATEGORIES",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable { onNavigateToTools() }
                                .padding(vertical = 4.dp)
                                .testTag("dashboard_all_directory_link")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Full Directory →",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    DashboardCategoryBentoGrid(
                        selectedCategory = selectedCategory,
                        onSelectCategory = { cat -> selectedCategoryId = cat?.id },
                        isWideScreen = isWideScreen
                    )
                }
            }

            // 4. Compact Wallet, Streak & Quick Studio / Student Zone Strip
            item(key = "dashboard_wallet_and_studios") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardWalletStripCard(
                        userWallet = userWallet,
                        tier = tier,
                        onNavigateToPlans = onNavigateToPlans,
                        onClaimDailyCredits = onClaimDailyCredits,
                        onClaimStreak = onClaimStreak,
                        onWatchAd = onWatchAd,
                        onQuickWatchRewardedAd = onQuickWatchRewardedAd
                    )
                    DashboardQuickVideoStudioCard(
                        hasValidHfToken = hasValidHfToken,
                        onQuickGenerateVideo = onQuickGenerateVideo,
                        onOpenVideoEditor = onOpenVideoEditor
                    )
                    DashboardStudentZoneCard(onOpenStudentZone = onOpenStudentZone)
                    DashboardSuitesQuickRow(
                        onOpenSecuritySuite = onOpenSecuritySuite,
                        onOpenCollegeRights = onOpenCollegeRights,
                        onOpenVideoEditor = onOpenVideoEditor
                    )
                }
            }

            // 5. Unity Banner Strip (only when banner ads are eligible)
            if (userWallet.shouldShowBannerAds()) {
                item(key = "dashboard_unity_banner") {
                    Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                        UnityBannerStrip(onRemoveAdsClick = onNavigateToPlans)
                    }
                }
            }

            // 6. Search Bar + 4-Category Filter Chips for the 88 AI Tools
            item(key = "dashboard_search_and_chips") {
                DashboardToolsSearchAndFilterBar(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    selectedCategory = selectedCategory,
                    onSelectCategory = { cat -> selectedCategoryId = cat?.id },
                    matchingCount = filteredTools.size,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }

            // 7. Virtualized 88 AI Tools Grid Rows (or Empty State)
            if (toolRows.isEmpty()) {
                item(key = "dashboard_empty_search") {
                    DashboardEmptySearchCard(
                        query = searchQuery,
                        onResetFilters = {
                            searchQuery = ""
                            selectedCategoryId = null
                        }
                    )
                }
            } else {
                val filterKey = "${selectedCategory?.id ?: "all"}_${searchQuery.trim().lowercase()}"
                items(
                    count = toolRows.size,
                    key = { idx -> toolRows[idx].joinToString("_") { it.id } }
                ) { rowIndex ->
                    val rowTools = toolRows[rowIndex]
                    DashboardToolGridRow(
                        tools = rowTools,
                        columns = toolColumns,
                        onOpenTool = onOpenTool,
                        rowIndex = rowIndex,
                        animationScopeKey = filterKey,
                        modifier = Modifier.animateItem(
                            fadeInSpec = ToolMotionSpecs.GridFadeSpring,
                            placementSpec = ToolMotionSpecs.GridPlacementSpring,
                            fadeOutSpec = ToolMotionSpecs.GridFadeSpring
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickShortcutChip(
    label: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedRollingMetricText(
                text = label,
                color = colorScheme.onSurface,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
