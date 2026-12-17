package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ads.AdMobManager
import com.example.ads.RewardedAdCoordinator
import com.example.ads.UnityAdsManager
import com.example.data.ToolRegistry
import com.example.model.AdBenefitPolicy
import com.example.model.AdWatchBenefit
import com.example.model.AerovantThemeSpec
import com.example.model.StreakRewardPolicy
import com.example.model.shouldShowBannerAds
import com.example.ui.components.AdMobRealtimeHubDialog
import com.example.ui.components.CreditUsageAlertState
import com.example.ui.components.DailyStreakDialog
import com.example.ui.components.LoadingSplashScreen
import com.example.ui.components.LocalAnimatedVisibilityScope
import com.example.ui.components.LocalSharedTransitionScope
import com.example.ui.components.LocalStudioSoundEffects
import com.example.ui.components.PaymentCheckoutDialog
import com.example.ui.components.RewardEarnedCelebrationDialog
import com.example.ui.components.RewardedAdPreparingDialog
import com.example.ui.components.ToolMotionSpecs
import com.example.ui.components.findActivity
import com.example.ui.screens.AccountApprovalGateScreen
import com.example.ui.screens.AccountStatusVerifyingScreen
import com.example.ui.screens.AdminAccessCenterScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AdvancedAiLabScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CollegeRightsScreen
import com.example.ui.screens.ComingSoonRoadmapScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.IconStoreScreen
import com.example.ui.screens.PlansDialog
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RewardsAndMissionsScreen
import com.example.ui.screens.SecuritySuiteScreen
import com.example.ui.screens.StudentToolRunnerScreen
import com.example.ui.viewmodel.CollegeRightsViewModel
import com.example.ui.viewmodel.SecuritySuiteViewModel
import com.example.videoeditor.VideoEditorHomeScreen
import com.example.videoeditor.VideoEditorViewModel
import com.example.ui.screens.StudentZoneScreen
import com.example.ui.screens.ThemeStoreScreen
import com.example.ui.screens.ToolDirectoryScreen
import com.example.ui.screens.ToolRunnerScreen
import com.example.ui.screens.WorkspaceScreen
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantDeepNavy
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary
import com.example.ui.theme.AerovantTheme
import com.example.ui.viewmodel.AppNavDestination
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.StudentZoneViewModel
import com.example.ui.viewmodel.ToolRunnerViewModel
import com.example.ui.viewmodel.WorkspaceViewModel
import com.example.util.AerovantTelemetry
import com.example.util.AmbientSoundPlayer
import com.example.util.StudyFeedbackPlayer
import com.example.util.configureAppCheck
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 0: Install privacy-safe crash/error telemetry recorder
        AerovantTelemetry.installUncaughtCrashRecorder()

        // STEP 1: Mandatory App Check initialization with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val mainViewModel: MainViewModel = viewModel()
            val activeTheme by mainViewModel.activeTheme.collectAsState()
            val activeThemeSpec by mainViewModel.activeThemeSpec.collectAsState()
            val themeAppearanceMode by mainViewModel.themeAppearanceMode.collectAsState()
            val themeMode by mainViewModel.themeMode.collectAsState()
            val currentLanguage by mainViewModel.currentLanguage.collectAsState()
            val aestheticMode by mainViewModel.aestheticMode.collectAsState()
            val accentColorId by mainViewModel.accentColorId.collectAsState()
            val appStartupState by mainViewModel.appStartupState.collectAsState()
            var isLoading by remember { mutableStateOf(true) }

            val layoutDirection = if (currentLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                AerovantTheme(
                    selectedTheme = activeTheme,
                    selectedThemeSpec = activeThemeSpec,
                    appearanceMode = themeAppearanceMode,
                    themeMode = themeMode,
                    aestheticMode = aestheticMode,
                    accentColorId = accentColorId
                ) {
                    AnimatedContent(
                        targetState = isLoading,
                        transitionSpec = {
                            (fadeIn(tween(340)) + scaleIn(initialScale = 0.98f, animationSpec = tween(340))) togetherWith
                                fadeOut(tween(240))
                        },
                        label = "aahad_splash_to_shell"
                    ) { showSplash ->
                        if (showSplash) {
                            LoadingSplashScreen(
                                startupState = appStartupState,
                                onRetry = { mainViewModel.initializeAppStartup() },
                                onLoadingFinished = { isLoading = false }
                            )
                        } else {
                            AerovantAppShell(mainViewModel)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AerovantAppShell(mainViewModel: MainViewModel) {
    val currentUser by mainViewModel.currentUser.collectAsState()
    val guestSession by mainViewModel.guestSession.collectAsState()
    val adminRole by mainViewModel.adminRole.collectAsState()
    val hasOwnerMasterAccess by mainViewModel.hasOwnerMasterAccess.collectAsState()
    val userEntitlement by mainViewModel.userEntitlement.collectAsState()
    val isAccountStatusLoading by mainViewModel.isAccountStatusLoading.collectAsState()
    val isRefreshingApprovalStatus by mainViewModel.isRefreshingApprovalStatus.collectAsState()
    val userWallet by mainViewModel.userWallet.collectAsState()
    val creditTransactions by mainViewModel.creditTransactions.collectAsState()
    val creditAlertState by mainViewModel.creditAlertState.collectAsState()
    val dismissedAlertLevel by mainViewModel.dismissedAlertLevel.collectAsState()
    val currentDestination by mainViewModel.currentDestination.collectAsState()
    val selectedAdminSection by mainViewModel.selectedAdminSection.collectAsState()
    val selectedRewardsTab by mainViewModel.selectedRewardsTab.collectAsState()
    val referralRecords by mainViewModel.referralRecords.collectAsState()
    val isRewardsActionBusy by mainViewModel.isRewardsActionBusy.collectAsState()
    val activeTool by mainViewModel.activeTool.collectAsState()
    val toolRunnerReturnDest by mainViewModel.toolRunnerReturnDest.collectAsState()
    val activeStudentTool by mainViewModel.activeStudentTool.collectAsState()
    val studentRunnerReturnDest by mainViewModel.studentRunnerReturnDest.collectAsState()
    val pendingPrefill by mainViewModel.pendingToolPrefill.collectAsState()
    val searchQuery by mainViewModel.searchQuery.collectAsState()
    val selectedCategory by mainViewModel.selectedCategory.collectAsState()
    val isDarkMode by mainViewModel.isDarkMode.collectAsState()
    val themeMode by mainViewModel.themeMode.collectAsState()
    val activeTheme by mainViewModel.activeTheme.collectAsState()
    val activeThemeSpec by mainViewModel.activeThemeSpec.collectAsState()
    val savedPremiumTheme by mainViewModel.savedPremiumTheme.collectAsState()
    val themeAppearanceMode by mainViewModel.themeAppearanceMode.collectAsState()
    val themeEntitlementBanner by mainViewModel.themeEntitlementBanner.collectAsState()
    val isApplyingTheme by mainViewModel.isApplyingTheme.collectAsState()
    val customThemePresets by mainViewModel.customThemePresets.collectAsState()
    val themeRewardHistory by mainViewModel.themeRewardHistory.collectAsState()
    val paymentConfig by mainViewModel.paymentConfig.collectAsState()
    val platformConfig by mainViewModel.platformConfig.collectAsState()
    val userPaymentRequests by mainViewModel.userPaymentRequests.collectAsState()
    val userIconOrders by mainViewModel.userIconOrders.collectAsState()
    val userIconEntitlements by mainViewModel.userIconEntitlements.collectAsState()
    val activeLauncherIconId by mainViewModel.activeLauncherIconId.collectAsState()
    val iconActivationBanner by mainViewModel.iconActivationBanner.collectAsState()
    val userDeletionRequests by mainViewModel.userDeletionRequests.collectAsState()
    val isCustomImportUnlocked by mainViewModel.isCustomImportUnlocked.collectAsState()
    val customImportEntitlement by mainViewModel.customImportEntitlement.collectAsState()
    val customImportedEmblems by mainViewModel.customImportedEmblems.collectAsState()
    val activeCustomEmblem by mainViewModel.activeCustomEmblem.collectAsState()
    val activeCheckoutDraft by mainViewModel.activeCheckoutDraft.collectAsState()
    val currentLanguage by mainViewModel.currentLanguage.collectAsState()
    val aestheticMode by mainViewModel.aestheticMode.collectAsState()
    val accentColorId by mainViewModel.accentColorId.collectAsState()
    val favoriteToolIds by mainViewModel.favoriteToolIds.collectAsState()
    val showStreakDialog by mainViewModel.showStreakDialog.collectAsState()
    val streakPopupResult by mainViewModel.streakPopupResult.collectAsState()
    val lastAdRewardResult by mainViewModel.lastAdRewardResult.collectAsState()
    val soundEffectsEnabled by mainViewModel.soundEffectsEnabled.collectAsState()
    val hapticsEnabled by mainViewModel.hapticsEnabled.collectAsState()

    // Guest bypass is strictly disabled: every user must authenticate and receive backend approval (or verified Owner access).
    val effectiveGuestModeAllowed = false
    val isGuestMode = false
    val effectiveFavoriteIds = if (isGuestMode) guestSession.favoriteToolIds else favoriteToolIds

    val visibleCreditAlert = if (creditAlertState.level != dismissedAlertLevel) {
        creditAlertState
    } else {
        CreditUsageAlertState()
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val studioFeedbackPlayer = remember(context) { StudyFeedbackPlayer(context) }
    var showPlansDialog by remember { mutableStateOf(false) }
    var showAdMobHub by remember { mutableStateOf(false) }
    var themeStoreReturnDest by remember { mutableStateOf(AppNavDestination.PROFILE) }
    var iconStoreReturnDest by remember { mutableStateOf(AppNavDestination.PROFILE) }
    var roadmapReturnDest by remember { mutableStateOf(AppNavDestination.DASHBOARD) }
    val isPreparingRewardedAd by RewardedAdCoordinator.isPreparing.collectAsState()
    val preparingRewardedMessage by RewardedAdCoordinator.preparingMessage.collectAsState()

    val launchRewardedBenefit: (AdWatchBenefit, Boolean) -> Unit = { benefit, preferUnityFirst ->
        val activity = context.findActivity()
        if (isGuestMode || currentUser == null) {
            mainViewModel.showMessage("Sign in with Google or Email to earn rewarded ad credits.")
        } else if (activity == null) {
            mainViewModel.showMessage("Activity unavailable for displaying ad.")
        } else {
            val remainingToday = AdBenefitPolicy.remainingAdsToday(
                adsWatchedToday = userWallet?.adsWatchedToday ?: 0L,
                lastAdDate = userWallet?.lastAdDate.orEmpty(),
                todayDate = StreakRewardPolicy.todayDateString()
            )
            if (remainingToday <= 0) {
                mainViewModel.showMessage(
                    "Daily maximum of ${AdBenefitPolicy.DAILY_AD_LIMIT} rewarded ads reached today. Come back tomorrow!"
                )
            } else {
                RewardedAdCoordinator.launchRewardedAd(
                    activity = activity,
                    preferRewardedInterstitial = benefit.usesRewardedInterstitial,
                    preferUnityFirst = preferUnityFirst,
                    onUserEarnedReward = { provider ->
                        mainViewModel.claimAdBenefit(
                            benefit = benefit,
                            adNetworkSource = provider.displayName
                        )
                    },
                    onError = { err ->
                        mainViewModel.showMessage(err)
                    }
                )
            }
        }
    }

    val launchRewardedThemeAd: (AerovantThemeSpec) -> Unit = { targetTheme ->
        val activity = context.findActivity()
        if (isGuestMode || currentUser == null) {
            mainViewModel.showMessage("Sign in to unlock themes with rewarded ads.")
        } else if (!platformConfig.rewardedAdsEnabled) {
            mainViewModel.showMessage("Rewarded ad theme unlocks are currently paused by the administrator.")
        } else if (activity == null) {
            mainViewModel.showMessage("Activity unavailable for displaying rewarded ad.")
        } else {
            RewardedAdCoordinator.launchRewardedAd(
                activity = activity,
                preferRewardedInterstitial = false,
                preferUnityFirst = false,
                onUserEarnedReward = { _ ->
                    // Progress only increments after real rewarded ad completion callback
                    mainViewModel.completeThemeRewardedAd(targetTheme)
                },
                onError = { err ->
                    mainViewModel.showMessage(err)
                }
            )
        }
    }

    LaunchedEffect(Unit) {
        mainViewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        mainViewModel.toastMessage.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(mainViewModel) {
        mainViewModel.feedbackCue.collect { cue ->
            studioFeedbackPlayer.play(
                cue = cue,
                soundEnabled = mainViewModel.soundEffectsEnabled.value,
                hapticsEnabled = mainViewModel.hapticsEnabled.value
            )
        }
    }

    if (currentUser == null && !isGuestMode) {
        AuthScreen(
            authRepo = mainViewModel.authRepo,
            commerceRepo = mainViewModel.commerceRepo,
            guestModeEnabled = effectiveGuestModeAllowed,
            onAuthSuccess = { /* authStateFlow updates automatically */ },
            onAdminAuthSuccess = { _, verifiedRole ->
                mainViewModel.openVerifiedAdminPanel(verifiedRole)
            },
            onContinueAsGuest = { mainViewModel.enterGuestMode() },
            onError = { msg -> mainViewModel.showMessage(msg) }
        )
    } else if (currentUser != null && isAccountStatusLoading && userWallet == null && !hasOwnerMasterAccess) {
        AccountStatusVerifyingScreen()
    } else if (currentUser != null && !userEntitlement.canAccessProtectedFeatures) {
        AccountApprovalGateScreen(
            entitlement = userEntitlement,
            displayName = userWallet?.displayName?.ifBlank { currentUser?.displayName.orEmpty() }
                ?: currentUser?.displayName.orEmpty(),
            email = userWallet?.email?.ifBlank { currentUser?.email.orEmpty() }
                ?: currentUser?.email.orEmpty(),
            loginMethod = userWallet?.loginMethod.orEmpty(),
            isRefreshing = isRefreshingApprovalStatus,
            snackbarHostState = snackbarHostState,
            onRefreshStatus = { mainViewModel.refreshAccountApprovalStatus() },
            onSubmitSupport = { subject, message ->
                mainViewModel.submitSupportTicket(
                    subject = subject,
                    message = message,
                    category = "ACCOUNT_APPROVAL"
                )
            },
            onRequestAccountDeletion = { reason, onDone ->
                mainViewModel.requestAccountDeletion(reason, context, onDone)
            },
            onSignOut = {
                scope.launch { mainViewModel.authRepo.signOut(context) }
            }
        )
    } else if (platformConfig.maintenanceMode && !adminRole.canAccessAdminPanel()) {
        MaintenanceOverlayScreen(
            message = platformConfig.publicReleaseAnnouncement.ifBlank {
                "AEROVANT AI Tools is undergoing scheduled maintenance. Please check back shortly."
            },
            onSignOut = {
                if (isGuestMode) {
                    mainViewModel.exitGuestModeToSignIn()
                } else {
                    scope.launch { mainViewModel.authRepo.signOut(context) }
                }
            }
        )
    } else {
        val sessionKey = currentUser?.uid ?: "guest_${guestSession.sessionId}"
        key(sessionKey) {
            val toolRunnerViewModel: ToolRunnerViewModel = viewModel()
            val studentZoneViewModel: StudentZoneViewModel = viewModel()
            val securitySuiteViewModel: SecuritySuiteViewModel = viewModel()
            val collegeRightsViewModel: CollegeRightsViewModel = viewModel()
            val videoEditorViewModel: VideoEditorViewModel = viewModel()
            val chatViewModel: ChatViewModel = viewModel()
            val workspaceViewModel: WorkspaceViewModel = viewModel()
            val studentCostOverrides by studentZoneViewModel.adminCostOverrides.collectAsState()
            val pomodoroState by studentZoneViewModel.pomodoroState.collectAsState()
            val ambientSoundPlayer = remember { AmbientSoundPlayer() }

            LaunchedEffect(userWallet, hasOwnerMasterAccess) {
                chatViewModel.updateAccessState(
                    userWallet = userWallet,
                    isVerifiedOwner = hasOwnerMasterAccess
                )
            }

            DisposableEffect(ambientSoundPlayer) {
                onDispose {
                    ambientSoundPlayer.release()
                }
            }

            LaunchedEffect(
                pomodoroState.isAmbientPlaying,
                pomodoroState.selectedAmbientTrack,
                pomodoroState.ambientVolume
            ) {
                ambientSoundPlayer.updateState(
                    playing = pomodoroState.isAmbientPlaying,
                    track = pomodoroState.selectedAmbientTrack,
                    volume = pomodoroState.ambientVolume
                )
            }

            LaunchedEffect(toolRunnerViewModel) {
                toolRunnerViewModel.feedbackCue.collect { cue ->
                    studioFeedbackPlayer.play(
                        cue = cue,
                        soundEnabled = mainViewModel.soundEffectsEnabled.value,
                        hapticsEnabled = mainViewModel.hapticsEnabled.value
                    )
                }
            }

            LaunchedEffect(studentZoneViewModel) {
                studentZoneViewModel.feedbackEvents.collect { event ->
                    val prefs = studentZoneViewModel.pomodoroState.value
                    studioFeedbackPlayer.play(
                        cue = event.cue,
                        soundEnabled = prefs.soundEnabled && mainViewModel.soundEffectsEnabled.value,
                        hapticsEnabled = prefs.hapticsEnabled && mainViewModel.hapticsEnabled.value
                    )
                    if (event.bannerMessage.isNotBlank()) {
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(event.bannerMessage)
                        }
                    }
                }
            }

            SharedTransitionLayout(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AerovantDeepNavy)
            ) {
                CompositionLocalProvider(
                    LocalSharedTransitionScope provides this,
                    LocalStudioSoundEffects provides { cue ->
                        studioFeedbackPlayer.play(
                            cue = cue,
                            soundEnabled = mainViewModel.soundEffectsEnabled.value,
                            hapticsEnabled = mainViewModel.hapticsEnabled.value
                        )
                    }
                ) {
                    val showBottomBar = currentDestination != AppNavDestination.TOOL_RUNNER &&
                        currentDestination != AppNavDestination.STUDENT_ZONE &&
                        currentDestination != AppNavDestination.STUDENT_TOOL_RUNNER &&
                        currentDestination != AppNavDestination.ADMIN_ACCESS_CENTER &&
                        currentDestination != AppNavDestination.ADMIN_PANEL &&
                        currentDestination != AppNavDestination.THEME_STORE &&
                        currentDestination != AppNavDestination.ICON_STORE &&
                        currentDestination != AppNavDestination.COMING_SOON_ROADMAP &&
                        currentDestination != AppNavDestination.REWARDS_HUB &&
                        currentDestination != AppNavDestination.ADVANCED_AI_LAB &&
                        currentDestination != AppNavDestination.SECURITY_SUITE &&
                        currentDestination != AppNavDestination.COLLEGE_RIGHTS &&
                        currentDestination != AppNavDestination.VIDEO_EDITOR

                    Scaffold(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(AerovantDeepNavy),
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            AnimatedVisibility(
                                visible = showBottomBar,
                                enter = fadeIn(spring(stiffness = 450f)) +
                                    slideInVertically(spring(dampingRatio = 0.85f, stiffness = 400f)) { it } +
                                    expandVertically(spring(stiffness = 420f)),
                                exit = fadeOut(spring(stiffness = 450f)) +
                                    slideOutVertically(spring(stiffness = 420f)) { it } +
                                    shrinkVertically(spring(stiffness = 420f))
                            ) {
                                NavigationBar(
                                    modifier = Modifier
                                        .windowInsetsPadding(WindowInsets.navigationBars),
                                    containerColor = AerovantNavyCard,
                                    tonalElevation = 8.dp
                                ) {
                                    NavigationBarItem(
                                        selected = (currentDestination == AppNavDestination.DASHBOARD),
                                        onClick = { mainViewModel.navigateTo(AppNavDestination.DASHBOARD) },
                                        icon = { Icon(Icons.Default.MovieCreation, contentDescription = "Video Studio") },
                                        label = { Text("Video", fontSize = 11.sp) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = AerovantCyan,
                                            selectedTextColor = AerovantCyan,
                                            indicatorColor = AerovantNavySurface,
                                            unselectedIconColor = AerovantTextMuted,
                                            unselectedTextColor = AerovantTextMuted
                                        )
                                    )
                                    NavigationBarItem(
                                        selected = (currentDestination == AppNavDestination.TOOLS),
                                        onClick = { mainViewModel.navigateTo(AppNavDestination.TOOLS) },
                                        icon = { Icon(Icons.Default.Explore, contentDescription = "AI Tools") },
                                        label = { Text("AI Tools", fontSize = 11.sp) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = AerovantCyan,
                                            selectedTextColor = AerovantCyan,
                                            indicatorColor = AerovantNavySurface,
                                            unselectedIconColor = AerovantTextMuted,
                                            unselectedTextColor = AerovantTextMuted
                                        )
                                    )
                                    NavigationBarItem(
                                        selected = (currentDestination == AppNavDestination.FAVORITES),
                                        onClick = { mainViewModel.navigateTo(AppNavDestination.FAVORITES) },
                                        icon = { Icon(Icons.Default.Favorite, contentDescription = "Favorites") },
                                        label = { Text("Favorites", fontSize = 11.sp) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = AerovantCyan,
                                            selectedTextColor = AerovantCyan,
                                            indicatorColor = AerovantNavySurface,
                                            unselectedIconColor = AerovantTextMuted,
                                            unselectedTextColor = AerovantTextMuted
                                        )
                                    )
                                    NavigationBarItem(
                                        selected = (currentDestination == AppNavDestination.CHAT),
                                        onClick = { mainViewModel.navigateTo(AppNavDestination.CHAT) },
                                        icon = { Icon(Icons.Default.Chat, contentDescription = "AI Chat") },
                                        label = { Text("AI Chat", fontSize = 11.sp) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = AerovantCyan,
                                            selectedTextColor = AerovantCyan,
                                            indicatorColor = AerovantNavySurface,
                                            unselectedIconColor = AerovantTextMuted,
                                            unselectedTextColor = AerovantTextMuted
                                        )
                                    )
                                    NavigationBarItem(
                                        selected = (currentDestination == AppNavDestination.WORKSPACE),
                                        onClick = { mainViewModel.navigateTo(AppNavDestination.WORKSPACE) },
                                        icon = { Icon(Icons.Default.FolderSpecial, contentDescription = "Workspace") },
                                        label = { Text("Workspace", fontSize = 11.sp) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = AerovantCyan,
                                            selectedTextColor = AerovantCyan,
                                            indicatorColor = AerovantNavySurface,
                                            unselectedIconColor = AerovantTextMuted,
                                            unselectedTextColor = AerovantTextMuted
                                        )
                                    )
                                    NavigationBarItem(
                                        selected = (currentDestination == AppNavDestination.PROFILE),
                                        onClick = { mainViewModel.navigateTo(AppNavDestination.PROFILE) },
                                        icon = { Icon(Icons.Default.Person, contentDescription = "Studio Settings") },
                                        label = { Text("Settings", fontSize = 11.sp) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = AerovantCyan,
                                            selectedTextColor = AerovantCyan,
                                            indicatorColor = AerovantNavySurface,
                                            unselectedIconColor = AerovantTextMuted,
                                            unselectedTextColor = AerovantTextMuted
                                        )
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        AnimatedContent(
                            targetState = currentDestination,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            transitionSpec = {
                                val toolDestinations = setOf(
                                    AppNavDestination.TOOL_RUNNER,
                                    AppNavDestination.STUDENT_TOOL_RUNNER,
                                    AppNavDestination.ADVANCED_AI_LAB
                                )
                                val isOpeningTool = targetState in toolDestinations
                                val isClosingTool = initialState in toolDestinations && !isOpeningTool
                                if (isOpeningTool || isClosingTool) {
                                    ToolMotionSpecs.toolOpenTransition(isOpening = isOpeningTool)
                                } else {
                                    (fadeIn(spring(stiffness = 460f)) + slideInHorizontally(
                                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                                    ) { fullWidth ->
                                        if (targetState.ordinal >= initialState.ordinal) fullWidth / 10 else -fullWidth / 10
                                    }) togetherWith (fadeOut(spring(stiffness = 480f)) + slideOutHorizontally(
                                        animationSpec = spring(dampingRatio = 0.9f, stiffness = 440f)
                                    ) { fullWidth ->
                                        if (targetState.ordinal >= initialState.ordinal) -fullWidth / 12 else fullWidth / 12
                                    })
                                }
                            },
                            label = "main_destination_transition"
                        ) { destination ->
                            CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                when (destination) {
                                    AppNavDestination.DASHBOARD -> {
                                        DashboardScreen(
                                            userWallet = userWallet,
                                            creditAlertState = visibleCreditAlert,
                                            onDismissCreditAlert = { mainViewModel.dismissCreditAlert() },
                                            onOpenTool = { tool -> mainViewModel.openTool(tool) },
                                            onQuickGenerateVideo = { prompt, stylePreset, outputMode ->
                                                val isWomanPreset = stylePreset.contains("Woman", ignoreCase = true)
                                                val targetTool = if (isWomanPreset) {
                                                    ToolRegistry.getToolById("studio_cinematic_woman_video")
                                                } else {
                                                    ToolRegistry.getToolById("studio_video_editor")
                                                }
                                                if (targetTool != null) {
                                                    val prefillMap = if (targetTool.id == "studio_cinematic_woman_video") {
                                                        mapOf(
                                                            "character_role" to prompt,
                                                            "emotion" to "Natural expressive gaze, soft breeze in hair, realistic subtle movement",
                                                            "output_mode" to outputMode
                                                        )
                                                    } else {
                                                        val mappedMode = when {
                                                            outputMode.contains("Seedance Pro", ignoreCase = true) -> "Seedance Pro + Seedream 3-Scene 1080p MP4"
                                                            outputMode.contains("Seedance", ignoreCase = true) -> "Seedance 1.0 Cloud / 1080p Cinema MP4"
                                                            outputMode.contains("3-Scene") -> "Real-Time 1080p MP4 (3-Scene Cinema AI)"
                                                            outputMode.contains("Gemini Nano") -> "Fast 1080p MP4 (Gemini Nano Banana Pro)"
                                                            outputMode.contains("FLUX Realism") -> "Free 1080p MP4 (FLUX Realism Cinema)"
                                                            outputMode.contains("FLUX 3D") -> "Free 1080p MP4 (FLUX 3D / Anime)"
                                                            outputMode.contains("AI Horde") -> "Free 1080p MP4 (AI Horde Unlimited)"
                                                            outputMode.contains("HF Wan") -> "Real MP4 Video (HF Wan 2.1/2.2)"
                                                            else -> "Cinematic Storyboard Script"
                                                        }
                                                        mapOf(
                                                            "video_concept" to "$prompt ($stylePreset)",
                                                            "style" to "Cinematic Photorealistic 8K",
                                                            "output_mode" to mappedMode
                                                        )
                                                    }
                                                    mainViewModel.openToolWithPrefill(
                                                        tool = targetTool,
                                                        inputs = prefillMap,
                                                        autoExecute = true
                                                    )
                                                }
                                            },
                                            onOpenStudentZone = { mainViewModel.openStudentZone() },
                                            onOpenSecuritySuite = { mainViewModel.openSecuritySuite() },
                                            onOpenCollegeRights = { mainViewModel.openCollegeRights() },
                                            onOpenVideoEditor = { mainViewModel.openVideoEditor() },
                                            onOpenAdvancedAiLab = { mainViewModel.openAdvancedAiLab() },
                                            onNavigateToTools = { mainViewModel.navigateTo(AppNavDestination.TOOLS) },
                                            onNavigateToChat = { mainViewModel.navigateTo(AppNavDestination.CHAT) },
                                            onNavigateToPlans = { showPlansDialog = true },
                                            onOpenThemeStore = {
                                                themeStoreReturnDest = AppNavDestination.DASHBOARD
                                                mainViewModel.openThemeStore()
                                            },
                                            onOpenIconStore = {
                                                iconStoreReturnDest = AppNavDestination.DASHBOARD
                                                mainViewModel.openIconStore()
                                            },
                                            onOpenRoadmap = {
                                                roadmapReturnDest = AppNavDestination.DASHBOARD
                                                mainViewModel.openComingSoonRoadmap()
                                            },
                                            verifiedReferralCount = maxOf(
                                                referralRecords.size,
                                                userWallet?.successfulReferralsCount?.toInt() ?: 0
                                            ),
                                            onOpenRewardsHub = { tab ->
                                                mainViewModel.openRewardsHub(tab)
                                            },
                                            isGuestMode = isGuestMode,
                                            announcementBanner = platformConfig.publicReleaseAnnouncement,
                                            onSignInFromGuest = { mainViewModel.exitGuestModeToSignIn() },
                                            onClaimDailyCredits = { mainViewModel.claimDailyCredits() },
                                            onClaimStreak = { mainViewModel.claimDailyStreak() },
                                            onWatchAd = { showAdMobHub = true },
                                            onQuickWatchRewardedAd = { launchRewardedBenefit(AdWatchBenefit.CREDITS_PACK, false) }
                                        )
                                    }

                                    AppNavDestination.TOOLS -> {
                                        ToolDirectoryScreen(
                                            searchQuery = searchQuery,
                                            onSearchQueryChange = { mainViewModel.setSearchQuery(it) },
                                            selectedCategory = selectedCategory,
                                            onSelectCategory = { mainViewModel.setCategoryFilter(it) },
                                            onOpenTool = { tool ->
                                                mainViewModel.openTool(tool, returnDestination = AppNavDestination.TOOLS)
                                            },
                                            onOpenStudentTool = { studentTool ->
                                                mainViewModel.openStudentTool(studentTool, returnDestination = AppNavDestination.TOOLS)
                                            },
                                            onOpenStudentZone = { mainViewModel.openStudentZone() },
                                            onOpenSecuritySuite = { mainViewModel.openSecuritySuite() },
                                            onOpenCollegeRights = { mainViewModel.openCollegeRights() },
                                            onOpenVideoEditor = { mainViewModel.openVideoEditor() },
                                            studentCostOverrides = studentCostOverrides,
                                            showBannerAds = userWallet.shouldShowBannerAds(),
                                            onRemoveAds = { showPlansDialog = true },
                                            userWallet = userWallet,
                                            onQuickWatchRewardedAd = { launchRewardedBenefit(AdWatchBenefit.CREDITS_PACK, false) }
                                        )
                                    }

                                    AppNavDestination.FAVORITES -> {
                                        FavoritesScreen(
                                            favoriteToolIds = effectiveFavoriteIds,
                                            onToggleFavorite = { mainViewModel.toggleFavoriteTool(it) },
                                            onOpenTool = { tool ->
                                                mainViewModel.openTool(tool, returnDestination = AppNavDestination.FAVORITES)
                                            },
                                            onNavigateToTools = { mainViewModel.navigateTo(AppNavDestination.TOOLS) }
                                        )
                                    }

                                    AppNavDestination.STUDENT_ZONE -> {
                                        StudentZoneScreen(
                                            userWallet = userWallet,
                                            viewModel = studentZoneViewModel,
                                            onOpenStudentTool = { studentTool ->
                                                mainViewModel.openStudentTool(studentTool, returnDestination = AppNavDestination.STUDENT_ZONE)
                                            },
                                            onOpenCollegeRights = { mainViewModel.openCollegeRights() },
                                            disabledToolIds = platformConfig.disabledStudentToolIds.toSet(),
                                            onNavigateToPlans = { showPlansDialog = true },
                                            onBack = { mainViewModel.navigateTo(AppNavDestination.DASHBOARD) }
                                        )
                                    }

                                    AppNavDestination.SECURITY_SUITE -> {
                                        SecuritySuiteScreen(
                                            userWallet = userWallet,
                                            viewModel = securitySuiteViewModel,
                                            disabledToolIds = platformConfig.disabledSecurityToolIds.toSet(),
                                            onOpenCollegeRights = { mainViewModel.openCollegeRights() },
                                            onBack = { mainViewModel.navigateTo(AppNavDestination.DASHBOARD) }
                                        )
                                    }

                                    AppNavDestination.COLLEGE_RIGHTS -> {
                                        CollegeRightsScreen(
                                            userWallet = userWallet,
                                            viewModel = collegeRightsViewModel,
                                            onBack = { mainViewModel.navigateTo(AppNavDestination.DASHBOARD) }
                                        )
                                    }

                                    AppNavDestination.VIDEO_EDITOR -> {
                                        VideoEditorHomeScreen(
                                            userWallet = userWallet,
                                            hasOwnerMasterAccess = hasOwnerMasterAccess,
                                            viewModel = videoEditorViewModel,
                                            onUpgradePlan = { showPlansDialog = true },
                                            onBack = { mainViewModel.navigateTo(AppNavDestination.DASHBOARD) }
                                        )
                                    }

                                    AppNavDestination.ADVANCED_AI_LAB -> {
                                        AdvancedAiLabScreen(
                                            userWallet = userWallet,
                                            favoriteToolIds = effectiveFavoriteIds,
                                            onToggleFavorite = { mainViewModel.toggleFavoriteTool(it) },
                                            onOpenTool = { tool ->
                                                mainViewModel.openTool(tool, returnDestination = AppNavDestination.ADVANCED_AI_LAB)
                                            },
                                            onLaunchWorkflowPreset = { tool, prefillInputs ->
                                                mainViewModel.openToolWithPrefill(
                                                    tool = tool,
                                                    inputs = prefillInputs,
                                                    autoExecute = false,
                                                    returnDestination = AppNavDestination.ADVANCED_AI_LAB
                                                )
                                            },
                                            onNavigateToPlans = { showPlansDialog = true },
                                            onBack = { mainViewModel.navigateTo(AppNavDestination.DASHBOARD) }
                                        )
                                    }

                                    AppNavDestination.STUDENT_TOOL_RUNNER -> {
                                        val studentTool = activeStudentTool
                                        if (studentTool != null) {
                                            StudentToolRunnerScreen(
                                                tool = studentTool,
                                                userWallet = userWallet,
                                                viewModel = studentZoneViewModel,
                                                onBack = { mainViewModel.navigateTo(studentRunnerReturnDest) },
                                                onUpgradePlan = { showPlansDialog = true },
                                                onWatchAd = { showAdMobHub = true },
                                                onQuickWatchRewardedAd = { launchRewardedBenefit(AdWatchBenefit.CREDITS_PACK, false) }
                                            )
                                        } else {
                                            mainViewModel.navigateTo(AppNavDestination.STUDENT_ZONE)
                                        }
                                    }

                                    AppNavDestination.CHAT -> {
                                        ChatScreen(
                                            viewModel = chatViewModel
                                        )
                                    }

                                    AppNavDestination.WORKSPACE -> {
                                        val authedUser = currentUser
                                        if (authedUser != null) {
                                            WorkspaceScreen(
                                                userId = authedUser.uid,
                                                viewModel = workspaceViewModel
                                            )
                                        } else {
                                            GuestWorkspaceGate(
                                                onSignIn = { mainViewModel.exitGuestModeToSignIn() }
                                            )
                                        }
                                    }

                                    AppNavDestination.PROFILE -> {
                                        ProfileScreen(
                                            user = currentUser,
                                            wallet = userWallet,
                                            creditTransactions = creditTransactions,
                                            creditAlertState = visibleCreditAlert,
                                            onDismissCreditAlert = { mainViewModel.dismissCreditAlert() },
                                            isDarkMode = isDarkMode,
                                            onToggleDarkMode = { mainViewModel.toggleDarkMode() },
                                            themeMode = themeMode,
                                            onSelectThemeMode = { mainViewModel.setThemeMode(it) },
                                            currentLanguage = currentLanguage,
                                            onSelectLanguage = { mainViewModel.setLanguage(it) },
                                            soundEffectsEnabled = soundEffectsEnabled,
                                            onToggleSoundEffects = { mainViewModel.toggleSoundEffects() },
                                            hapticsEnabled = hapticsEnabled,
                                            onToggleHaptics = { mainViewModel.toggleHaptics() },
                                            aestheticMode = aestheticMode,
                                            onSelectAestheticMode = { mainViewModel.setAestheticMode(it) },
                                            accentColorId = accentColorId,
                                            onSelectAccentColor = { mainViewModel.setAccentColorId(it) },
                                            activeTheme = activeTheme,
                                            savedPremiumTheme = savedPremiumTheme,
                                            adminRole = adminRole,
                                            isGuestMode = isGuestMode,
                                            paymentRequests = userPaymentRequests,
                                            deletionRequests = userDeletionRequests,
                                            platformConfig = platformConfig,
                                            onOpenThemeStore = {
                                                themeStoreReturnDest = AppNavDestination.PROFILE
                                                mainViewModel.openThemeStore()
                                            },
                                            onOpenIconStore = {
                                                iconStoreReturnDest = AppNavDestination.PROFILE
                                                mainViewModel.openIconStore()
                                            },
                                            onOpenRoadmap = {
                                                roadmapReturnDest = AppNavDestination.PROFILE
                                                mainViewModel.openComingSoonRoadmap()
                                            },
                                            onOpenPlans = { showPlansDialog = true },
                                            onOpenAdmin = { mainViewModel.navigateTo(AppNavDestination.ADMIN_ACCESS_CENTER) },
                                            onClaimDailyCredits = { mainViewModel.claimDailyCredits() },
                                            onClaimStreak = { mainViewModel.claimDailyStreak() },
                                            onWatchAd = { showAdMobHub = true },
                                            onQuickWatchRewardedAd = { launchRewardedBenefit(AdWatchBenefit.CREDITS_PACK, false) },
                                            onSignInFromGuest = { mainViewModel.exitGuestModeToSignIn() },
                                            onClearGuestData = { mainViewModel.clearGuestData() },
                                            onRequestAccountDeletion = { reason, cb ->
                                                mainViewModel.requestAccountDeletion(reason, context, cb)
                                            },
                                            onSubmitDeletionSupportTicket = { details ->
                                                mainViewModel.submitSupportTicket(
                                                    subject = "Account Deletion Assistance",
                                                    message = details,
                                                    category = "ACCOUNT_DELETION"
                                                )
                                            },
                                            onSignOut = {
                                                if (isGuestMode) {
                                                    mainViewModel.exitGuestModeToSignIn()
                                                } else {
                                                    scope.launch {
                                                        mainViewModel.authRepo.signOut(context)
                                                    }
                                                }
                                            }
                                        )
                                    }

                                    AppNavDestination.TOOL_RUNNER -> {
                                        val tool = activeTool
                                        if (tool != null) {
                                            val matchingPrefill = pendingPrefill?.takeIf { it.toolId == tool.id }
                                            ToolRunnerScreen(
                                                tool = tool,
                                                userWallet = userWallet,
                                                viewModel = toolRunnerViewModel,
                                                onBack = { mainViewModel.navigateTo(toolRunnerReturnDest) },
                                                prefillRequest = matchingPrefill,
                                                onPrefillConsumed = { mainViewModel.consumePendingPrefill() },
                                                creditAlertState = visibleCreditAlert,
                                                onUpgradePlan = { showPlansDialog = true },
                                                onClaimDailyCredits = { mainViewModel.claimDailyCredits() },
                                                onDismissCreditAlert = { mainViewModel.dismissCreditAlert() },
                                                onWatchAd = { showAdMobHub = true },
                                                onQuickWatchRewardedAd = { launchRewardedBenefit(AdWatchBenefit.CREDITS_PACK, false) }
                                            )
                                        } else {
                                            mainViewModel.navigateTo(AppNavDestination.DASHBOARD)
                                        }
                                    }

                                    AppNavDestination.ADMIN_ACCESS_CENTER -> {
                                        AdminAccessCenterScreen(
                                            currentUser = currentUser,
                                            initialRole = adminRole,
                                            isGuestMode = isGuestMode,
                                            authRepo = mainViewModel.authRepo,
                                            commerceRepo = mainViewModel.commerceRepo,
                                            onVerifiedRoleUpdated = { verified ->
                                                mainViewModel.updateVerifiedAdminRole(verified)
                                            },
                                            onOpenAdminDashboard = { section ->
                                                mainViewModel.openAdminDashboard(section)
                                            },
                                            onShowMessage = { msg -> mainViewModel.showMessage(msg) },
                                            onBack = { mainViewModel.navigateTo(AppNavDestination.PROFILE) }
                                        )
                                    }

                                    AppNavDestination.ADMIN_PANEL -> {
                                        AdminScreen(
                                            actorUid = currentUser?.uid.orEmpty(),
                                            adminRole = adminRole,
                                            initialSection = selectedAdminSection,
                                            authRepo = mainViewModel.authRepo,
                                            commerceRepo = mainViewModel.commerceRepo,
                                            iconCommerceRepo = mainViewModel.iconCommerceRepo,
                                            paymentConfig = paymentConfig,
                                            platformConfig = platformConfig,
                                            studentCostOverrides = studentCostOverrides,
                                            onUpdateStudentToolCost = { toolId, newCost ->
                                                studentZoneViewModel.updateAdminToolCost(toolId, newCost) { res ->
                                                    res.onFailure { err ->
                                                        mainViewModel.showMessage(err.message ?: "Admin cost update failed.")
                                                    }
                                                }
                                            },
                                            onShowMessage = { msg -> mainViewModel.showMessage(msg) },
                                            onBack = { mainViewModel.navigateTo(AppNavDestination.ADMIN_ACCESS_CENTER) }
                                        )
                                    }

                                    AppNavDestination.PLANS -> {
                                        showPlansDialog = true
                                        mainViewModel.navigateTo(AppNavDestination.PROFILE)
                                    }

                                    AppNavDestination.THEME_STORE -> {
                                        ThemeStoreScreen(
                                            wallet = userWallet,
                                            activeThemeSpec = activeThemeSpec,
                                            hasOwnerMasterAccess = hasOwnerMasterAccess,
                                            isGuestMode = isGuestMode,
                                            customPresets = customThemePresets,
                                            rewardHistory = themeRewardHistory,
                                            platformConfig = platformConfig,
                                            paymentConfig = paymentConfig,
                                            appearanceMode = themeAppearanceMode,
                                            entitlementBanner = themeEntitlementBanner,
                                            isApplyingTheme = isApplyingTheme,
                                            onApplyThemeSpec = { spec, onResult ->
                                                mainViewModel.applyThemeSpec(spec, onResult)
                                            },
                                            onSaveCustomPreset = { preset ->
                                                mainViewModel.saveCustomThemePreset(preset)
                                            },
                                            onDeleteCustomPreset = { presetId ->
                                                mainViewModel.deleteCustomThemePreset(presetId)
                                            },
                                            onWatchRewardedAdForTheme = { targetTheme ->
                                                launchRewardedThemeAd(targetTheme)
                                            },
                                            onBuySingleTheme = { themeSpec ->
                                                mainViewModel.openCheckoutForTheme(themeSpec)
                                            },
                                            onSelectAppearanceMode = { mode ->
                                                mainViewModel.selectThemeAppearanceMode(mode)
                                            },
                                            onUpgradePlan = { showPlansDialog = true },
                                            onSignInFromGuest = { mainViewModel.exitGuestModeToSignIn() },
                                            onBack = { mainViewModel.navigateTo(themeStoreReturnDest) }
                                        )
                                    }

                                    AppNavDestination.ICON_STORE -> {
                                        IconStoreScreen(
                                            wallet = userWallet,
                                            hasOwnerMasterAccess = hasOwnerMasterAccess,
                                            isGuestMode = isGuestMode,
                                            userPaymentRequests = userPaymentRequests,
                                            userIconOrders = userIconOrders,
                                            userIconEntitlements = userIconEntitlements,
                                            activeLauncherIconId = activeLauncherIconId,
                                            iconActivationBanner = iconActivationBanner,
                                            onDismissActivationBanner = { mainViewModel.dismissIconActivationBanner() },
                                            onBuyIcon = { icon -> mainViewModel.openCheckoutForIcon(icon) },
                                            onApplyIcon = { iconId -> mainViewModel.applyOwnedIcon(iconId) },
                                            onRetryActivation = { order -> mainViewModel.retryFailedIconActivation(order) },
                                            onContactSupport = { subject ->
                                                mainViewModel.submitSupportTicket(
                                                    subject = subject,
                                                    message = "User requested launcher icon activation assistance.",
                                                    category = "BILLING"
                                                )
                                            },
                                            onRequestCustomService = { service, concept ->
                                                mainViewModel.openCheckoutForIconService(service, concept)
                                            },
                                            onSignInFromGuest = { mainViewModel.exitGuestModeToSignIn() },
                                            onBack = { mainViewModel.navigateTo(iconStoreReturnDest) },
                                            isCustomImportUnlocked = isCustomImportUnlocked,
                                            customImportEntitlement = customImportEntitlement,
                                            customImportedEmblems = customImportedEmblems,
                                            activeCustomEmblem = activeCustomEmblem,
                                            onRestorePreviousIcon = { mainViewModel.restorePreviousIcon(context) },
                                            onSaveCustomEmblem = { emblem -> mainViewModel.saveCustomEmblem(emblem) },
                                            onDeleteCustomEmblem = { id -> mainViewModel.deleteCustomEmblem(id) },
                                            onApplyCustomEmblem = { emblem ->
                                                mainViewModel.applyCustomEmblem(emblem, context)
                                            }
                                        )
                                    }

                                    AppNavDestination.COMING_SOON_ROADMAP -> {
                                        ComingSoonRoadmapScreen(
                                            platformConfig = platformConfig,
                                            onBack = { mainViewModel.navigateTo(roadmapReturnDest) }
                                        )
                                    }

                                    AppNavDestination.REWARDS_HUB -> {
                                        RewardsAndMissionsScreen(
                                            wallet = userWallet,
                                            isGuestMode = isGuestMode,
                                            initialTab = selectedRewardsTab,
                                            referralRecords = referralRecords,
                                            isBusy = isRewardsActionBusy,
                                            onClaimMission = { mission -> mainViewModel.claimDailyMission(mission) },
                                            onClaimStreak = { mainViewModel.claimDailyStreak() },
                                            onOpenToolsCatalog = { mainViewModel.navigateTo(AppNavDestination.TOOLS) },
                                            onOpenStudentZone = { mainViewModel.openStudentZone() },
                                            onShareInviteCompleted = { mainViewModel.recordInviteSharedToday() },
                                            onRedeemReferralCode = { code, cb -> mainViewModel.redeemReferralCode(code, cb) },
                                            onClaimMilestone = { ms -> mainViewModel.claimReferralMilestone(ms) },
                                            onSignInFromGuest = { mainViewModel.exitGuestModeToSignIn() },
                                            onOpenPlans = { showPlansDialog = true },
                                            onShowMessage = { msg -> mainViewModel.showMessage(msg) },
                                            onBack = { mainViewModel.navigateTo(AppNavDestination.DASHBOARD) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showPlansDialog) {
                        PlansDialog(
                            currentPlanId = userWallet?.planId ?: "free",
                            userWallet = userWallet,
                            onSelectPlan = { tier ->
                                showPlansDialog = false
                                mainViewModel.selectPlan(tier)
                            },
                            onUnlockAdFree = { option ->
                                mainViewModel.unlockAdFreeWithCredits(option)
                            },
                            onWatchAdForCredits = {
                                showPlansDialog = false
                                launchRewardedBenefit(AdWatchBenefit.CREDITS_PACK, false)
                            },
                            onDismiss = { showPlansDialog = false }
                        )
                    }

                    // Real Manual UPI Payment Checkout Form (NEVER auto-unlocks on submit or dismiss)
                    activeCheckoutDraft?.let { draft ->
                        PaymentCheckoutDialog(
                            draft = draft,
                            paymentConfig = paymentConfig,
                            onSubmitUpiRequest = { orderId, utr, paymentDateTime, screenshotUri, notes, onComplete ->
                                mainViewModel.submitManualUpiPayment(
                                    orderId = orderId,
                                    utr = utr,
                                    paymentDateTime = paymentDateTime,
                                    screenshotUri = screenshotUri,
                                    notes = notes,
                                    onResult = onComplete
                                )
                            },
                            onDismiss = { mainViewModel.dismissCheckoutDialog() }
                        )
                    }

                    if (showAdMobHub) {
                        AdMobRealtimeHubDialog(
                            userWallet = userWallet,
                            onLaunchRewardedBenefit = { benefit ->
                                launchRewardedBenefit(benefit, false)
                            },
                            onLaunchUnityRewarded = { benefit ->
                                launchRewardedBenefit(benefit, true)
                            },
                            onLaunchUnityInterstitial = {
                                val activity = context.findActivity()
                                if (activity == null) {
                                    mainViewModel.showMessage("Activity unavailable for displaying ad.")
                                    return@AdMobRealtimeHubDialog
                                }
                                UnityAdsManager.showInterstitialAd(
                                    activity = activity,
                                    onComplete = { mainViewModel.showMessage("Unity Interstitial completed!") },
                                    onNotReady = { err -> mainViewModel.showMessage(err) }
                                )
                            },
                            onShowToast = { msg -> mainViewModel.showMessage(msg) },
                            onDismiss = { showAdMobHub = false }
                        )
                    }

                    if (isPreparingRewardedAd) {
                        RewardedAdPreparingDialog(
                            message = preparingRewardedMessage,
                            onCancel = { RewardedAdCoordinator.cancelPreparation() }
                        )
                    }

                    lastAdRewardResult?.let { rewardResult ->
                        RewardEarnedCelebrationDialog(
                            result = rewardResult,
                            onDismiss = { mainViewModel.dismissAdRewardPopup() },
                            onWatchAnother = { launchRewardedBenefit(rewardResult.benefit, false) }
                        )
                    }

                    if (showStreakDialog) {
                        DailyStreakDialog(
                            userWallet = userWallet,
                            justClaimedResult = streakPopupResult,
                            onClaimNow = { mainViewModel.claimDailyStreak() },
                            onDismiss = { mainViewModel.dismissStreakDialog() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuestWorkspaceGate(onSignIn: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AerovantDeepNavy)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
            border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Sign in required for Workspace",
                    tint = AerovantCyan,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = "Cloud Workspace Requires Sign-In",
                    color = AerovantTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Temporary Guest sessions do not store cloud files or saved projects. Sign in with Google or Email to sync your Workspace and transfer guest favorites.",
                    color = AerovantTextMuted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onSignIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guest_workspace_signin_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue)
                ) {
                    Text("Sign In / Create Account", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun MaintenanceOverlayScreen(
    message: String,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AerovantDeepNavy)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
            border = BorderStroke(1.dp, AerovantElectricBlue.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Build,
                    contentDescription = "Scheduled Maintenance",
                    tint = AerovantCyan,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = "Scheduled Maintenance",
                    color = AerovantTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                Text(
                    text = message,
                    color = AerovantTextMuted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
                Button(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("maintenance_sign_out_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue)
                ) {
                    Text("Switch Account / Sign Out", color = Color.White)
                }
            }
        }
    }
}
