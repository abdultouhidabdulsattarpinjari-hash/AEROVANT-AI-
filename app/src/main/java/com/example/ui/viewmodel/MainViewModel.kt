package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthRepository
import com.example.data.FirestoreRepository
import com.example.data.IconCommerceRepository
import com.example.data.PlatformCommerceRepository
import com.example.data.ReferralAndMissionsRepository
import com.example.data.StudentToolRegistry
import com.example.data.ToolRegistry
import com.example.data.VerifiedAuthClaims
import com.example.model.AahadSplashContent
import com.example.model.AccountApprovalStatus
import com.example.model.AccountDeletionRequest
import com.example.model.AdFreeOption
import com.example.model.AdRewardClaimResult
import com.example.model.AdWatchBenefit
import com.example.model.AdminDashboardSection
import com.example.model.AdminRole
import com.example.model.AerovantPremiumTheme
import com.example.model.AerovantThemeAppearanceMode
import com.example.model.AerovantThemeCatalog
import com.example.model.AerovantThemeSpec
import com.example.model.AppIconCatalog
import com.example.model.AppStartupPhase
import com.example.model.AppStartupState
import com.example.model.CheckoutItemDraft
import com.example.model.ComingSoonCatalog
import com.example.model.CreditTransaction
import com.example.model.CustomIconRequest
import com.example.model.CustomImportEntitlement
import com.example.model.CustomImportedEmblem
import com.example.model.CustomThemePreset
import com.example.model.DailyMissionType
import com.example.model.ExtendedThemeEntitlementPolicy
import com.example.model.FeatureAvailabilitySnapshot
import com.example.model.GuestSessionState
import com.example.model.IconEntitlement
import com.example.model.IconOrder
import com.example.model.IconOrderStatus
import com.example.model.IconStoreServiceType
import com.example.model.OwnerEntitlementPolicy
import com.example.model.PaymentConfig
import com.example.model.PaymentProductType
import com.example.model.PaymentRequest
import com.example.model.PaymentRequestStatus
import com.example.model.PaymentValidation
import com.example.model.PlatformAdminConfig
import com.example.model.PremiumAppIcon
import com.example.model.ReferralMilestoneSpec
import com.example.model.ReferralRecord
import com.example.model.RewardsHubTab
import com.example.model.StreakCheckInResult
import com.example.model.StreakRewardPolicy
import com.example.model.StudentToolDefinition
import com.example.model.SubscriptionTier
import com.example.model.ThemeEntitlementPolicy
import com.example.model.ThemeRewardHistoryEntry
import com.example.model.ToolCategory
import com.example.model.ToolDefinition
import com.example.model.UserEntitlementService
import com.example.model.UserEntitlementSnapshot
import com.example.model.UserWallet
import com.example.ui.components.CreditAlertEvaluator
import com.example.ui.components.CreditAlertLevel
import com.example.ui.components.CreditUsageAlertState
import com.example.ui.theme.AestheticMode
import com.example.ui.theme.AppThemeMode
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.util.CustomEmblemApplyResult
import com.example.util.LauncherIconManager
import com.example.util.LauncherIconSwitchResult
import com.example.util.StudyFeedbackCue
import com.google.firebase.auth.FirebaseUser
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

enum class AppNavDestination {
    DASHBOARD,
    TOOLS,
    FAVORITES,
    STUDENT_ZONE,
    STUDENT_TOOL_RUNNER,
    CHAT,
    WORKSPACE,
    PROFILE,
    TOOL_RUNNER,
    ADMIN_ACCESS_CENTER,
    ADMIN_PANEL,
    PLANS,
    THEME_STORE,
    ICON_STORE,
    COMING_SOON_ROADMAP,
    REWARDS_HUB,
    ADVANCED_AI_LAB,
    SECURITY_SUITE,
    COLLEGE_RIGHTS,
    VIDEO_EDITOR
}

enum class AppLanguage(val code: String, val displayName: String, val isRtl: Boolean) {
    ENGLISH("en", "English", false),
    HINDI("hi", "हिंदी (Hindi)", false),
    URDU("ur", "اردو (Urdu)", true)
}

data class ToolPrefillRequest(
    val toolId: String,
    val inputs: Map<String, String>,
    val autoExecute: Boolean = true,
    val requestId: Long = System.nanoTime()
)

class MainViewModel(
    application: Application,
    val authRepo: AuthRepository = AuthRepository(),
    val firestoreRepo: FirestoreRepository = FirestoreRepository(application),
    val commerceRepo: PlatformCommerceRepository = PlatformCommerceRepository(firestoreRepo.db),
    val iconCommerceRepo: IconCommerceRepository = IconCommerceRepository(firestoreRepo.db),
    val rewardsRepo: ReferralAndMissionsRepository = ReferralAndMissionsRepository(firestoreRepo.db),
    val launcherIconManager: LauncherIconManager = LauncherIconManager(application)
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        authRepo = AuthRepository(),
        firestoreRepo = FirestoreRepository(application)
    )

    private val _currentUser = MutableStateFlow<FirebaseUser?>(authRepo.currentUser)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val _verifiedClaims = MutableStateFlow(VerifiedAuthClaims())
    val verifiedClaims: StateFlow<VerifiedAuthClaims> = _verifiedClaims.asStateFlow()

    private val _adminRole = MutableStateFlow(AdminRole.USER)
    val adminRole: StateFlow<AdminRole> = _adminRole.asStateFlow()

    private val _hasOwnerMasterAccess = MutableStateFlow(false)
    val hasOwnerMasterAccess: StateFlow<Boolean> = _hasOwnerMasterAccess.asStateFlow()

    private val _ownerRegistryVerified = MutableStateFlow(false)

    private val _isAccountStatusLoading = MutableStateFlow(false)
    val isAccountStatusLoading: StateFlow<Boolean> = _isAccountStatusLoading.asStateFlow()

    private val _isRefreshingApprovalStatus = MutableStateFlow(false)
    val isRefreshingApprovalStatus: StateFlow<Boolean> = _isRefreshingApprovalStatus.asStateFlow()

    private val _userEntitlement = MutableStateFlow(UserEntitlementSnapshot())
    val userEntitlement: StateFlow<UserEntitlementSnapshot> = _userEntitlement.asStateFlow()

    // Local temporary Guest Session (never uses signInAnonymously; zero automatic Pro/Admin unlocks)
    private val _guestSession = MutableStateFlow(GuestSessionState())
    val guestSession: StateFlow<GuestSessionState> = _guestSession.asStateFlow()

    private val _userWallet = MutableStateFlow<UserWallet?>(null)
    val userWallet: StateFlow<UserWallet?> = _userWallet.asStateFlow()

    private val _creditTransactions = MutableStateFlow<List<CreditTransaction>>(emptyList())
    val creditTransactions: StateFlow<List<CreditTransaction>> = _creditTransactions.asStateFlow()

    private val _customThemePresets = MutableStateFlow<List<CustomThemePreset>>(emptyList())
    val customThemePresets: StateFlow<List<CustomThemePreset>> = _customThemePresets.asStateFlow()

    private val _themeRewardHistory = MutableStateFlow<List<ThemeRewardHistoryEntry>>(emptyList())
    val themeRewardHistory: StateFlow<List<ThemeRewardHistoryEntry>> = _themeRewardHistory.asStateFlow()

    private val _paymentConfig = MutableStateFlow(PaymentConfig())
    val paymentConfig: StateFlow<PaymentConfig> = _paymentConfig.asStateFlow()

    private val _platformConfig = MutableStateFlow(PlatformAdminConfig())
    val platformConfig: StateFlow<PlatformAdminConfig> = _platformConfig.asStateFlow()

    private val _appStartupState = MutableStateFlow(AppStartupState())
    val appStartupState: StateFlow<AppStartupState> = _appStartupState.asStateFlow()
    private var startupInitJob: Job? = null

    private val _userPaymentRequests = MutableStateFlow<List<PaymentRequest>>(emptyList())
    val userPaymentRequests: StateFlow<List<PaymentRequest>> = _userPaymentRequests.asStateFlow()

    private val _userIconOrders = MutableStateFlow<List<IconOrder>>(emptyList())
    val userIconOrders: StateFlow<List<IconOrder>> = _userIconOrders.asStateFlow()

    private val _userIconEntitlements = MutableStateFlow<List<IconEntitlement>>(emptyList())
    val userIconEntitlements: StateFlow<List<IconEntitlement>> = _userIconEntitlements.asStateFlow()

    private val _activeLauncherIconId = MutableStateFlow(launcherIconManager.resolveCurrentlyEnabledIconId())
    val activeLauncherIconId: StateFlow<String> = _activeLauncherIconId.asStateFlow()

    private val _iconActivationBanner = MutableStateFlow<String?>(null)
    val iconActivationBanner: StateFlow<String?> = _iconActivationBanner.asStateFlow()

    private var lastProcessedActivationKey: String = ""

    private val _userDeletionRequests = MutableStateFlow<List<AccountDeletionRequest>>(emptyList())
    val userDeletionRequests: StateFlow<List<AccountDeletionRequest>> = _userDeletionRequests.asStateFlow()

    private val _customImportEntitlement = MutableStateFlow<CustomImportEntitlement?>(null)
    val customImportEntitlement: StateFlow<CustomImportEntitlement?> = _customImportEntitlement.asStateFlow()

    private val _customImportedEmblems = MutableStateFlow<List<CustomImportedEmblem>>(emptyList())
    val customImportedEmblems: StateFlow<List<CustomImportedEmblem>> = _customImportedEmblems.asStateFlow()

    private val _activeCustomEmblem = MutableStateFlow<CustomImportedEmblem?>(null)
    val activeCustomEmblem: StateFlow<CustomImportedEmblem?> = _activeCustomEmblem.asStateFlow()

    val isCustomImportUnlocked: StateFlow<Boolean> = combine(
        _userWallet,
        _customImportEntitlement,
        _hasOwnerMasterAccess,
        _userPaymentRequests
    ) { wallet, ent, isOwner, requests ->
        if (isOwner) return@combine true
        if (wallet?.hasCustomImportAccess == true) return@combine true
        if (ent != null && ent.active) return@combine true
        requests.any {
            it.productType == PaymentProductType.CUSTOM_IMPORT.id &&
                it.status == PaymentRequestStatus.APPROVED.id
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _activeCheckoutDraft = MutableStateFlow<CheckoutItemDraft?>(null)
    val activeCheckoutDraft: StateFlow<CheckoutItemDraft?> = _activeCheckoutDraft.asStateFlow()

    private var pendingCustomIconDraft: CustomIconRequest? = null

    private var walletObserverJob: Job? = null
    private var transactionsObserverJob: Job? = null
    private var commerceObserversJob: Job? = null

    private val _currentDestination = MutableStateFlow(AppNavDestination.DASHBOARD)
    val currentDestination: StateFlow<AppNavDestination> = _currentDestination.asStateFlow()

    private val _selectedAdminSection = MutableStateFlow(AdminDashboardSection.OVERVIEW)
    val selectedAdminSection: StateFlow<AdminDashboardSection> = _selectedAdminSection.asStateFlow()

    private val _selectedRewardsTab = MutableStateFlow(RewardsHubTab.DAILY_MISSIONS)
    val selectedRewardsTab: StateFlow<RewardsHubTab> = _selectedRewardsTab.asStateFlow()

    private val _referralRecords = MutableStateFlow<List<ReferralRecord>>(emptyList())
    val referralRecords: StateFlow<List<ReferralRecord>> = _referralRecords.asStateFlow()

    private val _isRewardsActionBusy = MutableStateFlow(false)
    val isRewardsActionBusy: StateFlow<Boolean> = _isRewardsActionBusy.asStateFlow()

    private val _activeTool = MutableStateFlow<ToolDefinition?>(null)
    val activeTool: StateFlow<ToolDefinition?> = _activeTool.asStateFlow()

    private val _toolRunnerReturnDest = MutableStateFlow(AppNavDestination.DASHBOARD)
    val toolRunnerReturnDest: StateFlow<AppNavDestination> = _toolRunnerReturnDest.asStateFlow()

    private val _activeStudentTool = MutableStateFlow<StudentToolDefinition?>(null)
    val activeStudentTool: StateFlow<StudentToolDefinition?> = _activeStudentTool.asStateFlow()

    private val _studentRunnerReturnDest = MutableStateFlow(AppNavDestination.STUDENT_ZONE)
    val studentRunnerReturnDest: StateFlow<AppNavDestination> = _studentRunnerReturnDest.asStateFlow()

    private val _pendingToolPrefill = MutableStateFlow<ToolPrefillRequest?>(null)
    val pendingToolPrefill: StateFlow<ToolPrefillRequest?> = _pendingToolPrefill.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<ToolCategory?>(null)
    val selectedCategory: StateFlow<ToolCategory?> = _selectedCategory.asStateFlow()

    private val _themeMode = MutableStateFlow(AppThemeMode.DARK)
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _isDarkMode = MutableStateFlow(true)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    // Authoritative 108+ Themes & Custom Studio state — derived strictly from verified Firestore + Owner Master Claims
    private val _activeTheme = MutableStateFlow(AerovantPremiumTheme.MIDNIGHT_PRO)
    val activeTheme: StateFlow<AerovantPremiumTheme> = _activeTheme.asStateFlow()

    private val _activeThemeSpec = MutableStateFlow(AerovantThemeCatalog.defaultTheme)
    val activeThemeSpec: StateFlow<AerovantThemeSpec> = _activeThemeSpec.asStateFlow()

    private val _savedPremiumTheme = MutableStateFlow<AerovantPremiumTheme?>(null)
    val savedPremiumTheme: StateFlow<AerovantPremiumTheme?> = _savedPremiumTheme.asStateFlow()

    private val _themeAppearanceMode = MutableStateFlow(AerovantThemeAppearanceMode.AUTO)
    val themeAppearanceMode: StateFlow<AerovantThemeAppearanceMode> = _themeAppearanceMode.asStateFlow()

    private val _themeEntitlementBanner = MutableStateFlow<String?>(null)
    val themeEntitlementBanner: StateFlow<String?> = _themeEntitlementBanner.asStateFlow()

    private val _isApplyingTheme = MutableStateFlow(false)
    val isApplyingTheme: StateFlow<Boolean> = _isApplyingTheme.asStateFlow()

    private var lastSyncedEntitlementKey: String? = null

    private val _currentLanguage = MutableStateFlow(AppLanguage.ENGLISH)
    val currentLanguage: StateFlow<AppLanguage> = _currentLanguage.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>()
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _feedbackCue = MutableSharedFlow<StudyFeedbackCue>(extraBufferCapacity = 8)
    val feedbackCue: SharedFlow<StudyFeedbackCue> = _feedbackCue.asSharedFlow()

    private val _soundEffectsEnabled = MutableStateFlow(loadBooleanPref(KEY_STUDIO_SOUND_ENABLED, true))
    val soundEffectsEnabled: StateFlow<Boolean> = _soundEffectsEnabled.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(loadBooleanPref(KEY_STUDIO_HAPTICS_ENABLED, true))
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    private val _aestheticMode = MutableStateFlow(
        runCatching {
            val saved = getApplication<Application>().getSharedPreferences(STUDIO_FEEDBACK_PREFS, Context.MODE_PRIVATE)
                .getString(KEY_AESTHETIC_MODE, AestheticMode.DARK_CYBER.id)
            AestheticMode.entries.firstOrNull { it.id == saved } ?: AestheticMode.DARK_CYBER
        }.getOrDefault(AestheticMode.DARK_CYBER)
    )
    val aestheticMode: StateFlow<AestheticMode> = _aestheticMode.asStateFlow()

    private val _accentColorId = MutableStateFlow(
        runCatching {
            getApplication<Application>().getSharedPreferences(STUDIO_FEEDBACK_PREFS, Context.MODE_PRIVATE)
                .getString(KEY_ACCENT_COLOR_ID, "electric_blue") ?: "electric_blue"
        }.getOrDefault("electric_blue")
    )
    val accentColorId: StateFlow<String> = _accentColorId.asStateFlow()

    private val _favoriteToolIds = MutableStateFlow<Set<String>>(
        runCatching {
            val prefs = getApplication<Application>().getSharedPreferences(STUDIO_FEEDBACK_PREFS, Context.MODE_PRIVATE)
            prefs.getStringSet(KEY_FAVORITE_TOOL_IDS, emptySet()) ?: emptySet()
        }.getOrDefault(emptySet())
    )
    val favoriteToolIds: StateFlow<Set<String>> = _favoriteToolIds.asStateFlow()

    private val _creditAlertState = MutableStateFlow(CreditUsageAlertState())
    val creditAlertState: StateFlow<CreditUsageAlertState> = _creditAlertState.asStateFlow()

    private val _dismissedAlertLevel = MutableStateFlow(CreditAlertLevel.NONE)
    val dismissedAlertLevel: StateFlow<CreditAlertLevel> = _dismissedAlertLevel.asStateFlow()

    private var lastToastedAlertLevel: CreditAlertLevel = CreditAlertLevel.NONE

    private val _showStreakDialog = MutableStateFlow(false)
    val showStreakDialog: StateFlow<Boolean> = _showStreakDialog.asStateFlow()

    private val _streakPopupResult = MutableStateFlow<StreakCheckInResult?>(null)
    val streakPopupResult: StateFlow<StreakCheckInResult?> = _streakPopupResult.asStateFlow()

    private val _lastAdRewardResult = MutableStateFlow<AdRewardClaimResult?>(null)
    val lastAdRewardResult: StateFlow<AdRewardClaimResult?> = _lastAdRewardResult.asStateFlow()

    private var autoCheckInAttemptedKey: String? = null
    private var isCheckInInFlight = false

    init {
        initializeAppStartup()
        viewModelScope.launch {
            authRepo.authStateFlow().collect { user ->
                _currentUser.value = user
                walletObserverJob?.cancel()
                transactionsObserverJob?.cancel()
                commerceObserversJob?.cancel()
                if (user != null) {
                    // Transfer eligible temporary guest favorites on conversion to real account
                    val guestFavs = _guestSession.value.favoriteToolIds
                    if (_guestSession.value.isActive && guestFavs.isNotEmpty()) {
                        val merged = _favoriteToolIds.value + guestFavs
                        _favoriteToolIds.value = merged
                        persistFavoriteTools(merged)
                        viewModelScope.launch {
                            _snackbarMessage.emit("Transferred ${guestFavs.size} guest favorite tool(s) to your account.")
                        }
                    }
                    _guestSession.value = GuestSessionState(isActive = false)

                    _isAccountStatusLoading.value = true
                    val claims = authRepo.fetchVerifiedClaims(user, forceRefresh = false)
                    _verifiedClaims.value = claims
                    refreshRoleAndOwnerAccess(_userWallet.value, claims)

                    initUserWallet(user)
                    observeWallet(user.uid)
                    observeTransactions(user.uid)
                    observeCommerceStreams(user.uid)
                } else {
                    _verifiedClaims.value = VerifiedAuthClaims()
                    _ownerRegistryVerified.value = false
                    _isAccountStatusLoading.value = false
                    _isRefreshingApprovalStatus.value = false
                    _userEntitlement.value = UserEntitlementSnapshot()
                    _adminRole.value = AdminRole.USER
                    _hasOwnerMasterAccess.value = false
                    _userWallet.value = null
                    _creditTransactions.value = emptyList()
                    _customThemePresets.value = emptyList()
                    _themeRewardHistory.value = emptyList()
                    _userPaymentRequests.value = emptyList()
                    _userDeletionRequests.value = emptyList()
                    _activeCheckoutDraft.value = null
                    _creditAlertState.value = CreditUsageAlertState()
                    _dismissedAlertLevel.value = CreditAlertLevel.NONE
                    lastToastedAlertLevel = CreditAlertLevel.NONE
                    autoCheckInAttemptedKey = null
                    isCheckInInFlight = false
                    _showStreakDialog.value = false
                    _streakPopupResult.value = null
                    _lastAdRewardResult.value = null
                    // Never allow local cache to keep premium themes unlocked when logged out
                    _activeTheme.value = AerovantPremiumTheme.MIDNIGHT_PRO
                    _activeThemeSpec.value = AerovantThemeCatalog.defaultTheme
                    _savedPremiumTheme.value = null
                    _themeAppearanceMode.value = AerovantThemeAppearanceMode.AUTO
                    _themeEntitlementBanner.value = null
                    lastSyncedEntitlementKey = null
                }
            }
        }
    }

    private fun refreshRoleAndOwnerAccess(wallet: UserWallet?, claims: VerifiedAuthClaims) {
        val snapshot = UserEntitlementService.resolve(
            wallet = wallet,
            hasOwnerClaim = claims.isOwner,
            claimRole = claims.role,
            ownerRegistryVerified = _ownerRegistryVerified.value
        )
        _userEntitlement.value = snapshot
        _adminRole.value = snapshot.role
        _hasOwnerMasterAccess.value = snapshot.isVerifiedOwner
    }

    private fun requireApprovedForSignedInAction(): Boolean {
        if (_currentUser.value != null && !_userEntitlement.value.canAccessProtectedFeatures) {
            showMessage(
                "Account status: ${_userEntitlement.value.accountStatus.label}. Administrator approval is required to access protected features."
            )
            return false
        }
        return true
    }

    /**
     * Forces a fresh server check of Firebase Auth claims, `/owners/{uid}`, and `/users/{uid}`
     * for the Account Approval Gate's Refresh Status button.
     */
    fun refreshAccountApprovalStatus() {
        val user = _currentUser.value ?: return
        if (_isRefreshingApprovalStatus.value) return
        viewModelScope.launch {
            _isRefreshingApprovalStatus.value = true
            try {
                val claims = authRepo.fetchVerifiedClaims(user, forceRefresh = true)
                _verifiedClaims.value = claims

                val phone = user.phoneNumber.orEmpty()
                val name = user.displayName.orEmpty().ifBlank { phone }
                val ownerWallet = firestoreRepo.attemptServerVerifiedOwnerSync(
                    userId = user.uid,
                    email = user.email.orEmpty(),
                    displayName = name,
                    phoneNumber = phone
                )
                val ownerBound = ownerWallet != null || firestoreRepo.isOwnerRegistryBound(user.uid)
                _ownerRegistryVerified.value = ownerBound

                val latestWallet = ownerWallet
                    ?: firestoreRepo.fetchUserWalletFromServer(user.uid).getOrNull()
                    ?: _userWallet.value
                if (latestWallet != null) {
                    _userWallet.value = latestWallet
                }
                refreshRoleAndOwnerAccess(_userWallet.value, claims)

                val status = _userEntitlement.value.accountStatus
                if (_userEntitlement.value.canAccessProtectedFeatures) {
                    _snackbarMessage.emit(
                        if (_userEntitlement.value.isVerifiedOwner) {
                            "Verified Owner Master access confirmed."
                        } else {
                            "Your account is approved! Welcome to AEROVANT AI."
                        }
                    )
                } else {
                    _snackbarMessage.emit("Status refreshed: ${status.label}. Protected features remain locked until approval.")
                }
            } finally {
                _isRefreshingApprovalStatus.value = false
            }
        }
    }

    /**
     * Real asynchronous app configuration & feature-availability loader for the AAHAD 07 Splash Screen.
     * Uses real registry loading and authenticated Firestore platform config sync (zero fake delay timers).
     * Surfaces a clear FAILED state on initialization/network errors so the user can retry cleanly.
     */
    fun initializeAppStartup() {
        startupInitJob?.cancel()
        startupInitJob = viewModelScope.launch {
            _appStartupState.value = AppStartupState(
                phase = AppStartupPhase.INITIALIZING,
                progress = 0.14f,
                statusText = AahadSplashContent.LOADING_TEXT,
                errorMessage = null
            )

            try {
                // Step 1: Initialize and validate real tool, student, roadmap, theme, and icon catalogs off main thread
                val catalogCounts = withContext(Dispatchers.Default) {
                    val coreTools = ToolRegistry.allTools.size
                    val studentTools = StudentToolRegistry.allTools.size
                    val comingSoonTools = ComingSoonCatalog.allTools.size
                    val themes = AerovantThemeCatalog.allThemes.size
                    val icons = AppIconCatalog.allIcons.size
                    require(coreTools > 0 && studentTools > 0 && themes > 0 && icons > 0) {
                        "Application tool registries failed integrity check."
                    }
                    listOf(coreTools, studentTools, comingSoonTools, themes, icons)
                }

                _appStartupState.value = _appStartupState.value.copy(
                    progress = 0.52f,
                    statusText = AahadSplashContent.LOADING_TEXT
                )

                // Step 2: Synchronize real remote platform configuration & verified claims when signed in
                val signedInUser = authRepo.currentUser
                var resolvedConfig = _platformConfig.value
                var remoteSynced = false

                if (signedInUser != null) {
                    val remoteResult = withContext(Dispatchers.IO) {
                        withTimeout(8_000L) {
                            val claims = authRepo.fetchVerifiedClaims(signedInUser, forceRefresh = false)
                            _verifiedClaims.value = claims
                            refreshRoleAndOwnerAccess(_userWallet.value, claims)
                            commerceRepo.fetchPlatformAdminConfigOnce()
                        }
                    }
                    remoteResult.onSuccess { cfg ->
                        resolvedConfig = cfg
                        _platformConfig.value = cfg
                        remoteSynced = true
                    }.onFailure { err ->
                        throw IllegalStateException(
                            err.localizedMessage?.takeIf { it.isNotBlank() }
                                ?: "Unable to sync platform configuration. Check your connection and retry.",
                            err
                        )
                    }
                }

                _appStartupState.value = _appStartupState.value.copy(
                    progress = 0.86f,
                    statusText = AahadSplashContent.LOADING_TEXT
                )

                // Step 3: Publish verified feature availability snapshot and transition to READY
                val snapshot = FeatureAvailabilitySnapshot(
                    coreToolsCount = catalogCounts[0],
                    studentToolsCount = catalogCounts[1],
                    comingSoonToolsCount = catalogCounts[2],
                    themesCount = catalogCounts[3],
                    iconsCount = catalogCounts[4],
                    officialLaunchDate = resolvedConfig.officialLaunchDate.ifBlank {
                        AahadSplashContent.DEFAULT_LAUNCH_DATE
                    },
                    guestModeEnabled = resolvedConfig.guestModeEnabled,
                    iconStoreEnabled = resolvedConfig.iconStoreEnabled,
                    remoteConfigSynced = remoteSynced
                )

                _appStartupState.value = AppStartupState(
                    phase = AppStartupPhase.READY,
                    progress = 1f,
                    statusText = AahadSplashContent.LOADING_TEXT,
                    errorMessage = null,
                    availability = snapshot
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                _appStartupState.value = _appStartupState.value.copy(
                    phase = AppStartupPhase.FAILED,
                    errorMessage = e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Initialization could not be completed. Please try again."
                )
            }
        }
    }

    // =========================================================================
    // GUEST MODE LIFECYCLE
    // =========================================================================

    fun enterGuestMode() {
        _guestSession.value = GuestSessionState(isActive = false)
        showMessage("Guest access is disabled. Please sign in with Google or Email for administrator approval.")
    }

    fun clearGuestData() {
        _guestSession.value = GuestSessionState(
            isActive = _guestSession.value.isActive,
            sessionId = if (_guestSession.value.isActive) "GUEST-${System.currentTimeMillis() % 100000L}" else "",
            startedAtMs = if (_guestSession.value.isActive) System.currentTimeMillis() else 0L
        )
        showMessage("Temporary guest data cleared.")
    }

    fun exitGuestModeToSignIn() {
        _guestSession.value = _guestSession.value.copy(isActive = false)
        _currentDestination.value = AppNavDestination.DASHBOARD
    }

    fun isToolAllowedForGuest(toolId: String): Boolean =
        GuestSessionState.GUEST_PERMITTED_TOOL_IDS.contains(toolId)

    // =========================================================================
    // FAVORITES & WALLET OBSERVERS
    // =========================================================================

    fun toggleFavoriteTool(toolId: String) {
        if (_currentUser.value == null && _guestSession.value.isActive) {
            val currentGuest = _guestSession.value.favoriteToolIds.toMutableSet()
            if (!currentGuest.add(toolId)) currentGuest.remove(toolId)
            _guestSession.value = _guestSession.value.copy(favoriteToolIds = currentGuest)
            return
        }
        val current = _favoriteToolIds.value.toMutableSet()
        if (current.contains(toolId)) {
            current.remove(toolId)
        } else {
            current.add(toolId)
        }
        _favoriteToolIds.value = current
        persistFavoriteTools(current)
    }

    private fun persistFavoriteTools(ids: Set<String>) {
        runCatching {
            val prefs = getApplication<Application>().getSharedPreferences(STUDIO_FEEDBACK_PREFS, Context.MODE_PRIVATE)
            prefs.edit().putStringSet(KEY_FAVORITE_TOOL_IDS, ids).apply()
        }
    }

    private fun initUserWallet(user: FirebaseUser) {
        viewModelScope.launch {
            try {
                val phone = user.phoneNumber.orEmpty()
                val name = user.displayName.orEmpty().ifBlank { phone }
                val providerIds = user.providerData.map { it.providerId }
                val loginMethod = when {
                    providerIds.any { it.equals("google.com", ignoreCase = true) } -> "GOOGLE"
                    providerIds.any { it.equals("phone", ignoreCase = true) } -> "PHONE"
                    else -> "EMAIL"
                }

                val walletResult = firestoreRepo.getOrCreateUserWallet(
                    userId = user.uid,
                    email = user.email.orEmpty(),
                    displayName = name,
                    phoneNumber = phone,
                    loginMethod = loginMethod
                )
                walletResult.onSuccess { wallet ->
                    _userWallet.value = wallet
                }

                val ownerBound = (_userWallet.value?.isOwner == true) ||
                    firestoreRepo.isOwnerRegistryBound(user.uid)
                _ownerRegistryVerified.value = ownerBound
                refreshRoleAndOwnerAccess(_userWallet.value, _verifiedClaims.value)

                if (_userEntitlement.value.canAccessProtectedFeatures) {
                    rewardsRepo.ensurePersonalReferralCode(user.uid, name)
                }
            } finally {
                _isAccountStatusLoading.value = false
            }
        }
    }

    private fun observeCommerceStreams(uid: String) {
        commerceObserversJob = viewModelScope.launch {
            launch {
                commerceRepo.observeCustomThemes(uid).collect { presets ->
                    _customThemePresets.value = presets
                    resolveAndApplyEffectiveThemeSpec(_userWallet.value, presets)
                }
            }
            launch {
                commerceRepo.observeThemeRewardHistory(uid).collect { _themeRewardHistory.value = it }
            }
            launch {
                commerceRepo.observePaymentConfig().collect { _paymentConfig.value = it }
            }
            launch {
                commerceRepo.observePlatformAdminConfig().collect { _platformConfig.value = it }
            }
            launch {
                commerceRepo.observeUserPaymentRequests(uid).collect { _userPaymentRequests.value = it }
            }
            launch {
                iconCommerceRepo.observeUserIconOrders(uid).collect { orders ->
                    _userIconOrders.value = orders
                    processPendingIconActivationIfReady(uid)
                }
            }
            launch {
                iconCommerceRepo.observeUserIconEntitlements(uid).collect { entitlements ->
                    _userIconEntitlements.value = entitlements
                    processPendingIconActivationIfReady(uid)
                }
            }
            launch {
                commerceRepo.observeUserDeletionRequests(uid).collect { _userDeletionRequests.value = it }
            }
            launch {
                commerceRepo.observeCustomImportEntitlement(uid).collect { ent ->
                    _customImportEntitlement.value = ent
                }
            }
            launch {
                commerceRepo.observeCustomImportedEmblems(uid).collect { emblems ->
                    _customImportedEmblems.value = emblems
                    val persistedCustomId = launcherIconManager.getPersistedActiveCustomEmblemId()
                    _activeCustomEmblem.value = emblems.firstOrNull { it.id == persistedCustomId }
                        ?: emblems.firstOrNull { it.isActiveLauncherTarget }
                }
            }
            launch {
                rewardsRepo.observeInviterReferralRecords(uid).collect { _referralRecords.value = it }
            }
        }
    }

    private fun resolveAndApplyEffectiveThemeSpec(wallet: UserWallet?, customPresets: List<CustomThemePreset>) {
        if (_currentUser.value != null && !_userEntitlement.value.canAccessProtectedFeatures) {
            _activeThemeSpec.value = AerovantThemeCatalog.defaultTheme
            _activeTheme.value = AerovantPremiumTheme.MIDNIGHT_PRO
            return
        }
        val isOwnerMaster = _hasOwnerMasterAccess.value ||
            OwnerEntitlementPolicy.hasMasterOwnerAccess(wallet, _verifiedClaims.value.isOwner)
        val effectiveWallet = if (isOwnerMaster && wallet != null) wallet.copy(isOwner = true) else wallet
        val resolved = ExtendedThemeEntitlementPolicy.resolveActiveThemeSpec(
            wallet = effectiveWallet,
            customPresets = customPresets
        )
        _activeThemeSpec.value = resolved
        _activeTheme.value = AerovantPremiumTheme.fromId(resolved.id)
    }

    private fun observeWallet(uid: String) {
        walletObserverJob = viewModelScope.launch {
            firestoreRepo.observeUserWallet(uid).collect { wallet ->
                _userWallet.value = wallet
                refreshRoleAndOwnerAccess(wallet, _verifiedClaims.value)
                resolveAndApplyEffectiveThemeSpec(wallet, _customThemePresets.value)

                val isApproved = _userEntitlement.value.canAccessProtectedFeatures
                if (!isApproved) {
                    _creditAlertState.value = CreditUsageAlertState()
                    _savedPremiumTheme.value = null
                    _themeEntitlementBanner.value = null
                    return@collect
                }

                val evaluated = CreditAlertEvaluator.evaluate(wallet)
                _creditAlertState.value = evaluated

                if (evaluated.level == CreditAlertLevel.NONE) {
                    _dismissedAlertLevel.value = CreditAlertLevel.NONE
                    lastToastedAlertLevel = CreditAlertLevel.NONE
                } else if (evaluated.level.ordinal > lastToastedAlertLevel.ordinal) {
                    _dismissedAlertLevel.value = CreditAlertLevel.NONE
                    lastToastedAlertLevel = evaluated.level
                    if (evaluated.toastMessage.isNotBlank()) {
                        _toastMessage.tryEmit(evaluated.toastMessage)
                    }
                }

                // Resolve flagship fallback/restore messaging
                val themeResolution = ThemeEntitlementPolicy.resolveThemeForWallet(wallet)
                _savedPremiumTheme.value = themeResolution.savedPremiumTheme
                if (wallet != null) {
                    _themeAppearanceMode.value = AerovantThemeAppearanceMode.fromId(wallet.themeModeId)
                    val transitionKey = "${uid}_${wallet.planId}_${wallet.selectedThemeId}_${wallet.savedPremiumThemeId}_${themeResolution.didFallbackToFree}_${themeResolution.didRestorePremiumTheme}"
                    val activeSpec = AerovantThemeCatalog.findById(wallet.selectedThemeId, _customThemePresets.value)
                    val isUnlockedExtended = _hasOwnerMasterAccess.value ||
                        ExtendedThemeEntitlementPolicy.isThemeUnlocked(activeSpec, wallet)
                    if (!isUnlockedExtended && themeResolution.didFallbackToFree && lastSyncedEntitlementKey != transitionKey) {
                        lastSyncedEntitlementKey = transitionKey
                        _themeEntitlementBanner.value = themeResolution.statusMessage
                        themeResolution.statusMessage?.let { _snackbarMessage.emit(it) }
                        viewModelScope.launch { firestoreRepo.syncThemeEntitlementState(uid, themeResolution) }
                    } else if (isUnlockedExtended) {
                        _themeEntitlementBanner.value = null
                    }
                }

                if (wallet != null) {
                    processPendingIconActivationIfReady(uid)
                    val today = StreakRewardPolicy.todayDateString()
                    val sessionKey = "${uid}_$today"
                    if (wallet.lastCheckInDate != today &&
                        autoCheckInAttemptedKey != sessionKey &&
                        !isCheckInInFlight
                    ) {
                        autoCheckInAttemptedKey = sessionKey
                        triggerStreakCheckIn(uid, openDialogIfAlreadyClaimed = false)
                    }
                }
            }
        }
    }

    fun dismissCreditAlert() {
        _dismissedAlertLevel.value = _creditAlertState.value.level
    }

    private fun observeTransactions(uid: String) {
        transactionsObserverJob = viewModelScope.launch {
            firestoreRepo.observeCreditTransactions(uid).collect { txs ->
                _creditTransactions.value = txs
            }
        }
    }

    // =========================================================================
    // NAVIGATION
    // =========================================================================

    fun playButtonClick() {
        _feedbackCue.tryEmit(StudyFeedbackCue.BUTTON_CLICK)
    }

    fun navigateTo(destination: AppNavDestination) {
        if (!requireApprovedForSignedInAction()) return
        if ((destination == AppNavDestination.ADMIN_PANEL || destination == AppNavDestination.ADMIN_ACCESS_CENTER) &&
            !_adminRole.value.canAccessAdminPanel()
        ) {
            showMessage("Admin Control Center requires verified Owner or Authorized Admin access.")
            return
        }
        if (_currentDestination.value != destination) {
            _feedbackCue.tryEmit(StudyFeedbackCue.BUTTON_CLICK)
        }
        _currentDestination.value = destination
    }

    /**
     * Synchronizes a fresh server-verified AdminRole returned by Firebase Auth + Firestore registry.
     */
    fun updateVerifiedAdminRole(verifiedRole: AdminRole) {
        if (verifiedRole == AdminRole.OWNER) {
            _ownerRegistryVerified.value = true
        }
        _adminRole.value = verifiedRole
        _hasOwnerMasterAccess.value = verifiedRole == AdminRole.OWNER
        refreshRoleAndOwnerAccess(_userWallet.value, _verifiedClaims.value)
    }

    /**
     * Opens the integrated Admin Dashboard directly on an authorized section.
     */
    fun openAdminDashboard(section: AdminDashboardSection = AdminDashboardSection.OVERVIEW) {
        if (!_userEntitlement.value.canAccessAdminPanel || !_adminRole.value.canAccessAdminPanel()) {
            showMessage("Admin Dashboard requires verified Owner or Authorized Admin access.")
            return
        }
        _selectedAdminSection.value = if (section.isAccessibleBy(_adminRole.value)) {
            section
        } else {
            AdminDashboardSection.OVERVIEW
        }
        _currentDestination.value = AppNavDestination.ADMIN_PANEL
    }

    /**
     * Opens the dedicated Admin Control Center immediately after server-verified Admin Sign-In
     * (Firebase ID token claims + Firestore staff/owner registry verification).
     */
    fun openVerifiedAdminPanel(verifiedRole: AdminRole) {
        if (!verifiedRole.canAccessAdminPanel()) {
            showMessage("Admin Panel requires verified Administrator or Owner Master access.")
            return
        }
        if (verifiedRole == AdminRole.OWNER) {
            _ownerRegistryVerified.value = true
        }
        _adminRole.value = verifiedRole
        _hasOwnerMasterAccess.value = verifiedRole == AdminRole.OWNER
        refreshRoleAndOwnerAccess(_userWallet.value, _verifiedClaims.value)
        _selectedAdminSection.value = AdminDashboardSection.OVERVIEW
        _currentDestination.value = AppNavDestination.ADMIN_ACCESS_CENTER
    }

    fun openTool(
        tool: ToolDefinition,
        returnDestination: AppNavDestination = AppNavDestination.DASHBOARD
    ) {
        if (!requireApprovedForSignedInAction()) return
        if (_currentUser.value == null && _guestSession.value.isActive) {
            if (!isToolAllowedForGuest(tool.id)) {
                showMessage("Sign in with Google or Email to use ${tool.name}. Guest Mode allows browsing and basic preview tools.")
                return
            }
            if (_guestSession.value.guestToolsUsedCount >= GuestSessionState.MAX_GUEST_TOOL_USES) {
                showMessage("Guest trial limit (${GuestSessionState.MAX_GUEST_TOOL_USES}) reached. Create a free account to continue!")
                return
            }
            _guestSession.value = _guestSession.value.copy(
                guestToolsUsedCount = _guestSession.value.guestToolsUsedCount + 1
            )
        }
        _pendingToolPrefill.value = null
        _activeTool.value = tool
        _toolRunnerReturnDest.value = returnDestination
        _currentDestination.value = AppNavDestination.TOOL_RUNNER
        _feedbackCue.tryEmit(StudyFeedbackCue.TOOL_OPEN)
    }

    fun openStudentZone() {
        if (!requireApprovedForSignedInAction()) return
        _currentDestination.value = AppNavDestination.STUDENT_ZONE
        _feedbackCue.tryEmit(StudyFeedbackCue.TOOL_OPEN)
    }

    fun openAdvancedAiLab() {
        if (!requireApprovedForSignedInAction()) return
        _currentDestination.value = AppNavDestination.ADVANCED_AI_LAB
        _feedbackCue.tryEmit(StudyFeedbackCue.TOOL_OPEN)
    }

    fun openSecuritySuite() {
        if (!requireApprovedForSignedInAction()) return
        _currentDestination.value = AppNavDestination.SECURITY_SUITE
        _feedbackCue.tryEmit(StudyFeedbackCue.TOOL_OPEN)
    }

    fun openCollegeRights() {
        if (!requireApprovedForSignedInAction()) return
        _currentDestination.value = AppNavDestination.COLLEGE_RIGHTS
        _feedbackCue.tryEmit(StudyFeedbackCue.TOOL_OPEN)
    }

    fun openVideoEditor() {
        if (!requireApprovedForSignedInAction()) return
        _currentDestination.value = AppNavDestination.VIDEO_EDITOR
        _feedbackCue.tryEmit(StudyFeedbackCue.TOOL_OPEN)
    }

    fun openStudentTool(
        tool: StudentToolDefinition,
        returnDestination: AppNavDestination = AppNavDestination.STUDENT_ZONE
    ) {
        if (!requireApprovedForSignedInAction()) return
        if (_currentUser.value == null && _guestSession.value.isActive) {
            showMessage("Sign in to run Student Zone AI tools and save your study history.")
            return
        }
        _activeStudentTool.value = tool
        _studentRunnerReturnDest.value = returnDestination
        _currentDestination.value = AppNavDestination.STUDENT_TOOL_RUNNER
        _feedbackCue.tryEmit(StudyFeedbackCue.TOOL_OPEN)
    }

    fun openToolWithPrefill(
        tool: ToolDefinition,
        inputs: Map<String, String>,
        autoExecute: Boolean = true,
        returnDestination: AppNavDestination = AppNavDestination.DASHBOARD
    ) {
        if (!requireApprovedForSignedInAction()) return
        if (_currentUser.value == null && _guestSession.value.isActive) {
            showMessage("Create an account or sign in to run Video Studio generations.")
            return
        }
        _pendingToolPrefill.value = ToolPrefillRequest(
            toolId = tool.id,
            inputs = inputs,
            autoExecute = autoExecute
        )
        _activeTool.value = tool
        _toolRunnerReturnDest.value = returnDestination
        _currentDestination.value = AppNavDestination.TOOL_RUNNER
        _feedbackCue.tryEmit(StudyFeedbackCue.TOOL_OPEN)
    }

    fun consumePendingPrefill() {
        _pendingToolPrefill.value = null
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setCategoryFilter(category: ToolCategory?) {
        if (_selectedCategory.value != category) {
            _feedbackCue.tryEmit(StudyFeedbackCue.BUTTON_CLICK)
        }
        _selectedCategory.value = category
    }

    fun openThemeStore() {
        if (!requireApprovedForSignedInAction()) return
        _feedbackCue.tryEmit(StudyFeedbackCue.BUTTON_CLICK)
        _currentDestination.value = AppNavDestination.THEME_STORE
    }

    fun openIconStore() {
        if (!requireApprovedForSignedInAction()) return
        if (!_platformConfig.value.iconStoreEnabled && !_hasOwnerMasterAccess.value) {
            showMessage("App Icon Store is temporarily paused for maintenance.")
            return
        }
        _feedbackCue.tryEmit(StudyFeedbackCue.BUTTON_CLICK)
        _currentDestination.value = AppNavDestination.ICON_STORE
    }

    fun openComingSoonRoadmap() {
        if (!requireApprovedForSignedInAction()) return
        _feedbackCue.tryEmit(StudyFeedbackCue.BUTTON_CLICK)
        _currentDestination.value = AppNavDestination.COMING_SOON_ROADMAP
    }

    fun dismissThemeEntitlementBanner() {
        _themeEntitlementBanner.value = null
    }

    // =========================================================================
    // 108+ THEMES, CUSTOM STUDIO & REWARDED AD THEME UNLOCK
    // =========================================================================

    fun applyThemeSpec(
        spec: AerovantThemeSpec,
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        val user = _currentUser.value
        val wallet = _userWallet.value
        if (user == null || wallet == null) {
            val msg = "Guest Mode supports Live Preview only. Sign in to apply and sync themes."
            showMessage(msg)
            onResult?.invoke(false, msg)
            return
        }
        if (!requireApprovedForSignedInAction()) {
            onResult?.invoke(false, "Account approval required before applying themes.")
            return
        }

        val isOwnerMaster = _hasOwnerMasterAccess.value
        if (!isOwnerMaster && !ExtendedThemeEntitlementPolicy.isThemeUnlocked(spec, wallet)) {
            val msg = if (spec.isCustom) {
                "Custom Studio themes require an active Ultra or Ultra Pro subscription."
            } else {
                "${spec.displayName} is locked. Unlock via subscription, single-theme UPI purchase, or 10 rewarded ads."
            }
            showMessage(msg)
            onResult?.invoke(false, msg)
            return
        }

        if (_isApplyingTheme.value) return
        _isApplyingTheme.value = true

        viewModelScope.launch {
            try {
                val result = firestoreRepo.applyUserThemeSpec(user.uid, spec, hasOwnerClaim = isOwnerMaster)
                result.onSuccess { applied ->
                    _activeThemeSpec.value = applied
                    _activeTheme.value = AerovantPremiumTheme.fromId(applied.id)
                    _themeEntitlementBanner.value = null
                    _feedbackCue.tryEmit(StudyFeedbackCue.AI_TOOL_SUCCESS)
                    val msg = "${applied.displayName} applied across AEROVANT!"
                    _snackbarMessage.emit(msg)
                    onResult?.invoke(true, msg)
                }.onFailure { err ->
                    val msg = err.message ?: "Unable to verify theme entitlement."
                    _snackbarMessage.emit(msg)
                    onResult?.invoke(false, msg)
                }
            } finally {
                _isApplyingTheme.value = false
            }
        }
    }

    fun applyPremiumTheme(
        theme: AerovantPremiumTheme,
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        applyThemeSpec(AerovantThemeCatalog.findById(theme.id), onResult)
    }

    fun saveCustomThemePreset(
        preset: CustomThemePreset,
        applyImmediately: Boolean = true,
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        val user = _currentUser.value
        if (user == null) {
            val msg = "Sign in with Ultra or Ultra Pro to save custom themes."
            showMessage(msg)
            onResult?.invoke(false, msg)
            return
        }
        if (!requireApprovedForSignedInAction()) {
            onResult?.invoke(false, "Account approval required before saving custom themes.")
            return
        }
        viewModelScope.launch {
            val res = commerceRepo.saveCustomThemePreset(user.uid, preset, hasOwnerClaim = _hasOwnerMasterAccess.value)
            res.onSuccess { saved ->
                if (applyImmediately) {
                    applyThemeSpec(saved.toThemeSpec())
                }
                val msg = "Saved custom theme '${saved.name}' to your account!"
                _snackbarMessage.emit(msg)
                onResult?.invoke(true, msg)
            }.onFailure { err ->
                val msg = err.message ?: "Could not save custom theme."
                _snackbarMessage.emit(msg)
                onResult?.invoke(false, msg)
            }
        }
    }

    fun deleteCustomThemePreset(presetId: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            commerceRepo.deleteCustomThemePreset(user.uid, presetId).onSuccess {
                _snackbarMessage.emit("Custom theme deleted.")
            }.onFailure { err ->
                _snackbarMessage.emit(err.message ?: "Failed to delete custom theme.")
            }
        }
    }

    fun completeThemeRewardedAd(targetTheme: AerovantThemeSpec) {
        val user = _currentUser.value
        if (user == null) {
            showMessage("Sign in to earn rewarded ad theme unlocks.")
            return
        }
        if (!requireApprovedForSignedInAction()) return
        viewModelScope.launch {
            val res = commerceRepo.recordThemeRewardAdCompletion(
                userId = user.uid,
                targetTheme = targetTheme,
                config = _platformConfig.value
            )
            res.onSuccess { progress ->
                _feedbackCue.tryEmit(
                    if (progress.unlockedThemeNow) StudyFeedbackCue.AI_TOOL_SUCCESS else StudyFeedbackCue.CREDITS_EARNED
                )
                _snackbarMessage.emit(progress.message)
            }.onFailure { err ->
                _snackbarMessage.emit(err.message ?: "Rewarded ad progress could not be saved.")
            }
        }
    }

    // =========================================================================
    // REAL MANUAL UPI PAYMENT CHECKOUT (NEVER AUTO-UNLOCKS!)
    // =========================================================================

    fun openCheckoutForPlan(tier: SubscriptionTier) {
        if (tier == SubscriptionTier.FREE) {
            showMessage("You are already eligible for Free tier benefits.")
            return
        }
        if (_currentUser.value == null) {
            showMessage("Please sign in with Google or Email before submitting a payment request.")
            return
        }
        if (!requireApprovedForSignedInAction()) return
        if (_hasOwnerMasterAccess.value) {
            showMessage("Owner Master Access already unlocks all subscription plans permanently—no purchase required.")
            return
        }
        val benefits = when (tier) {
            SubscriptionTier.ONE_DAY -> listOf(
                "24 hours of Pro access from verified admin activation",
                "150 bonus AI credits & watermark-free exports",
                "All 108 standard Pro theme collections unlocked for 24 hours",
                "Non-recurring pass — automatically expires after 24 hours"
            )
            SubscriptionTier.ULTRA, SubscriptionTier.ULTRA_PRO -> listOf(
                "${tier.monthlyCredits} monthly AI credits + Ad-Free experience",
                "All 108 Pro themes across Funny, Fashion, Cricket, Football & more",
                "Exclusive Ultra Custom Theme Studio (unlimited saved presets)",
                "Activated only after payment verification & admin approval"
            )
            else -> listOf(
                "${tier.monthlyCredits} monthly AI credits + Ad-Free & No Watermarks",
                "All 108 standard Pro theme collections unlocked",
                "Activated only after administrator payment verification"
            )
        }
        _activeCheckoutDraft.value = CheckoutItemDraft(
            productType = PaymentProductType.SUBSCRIPTION,
            productId = tier.id,
            productName = "${tier.displayName} Plan",
            planId = tier.id,
            amountInr = tier.priceMonthlyInr,
            includedBenefits = benefits,
            policyDisclosure = if (tier == SubscriptionTier.ONE_DAY) {
                "₹9 One-Day Plan is non-recurring and expires automatically 24 hours after admin approval."
            } else {
                "Submitting this form creates a PENDING verification request. Pro never unlocks automatically until an admin verifies your UPI transaction."
            }
        )
    }

    fun openCheckoutForTheme(theme: AerovantThemeSpec) {
        if (_currentUser.value == null) {
            showMessage("Sign in to purchase an individual theme.")
            return
        }
        if (!requireApprovedForSignedInAction()) return
        if (_hasOwnerMasterAccess.value) {
            showMessage("Owner Master Access already unlocks all themes permanently.")
            return
        }
        val price = _paymentConfig.value.individualThemePriceInr.coerceIn(9, 999)
        _activeCheckoutDraft.value = CheckoutItemDraft(
            productType = PaymentProductType.THEME,
            productId = theme.id,
            productName = "Theme: ${theme.displayName} (${theme.collection.displayName})",
            amountInr = price,
            includedBenefits = listOf(
                "Permanent unlock for ONLY '${theme.displayName}'",
                "Dark & Light adaptive variants included",
                "Activates after admin verifies your UPI UTR"
            ),
            policyDisclosure = "Individual theme purchase unlocks only '${theme.displayName}'. It does not unlock other Pro themes or subscriptions."
        )
    }

    fun openCheckoutForIcon(icon: PremiumAppIcon) {
        val user = _currentUser.value
        if (user == null) {
            showMessage("Sign in to purchase App Icons.")
            return
        }
        if (!requireApprovedForSignedInAction()) return
        if (_hasOwnerMasterAccess.value) {
            applyOwnedIcon(icon.id)
            return
        }
        val orderId = PaymentValidation.generateOrderId("ICON")
        val displayName = _userWallet.value?.displayName?.ifBlank { user.displayName.orEmpty() }
            ?: user.displayName.orEmpty()
        // Step 2: Create PENDING_PAYMENT order in Firestore immediately (NEVER activates icon at this stage)
        viewModelScope.launch {
            iconCommerceRepo.createPendingIconOrder(
                userId = user.uid,
                userName = displayName,
                userEmail = user.email.orEmpty(),
                icon = icon,
                upiIdConfigured = _paymentConfig.value.upiId,
                explicitOrderId = orderId
            )
        }
        _activeCheckoutDraft.value = CheckoutItemDraft(
            productType = PaymentProductType.APP_ICON,
            productId = icon.id,
            productName = "App Icon #${icon.number}: ${icon.name}",
            amountInr = icon.priceInr,
            includedBenefits = listOf(
                "Real Android home-screen & app-drawer launcher icon (#${icon.number}: ${icon.name})",
                "Instant automatic launcher icon activation immediately upon Admin verification",
                "Permanent entitlement preserved across restarts with safe retry"
            ),
            policyDisclosure = "Order $orderId created with status PENDING_PAYMENT. Submitting UTR sets PENDING_VERIFICATION — launcher icon activates automatically ONLY after Admin verifies your transaction.",
            customMetadata = mapOf("orderId" to orderId)
        )
    }

    fun openCheckoutForIconService(
        service: IconStoreServiceType,
        conceptRequest: CustomIconRequest
    ) {
        if (_currentUser.value == null) {
            showMessage("Sign in to request custom icon services.")
            return
        }
        if (!requireApprovedForSignedInAction()) return
        pendingCustomIconDraft = conceptRequest
        _activeCheckoutDraft.value = CheckoutItemDraft(
            productType = if (service == IconStoreServiceType.CUSTOM_ICON_DESIGN) {
                PaymentProductType.CUSTOM_ICON
            } else {
                PaymentProductType.CUSTOM_IMPORT
            },
            productId = service.id,
            productName = "${service.title}: ${conceptRequest.conceptName.ifBlank { "Custom Concept" }}",
            amountInr = service.priceInr,
            includedBenefits = listOf(
                service.summary,
                "Manual review & verification by AEROVANT team"
            ),
            policyDisclosure = service.scopeDisclaimer
        )
    }

    fun dismissCheckoutDialog() {
        _activeCheckoutDraft.value = null
        pendingCustomIconDraft = null
    }

    fun dismissIconActivationBanner() {
        _iconActivationBanner.value = null
    }

    fun submitManualUpiPayment(
        orderId: String,
        utr: String,
        paymentDateTime: String,
        screenshotUri: String,
        notes: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val user = _currentUser.value
        val draft = _activeCheckoutDraft.value
        if (user == null || draft == null) {
            onResult(false, "Sign in and select a product first.")
            return
        }
        if (!requireApprovedForSignedInAction()) {
            onResult(false, "Account approval required before submitting payments.")
            return
        }
        val upiIdUsed = _paymentConfig.value.upiId
        val displayName = _userWallet.value?.displayName?.ifBlank { user.displayName.orEmpty() }
            ?: user.displayName.orEmpty()

        viewModelScope.launch {
            if (draft.productType == PaymentProductType.APP_ICON) {
                val icon = AppIconCatalog.findById(draft.productId)
                if (icon == null) {
                    onResult(false, "Selected icon could not be resolved.")
                    return@launch
                }
                val iconRes = iconCommerceRepo.submitIconOrderPaymentVerification(
                    orderId = orderId,
                    userId = user.uid,
                    userName = displayName,
                    userEmail = user.email.orEmpty(),
                    icon = icon,
                    upiIdUsed = upiIdUsed,
                    rawUtr = utr,
                    paymentDateTime = paymentDateTime,
                    screenshotUri = screenshotUri,
                    notes = notes
                )
                iconRes.onSuccess { updatedOrder ->
                    _activeCheckoutDraft.value = null
                    val msg = "Order ${updatedOrder.orderId} submitted (Status: PENDING_VERIFICATION). Your Android launcher icon will activate automatically as soon as an Admin verifies your payment."
                    _snackbarMessage.emit(msg)
                    onResult(true, msg)
                }.onFailure { err ->
                    val msg = err.message ?: "Could not submit icon payment verification."
                    _snackbarMessage.emit(msg)
                    onResult(false, msg)
                }
                return@launch
            }

            val res = commerceRepo.submitPaymentRequest(
                userId = user.uid,
                userEmail = user.email.orEmpty(),
                draft = draft,
                orderId = orderId,
                upiIdUsed = upiIdUsed,
                rawUtr = utr,
                paymentDateTime = paymentDateTime,
                screenshotUri = screenshotUri,
                notes = notes
            )
            res.onSuccess { created ->
                pendingCustomIconDraft?.let { concept ->
                    commerceRepo.saveCustomIconRequest(
                        user.uid,
                        concept.copy(paymentRequestId = created.paymentRequestId)
                    )
                }
                pendingCustomIconDraft = null
                _activeCheckoutDraft.value = null
                val msg = "Payment request ${created.paymentRequestId} submitted (Status: PENDING). Entitlement activates only after Admin verification."
                _snackbarMessage.emit(msg)
                onResult(true, msg)
            }.onFailure { err ->
                val msg = err.message ?: "Could not submit payment request."
                _snackbarMessage.emit(msg)
                onResult(false, msg)
            }
        }
    }

    fun saveCustomEmblem(emblem: CustomImportedEmblem, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        val user = _currentUser.value ?: authRepo.currentUser
        if (user == null) {
            val msg = "Please sign in to save custom emblems."
            _snackbarMessage.tryEmit(msg)
            onResult(false, msg)
            return
        }
        val safeEmblem = if (emblem.userId.isBlank()) emblem.copy(userId = user.uid) else emblem
        viewModelScope.launch {
            commerceRepo.saveCustomImportedEmblem(user.uid, safeEmblem)
                .onSuccess { id ->
                    val msg = "Custom emblem '${safeEmblem.name}' saved to your studio."
                    _snackbarMessage.emit(msg)
                    onResult(true, msg)
                }
                .onFailure { err ->
                    val msg = err.message ?: "Failed to save custom emblem."
                    _snackbarMessage.emit(msg)
                    onResult(false, msg)
                }
        }
    }

    fun applyCustomEmblem(
        emblem: CustomImportedEmblem,
        context: Context,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val user = _currentUser.value ?: authRepo.currentUser
        if (user == null) {
            val msg = "Please sign in to apply custom emblems."
            _snackbarMessage.tryEmit(msg)
            onResult(false, msg)
            return
        }

        viewModelScope.launch {
            // Step 1: Validate image
            val file = File(emblem.localFilePath)
            val bmp = if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)
            } else if (emblem.previewBase64.isNotBlank()) {
                runCatching {
                    val bytes = Base64.decode(emblem.previewBase64, Base64.DEFAULT)
                    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (decoded != null) {
                        file.parentFile?.mkdirs()
                        FileOutputStream(file).use { out ->
                            decoded.compress(Bitmap.CompressFormat.PNG, 100, out)
                        }
                    }
                    decoded
                }.getOrNull()
            } else null

            if (bmp == null) {
                val msg = "Cannot decode emblem '${emblem.name}'. File may be corrupt or missing."
                _snackbarMessage.emit(msg)
                onResult(false, msg)
                return@launch
            }

            // Step 2: Persist state & update UI
            _activeCustomEmblem.value = emblem
            launcherIconManager.setPersistedActiveCustomEmblem(emblem.id)

            // Step 3: Update Firestore isActiveLauncherTarget
            commerceRepo.setActiveCustomEmblem(user.uid, emblem.id)

            // Step 4: Execute real Android mechanism
            val applyRes = launcherIconManager.applyCustomEmblem(context, emblem, bmp)
            when (applyRes) {
                is CustomEmblemApplyResult.ShortcutPinned -> {
                    _snackbarMessage.emit(applyRes.message)
                    _iconActivationBanner.value = applyRes.message
                    onResult(true, applyRes.message)
                }
                is CustomEmblemApplyResult.InAppApplied -> {
                    _snackbarMessage.emit(applyRes.message)
                    _iconActivationBanner.value = applyRes.message
                    onResult(true, applyRes.message)
                }
                is CustomEmblemApplyResult.Failed -> {
                    _snackbarMessage.emit(applyRes.reason)
                    onResult(false, applyRes.reason)
                }
            }
        }
    }

    fun restorePreviousIcon(
        context: Context,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val user = _currentUser.value ?: authRepo.currentUser
        if (user == null) {
            val msg = "Sign in to restore icons."
            _snackbarMessage.tryEmit(msg)
            onResult(false, msg)
            return
        }

        viewModelScope.launch {
            _activeCustomEmblem.value = null
            launcherIconManager.clearPersistedActiveCustomEmblem()
            val wallet = _userWallet.value
            val switchRes = launcherIconManager.restorePreviousIcon(
                wallet = wallet,
                entitlements = _userIconEntitlements.value,
                hasOwnerClaim = _hasOwnerMasterAccess.value
            )
            when (switchRes) {
                is LauncherIconSwitchResult.Activated -> {
                    _activeLauncherIconId.value = switchRes.iconId
                    val msg = "Restored previous icon: ${switchRes.iconName}!"
                    _snackbarMessage.emit(msg)
                    _iconActivationBanner.value = msg
                    onResult(true, msg)
                }
                is LauncherIconSwitchResult.AlreadyActive -> {
                    _activeLauncherIconId.value = switchRes.iconId
                    val msg = "Previous icon ${switchRes.iconName} is already active."
                    _snackbarMessage.emit(msg)
                    onResult(true, msg)
                }
                is LauncherIconSwitchResult.Denied -> {
                    _snackbarMessage.emit(switchRes.reason)
                    onResult(false, switchRes.reason)
                }
                is LauncherIconSwitchResult.Failed -> {
                    val msg = "Failed to restore previous icon: ${switchRes.reason}"
                    _snackbarMessage.emit(msg)
                    onResult(false, msg)
                }
            }
        }
    }

    fun deleteCustomEmblem(emblemId: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            commerceRepo.deleteCustomImportedEmblem(user.uid, emblemId)
                .onSuccess {
                    val msg = "Custom emblem deleted."
                    _snackbarMessage.emit(msg)
                    onResult(true, msg)
                }
                .onFailure { err ->
                    val msg = err.message ?: "Failed to delete emblem."
                    _snackbarMessage.emit(msg)
                    onResult(false, msg)
                }
        }
    }

    fun reconcileCustomImportEntitlementsAdmin(onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        val user = _currentUser.value
        val role = _adminRole.value
        if (user == null || !role.canApprovePayments()) {
            onResult(false, "Unauthorized action.")
            return
        }
        viewModelScope.launch {
            commerceRepo.reconcileCustomImportEntitlements(user.uid, role)
                .onSuccess { count ->
                    val msg = if (count > 0) {
                        "Successfully reconciled $count Custom Import entitlement(s)."
                    } else {
                        "All Custom Import entitlements are already in sync."
                    }
                    _snackbarMessage.emit(msg)
                    onResult(true, msg)
                }
                .onFailure { err ->
                    val msg = err.message ?: "Entitlement reconciliation failed."
                    _snackbarMessage.emit(msg)
                    onResult(false, msg)
                }
        }
    }

    /**
     * Real-time + Cold-Start Instant Icon Activation observer.
     * Fires automatically when Admin approves an icon order (whether app is live in foreground
     * OR opened later after approval).
     */
    private fun processPendingIconActivationIfReady(uid: String) {
        val wallet = _userWallet.value ?: return
        if (!_userEntitlement.value.canAccessProtectedFeatures) return

        val pendingOrderFromList = _userIconOrders.value.firstOrNull { order ->
            val st = IconOrderStatus.fromId(order.status)
            st == IconOrderStatus.ACTIVATION_PENDING || st == IconOrderStatus.APPROVED
        }
        val targetIconId = wallet.pendingIconActivationId.ifBlank {
            pendingOrderFromList?.iconId.orEmpty()
        }.trim().lowercase()

        val targetOrderId = wallet.pendingIconActivationOrderId.ifBlank {
            pendingOrderFromList?.orderId?.ifBlank { pendingOrderFromList.id }.orEmpty()
        }.trim()

        if (targetIconId.isBlank()) return

        val dedupKey = "${uid}_${targetOrderId}_${targetIconId}"
        if (lastProcessedActivationKey == dedupKey) return
        lastProcessedActivationKey = dedupKey

        val switchRes = launcherIconManager.switchLauncherIcon(
            targetIconId = targetIconId,
            wallet = wallet,
            entitlements = _userIconEntitlements.value,
            hasOwnerClaim = _hasOwnerMasterAccess.value,
            orderId = targetOrderId
        )

        viewModelScope.launch {
            when (switchRes) {
                is LauncherIconSwitchResult.Activated, is LauncherIconSwitchResult.AlreadyActive -> {
                    val iconName = when (switchRes) {
                        is LauncherIconSwitchResult.Activated -> switchRes.iconName
                        is LauncherIconSwitchResult.AlreadyActive -> switchRes.iconName
                        else -> targetIconId
                    }
                    _activeLauncherIconId.value = targetIconId
                    iconCommerceRepo.recordIconActivationOutcome(
                        userId = uid,
                        orderId = targetOrderId,
                        iconId = targetIconId,
                        succeeded = true
                    )
                    _feedbackCue.tryEmit(StudyFeedbackCue.AI_TOOL_SUCCESS)
                    val banner = "New Android launcher icon activated: $iconName! Your home screen icon may take a few seconds to refresh."
                    _iconActivationBanner.value = banner
                    _snackbarMessage.emit(banner)
                }
                is LauncherIconSwitchResult.Failed -> {
                    iconCommerceRepo.recordIconActivationOutcome(
                        userId = uid,
                        orderId = targetOrderId,
                        iconId = targetIconId,
                        succeeded = false,
                        errorMessage = switchRes.reason
                    )
                    val errBanner = "Icon approved & entitled, but launcher activation failed: ${switchRes.reason}. Tap Retry Activation in App Icon Store — you will NOT be charged again."
                    _iconActivationBanner.value = errBanner
                    _snackbarMessage.emit(errBanner)
                }
                is LauncherIconSwitchResult.Denied -> {
                    lastProcessedActivationKey = ""
                }
            }
        }
    }

    fun retryFailedIconActivation(order: IconOrder) {
        val user = _currentUser.value ?: return
        val wallet = _userWallet.value
        val orderId = order.orderId.ifBlank { order.id }
        val switchRes = launcherIconManager.switchLauncherIcon(
            targetIconId = order.iconId,
            wallet = wallet,
            entitlements = _userIconEntitlements.value,
            hasOwnerClaim = _hasOwnerMasterAccess.value,
            orderId = orderId,
            forceReapply = true
        )
        viewModelScope.launch {
            when (switchRes) {
                is LauncherIconSwitchResult.Activated, is LauncherIconSwitchResult.AlreadyActive -> {
                    _activeLauncherIconId.value = order.iconId.lowercase()
                    iconCommerceRepo.recordIconActivationOutcome(
                        userId = user.uid,
                        orderId = orderId,
                        iconId = order.iconId,
                        succeeded = true
                    )
                    _feedbackCue.tryEmit(StudyFeedbackCue.AI_TOOL_SUCCESS)
                    val msg = "Retry succeeded! Android launcher icon switched to ${order.iconName}."
                    _iconActivationBanner.value = msg
                    _snackbarMessage.emit(msg)
                }
                is LauncherIconSwitchResult.Failed -> {
                    iconCommerceRepo.recordIconActivationOutcome(
                        userId = user.uid,
                        orderId = orderId,
                        iconId = order.iconId,
                        succeeded = false,
                        errorMessage = switchRes.reason
                    )
                    _snackbarMessage.emit("Launcher activation still failed: ${switchRes.reason}. Your entitlement is safe — contact Support if needed.")
                }
                is LauncherIconSwitchResult.Denied -> {
                    _snackbarMessage.emit(switchRes.reason)
                }
            }
        }
    }

    fun applyOwnedIcon(iconId: String, onResult: ((Boolean, String) -> Unit)? = null) {
        val user = _currentUser.value
        if (user == null) {
            val msg = "Sign in to apply owned icons."
            showMessage(msg)
            onResult?.invoke(false, msg)
            return
        }
        if (!requireApprovedForSignedInAction()) {
            onResult?.invoke(false, "Account approval required before applying icons.")
            return
        }
        val wallet = _userWallet.value
        val switchRes = launcherIconManager.switchLauncherIcon(
            targetIconId = iconId,
            wallet = wallet,
            entitlements = _userIconEntitlements.value,
            hasOwnerClaim = _hasOwnerMasterAccess.value
        )
        when (switchRes) {
            is LauncherIconSwitchResult.Denied -> {
                showMessage(switchRes.reason)
                onResult?.invoke(false, switchRes.reason)
            }
            is LauncherIconSwitchResult.Failed -> {
                showMessage("Launcher switch failed: ${switchRes.reason}")
                onResult?.invoke(false, switchRes.reason)
            }
            is LauncherIconSwitchResult.Activated, is LauncherIconSwitchResult.AlreadyActive -> {
                _activeLauncherIconId.value = iconId.lowercase()
                _activeCustomEmblem.value = null
                launcherIconManager.clearPersistedActiveCustomEmblem()
                viewModelScope.launch {
                    val res = commerceRepo.applyOwnedAppIcon(user.uid, iconId, hasOwnerClaim = _hasOwnerMasterAccess.value)
                    res.onSuccess {
                        _feedbackCue.tryEmit(StudyFeedbackCue.AI_TOOL_SUCCESS)
                        val iconName = AppIconCatalog.findById(iconId)?.name ?: iconId
                        val msg = "Android launcher icon switched to $iconName! Your home screen may take a moment to refresh."
                        _iconActivationBanner.value = msg
                        _snackbarMessage.emit(msg)
                        onResult?.invoke(true, msg)
                    }.onFailure { err ->
                        val msg = err.message ?: "Launcher icon updated locally, sync failed."
                        _snackbarMessage.emit(msg)
                        onResult?.invoke(false, msg)
                    }
                }
            }
        }
    }

    // =========================================================================
    // ACCOUNT DELETION & REGISTRATION
    // =========================================================================

    fun requestAccountDeletion(
        reason: String,
        context: Context,
        onResult: (Boolean, String) -> Unit
    ) {
        val user = _currentUser.value
        if (user == null) {
            onResult(false, "No signed-in account to delete.")
            return
        }
        viewModelScope.launch {
            val res = commerceRepo.submitAccountDeletionRequest(
                userId = user.uid,
                userEmail = user.email.orEmpty(),
                reason = reason
            )
            res.onSuccess { req ->
                val authDel = authRepo.deleteCurrentAuthUser()
                if (authDel.isSuccess) {
                    val msg = "Account deleted (Ref: ${req.supportReference}). Statutory payment records retained anonymized per law."
                    _snackbarMessage.emit(msg)
                    onResult(true, msg)
                } else {
                    // Re-authentication required — keep deletion request logged & show clear guidance + support ref
                    val errDetail = authDel.exceptionOrNull()?.message ?: "Recent sign-in required."
                    val msg = "Deletion request ${req.supportReference} recorded. Please re-sign-in and confirm to delete your Firebase Auth login, or contact support ($errDetail)."
                    _snackbarMessage.emit(msg)
                    onResult(false, msg)
                }
            }.onFailure { err ->
                val msg = err.message ?: "Failed to submit account deletion request. Please contact support."
                _snackbarMessage.emit(msg)
                onResult(false, msg)
            }
        }
    }

    fun submitSupportTicket(subject: String, message: String, category: String = "BILLING") {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            commerceRepo.submitSupportTicket(user.uid, user.email.orEmpty(), subject, message, category)
                .onSuccess { id -> _snackbarMessage.emit("Support ticket #$id submitted.") }
                .onFailure { err -> _snackbarMessage.emit(err.message ?: "Support ticket submission failed.") }
        }
    }

    // =========================================================================
    // EXISTING SETTINGS, CREDITS, STREAKS & ADS (PRESERVED)
    // =========================================================================

    fun setThemeMode(mode: AppThemeMode) {
        _themeMode.value = mode
        _isDarkMode.value = (mode != AppThemeMode.LIGHT)
        val mapped = when (mode) {
            AppThemeMode.DARK -> AerovantThemeAppearanceMode.DARK
            AppThemeMode.LIGHT -> AerovantThemeAppearanceMode.LIGHT
            AppThemeMode.SYSTEM -> AerovantThemeAppearanceMode.SYSTEM
        }
        selectThemeAppearanceMode(mapped)
    }

    fun toggleDarkMode() {
        val next = if (_themeMode.value == AppThemeMode.LIGHT) AppThemeMode.DARK else AppThemeMode.LIGHT
        setThemeMode(next)
    }

    fun selectThemeAppearanceMode(mode: AerovantThemeAppearanceMode) {
        _themeAppearanceMode.value = mode
        _isDarkMode.value = when (mode) {
            AerovantThemeAppearanceMode.DARK -> true
            AerovantThemeAppearanceMode.LIGHT -> false
            AerovantThemeAppearanceMode.AUTO -> _activeThemeSpec.value.defaultIsDark
            AerovantThemeAppearanceMode.SYSTEM -> _activeThemeSpec.value.defaultIsDark
        }
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            firestoreRepo.updateThemeAppearanceMode(user.uid, mode)
        }
    }

    fun setLanguage(lang: AppLanguage) {
        _currentLanguage.value = lang
    }

    fun setAestheticMode(mode: AestheticMode) {
        _aestheticMode.value = mode
        runCatching {
            getApplication<Application>().getSharedPreferences(STUDIO_FEEDBACK_PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_AESTHETIC_MODE, mode.id).apply()
        }
        _feedbackCue.tryEmit(StudyFeedbackCue.AI_TOOL_SUCCESS)
    }

    fun setAccentColorId(accentId: String) {
        _accentColorId.value = accentId
        runCatching {
            getApplication<Application>().getSharedPreferences(STUDIO_FEEDBACK_PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_ACCENT_COLOR_ID, accentId).apply()
        }
        _feedbackCue.tryEmit(StudyFeedbackCue.CREDITS_EARNED)
    }

    private fun loadBooleanPref(key: String, default: Boolean): Boolean =
        runCatching {
            getApplication<Application>()
                .getSharedPreferences(STUDIO_FEEDBACK_PREFS, Context.MODE_PRIVATE)
                .getBoolean(key, default)
        }.getOrDefault(default)

    private fun saveBooleanPref(key: String, value: Boolean) {
        runCatching {
            getApplication<Application>()
                .getSharedPreferences(STUDIO_FEEDBACK_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(key, value)
                .apply()
        }
    }

    fun toggleSoundEffects() {
        val next = !_soundEffectsEnabled.value
        _soundEffectsEnabled.value = next
        saveBooleanPref(KEY_STUDIO_SOUND_ENABLED, next)
        if (next) _feedbackCue.tryEmit(StudyFeedbackCue.AI_TOOL_SUCCESS)
    }

    fun toggleHaptics() {
        val next = !_hapticsEnabled.value
        _hapticsEnabled.value = next
        saveBooleanPref(KEY_STUDIO_HAPTICS_ENABLED, next)
        if (next) _feedbackCue.tryEmit(StudyFeedbackCue.TIMER_ACTION_TAP)
    }

    fun claimDailyCredits() {
        val user = _currentUser.value ?: run {
            showMessage("Sign in to claim 50 daily free credits.")
            return
        }
        if (!requireApprovedForSignedInAction()) return
        viewModelScope.launch {
            firestoreRepo.claimDailyCredits(user.uid).onSuccess { msg ->
                _feedbackCue.tryEmit(StudyFeedbackCue.CREDITS_EARNED)
                _snackbarMessage.emit(msg)
            }.onFailure { err ->
                _snackbarMessage.emit(err.message ?: "Failed to claim credits.")
            }
        }
    }

    fun claimDailyStreak() {
        val user = _currentUser.value ?: run {
            showMessage("Sign in to claim daily check-in streak rewards.")
            return
        }
        if (!requireApprovedForSignedInAction()) return
        val wallet = _userWallet.value
        if (StreakRewardPolicy.hasCheckedInToday(wallet)) {
            _streakPopupResult.value = null
            _showStreakDialog.value = true
            return
        }
        triggerStreakCheckIn(user.uid, openDialogIfAlreadyClaimed = true)
    }

    fun openStreakDialog() {
        _streakPopupResult.value = null
        _showStreakDialog.value = true
    }

    fun dismissStreakDialog() {
        _showStreakDialog.value = false
        _streakPopupResult.value = null
    }

    private fun triggerStreakCheckIn(uid: String, openDialogIfAlreadyClaimed: Boolean) {
        if (isCheckInInFlight) return
        isCheckInInFlight = true
        viewModelScope.launch {
            try {
                val result = firestoreRepo.checkInDailyStreak(uid)
                result.onSuccess { checkInResult ->
                    _streakPopupResult.value = checkInResult
                    _showStreakDialog.value = true
                    _feedbackCue.tryEmit(StudyFeedbackCue.DAILY_STREAK_CLAIMED)
                    _snackbarMessage.emit(checkInResult.message)
                }.onFailure { err ->
                    val msg = err.message ?: "Streak check-in failed."
                    if (msg.contains("Already checked in", ignoreCase = true) && openDialogIfAlreadyClaimed) {
                        _streakPopupResult.value = null
                        _showStreakDialog.value = true
                    } else if (openDialogIfAlreadyClaimed) {
                        _snackbarMessage.emit(msg)
                    }
                }
            } finally {
                isCheckInInFlight = false
            }
        }
    }

    fun watchRewardedAd() {
        claimAdBenefit(AdWatchBenefit.CREDITS_PACK)
    }

    fun dismissAdRewardPopup() {
        _lastAdRewardResult.value = null
    }

    fun claimAdBenefit(
        benefit: AdWatchBenefit,
        adNetworkSource: String = benefit.adFormatLabel
    ) {
        val user = _currentUser.value ?: run {
            showMessage("Sign in to claim rewarded ad credits.")
            return
        }
        if (!requireApprovedForSignedInAction()) return
        viewModelScope.launch {
            firestoreRepo.claimAdRewardDetailed(
                userId = user.uid,
                benefit = benefit,
                adNetworkSource = adNetworkSource
            ).onSuccess { claimResult ->
                _lastAdRewardResult.value = claimResult
                _feedbackCue.tryEmit(StudyFeedbackCue.CREDITS_EARNED)
                _snackbarMessage.emit(claimResult.message)
            }.onFailure { err ->
                _snackbarMessage.emit(err.message ?: "Reward failed.")
            }
        }
    }

    /**
     * STRICT NO-AUTO-UNLOCK POLICY:
     * Selecting a paid plan NEVER auto-upgrades Firestore. It opens the real UPI Payment
     * Verification Checkout Form so the purchase remains PENDING until Admin approves.
     */
    fun selectPlan(tier: SubscriptionTier) {
        openCheckoutForPlan(tier)
    }

    fun unlockAdFreeWithCredits(option: AdFreeOption) {
        val user = _currentUser.value ?: run {
            showMessage("Sign in to unlock Ad-Free passes with earned credits.")
            return
        }
        if (!requireApprovedForSignedInAction()) return
        viewModelScope.launch {
            firestoreRepo.unlockAdFreeWithCredits(user.uid, option).onSuccess { msg ->
                _snackbarMessage.emit(msg)
            }.onFailure { err ->
                _snackbarMessage.emit(err.message ?: "Unable to unlock Ad-Free access.")
            }
        }
    }

    // =========================================================================
    // REFERRAL REWARDS & DAILY MISSIONS CENTER
    // =========================================================================

    fun openRewardsHub(tab: RewardsHubTab = RewardsHubTab.DAILY_MISSIONS) {
        if (!requireApprovedForSignedInAction()) return
        _selectedRewardsTab.value = tab
        _currentDestination.value = AppNavDestination.REWARDS_HUB
        val user = _currentUser.value
        if (user != null) {
            viewModelScope.launch {
                rewardsRepo.ensurePersonalReferralCode(user.uid, user.displayName.orEmpty())
            }
        }
    }

    fun claimDailyMission(mission: DailyMissionType) {
        val user = _currentUser.value ?: run {
            showMessage("Sign in with Google to claim daily mission rewards.")
            return
        }
        if (!requireApprovedForSignedInAction()) return
        if (_isRewardsActionBusy.value) return
        viewModelScope.launch {
            _isRewardsActionBusy.value = true
            try {
                rewardsRepo.claimDailyMission(user.uid, mission).onSuccess { msg ->
                    _feedbackCue.tryEmit(StudyFeedbackCue.CREDITS_EARNED)
                    _snackbarMessage.emit(msg)
                }.onFailure { err ->
                    _snackbarMessage.emit(err.message ?: "Unable to claim mission right now.")
                }
            } finally {
                _isRewardsActionBusy.value = false
            }
        }
    }

    fun recordInviteSharedToday() {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            rewardsRepo.recordInviteSharedToday(user.uid).onSuccess {
                _snackbarMessage.emit("Invite shared! Community Builder mission is now ready to claim.")
            }
        }
    }

    fun redeemReferralCode(code: String, onDone: (Boolean, String) -> Unit) {
        val user = _currentUser.value ?: run {
            onDone(false, "Sign in with Google to redeem a friend's invite code.")
            return
        }
        viewModelScope.launch {
            val alias = user.displayName.orEmpty().ifBlank { _userWallet.value?.displayName.orEmpty() }
            rewardsRepo.redeemReferralCode(user.uid, alias, code).onSuccess { msg ->
                _feedbackCue.tryEmit(StudyFeedbackCue.CREDITS_EARNED)
                _snackbarMessage.emit(msg)
                onDone(true, msg)
            }.onFailure { err ->
                val msg = err.message ?: "Unable to redeem referral code."
                onDone(false, msg)
            }
        }
    }

    fun claimReferralMilestone(milestone: ReferralMilestoneSpec) {
        val user = _currentUser.value ?: run {
            showMessage("Sign in with Google to claim referral milestone bonuses.")
            return
        }
        if (_isRewardsActionBusy.value) return
        val count = maxOf(_referralRecords.value.size, _userWallet.value?.successfulReferralsCount?.toInt() ?: 0)
        viewModelScope.launch {
            _isRewardsActionBusy.value = true
            try {
                rewardsRepo.claimReferralMilestone(user.uid, milestone, count).onSuccess { msg ->
                    _feedbackCue.tryEmit(StudyFeedbackCue.DAILY_STREAK_CLAIMED)
                    _snackbarMessage.emit(msg)
                }.onFailure { err ->
                    _snackbarMessage.emit(err.message ?: "Milestone claim failed.")
                }
            } finally {
                _isRewardsActionBusy.value = false
            }
        }
    }

    fun showMessage(msg: String) {
        viewModelScope.launch {
            _snackbarMessage.emit(msg)
        }
    }

    companion object {
        private const val STUDIO_FEEDBACK_PREFS = "aerovant_studio_prefs"
        private const val KEY_STUDIO_SOUND_ENABLED = "sound_effects_enabled"
        private const val KEY_STUDIO_HAPTICS_ENABLED = "haptics_enabled"
        private const val KEY_AESTHETIC_MODE = "aesthetic_mode"
        private const val KEY_ACCENT_COLOR_ID = "accent_color_id"
        private const val KEY_FAVORITE_TOOL_IDS = "favorite_tool_ids"
    }
}
