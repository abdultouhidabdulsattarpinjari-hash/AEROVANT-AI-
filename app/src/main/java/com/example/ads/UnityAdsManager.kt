package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsLoadOptions
import com.unity3d.ads.UnityAdsShowOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

enum class UnityPlacementFormat(val displayName: String, val placementId: String) {
    BANNER("Unity Banner", UnityAdsConfig.BANNER_PLACEMENT_ID),
    INTERSTITIAL("Unity Interstitial", UnityAdsConfig.INTERSTITIAL_PLACEMENT_ID),
    REWARDED("Unity Rewarded", UnityAdsConfig.REWARDED_PLACEMENT_ID)
}

data class UnityPlacementRuntimeState(
    val format: UnityPlacementFormat,
    val placementId: String = format.placementId,
    val status: AdLoadStatus = AdLoadStatus.IDLE,
    val lastLatencyMs: Long = 0L,
    val loadsSucceeded: Int = 0,
    val impressions: Int = 0,
    val lastError: String? = null
)

data class UnityRealtimeEvent(
    val id: Long = System.nanoTime(),
    val timestamp: String,
    val format: UnityPlacementFormat,
    val message: String,
    val isError: Boolean = false
)

data class UnityInventoryState(
    val sdkInitialized: Boolean = false,
    val testModeEnabled: Boolean = UnityAdsConfig.isTestMode,
    val statusSummary: String = "Initializing Unity Ads (${UnityAdsConfig.GAME_ID})...",
    val slots: Map<UnityPlacementFormat, UnityPlacementRuntimeState> = UnityPlacementFormat.entries.associateWith {
        UnityPlacementRuntimeState(format = it)
    },
    val recentEvents: List<UnityRealtimeEvent> = emptyList(),
    val totalImpressions: Int = 0
) {
    val readyCount: Int
        get() = slots.values.count { it.status == AdLoadStatus.READY || it.status == AdLoadStatus.SHOWING }

    val totalSlotsCount: Int
        get() = slots.size

    val fullyLoadedPercent: Int
        get() = if (totalSlotsCount == 0) 0 else ((readyCount * 100) / totalSlotsCount).coerceIn(0, 100)
}

object UnityAdsManager {
    private const val TAG = "UnityAdsManager"
    private const val PREFS_NAME = "aerovant_unity_ads_prefs"
    private const val KEY_TEST_MODE = "unity_test_mode_override"

    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private val isInitializing = AtomicBoolean(false)

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    private val _initializationError = MutableStateFlow<String?>(null)
    val initializationError: StateFlow<String?> = _initializationError.asStateFlow()

    private val _inventoryState = MutableStateFlow(UnityInventoryState())
    val inventoryState: StateFlow<UnityInventoryState> = _inventoryState.asStateFlow()

    private var isRewardedLoading = false
    private var isRewardedReady = false
    private var rewardedRetryCount = 0

    private var isInterstitialLoading = false
    private var isInterstitialReady = false
    private var interstitialRetryCount = 0

    private var isShowingFullscreen = false

    private fun nowLabel(): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    fun isTestModeSaved(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_TEST_MODE, UnityAdsConfig.isTestMode)
    }

    fun setTestModePreference(context: Context, enabled: Boolean): Boolean {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_TEST_MODE, enabled)
            .apply()
        val alreadyInit = UnityAds.isInitialized
        if (!alreadyInit) {
            UnityAdsConfig.isTestMode = enabled
            _inventoryState.update { it.copy(testModeEnabled = enabled) }
            initialize(context, UnityAdsConfig.GAME_ID, enabled)
        } else {
            _inventoryState.update {
                it.copy(
                    testModeEnabled = enabled,
                    statusSummary = "Unity SDK already running • Test Mode change applies on restart"
                )
            }
        }
        return !alreadyInit
    }

    private fun updateSlot(
        format: UnityPlacementFormat,
        status: AdLoadStatus? = null,
        latencyMs: Long? = null,
        incrementLoads: Boolean = false,
        incrementImpressions: Boolean = false,
        lastError: String? = null,
        clearError: Boolean = false,
        eventMessage: String? = null,
        isErrorEvent: Boolean = false
    ) {
        val ts = nowLabel()
        _inventoryState.update { state ->
            val current = state.slots[format] ?: UnityPlacementRuntimeState(format = format)
            val updated = current.copy(
                status = status ?: current.status,
                lastLatencyMs = latencyMs ?: current.lastLatencyMs,
                loadsSucceeded = if (incrementLoads) current.loadsSucceeded + 1 else current.loadsSucceeded,
                impressions = if (incrementImpressions) current.impressions + 1 else current.impressions,
                lastError = if (clearError) null else (lastError ?: current.lastError)
            )
            val updatedSlots = state.slots.toMutableMap().apply { put(format, updated) }
            val updatedEvents = if (!eventMessage.isNullOrBlank()) {
                (listOf(
                    UnityRealtimeEvent(
                        timestamp = ts,
                        format = format,
                        message = eventMessage,
                        isError = isErrorEvent
                    )
                ) + state.recentEvents).take(20)
            } else {
                state.recentEvents
            }
            state.copy(
                slots = updatedSlots,
                recentEvents = updatedEvents,
                totalImpressions = if (incrementImpressions) state.totalImpressions + 1 else state.totalImpressions
            )
        }
    }

    fun initialize(
        context: Context,
        gameId: String = UnityAdsConfig.GAME_ID,
        testMode: Boolean = isTestModeSaved(context)
    ) {
        UnityAdsConfig.isTestMode = testMode
        if (UnityAds.isInitialized) {
            isInitializing.set(false)
            _isInitialized.value = true
            _initializationError.value = null
            _inventoryState.update {
                it.copy(
                    sdkInitialized = true,
                    testModeEnabled = testMode,
                    statusSummary = "Unity Ads Ready • Game ID $gameId (${if (testMode) "Test Mode" else "Live"})"
                )
            }
            preloadAll()
            return
        }

        if (!isInitializing.compareAndSet(false, true)) {
            Log.d(TAG, "Unity Ads initialization already in progress for Game ID: $gameId")
            return
        }

        _inventoryState.update {
            it.copy(
                testModeEnabled = testMode,
                statusSummary = "Connecting Unity Ads ($gameId)..."
            )
        }

        try {
            Log.d(TAG, "Initializing Unity Ads SDK with Game ID: $gameId, testMode: $testMode")
            UnityAds.initialize(
                context.applicationContext,
                gameId,
                testMode,
                object : IUnityAdsInitializationListener {
                    override fun onInitializationComplete() {
                        mainHandler.post {
                            isInitializing.set(false)
                            _isInitialized.value = true
                            _initializationError.value = null
                            _inventoryState.update {
                                it.copy(
                                    sdkInitialized = true,
                                    testModeEnabled = testMode,
                                    statusSummary = "Unity Ads Ready • Game ID $gameId (${if (testMode) "Test Mode" else "Live"})"
                                )
                            }
                            preloadAll()
                        }
                        Log.i(TAG, "Unity Ads initialization completed successfully!")
                    }

                    override fun onInitializationFailed(
                        error: UnityAds.UnityAdsInitializationError,
                        message: String
                    ) {
                        val errText = "[$error] $message"
                        mainHandler.post {
                            isInitializing.set(false)
                            _isInitialized.value = false
                            _initializationError.value = errText
                            _inventoryState.update {
                                it.copy(
                                    sdkInitialized = false,
                                    statusSummary = "Unity Init Failed: $errText"
                                )
                            }
                        }
                        Log.e(TAG, "Unity Ads initialization failed: $errText")
                    }
                }
            )
        } catch (t: Throwable) {
            isInitializing.set(false)
            _isInitialized.value = false
            val msg = t.message ?: "Unity Ads initialization failed"
            _initializationError.value = msg
            _inventoryState.update { it.copy(sdkInitialized = false, statusSummary = msg) }
            Log.e(TAG, "Exception initializing Unity Ads", t)
        }
    }

    fun preloadAll(forceReload: Boolean = false) {
        if (!UnityAds.isInitialized) return
        runOnMain {
            loadRewardedAd(forceReload = forceReload)
            loadInterstitialAd(forceReload = forceReload)
        }
    }

    fun isRewardedAdReady(): Boolean = UnityAds.isInitialized && isRewardedReady

    fun isInterstitialAdReady(): Boolean = UnityAds.isInitialized && isInterstitialReady

    // ==================== UNITY REWARDED (BP_Rewarded_Android) ====================

    private fun isHeaderBiddingError(message: String?): Boolean {
        if (message.isNullOrBlank()) return false
        return message.contains("Header bidding", ignoreCase = true) ||
            message.contains("adMarkup", ignoreCase = true) ||
            message.contains("objectId", ignoreCase = true)
    }

    fun loadRewardedAd(
        forceReload: Boolean = false,
        adMarkup: String? = null,
        objectId: String? = null
    ) {
        if (!UnityAds.isInitialized) return
        val placementId = UnityAdsConfig.REWARDED_PLACEMENT_ID
        if (!UnityAdsConfig.supportsDirectLoad(placementId, adMarkup, objectId)) {
            isRewardedLoading = false
            isRewardedReady = false
            updateSlot(
                format = UnityPlacementFormat.REWARDED,
                status = AdLoadStatus.IDLE,
                clearError = true,
                eventMessage = "$placementId is a Header Bidding unit (awaiting mediation bid; AdMob active)"
            )
            Log.i(TAG, "Skipping standalone UnityAds.load for header-bidding placement $placementId (no adMarkup/objectId).")
            return
        }
        if (isRewardedLoading || (isRewardedReady && !forceReload)) return

        isRewardedLoading = true
        if (forceReload) isRewardedReady = false
        val startMs = System.currentTimeMillis()
        updateSlot(UnityPlacementFormat.REWARDED, status = AdLoadStatus.LOADING, clearError = true)

        val loadOptions = UnityAdsLoadOptions().apply {
            if (!adMarkup.isNullOrBlank()) setAdMarkup(adMarkup)
            if (!objectId.isNullOrBlank()) setObjectId(objectId)
        }

        runOnMain {
            UnityAds.load(
                placementId,
                loadOptions,
                object : IUnityAdsLoadListener {
                    override fun onUnityAdsAdLoaded(loadedPlacementId: String?) {
                        mainHandler.post {
                            isRewardedLoading = false
                            isRewardedReady = true
                            rewardedRetryCount = 0
                            val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                            updateSlot(
                                format = UnityPlacementFormat.REWARDED,
                                status = AdLoadStatus.READY,
                                latencyMs = latency,
                                incrementLoads = true,
                                clearError = true,
                                eventMessage = "$placementId loaded (${latency}ms)"
                            )
                        }
                    }

                    override fun onUnityAdsFailedToLoad(
                        failedPlacementId: String?,
                        error: UnityAds.UnityAdsLoadError?,
                        message: String?
                    ) {
                        val errMsg = message ?: error?.name ?: "No fill"
                        mainHandler.post {
                            isRewardedLoading = false
                            isRewardedReady = false
                            val biddingErr = isHeaderBiddingError(errMsg)
                            updateSlot(
                                format = UnityPlacementFormat.REWARDED,
                                status = if (biddingErr) AdLoadStatus.IDLE else AdLoadStatus.FAILED,
                                lastError = if (biddingErr) null else errMsg,
                                eventMessage = if (biddingErr) {
                                    "$placementId requires mediation bid markup; using AdMob primary"
                                } else {
                                    "$placementId failed: $errMsg"
                                },
                                isErrorEvent = !biddingErr
                            )
                            if (biddingErr) {
                                rewardedRetryCount = 3
                            } else if (rewardedRetryCount < 3) {
                                rewardedRetryCount++
                                mainHandler.postDelayed({ loadRewardedAd() }, 12_000L * rewardedRetryCount)
                            }
                        }
                    }
                }
            )
        }
    }

    fun showRewardedAd(
        activity: Activity,
        onUserEarnedReward: () -> Unit,
        onNotReadyOrFallback: ((String) -> Unit)? = null,
        onError: (String) -> Unit = {}
    ) {
        if (!UnityAds.isInitialized) {
            initialize(activity)
            val msg = "Unity Ads SDK is connecting. Try again in a second."
            onNotReadyOrFallback?.invoke(msg) ?: onError(msg)
            return
        }
        if (!isRewardedReady) {
            loadRewardedAd(forceReload = true)
            val msg = "Unity Rewarded (${UnityAdsConfig.REWARDED_PLACEMENT_ID}) is loading or has no fill yet."
            onNotReadyOrFallback?.invoke(msg) ?: onError(msg)
            return
        }
        if (isShowingFullscreen || activity.isFinishing || activity.isDestroyed) {
            onError("Another ad is currently active.")
            return
        }

        isShowingFullscreen = true
        isRewardedReady = false
        UnityAds.show(
            activity,
            UnityAdsConfig.REWARDED_PLACEMENT_ID,
            UnityAdsShowOptions(),
            object : IUnityAdsShowListener {
                override fun onUnityAdsShowStart(placementId: String?) {
                    mainHandler.post {
                        updateSlot(
                            format = UnityPlacementFormat.REWARDED,
                            status = AdLoadStatus.SHOWING,
                            eventMessage = "Unity Rewarded started"
                        )
                    }
                }

                override fun onUnityAdsShowClick(placementId: String?) {
                    mainHandler.post {
                        updateSlot(
                            format = UnityPlacementFormat.REWARDED,
                            eventMessage = "Unity Rewarded clicked"
                        )
                    }
                }

                override fun onUnityAdsShowComplete(
                    placementId: String?,
                    state: UnityAds.UnityAdsShowCompletionState?
                ) {
                    mainHandler.post {
                        isShowingFullscreen = false
                        if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) {
                            updateSlot(
                                format = UnityPlacementFormat.REWARDED,
                                incrementImpressions = true,
                                eventMessage = "Unity Rewarded completed — credits awarded"
                            )
                            onUserEarnedReward()
                        } else {
                            onError("Watch the full Unity Rewarded video to claim your bonus.")
                        }
                        loadRewardedAd(forceReload = true)
                    }
                }

                override fun onUnityAdsShowFailure(
                    placementId: String?,
                    error: UnityAds.UnityAdsShowError?,
                    message: String?
                ) {
                    val errMsg = message ?: error?.name ?: "Show failed"
                    mainHandler.post {
                        isShowingFullscreen = false
                        updateSlot(
                            format = UnityPlacementFormat.REWARDED,
                            status = AdLoadStatus.FAILED,
                            lastError = errMsg,
                            eventMessage = "Unity Rewarded show failed: $errMsg",
                            isErrorEvent = true
                        )
                        loadRewardedAd(forceReload = true)
                        onNotReadyOrFallback?.invoke(errMsg) ?: onError(errMsg)
                    }
                }
            }
        )
    }

    // ==================== UNITY INTERSTITIAL (BP_Interstitial_Android) ====================

    fun loadInterstitialAd(
        forceReload: Boolean = false,
        adMarkup: String? = null,
        objectId: String? = null
    ) {
        if (!UnityAds.isInitialized) return
        val placementId = UnityAdsConfig.INTERSTITIAL_PLACEMENT_ID
        if (!UnityAdsConfig.supportsDirectLoad(placementId, adMarkup, objectId)) {
            isInterstitialLoading = false
            isInterstitialReady = false
            updateSlot(
                format = UnityPlacementFormat.INTERSTITIAL,
                status = AdLoadStatus.IDLE,
                clearError = true,
                eventMessage = "$placementId is a Header Bidding unit (awaiting mediation bid; AdMob active)"
            )
            Log.i(TAG, "Skipping standalone UnityAds.load for header-bidding placement $placementId (no adMarkup/objectId).")
            return
        }
        if (isInterstitialLoading || (isInterstitialReady && !forceReload)) return

        isInterstitialLoading = true
        if (forceReload) isInterstitialReady = false
        val startMs = System.currentTimeMillis()
        updateSlot(UnityPlacementFormat.INTERSTITIAL, status = AdLoadStatus.LOADING, clearError = true)

        val loadOptions = UnityAdsLoadOptions().apply {
            if (!adMarkup.isNullOrBlank()) setAdMarkup(adMarkup)
            if (!objectId.isNullOrBlank()) setObjectId(objectId)
        }

        runOnMain {
            UnityAds.load(
                placementId,
                loadOptions,
                object : IUnityAdsLoadListener {
                    override fun onUnityAdsAdLoaded(loadedPlacementId: String?) {
                        mainHandler.post {
                            isInterstitialLoading = false
                            isInterstitialReady = true
                            interstitialRetryCount = 0
                            val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                            updateSlot(
                                format = UnityPlacementFormat.INTERSTITIAL,
                                status = AdLoadStatus.READY,
                                latencyMs = latency,
                                incrementLoads = true,
                                clearError = true,
                                eventMessage = "$placementId loaded (${latency}ms)"
                            )
                        }
                    }

                    override fun onUnityAdsFailedToLoad(
                        failedPlacementId: String?,
                        error: UnityAds.UnityAdsLoadError?,
                        message: String?
                    ) {
                        val errMsg = message ?: error?.name ?: "No fill"
                        mainHandler.post {
                            isInterstitialLoading = false
                            isInterstitialReady = false
                            val biddingErr = isHeaderBiddingError(errMsg)
                            updateSlot(
                                format = UnityPlacementFormat.INTERSTITIAL,
                                status = if (biddingErr) AdLoadStatus.IDLE else AdLoadStatus.FAILED,
                                lastError = if (biddingErr) null else errMsg,
                                eventMessage = if (biddingErr) {
                                    "$placementId requires mediation bid markup; using AdMob primary"
                                } else {
                                    "$placementId failed: $errMsg"
                                },
                                isErrorEvent = !biddingErr
                            )
                            if (biddingErr) {
                                interstitialRetryCount = 3
                            } else if (interstitialRetryCount < 3) {
                                interstitialRetryCount++
                                mainHandler.postDelayed({ loadInterstitialAd() }, 12_000L * interstitialRetryCount)
                            }
                        }
                    }
                }
            )
        }
    }

    fun showInterstitialAd(
        activity: Activity,
        onComplete: () -> Unit = {},
        onNotReady: (String) -> Unit = {}
    ) {
        if (!UnityAds.isInitialized) {
            initialize(activity)
            onNotReady("Unity Ads SDK is initializing.")
            return
        }
        if (!isInterstitialReady) {
            loadInterstitialAd(forceReload = true)
            onNotReady("Unity Interstitial (${UnityAdsConfig.INTERSTITIAL_PLACEMENT_ID}) is loading or has no fill.")
            return
        }
        if (isShowingFullscreen || activity.isFinishing || activity.isDestroyed) {
            onNotReady("Another ad is currently active.")
            return
        }

        isShowingFullscreen = true
        isInterstitialReady = false
        UnityAds.show(
            activity,
            UnityAdsConfig.INTERSTITIAL_PLACEMENT_ID,
            UnityAdsShowOptions(),
            object : IUnityAdsShowListener {
                override fun onUnityAdsShowStart(placementId: String?) {
                    mainHandler.post {
                        updateSlot(
                            format = UnityPlacementFormat.INTERSTITIAL,
                            status = AdLoadStatus.SHOWING,
                            eventMessage = "Unity Interstitial started"
                        )
                    }
                }

                override fun onUnityAdsShowClick(placementId: String?) {
                    mainHandler.post {
                        updateSlot(
                            format = UnityPlacementFormat.INTERSTITIAL,
                            eventMessage = "Unity Interstitial clicked"
                        )
                    }
                }

                override fun onUnityAdsShowComplete(
                    placementId: String?,
                    state: UnityAds.UnityAdsShowCompletionState?
                ) {
                    mainHandler.post {
                        isShowingFullscreen = false
                        updateSlot(
                            format = UnityPlacementFormat.INTERSTITIAL,
                            incrementImpressions = true,
                            eventMessage = "Unity Interstitial completed"
                        )
                        loadInterstitialAd(forceReload = true)
                        onComplete()
                    }
                }

                override fun onUnityAdsShowFailure(
                    placementId: String?,
                    error: UnityAds.UnityAdsShowError?,
                    message: String?
                ) {
                    val errMsg = message ?: error?.name ?: "Show failed"
                    mainHandler.post {
                        isShowingFullscreen = false
                        updateSlot(
                            format = UnityPlacementFormat.INTERSTITIAL,
                            status = AdLoadStatus.FAILED,
                            lastError = errMsg,
                            eventMessage = "Unity Interstitial show failed: $errMsg",
                            isErrorEvent = true
                        )
                        loadInterstitialAd(forceReload = true)
                        onNotReady(errMsg)
                    }
                }
            }
        )
    }

    // ==================== UNITY BANNER TELEMETRY (BP_Banner_Android) ====================

    fun recordBannerLoading() {
        updateSlot(UnityPlacementFormat.BANNER, status = AdLoadStatus.LOADING, clearError = true)
    }

    fun recordBannerLoaded(latencyMs: Long) {
        updateSlot(
            format = UnityPlacementFormat.BANNER,
            status = AdLoadStatus.READY,
            latencyMs = latencyMs.coerceAtLeast(1L),
            incrementLoads = true,
            clearError = true,
            eventMessage = "${UnityAdsConfig.BANNER_PLACEMENT_ID} live (${latencyMs}ms)"
        )
    }

    fun recordBannerShown() {
        updateSlot(
            format = UnityPlacementFormat.BANNER,
            incrementImpressions = true,
            eventMessage = "${UnityAdsConfig.BANNER_PLACEMENT_ID} impression"
        )
    }

    fun recordBannerFailed(errorMessage: String) {
        updateSlot(
            format = UnityPlacementFormat.BANNER,
            status = AdLoadStatus.FAILED,
            lastError = errorMessage,
            eventMessage = "${UnityAdsConfig.BANNER_PLACEMENT_ID}: $errorMessage",
            isErrorEvent = true
        )
    }
}
