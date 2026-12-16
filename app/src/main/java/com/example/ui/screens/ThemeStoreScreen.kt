package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AerovantThemeAppearanceMode
import com.example.model.AerovantThemeCatalog
import com.example.model.AerovantThemeCollection
import com.example.model.AerovantThemeSpec
import com.example.model.CustomThemePreset
import com.example.model.ExtendedThemeEntitlementPolicy
import com.example.model.PaymentConfig
import com.example.model.PlatformAdminConfig
import com.example.model.SubscriptionTier
import com.example.model.ThemeRewardHistoryEntry
import com.example.model.UserWallet
import com.example.ui.components.AnimatedRollingMetricText
import com.example.ui.components.CustomThemeStudioDialog
import com.example.ui.components.ThemeLivePreviewPanel
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantDeepNavy
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary
import com.example.ui.theme.AerovantViolet

/**
 * Unified 108+ Premium Themes Store with:
 * - All 10 flagship themes + Funny Pro, Fashion Pro, Cricket Pro, Football Pro & 11 curated collections
 * - Interactive Live Preview before applying
 * - Ultra / Ultra Pro / Owner Master Custom Theme Studio
 * - Rewarded Ads Theme Unlock (10 completed ads = 1 standard theme, max 10/day)
 * - Individual Theme UPI Checkout (strict PENDING admin verification)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeStoreScreen(
    wallet: UserWallet?,
    activeThemeSpec: AerovantThemeSpec,
    hasOwnerMasterAccess: Boolean,
    isGuestMode: Boolean,
    customPresets: List<CustomThemePreset>,
    rewardHistory: List<ThemeRewardHistoryEntry>,
    platformConfig: PlatformAdminConfig,
    paymentConfig: PaymentConfig,
    appearanceMode: AerovantThemeAppearanceMode,
    entitlementBanner: String?,
    isApplyingTheme: Boolean,
    onApplyThemeSpec: (AerovantThemeSpec, (Boolean, String) -> Unit) -> Unit,
    onSaveCustomPreset: (CustomThemePreset) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onWatchRewardedAdForTheme: (AerovantThemeSpec) -> Unit,
    onBuySingleTheme: (AerovantThemeSpec) -> Unit,
    onSelectAppearanceMode: (AerovantThemeAppearanceMode) -> Unit,
    onUpgradePlan: () -> Unit,
    onSignInFromGuest: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val isSystemDark = isSystemInDarkTheme()
    val effectiveWallet = remember(wallet, hasOwnerMasterAccess) {
        if (hasOwnerMasterAccess && wallet != null) wallet.copy(isOwner = true) else wallet
    }
    val hasProAccess = hasOwnerMasterAccess || ExtendedThemeEntitlementPolicy.hasProThemeCollectionAccess(effectiveWallet)
    val hasUltraStudioAccess = hasOwnerMasterAccess || ExtendedThemeEntitlementPolicy.hasUltraCustomStudioAccess(effectiveWallet)
    val unlockedCount = if (hasOwnerMasterAccess) AerovantThemeCatalog.allThemes.size else ExtendedThemeEntitlementPolicy.unlockedThemeCount(effectiveWallet)

    var selectedCollection by remember { mutableStateOf<AerovantThemeCollection?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var previewSpec by remember(activeThemeSpec.id) { mutableStateOf(activeThemeSpec) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var showCustomStudio by remember { mutableStateOf(false) }

    val customSpecs = remember(customPresets) { customPresets.map { it.toThemeSpec() } }
    val filteredThemes = remember(selectedCollection, searchQuery, customSpecs) {
        val base = when (selectedCollection) {
            null -> AerovantThemeCatalog.allThemes + customSpecs
            AerovantThemeCollection.CUSTOM -> customSpecs
            else -> AerovantThemeCatalog.themesInCollection(selectedCollection!!)
        }
        val q = searchQuery.trim()
        if (q.isBlank()) base else base.filter {
            it.displayName.contains(q, ignoreCase = true) ||
                it.collection.displayName.contains(q, ignoreCase = true) ||
                it.shortTagline.contains(q, ignoreCase = true)
        }
    }

    val previewUnlocked = hasOwnerMasterAccess ||
        ExtendedThemeEntitlementPolicy.isThemeUnlocked(previewSpec, effectiveWallet)
    val previewTokens = remember(previewSpec, appearanceMode, isSystemDark) {
        previewSpec.resolveTokens(appearanceMode, isSystemDark)
    }
    val isPreviewApplied = previewSpec.id == activeThemeSpec.id
    val currentTier = SubscriptionTier.fromId(wallet?.planId ?: "free")

    val requiredAds = platformConfig.rewardedAdsPerTheme.coerceIn(1, 50)
    val dailyMaxAds = platformConfig.maxRewardedAdsPerDay.coerceIn(1, 50)
    val adsInCycle = (wallet?.themeRewardAdsProgress ?: 0L).toInt().coerceIn(0, requiredAds)
    val remainingDaily = ExtendedThemeEntitlementPolicy.remainingDailyRewardAds(
        wallet = wallet,
        dailyMaxAds = dailyMaxAds
    )

    Scaffold(
        containerColor = AerovantDeepNavy,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        AnimatedRollingMetricText(
                            text = "Theme Store (${AerovantThemeCatalog.allThemes.size}+)",
                            color = AerovantTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            "Personalize your AEROVANT experience",
                            color = AerovantTextMuted,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("theme_store_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AerovantTextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AerovantNavyCard)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("theme_store_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Plan & Theme Status Banner
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, AerovantElectricBlue.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                AnimatedRollingMetricText(
                                    text = when {
                                        hasOwnerMasterAccess -> "OWNER MASTER • ALL ${AerovantThemeCatalog.allThemes.size}+ & FUTURE THEMES"
                                        isGuestMode -> "GUEST PREVIEW MODE • MIDNIGHT PRO ONLY"
                                        else -> "${currentTier.displayName.uppercase()} PLAN • $unlockedCount/${AerovantThemeCatalog.allThemes.size} UNLOCKED"
                                    },
                                    color = AerovantCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Active Theme: ${activeThemeSpec.displayName}",
                                    color = AerovantTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                            if (!hasProAccess) {
                                Button(
                                    onClick = if (isGuestMode) onSignInFromGuest else onUpgradePlan,
                                    colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("theme_store_upgrade_btn")
                                ) {
                                    Text(if (isGuestMode) "Sign In" else "Upgrade", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (!entitlementBanner.isNullOrBlank()) {
                            Text(entitlementBanner, color = Color(0xFFFBBF24), fontSize = 11.sp)
                        }
                        if (!statusMessage.isNullOrBlank()) {
                            Text(statusMessage!!, color = Color(0xFF34D399), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }

                        // Appearance Mode Switcher
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AerovantThemeAppearanceMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = appearanceMode == mode,
                                    onClick = { onSelectAppearanceMode(mode) },
                                    label = { Text(mode.label, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
            }

            // Ultra Custom Theme Studio Launch Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.5f))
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
                                Icon(Icons.Default.Palette, contentDescription = null, tint = Color.White)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Ultra Custom Theme Studio",
                                    color = AerovantTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    if (hasUltraStudioAccess) {
                                        "Create custom colors, gradients, cards & nav styles (${customPresets.size} saved)"
                                    } else {
                                        "Exclusive to Ultra & Ultra Pro plans • Build unlimited custom themes"
                                    },
                                    color = AerovantTextMuted,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (hasUltraStudioAccess && platformConfig.customThemeStudioEnabled) {
                                    showCustomStudio = true
                                } else if (isGuestMode) {
                                    onSignInFromGuest()
                                } else {
                                    onUpgradePlan()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AerovantViolet),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("open_custom_studio_btn")
                        ) {
                            Text(if (hasUltraStudioAccess) "Open Studio" else "Unlock Ultra", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Live Preview Panel + Apply / Buy / Rewarded Ad Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThemeLivePreviewPanel(
                        previewSpec = previewSpec,
                        previewTokens = previewTokens,
                        isApplied = isPreviewApplied,
                        isUnlocked = previewUnlocked
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (previewUnlocked && !isGuestMode) {
                            Button(
                                onClick = {
                                    onApplyThemeSpec(previewSpec) { _, msg -> statusMessage = msg }
                                },
                                enabled = !isApplyingTheme && !isPreviewApplied,
                                colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("apply_theme_button")
                            ) {
                                if (isApplyingTheme) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (isPreviewApplied) "Applied" else "Apply Theme",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (isGuestMode) onSignInFromGuest()
                                    else if (previewSpec.isCustom) onUpgradePlan()
                                    else onBuySingleTheme(previewSpec)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("buy_single_theme_button")
                            ) {
                                Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    when {
                                        isGuestMode -> "Sign In to Unlock"
                                        previewSpec.isCustom -> "Upgrade to Ultra"
                                        else -> "Unlock ₹${paymentConfig.individualThemePriceInr} (UPI)"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            if (!isGuestMode) {
                                OutlinedButton(
                                    onClick = onUpgradePlan,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("upgrade_all_themes_button")
                                ) {
                                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Unlock All 108+", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Optional Rewarded Ad Theme Unlock Card (Free users only, standard locked themes only)
                    if (!hasProAccess && !isGuestMode && !previewUnlocked && !previewSpec.isCustom && platformConfig.rewardedAdsEnabled) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Earn '${previewSpec.displayName}' Free via Rewarded Ads",
                                        color = AerovantTextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "$adsInCycle/$requiredAds Ads",
                                        color = Color(0xFFFBBF24),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { adsInCycle.toFloat() / requiredAds.toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = Color(0xFFF59E0B),
                                    trackColor = AerovantNavySurface
                                )
                                Text(
                                    "Watch $requiredAds completed rewarded ads to unlock 1 eligible standard theme. Daily cap: ${dailyMaxAds - remainingDaily}/$dailyMaxAds watched today. Skipped or incomplete ads never count.",
                                    color = AerovantTextMuted,
                                    fontSize = 11.sp
                                )
                                Button(
                                    onClick = { onWatchRewardedAdForTheme(previewSpec) },
                                    enabled = remainingDaily > 0,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .testTag("watch_rewarded_ad_theme_btn")
                                ) {
                                    Icon(Icons.Default.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (remainingDaily > 0) "Watch Rewarded Ad ($remainingDaily left today)" else "Daily Ad Limit Reached",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                                if (rewardHistory.isNotEmpty()) {
                                    Text(
                                        "Earned via ads: ${rewardHistory.take(3).joinToString(", ") { it.themeName }}",
                                        color = Color(0xFF34D399),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Search & Collection Filter Bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search 108+ themes (Funny Pro, Cricket, Fashion, Football...)") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("theme_store_search")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCollection == null,
                            onClick = { selectedCollection = null },
                            label = {
                                AnimatedRollingMetricText(
                                    text = "All (${AerovantThemeCatalog.allThemes.size + customSpecs.size})",
                                    fontSize = 11.sp
                                )
                            }
                        )
                        AerovantThemeCollection.entries.forEach { coll ->
                            val collCount = remember(coll) { AerovantThemeCatalog.allThemes.count { it.collection == coll } }
                            FilterChip(
                                selected = selectedCollection == coll,
                                onClick = { selectedCollection = coll },
                                label = {
                                    AnimatedRollingMetricText(
                                        text = "${coll.displayName} ($collCount)",
                                        fontSize = 11.sp
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Responsive 2-Column Theme Grid
            val rows = filteredThemes.chunked(2)
            items(rows.size) { rowIndex ->
                val pair = rows[rowIndex]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { spec ->
                        val unlocked = hasOwnerMasterAccess ||
                            ExtendedThemeEntitlementPolicy.isThemeUnlocked(spec, effectiveWallet)
                        ThemeCatalogCard(
                            spec = spec,
                            isSelectedForPreview = previewSpec.id == spec.id,
                            isApplied = activeThemeSpec.id == spec.id,
                            isUnlocked = unlocked,
                            onClick = { previewSpec = spec },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showCustomStudio) {
        CustomThemeStudioDialog(
            savedPresets = customPresets,
            onSavePreset = { preset ->
                onSaveCustomPreset(preset)
                showCustomStudio = false
            },
            onDeletePreset = onDeleteCustomPreset,
            onApplySavedPreset = { preset ->
                val spec = preset.toThemeSpec()
                previewSpec = spec
                onApplyThemeSpec(spec) { _, msg -> statusMessage = msg }
                showCustomStudio = false
            },
            onDismiss = { showCustomStudio = false }
        )
    }
}

@Composable
private fun ThemeCatalogCard(
    spec: AerovantThemeSpec,
    isSelectedForPreview: Boolean,
    isApplied: Boolean,
    isUnlocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = spec.resolveTokens()
    val borderColor = when {
        isApplied -> AerovantCyan
        isSelectedForPreview -> AerovantElectricBlue
        else -> tokens.border.copy(alpha = 0.6f)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(AerovantNavyCard)
            .border(if (isSelectedForPreview || isApplied) 2.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
            .testTag("theme_card_${spec.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Unique Visual Preview Thumbnail
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(tokens.heroGradient))
                .padding(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.45f)
                ) {
                    Text(
                        text = if (!spec.isPremium) "FREE" else if (spec.isCustom) "ULTRA" else spec.collection.badge,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                when {
                    isApplied -> Icon(Icons.Default.CheckCircle, contentDescription = "Active", tint = Color(0xFF4ADE80), modifier = Modifier.size(16.dp))
                    !isUnlocked -> Icon(Icons.Default.Lock, contentDescription = "Locked", tint = Color.White, modifier = Modifier.size(16.dp))
                    else -> Icon(Icons.Default.AutoAwesome, contentDescription = "Unlocked", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(15.dp))
                }
            }
            // Color Palette Swatches at bottom of preview
            Row(
                modifier = Modifier.align(Alignment.BottomStart),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tokens.swatches.take(4).forEach { sw ->
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(sw)
                            .border(0.8.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = spec.displayName,
                color = AerovantTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${spec.collection.displayName} • ${spec.shortTagline}",
                color = AerovantTextMuted,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
