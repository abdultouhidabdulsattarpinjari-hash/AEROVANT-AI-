package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import android.widget.Toast
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ads.AdMobManager
import com.example.ads.UnityAdsManager
import com.example.data.CustomApiKeyEntry
import com.example.data.CustomApiKeysRepository
import com.example.data.FreeMediaApiRepository
import com.example.data.FreeModelApiRepository
import com.example.data.HuggingFaceMediaRepository
import com.example.data.StudentToolRegistry
import com.example.data.ToolRegistry
import com.example.model.AdBenefitPolicy
import com.example.model.AvailableFreeModelCatalog
import com.example.model.CreditTransaction
import com.example.ui.components.AdMobBannerStrip
import com.example.ui.components.UnityBannerStrip
import com.example.ui.components.ApiKeyScannerDialog
import com.example.util.ScannedKeyProvider
import kotlinx.coroutines.launch
import com.example.model.AerovantPremiumTheme
import com.example.model.StreakRewardPolicy
import com.example.model.SubscriptionTier
import com.example.model.ThemeEntitlementPolicy
import com.example.model.UserWallet
import com.example.model.adFreeStatusLabel
import com.example.model.hasAdFreeAccess
import com.example.model.shouldShowBannerAds
import com.example.ui.components.CreditAlertLevel
import com.example.ui.components.CreditThresholdAlertBanner
import com.example.ui.components.CreditUsageAlertState
import com.example.ui.components.CreditUsageChartCard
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
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AestheticMode
import com.example.ui.theme.ThemeAccentOptions
import com.example.ui.viewmodel.AppLanguage
import com.google.firebase.auth.FirebaseUser

@Composable
fun ProfileScreen(
    user: FirebaseUser?,
    wallet: UserWallet?,
    creditTransactions: List<CreditTransaction> = emptyList(),
    creditAlertState: CreditUsageAlertState = CreditUsageAlertState(),
    onDismissCreditAlert: () -> Unit = {},
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    themeMode: AppThemeMode = if (isDarkMode) AppThemeMode.DARK else AppThemeMode.LIGHT,
    onSelectThemeMode: (AppThemeMode) -> Unit = { onToggleDarkMode() },
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    soundEffectsEnabled: Boolean = true,
    onToggleSoundEffects: () -> Unit = {},
    hapticsEnabled: Boolean = true,
    onToggleHaptics: () -> Unit = {},
    aestheticMode: AestheticMode = AestheticMode.DARK_CYBER,
    onSelectAestheticMode: (AestheticMode) -> Unit = {},
    accentColorId: String = "electric_blue",
    onSelectAccentColor: (String) -> Unit = {},
    activeTheme: AerovantPremiumTheme = AerovantPremiumTheme.MIDNIGHT_PRO,
    savedPremiumTheme: AerovantPremiumTheme? = null,
    adminRole: com.example.model.AdminRole = com.example.model.AdminRole.USER,
    isGuestMode: Boolean = false,
    paymentRequests: List<com.example.model.PaymentRequest> = emptyList(),
    deletionRequests: List<com.example.model.AccountDeletionRequest> = emptyList(),
    platformConfig: com.example.model.PlatformAdminConfig = com.example.model.PlatformAdminConfig(),
    onOpenThemeStore: () -> Unit = {},
    onOpenIconStore: () -> Unit = {},
    onOpenRoadmap: () -> Unit = {},
    onOpenPlans: () -> Unit,
    onOpenAdmin: () -> Unit,
    onClaimDailyCredits: () -> Unit,
    onClaimStreak: () -> Unit,
    onWatchAd: () -> Unit,
    onQuickWatchRewardedAd: () -> Unit = onWatchAd,
    onSignInFromGuest: () -> Unit = {},
    onClearGuestData: () -> Unit = {},
    onRequestAccountDeletion: (String, (Boolean, String) -> Unit) -> Unit = { _, _ -> },
    onSubmitDeletionSupportTicket: (String) -> Unit = {},
    onSignOut: () -> Unit
) {
    val tier = SubscriptionTier.fromId(wallet?.planId ?: "free")
    val totalToolCount = ToolRegistry.allTools.size + StudentToolRegistry.allTools.size
    var showKeyScannerDialog by remember { mutableStateOf(false) }
    var scannerProviderHint by remember { mutableStateOf<ScannedKeyProvider?>(null) }
    var keysRefreshTick by remember { mutableIntStateOf(0) }

    if (showKeyScannerDialog) {
        ApiKeyScannerDialog(
            initialProviderHint = scannerProviderHint,
            onDismiss = { showKeyScannerDialog = false },
            onImported = {
                keysRefreshTick++
                showKeyScannerDialog = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AerovantDeepNavy),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Profile Header
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                border = BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(listOf(AerovantNavyBorder, AerovantCyan.copy(alpha = 0.3f)))
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(AerovantCyan, AerovantViolet))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        val displayTitle = user?.displayName?.ifBlank { null }
                            ?: user?.phoneNumber?.ifBlank { null }
                            ?: "Aerovant Pioneer"
                        val contactSubtitle = user?.phoneNumber?.ifBlank { null }
                            ?: user?.email?.ifBlank { null }
                            ?: "Verified Account"
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = AerovantTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (wallet?.isOwner == true) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = AerovantViolet.copy(alpha = 0.3f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Shield, contentDescription = null, tint = AerovantViolet, modifier = Modifier.size(10.dp))
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text("OWNER", style = MaterialTheme.typography.labelSmall, color = AerovantViolet, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Text(
                            text = contactSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = AerovantTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // 2. Active Subscription Plan Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                border = BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(listOf(AerovantViolet, AerovantCyan))
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "CURRENT PLAN",
                                style = MaterialTheme.typography.labelSmall,
                                color = AerovantTextMuted,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = if (wallet?.isOwner == true) "Owner Master Access" else tier.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = AerovantTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = onOpenPlans,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue)
                        ) {
                            Text("Change Plan", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (wallet?.isOwner == true) {
                            "Full unrestricted access to all $totalToolCount tools, unlimited credits, and Ad-Free studio."
                        } else if (wallet.hasAdFreeAccess()) {
                            "${tier.monthlyCredits} monthly credits • ${if (tier.hasWatermark) "Standard watermark" else "No watermark"} • ${wallet.adFreeStatusLabel()}"
                        } else {
                            "${tier.monthlyCredits} monthly credits • ${if (tier.hasWatermark) "Standard watermark" else "No watermark on outputs"} • Banner ads active"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AerovantTextSecondary
                    )
                }
            }
        }

        // 2b. 80% / 95% Credit Threshold Visual Alert Banner
        if (creditAlertState.level != CreditAlertLevel.NONE) {
            item {
                CreditThresholdAlertBanner(
                    alertState = creditAlertState,
                    onUpgradePlan = onOpenPlans,
                    onClaimDailyCredits = onClaimDailyCredits,
                    onWatchAd = onQuickWatchRewardedAd,
                    onDismiss = onDismissCreditAlert
                )
            }
        }

        // 3. Credit Wallet & Daily Rewards
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                border = BorderStroke(1.dp, AerovantNavyBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "CREDIT WALLET & REWARDS",
                        style = MaterialTheme.typography.labelSmall,
                        color = AerovantTextMuted,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        WalletStatBox(
                            title = "Balance",
                            value = if (wallet?.isOwner == true) "∞" else "${wallet?.creditsBalance ?: 50}",
                            color = AerovantAmber,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        WalletStatBox(
                            title = "Earned",
                            value = "${wallet?.lifetimeCreditsEarned ?: 50}",
                            color = AerovantEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        WalletStatBox(
                            title = "Spent",
                            value = "${wallet?.lifetimeCreditsSpent ?: 0}",
                            color = AerovantCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Claim Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onClaimDailyCredits,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AerovantCyan.copy(alpha = 0.2f)),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = AerovantCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+50 Daily", color = AerovantCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        val todayDate = StreakRewardPolicy.todayDateString()
                        val yesterdayDate = StreakRewardPolicy.yesterdayDateString()
                        val streakCheckedIn = StreakRewardPolicy.hasCheckedInToday(wallet, todayDate)
                        val activeStreak = StreakRewardPolicy.effectiveStreakCount(wallet, todayDate, yesterdayDate)
                        val streakLabel = if (streakCheckedIn) {
                            "Streak (${activeStreak}d ✓)"
                        } else {
                            val nextReward = StreakRewardPolicy.rewardForStreakDay(
                                StreakRewardPolicy.nextClaimableDay(wallet, todayDate, yesterdayDate)
                            )
                            "Streak +${nextReward.credits}"
                        }

                        Button(
                            onClick = onClaimStreak,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_streak_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AerovantViolet.copy(alpha = 0.2f)),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = AerovantViolet, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(streakLabel, color = AerovantViolet, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        Button(
                            onClick = onQuickWatchRewardedAd,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_watch_ad_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AerovantEmerald.copy(alpha = 0.2f)),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.PlayCircle, contentDescription = null, tint = AerovantEmerald, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+15 Cr Ad", color = AerovantEmerald, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val adInventory by AdMobManager.inventoryState.collectAsState()
                    val unityInventory by UnityAdsManager.inventoryState.collectAsState()
                    val combinedReady = adInventory.readyCount + unityInventory.readyCount
                    val combinedTotal = adInventory.totalSlotsCount + unityInventory.totalSlotsCount
                    val watchedToday = AdBenefitPolicy.effectiveAdsWatchedToday(
                        adsWatchedToday = wallet?.adsWatchedToday ?: 0L,
                        lastAdDate = wallet?.lastAdDate.orEmpty(),
                        todayDate = StreakRewardPolicy.todayDateString()
                    )
                    Surface(
                        onClick = onWatchAd,
                        shape = RoundedCornerShape(12.dp),
                        color = AerovantNavySurface,
                        border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_admob_hub_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Live Ads Hub (Unity + AdMob) • $combinedReady/$combinedTotal Ready",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AerovantEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$watchedToday/${AdBenefitPolicy.DAILY_AD_LIMIT} today →",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AerovantCyan,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Free Tool Passes: ${wallet?.freeToolPasses ?: 0}  •  HD Clean Passes: ${wallet?.watermarkFreePasses ?: 0}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AerovantTextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // 3a. Live Unity Ads Banner Strip OR Ad-Free Experience Status Card
        if (wallet.shouldShowBannerAds()) {
            item {
                UnityBannerStrip(
                    onRemoveAdsClick = onOpenPlans
                )
            }
        } else if (wallet.hasAdFreeAccess()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_ad_free_status_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                    border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = "Ad-Free Active",
                                tint = AerovantEmerald,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "Ad-Free Experience Active",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AerovantEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = wallet.adFreeStatusLabel(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AerovantTextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        if (!wallet?.adsRemoved.let { it == true } && !tier.isPro && wallet?.isOwner != true) {
                            OutlinedButton(
                                onClick = onOpenPlans,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.5f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text("Upgrade", color = AerovantCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 3b. Studio Credit & Token Usage Breakdown Graph
        item {
            CreditUsageChartCard(transactions = creditTransactions)
        }

        // 3c. Camera QR/Barcode Scanner + FreeModel.in, Hugging Face, Pollinations & Custom API Keys
        item {
            QrApiKeyScannerLaunchCard(
                onOpenScanner = {
                    scannerProviderHint = null
                    showKeyScannerDialog = true
                }
            )
        }
        item {
            FreeModelTokenSettingsCard(
                refreshTick = keysRefreshTick,
                onScanQrClick = {
                    scannerProviderHint = ScannedKeyProvider.FREEMODEL
                    showKeyScannerDialog = true
                }
            )
        }
        item {
            HuggingFaceTokenSettingsCard(
                refreshTick = keysRefreshTick,
                onScanQrClick = {
                    scannerProviderHint = ScannedKeyProvider.HUGGING_FACE
                    showKeyScannerDialog = true
                }
            )
        }
        item {
            PollinationsTokenSettingsCard(
                refreshTick = keysRefreshTick,
                onScanQrClick = {
                    scannerProviderHint = ScannedKeyProvider.POLLINATIONS
                    showKeyScannerDialog = true
                }
            )
        }
        item {
            CustomThirdPartyKeysCard(
                refreshTick = keysRefreshTick,
                onScanQrClick = {
                    scannerProviderHint = ScannedKeyProvider.CUSTOM_THIRD_PARTY
                    showKeyScannerDialog = true
                }
            )
        }

        // 4. Preferences & Settings
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                border = BorderStroke(1.dp, AerovantNavyBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "STUDIO SETTINGS & LOCALIZATION",
                        style = MaterialTheme.typography.labelSmall,
                        color = AerovantTextMuted,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Dark / Light / System Theme Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (themeMode == AppThemeMode.LIGHT) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = null,
                                tint = AerovantCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Theme", color = AerovantTextPrimary, style = MaterialTheme.typography.bodyLarge)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AppThemeMode.entries.forEach { mode ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (themeMode == mode) AerovantElectricBlue else AerovantNavySurface,
                                    modifier = Modifier
                                        .clickable { onSelectThemeMode(mode) }
                                        .testTag("theme_mode_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (themeMode == mode) Color.White else AerovantTextSecondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Language Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = AerovantViolet, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Language", color = AerovantTextPrimary, style = MaterialTheme.typography.bodyLarge)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (currentLanguage == lang) AerovantElectricBlue else AerovantNavySurface,
                                    modifier = Modifier.clickable { onSelectLanguage(lang) }
                                ) {
                                    Text(
                                        text = lang.code.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (currentLanguage == lang) Color.White else AerovantTextSecondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = AerovantNavyBorder.copy(alpha = 0.65f))
                    Spacer(modifier = Modifier.height(8.dp))

                    // Subtle Audio Chimes Switch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleSoundEffects() }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (soundEffectsEnabled) {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeOff
                                },
                                contentDescription = if (soundEffectsEnabled) "Sound effects enabled" else "Sound effects muted",
                                tint = if (soundEffectsEnabled) AerovantCyan else AerovantTextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Subtle Sound Effects", color = AerovantTextPrimary, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Soft audio for tool launches, button clicks & timers",
                                    color = AerovantTextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Switch(
                            checked = soundEffectsEnabled,
                            onCheckedChange = { onToggleSoundEffects() },
                            modifier = Modifier.testTag("settings_sound_effects_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = AerovantCyan,
                                uncheckedThumbColor = AerovantTextMuted,
                                uncheckedTrackColor = AerovantNavySurface
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Tactile Haptics Switch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleHaptics() }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Vibration,
                                contentDescription = if (hapticsEnabled) "Haptic feedback enabled" else "Haptic feedback disabled",
                                tint = if (hapticsEnabled) AerovantEmerald else AerovantTextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Haptic Feedback", color = AerovantTextPrimary, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Gentle tactile pulses on rewards & AI outputs",
                                    color = AerovantTextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Switch(
                            checked = hapticsEnabled,
                            onCheckedChange = { onToggleHaptics() },
                            modifier = Modifier.testTag("settings_haptics_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = AerovantEmerald,
                                uncheckedThumbColor = AerovantTextMuted,
                                uncheckedTrackColor = AerovantNavySurface
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = AerovantNavyBorder.copy(alpha = 0.65f))
                    Spacer(modifier = Modifier.height(12.dp))

                    val unlockedCount = ThemeEntitlementPolicy.unlockedThemeCount(wallet)
                    val hasPremiumThemes = ThemeEntitlementPolicy.hasPremiumThemeAccess(wallet)
                    val previewSwatches = activeTheme.darkTokens.swatches

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                tint = AerovantCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "AEROVANT THEME STORE",
                                style = MaterialTheme.typography.labelSmall,
                                color = AerovantCyan,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (hasPremiumThemes) AerovantEmerald.copy(alpha = 0.16f) else AerovantAmber.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "$unlockedCount/10 Unlocked",
                                color = if (hasPremiumThemes) AerovantEmerald else AerovantAmber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AerovantNavySurface,
                        border = BorderStroke(
                            1.dp,
                            Brush.horizontalGradient(activeTheme.darkTokens.borderGradient)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenThemeStore() }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Active Theme: ${activeTheme.displayName}",
                                        color = AerovantTextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = activeTheme.description,
                                        color = AerovantTextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    previewSwatches.forEach { swatch ->
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(swatch)
                                                .border(1.dp, AerovantNavyBorder, CircleShape)
                                        )
                                    }
                                }
                            }

                            if (!hasPremiumThemes && savedPremiumTheme != null) {
                                Text(
                                    text = "Saved for renewal: ${savedPremiumTheme.displayName}",
                                    color = AerovantAmber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Button(
                                onClick = onOpenThemeStore,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AerovantElectricBlue,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("open_theme_store_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Open Theme Store (108+ Themes)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4b. Icon Store, 2027 Launch Roadmap, UPI Payment Requests, App Management -> Admin Panel & Account Management -> Delete Account
        item {
            com.example.ui.components.ProfileCommerceAndAccountSection(
                isGuestMode = isGuestMode,
                adminRole = adminRole,
                selectedIconId = wallet?.selectedIconId ?: "icon_01",
                paymentRequests = paymentRequests,
                deletionRequests = deletionRequests,
                platformConfig = platformConfig,
                onOpenIconStore = onOpenIconStore,
                onOpenRoadmap = onOpenRoadmap,
                onOpenAdminAccessCenter = onOpenAdmin,
                onSignInFromGuest = onSignInFromGuest,
                onClearGuestData = onClearGuestData,
                onRequestAccountDeletion = onRequestAccountDeletion,
                onSubmitDeletionSupportTicket = onSubmitDeletionSupportTicket
            )
        }

        // 5. Dedicated Internal Management Admin Panel Card (Strictly hidden for normal users & guests)
        if (!isGuestMode && adminRole.canAccessAdminPanel()) {
            item {
                val roleBadge = if (adminRole == com.example.model.AdminRole.OWNER) "OWNER" else "ADMIN"
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAdmin() }
                        .testTag("profile_open_admin_panel"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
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
                                        AerovantElectricBlue.copy(alpha = 0.14f),
                                        AerovantViolet.copy(alpha = 0.14f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.linearGradient(listOf(AerovantElectricBlue, AerovantViolet))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = "AAHAD 07 Admin Control Center",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "AAHAD 07 • INTERNAL MANAGEMENT",
                                        color = AerovantCyan,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp,
                                        letterSpacing = 1.1.sp
                                    )
                                    Text(
                                        text = "ADMIN CONTROL CENTER",
                                        color = AerovantTextPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "Secure App Management • Verified $roleBadge Access",
                                        color = AerovantTextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = AerovantElectricBlue.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "Open →",
                                    color = AerovantCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Sign Out / Exit Guest Mode
        item {
            OutlinedButton(
                onClick = if (isGuestMode) onSignInFromGuest else onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("profile_sign_out_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (isGuestMode) "Exit Guest Mode & Sign In" else "Sign Out of Account",
                    color = Color(0xFFEF4444),
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(70.dp))
        }
    }
}

@Composable
private fun QrApiKeyScannerLaunchCard(
    onOpenScanner: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenScanner() }
            .testTag("qr_api_scanner_launch_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(listOf(AerovantCyan, AerovantEmerald))
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AerovantCyan.copy(alpha = 0.16f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Scan API Key QR or Barcode",
                            tint = AerovantCyan,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Scan API Key (QR / Barcode)",
                        style = MaterialTheme.typography.titleSmall,
                        color = AerovantTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Instant camera or photo import for FreeModel, OpenRouter, HF & custom keys",
                        style = MaterialTheme.typography.bodySmall,
                        color = AerovantTextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onOpenScanner,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("settings_open_qr_scanner_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AerovantCyan,
                    contentColor = Color(0xFF061224)
                ),
                contentPadding = PaddingValues(horizontal = 14.dp)
            ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Scan", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun HuggingFaceTokenSettingsCard(
    refreshTick: Int = 0,
    onScanQrClick: () -> Unit = {}
) {
    val context = LocalContext.current
    var tokenInput by remember { mutableStateOf("") }
    var isConnected by remember { mutableStateOf(HuggingFaceMediaRepository.hasValidToken(context)) }
    var statusFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(refreshTick) {
        isConnected = HuggingFaceMediaRepository.hasValidToken(context)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hf_token_settings_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
        border = BorderStroke(
            1.dp,
            if (isConnected) AerovantEmerald.copy(alpha = 0.45f) else AerovantNavyBorder
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = null,
                        tint = if (isConnected) AerovantEmerald else AerovantCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "VIDEO & FLUX.1 API TOKEN",
                        style = MaterialTheme.typography.labelSmall,
                        color = AerovantTextMuted,
                        letterSpacing = 1.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onScanQrClick,
                        modifier = Modifier.testTag("hf_scan_qr_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Scan Hugging Face QR token",
                            tint = AerovantCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isConnected) AerovantEmerald.copy(alpha = 0.18f) else AerovantAmber.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (isConnected) "Connected" else "Built-in AI Active",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isConnected) AerovantEmerald else AerovantAmber,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Optional: Paste a free Hugging Face Fine-grained token (starts with hf_) with 'Make calls to Inference Providers' enabled to unlock Wan 2.1/2.2 real MP4 video & FLUX.1 4K.",
                style = MaterialTheme.typography.bodySmall,
                color = AerovantTextSecondary,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = tokenInput,
                onValueChange = {
                    tokenInput = it
                    statusFeedback = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_hf_token_input"),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                placeholder = {
                    Text(
                        text = if (isConnected) "hf_•••••••• (paste new token to replace)" else "Paste hf_... token here",
                        color = AerovantTextMuted,
                        fontSize = 12.sp
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AerovantNavySurface,
                    unfocusedContainerColor = AerovantNavySurface,
                    focusedBorderColor = AerovantCyan,
                    unfocusedBorderColor = AerovantNavyBorder,
                    focusedTextColor = AerovantTextPrimary,
                    unfocusedTextColor = AerovantTextPrimary
                )
            )

            if (!statusFeedback.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = statusFeedback!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isConnected) AerovantEmerald else Color(0xFFFCA5A5)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val saveRes = HuggingFaceMediaRepository.saveCustomToken(context, tokenInput)
                        saveRes.onSuccess {
                            isConnected = true
                            tokenInput = ""
                            statusFeedback = "Hugging Face token saved! Wan MP4 Video & FLUX.1 unlocked."
                            Toast.makeText(context, "Hugging Face token saved!", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            statusFeedback = err.message ?: "Invalid token format (must start with hf_)."
                        }
                    },
                    enabled = tokenInput.trim().isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_save_hf_token_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AerovantElectricBlue,
                        contentColor = Color.White
                    )
                ) {
                    Text("Save Token", fontWeight = FontWeight.Bold)
                }

                if (isConnected) {
                    OutlinedButton(
                        onClick = {
                            HuggingFaceMediaRepository.clearCustomToken(context)
                            isConnected = HuggingFaceMediaRepository.hasValidToken(context)
                            statusFeedback = "Custom token cleared."
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("settings_clear_hf_token_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Clear", color = AerovantTextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun PollinationsTokenSettingsCard(
    refreshTick: Int = 0,
    onScanQrClick: () -> Unit = {}
) {
    val context = LocalContext.current
    var keyInput by remember { mutableStateOf("") }
    var isConnected by remember {
        mutableStateOf(FreeMediaApiRepository.getPollinationsApiKey(context).isNotBlank())
    }
    var statusFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(refreshTick) {
        isConnected = FreeMediaApiRepository.getPollinationsApiKey(context).isNotBlank()
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pollinations_token_settings_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
        border = BorderStroke(
            1.dp,
            if (isConnected) AerovantEmerald.copy(alpha = 0.45f) else AerovantNavyBorder
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = null,
                        tint = if (isConnected) AerovantEmerald else AerovantViolet,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SEEDREAM & SEEDANCE KEY",
                        style = MaterialTheme.typography.labelSmall,
                        color = AerovantTextMuted,
                        letterSpacing = 1.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onScanQrClick,
                        modifier = Modifier.testTag("pollinations_scan_qr_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Scan Pollinations QR key",
                            tint = AerovantCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isConnected) AerovantEmerald.copy(alpha = 0.18f) else AerovantCyan.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (isConnected) "Cloud Seedance Ready" else "Free / 1080p Fallback",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isConnected) AerovantEmerald else AerovantCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Optional: Paste a Pollinations key (starts with sk_ or pk_ from enter.pollinations.ai) for direct cloud ByteDance Seedream 4K images & Seedance MP4 videos.",
                style = MaterialTheme.typography.bodySmall,
                color = AerovantTextSecondary,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = keyInput,
                onValueChange = {
                    keyInput = it
                    statusFeedback = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_pollinations_key_input"),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                placeholder = {
                    Text(
                        text = if (isConnected) "sk_•••••••• (paste new key to replace)" else "Paste sk_... or pk_... key here",
                        color = AerovantTextMuted,
                        fontSize = 12.sp
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AerovantNavySurface,
                    unfocusedContainerColor = AerovantNavySurface,
                    focusedBorderColor = AerovantCyan,
                    unfocusedBorderColor = AerovantNavyBorder,
                    focusedTextColor = AerovantTextPrimary,
                    unfocusedTextColor = AerovantTextPrimary
                )
            )

            if (!statusFeedback.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = statusFeedback!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isConnected) AerovantEmerald else Color(0xFFFCA5A5)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val saveRes = FreeMediaApiRepository.saveCustomPollinationsKey(context, keyInput)
                        saveRes.onSuccess {
                            isConnected = true
                            keyInput = ""
                            statusFeedback = "Pollinations key saved! Seedream 4K & Seedance MP4 active."
                            Toast.makeText(context, "Seedream & Seedance key saved!", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            statusFeedback = err.message ?: "Invalid Pollinations key (must start with sk_ or pk_)."
                        }
                    },
                    enabled = keyInput.trim().isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_save_pollinations_key_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AerovantViolet,
                        contentColor = Color.White
                    )
                ) {
                    Text("Save Key", fontWeight = FontWeight.Bold)
                }

                if (isConnected) {
                    OutlinedButton(
                        onClick = {
                            FreeMediaApiRepository.clearCustomPollinationsKey(context)
                            isConnected = FreeMediaApiRepository.getPollinationsApiKey(context).isNotBlank()
                            statusFeedback = "Custom Pollinations key cleared."
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("settings_clear_pollinations_key_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Clear", color = AerovantTextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun FreeModelTokenSettingsCard(
    refreshTick: Int = 0,
    onScanQrClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val freeModelRepo = remember { FreeModelApiRepository() }
    var keyInput by remember { mutableStateOf("") }
    var isConnected by remember { mutableStateOf(FreeModelApiRepository.hasConfiguredKey(context)) }
    var syncedCount by remember {
        mutableIntStateOf(
            maxOf(
                AvailableFreeModelCatalog.freeModels.size,
                FreeModelApiRepository.getCachedDynamicModels(context).size
            )
        )
    }
    var isSyncing by remember { mutableStateOf(false) }
    var statusFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(refreshTick) {
        isConnected = FreeModelApiRepository.hasConfiguredKey(context)
        syncedCount = maxOf(
            AvailableFreeModelCatalog.freeModels.size,
            FreeModelApiRepository.getCachedDynamicModels(context).size
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("freemodel_token_settings_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
        border = BorderStroke(
            1.dp,
            if (isConnected) AerovantEmerald.copy(alpha = 0.5f) else AerovantCyan.copy(alpha = 0.35f)
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = null,
                        tint = if (isConnected) AerovantEmerald else AerovantCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "FREEMODEL.IN FREE API GATEWAY",
                        style = MaterialTheme.typography.labelSmall,
                        color = AerovantTextMuted,
                        letterSpacing = 1.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onScanQrClick,
                        modifier = Modifier.testTag("freemodel_scan_qr_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Scan FreeModel QR API Key",
                            tint = AerovantCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isConnected) AerovantEmerald.copy(alpha = 0.18f) else AerovantAmber.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (isConnected) "$syncedCount Free APIs Active" else "Add fm_ Key",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isConnected) AerovantEmerald else AerovantAmber,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "All 7 FreeModel.in free APIs pre-wired: DeepSeek V4.1 Flash, GPT-6.2 Astra, GPT-6 Luna, Grok 4.7, Claude Haiku 5.5, GLM-5.3 Flash & Qwen 3.8 Omni Flash (/v1/chat/completions, /v1/models, /v1/embeddings).",
                style = MaterialTheme.typography.bodySmall,
                color = AerovantTextSecondary,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = keyInput,
                onValueChange = {
                    keyInput = it
                    statusFeedback = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_freemodel_key_input"),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                placeholder = {
                    Text(
                        text = if (isConnected) "fm_•••••••• (paste new key to replace)" else "Paste fm_... key from freemodel.in/dashboard/api-keys",
                        color = AerovantTextMuted,
                        fontSize = 12.sp
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AerovantNavySurface,
                    unfocusedContainerColor = AerovantNavySurface,
                    focusedBorderColor = AerovantEmerald,
                    unfocusedBorderColor = AerovantNavyBorder,
                    focusedTextColor = AerovantTextPrimary,
                    unfocusedTextColor = AerovantTextPrimary
                )
            )

            if (!statusFeedback.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = statusFeedback!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (statusFeedback!!.contains("Invalid", ignoreCase = true) || statusFeedback!!.contains("HTTP", ignoreCase = true) || statusFeedback!!.contains("Unable", ignoreCase = true)) {
                        Color(0xFFFCA5A5)
                    } else {
                        AerovantEmerald
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val saveRes = FreeModelApiRepository.saveCustomKey(context, keyInput)
                        saveRes.onSuccess {
                            isConnected = true
                            keyInput = ""
                            statusFeedback = "FreeModel key saved! Select any of the 7 free APIs in AI Chat or Student Zone."
                            Toast.makeText(context, "FreeModel API key saved!", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            statusFeedback = err.message ?: "Invalid FreeModel key (must start with fm_)."
                        }
                    },
                    enabled = keyInput.trim().isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_save_freemodel_key_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AerovantEmerald,
                        contentColor = Color.White
                    )
                ) {
                    Text("Save Key", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        if (!isSyncing) {
                            isSyncing = true
                            statusFeedback = "Syncing live models from freemodel.in/v1/models..."
                            scope.launch {
                                val res = freeModelRepo.fetchAvailableModels(context)
                                isSyncing = false
                                res.onSuccess { list ->
                                    syncedCount = maxOf(AvailableFreeModelCatalog.freeModels.size, list.size)
                                    statusFeedback = "Synced ${list.size} live models from freemodel.in!"
                                    Toast.makeText(context, "Synced ${list.size} FreeModel APIs", Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    statusFeedback = err.message ?: "Could not sync live models."
                                }
                            }
                        }
                    },
                    enabled = isConnected && !isSyncing,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("settings_sync_freemodel_models_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            color = AerovantCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = "Sync Live Models",
                            tint = if (isConnected) AerovantCyan else AerovantTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sync", color = if (isConnected) AerovantCyan else AerovantTextMuted)
                    }
                }

                if (isConnected) {
                    OutlinedButton(
                        onClick = {
                            FreeModelApiRepository.clearCustomKey(context)
                            isConnected = FreeModelApiRepository.hasConfiguredKey(context)
                            syncedCount = AvailableFreeModelCatalog.freeModels.size
                            statusFeedback = "Custom FreeModel key cleared."
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("settings_clear_freemodel_key_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Clear", color = AerovantTextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomThirdPartyKeysCard(
    refreshTick: Int = 0,
    onScanQrClick: () -> Unit = {}
) {
    val context = LocalContext.current
    var savedEntries by remember { mutableStateOf(CustomApiKeysRepository.getAllCustomKeys(context)) }
    var serviceInput by remember { mutableStateOf("") }
    var keyInput by remember { mutableStateOf("") }
    var statusFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(refreshTick) {
        savedEntries = CustomApiKeysRepository.getAllCustomKeys(context)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_third_party_keys_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
        border = BorderStroke(
            1.dp,
            if (savedEntries.isNotEmpty()) AerovantViolet.copy(alpha = 0.55f) else AerovantNavyBorder
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = null,
                        tint = AerovantViolet,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CUSTOM THIRD-PARTY API KEYS",
                        style = MaterialTheme.typography.labelSmall,
                        color = AerovantTextMuted,
                        letterSpacing = 1.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onScanQrClick,
                        modifier = Modifier.testTag("custom_keys_scan_qr_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Scan custom API key QR",
                            tint = AerovantCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (savedEntries.isNotEmpty()) AerovantViolet.copy(alpha = 0.2f) else AerovantNavySurface
                    ) {
                        Text(
                            text = "${savedEntries.size} Saved",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (savedEntries.isNotEmpty()) AerovantViolet else AerovantTextMuted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Import OpenRouter (sk-or-...), OpenAI, Anthropic, Groq, or custom inference keys via QR/barcode scanner or manual entry.",
                style = MaterialTheme.typography.bodySmall,
                color = AerovantTextSecondary,
                fontSize = 12.sp
            )

            if (savedEntries.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    savedEntries.forEach { entry: CustomApiKeyEntry ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AerovantNavySurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.serviceName,
                                        color = AerovantTextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = entry.maskedKey,
                                        color = AerovantCyan,
                                        fontSize = 11.sp
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        CustomApiKeysRepository.deleteCustomThirdPartyKey(context, entry.id)
                                        savedEntries = CustomApiKeysRepository.getAllCustomKeys(context)
                                        statusFeedback = "Removed ${entry.serviceName} key."
                                    },
                                    modifier = Modifier.testTag("delete_custom_key_${entry.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete ${entry.serviceName} key",
                                        tint = Color(0xFFFCA5A5),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = serviceInput,
                onValueChange = {
                    serviceInput = it
                    statusFeedback = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_custom_service_input"),
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Service name (e.g. OpenRouter, OpenAI, Groq)",
                        color = AerovantTextMuted,
                        fontSize = 12.sp
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AerovantNavySurface,
                    unfocusedContainerColor = AerovantNavySurface,
                    focusedBorderColor = AerovantViolet,
                    unfocusedBorderColor = AerovantNavyBorder,
                    focusedTextColor = AerovantTextPrimary,
                    unfocusedTextColor = AerovantTextPrimary
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = keyInput,
                onValueChange = {
                    keyInput = it
                    statusFeedback = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_custom_key_input"),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                placeholder = {
                    Text(
                        text = "Paste custom API key or tap QR icon above",
                        color = AerovantTextMuted,
                        fontSize = 12.sp
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AerovantNavySurface,
                    unfocusedContainerColor = AerovantNavySurface,
                    focusedBorderColor = AerovantViolet,
                    unfocusedBorderColor = AerovantNavyBorder,
                    focusedTextColor = AerovantTextPrimary,
                    unfocusedTextColor = AerovantTextPrimary
                )
            )

            if (!statusFeedback.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = statusFeedback!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = AerovantEmerald
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val res = CustomApiKeysRepository.saveCustomThirdPartyKey(
                            context = context,
                            serviceName = serviceInput,
                            rawKey = keyInput
                        )
                        res.onSuccess { entry ->
                            savedEntries = CustomApiKeysRepository.getAllCustomKeys(context)
                            serviceInput = ""
                            keyInput = ""
                            statusFeedback = "Saved ${entry.serviceName} (${entry.maskedKey})!"
                            Toast.makeText(context, "${entry.serviceName} key saved!", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            statusFeedback = err.message ?: "Invalid key format."
                        }
                    },
                    enabled = keyInput.trim().isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_save_custom_key_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AerovantViolet,
                        contentColor = Color.White
                    )
                ) {
                    Text("Save Custom Key", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onScanQrClick,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("settings_scan_custom_key_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = AerovantCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Scan QR", color = AerovantCyan, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun WalletStatBox(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = AerovantNavySurface
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = title, style = MaterialTheme.typography.labelSmall, color = AerovantTextMuted, fontSize = 10.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
        }
    }
}
