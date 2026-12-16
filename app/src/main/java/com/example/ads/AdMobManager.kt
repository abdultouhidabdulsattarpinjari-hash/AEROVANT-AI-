package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "AdMobManager"

enum class AdLoadStatus(val label: String) {
    IDLE("Queued"),
    LOADING("Preloading..."),
    READY("Loaded & Ready"),
    SHOWING("Showing Live"),
    FAILED("Retrying")
}

data class AdFormatRuntimeState(
    val format: AdFormat,
    val unitId: String,
    val status: AdLoadStatus = AdLoadStatus.IDLE,
    val lastLatencyMs: Long = 0L,
    val impressions: Int = 0,
    val loadsSucceeded: Int = 0,
    val lastError: String? = null,
    val lastUpdatedLabel: String = ""
)

data class AdRealtimeEvent(
    val id: Long = System.nanoTime(),
    val timestamp: String,
    val format: AdFormat,
    val message: String,
    val isError: Boolean = false
)

data class AdInventoryState(
    val sdkInitialized: Boolean = false,
    val adapterSummary: String = "Initializing Google Mobile Ads SDK...",
    val slots: Map<AdFormat, AdFormatRuntimeState> = AdMobTestConfig.allSlots.associate {
        it.format to AdFormatRuntimeState(format = it.format, unitId = it.testUnitId)
    },
    val recentEvents: List<AdRealtimeEvent> = emptyList(),
    val totalImpressions: Int = 0
) {
    val readyCount: Int
        get() = slots.values.count { it.status == AdLoadStatus.READY || it.status == AdLoadStatus.SHOWING }

    val totalSlotsCount: Int
        get() = slots.size

    val fullyLoadedPercent: Int
        get() = if (totalSlotsCount == 0) 0 else ((readyCount * 100) / totalSlotsCount).coerceIn(0, 100)
}

object AdMobManager {
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private val initStarted = AtomicBoolean(false)
    private var hasAttemptedColdStartAppOpen = false

    private val _inventoryState = MutableStateFlow(AdInventoryState())
    val inventoryState: StateFlow<AdInventoryState> = _inventoryState.asStateFlow()

    private val _nativeAd = MutableStateFlow<NativeAd?>(null)
    val nativeAd: StateFlow<NativeAd?> = _nativeAd.asStateFlow()

    private var appOpenAd: AppOpenAd? = null
    private var appOpenLoadedAtMs: Long = 0L
    private var isAppOpenLoading = false

    private var interstitialAd: InterstitialAd? = null
    private var isInterstitialLoading = false

    private var rewardedAd: RewardedAd? = null
    private var isRewardedLoading = false

    private var rewardedInterstitialAd: RewardedInterstitialAd? = null
    private var isRewardedInterstitialLoading = false

    private var isNativeLoading = false
    private var isShowingFullScreenAd = false
    private var rewardedRetryCount = 0
    private var rewardedInterstitialRetryCount = 0
    private var interstitialRetryCount = 0

    fun isRewardedReady(): Boolean = rewardedAd != null
    fun isRewardedInterstitialReady(): Boolean = rewardedInterstitialAd != null
    fun isInterstitialReady(): Boolean = interstitialAd != null

    private fun nowTimeLabel(): String =
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun updateSlot(
        format: AdFormat,
        status: AdLoadStatus? = null,
        latencyMs: Long? = null,
        incrementImpressions: Boolean = false,
        incrementLoads: Boolean = false,
        lastError: String? = null,
        clearError: Boolean = false,
        eventMessage: String? = null,
        isErrorEvent: Boolean = false
    ) {
        val ts = nowTimeLabel()
        _inventoryState.update { state ->
            val current = state.slots[format] ?: AdFormatRuntimeState(
                format = format,
                unitId = AdMobTestConfig.allSlots.firstOrNull { it.format == format }?.testUnitId.orEmpty()
            )
            val updatedSlot = current.copy(
                status = status ?: current.status,
                lastLatencyMs = latencyMs ?: current.lastLatencyMs,
                impressions = if (incrementImpressions) current.impressions + 1 else current.impressions,
                loadsSucceeded = if (incrementLoads) current.loadsSucceeded + 1 else current.loadsSucceeded,
                lastError = if (clearError) null else (lastError ?: current.lastError),
                lastUpdatedLabel = ts
            )
            val updatedSlots = state.slots.toMutableMap().apply { put(format, updatedSlot) }
            val updatedEvents = if (!eventMessage.isNullOrBlank()) {
                (listOf(
                    AdRealtimeEvent(
                        timestamp = ts,
                        format = format,
                        message = eventMessage,
                        isError = isErrorEvent
                    )
                ) + state.recentEvents).take(25)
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

    fun initializeAndPreloadAll(context: Context) {
        val appContext = context.applicationContext
        if (!initStarted.compareAndSet(false, true)) {
            preloadAll(appContext)
            return
        }

        try {
            MobileAds.initialize(appContext) { initStatus ->
                val activeAdapters = initStatus.adapterStatusMap.count {
                    it.value.initializationState.name == "READY"
                }
                val totalAdapters = initStatus.adapterStatusMap.size.coerceAtLeast(1)
                _inventoryState.update {
                    it.copy(
                        sdkInitialized = true,
                        adapterSummary = "GMA SDK Ready • $activeAdapters/$totalAdapters adapters active (Live Test Mode)"
                    )
                }
                Log.d(TAG, "MobileAds initialized ($activeAdapters/$totalAdapters adapters)")
                preloadAll(appContext)
            }
        } catch (e: Exception) {
            Log.e(TAG, "MobileAds.initialize failed", e)
            initStarted.set(false)
            _inventoryState.update {
                it.copy(
                    sdkInitialized = false,
                    adapterSummary = "AdMob SDK init retry needed: ${e.localizedMessage ?: "Network unavailable"}"
                )
            }
        }
    }

    fun preloadAll(context: Context) {
        val appContext = context.applicationContext
        runOnMain {
            loadAppOpenAd(appContext)
            loadInterstitialAd(appContext)
            loadRewardedAd(appContext)
            loadRewardedInterstitialAd(appContext)
            loadNativeAd(appContext)
        }
    }

    // ==================== 1. APP OPEN AD ====================

    private fun isAppOpenValid(): Boolean {
        if (appOpenAd == null) return false
        val ageMs = System.currentTimeMillis() - appOpenLoadedAtMs
        return ageMs < 4L * 3_600_000L
    }

    fun loadAppOpenAd(context: Context) {
        val appContext = context.applicationContext
        if (isAppOpenLoading || isAppOpenValid()) return
        isAppOpenLoading = true
        val startMs = System.currentTimeMillis()
        updateSlot(AdFormat.APP_OPEN, status = AdLoadStatus.LOADING, clearError = true)

        runOnMain {
            AppOpenAd.load(
                appContext,
                AdMobTestConfig.TEST_APP_OPEN_UNIT_ID,
                AdRequest.Builder().build(),
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        isAppOpenLoading = false
                        appOpenAd = ad
                        appOpenLoadedAtMs = System.currentTimeMillis()
                        val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                        updateSlot(
                            format = AdFormat.APP_OPEN,
                            status = AdLoadStatus.READY,
                            latencyMs = latency,
                            incrementLoads = true,
                            clearError = true,
                            eventMessage = "App Open test ad preloaded (${latency}ms)"
                        )
                    }

                    override fun onAdFailedToLoad(err: LoadAdError) {
                        isAppOpenLoading = false
                        appOpenAd = null
                        updateSlot(
                            format = AdFormat.APP_OPEN,
                            status = AdLoadStatus.FAILED,
                            lastError = err.message,
                            eventMessage = "App Open load failed (${err.code}): ${err.message}",
                            isErrorEvent = true
                        )
                    }
                }
            )
        }
    }

    fun showAppOpenAdIfReady(
        activity: Activity,
        markColdStart: Boolean = false,
        onComplete: () -> Unit = {}
    ) {
        if (markColdStart) {
            if (hasAttemptedColdStartAppOpen) return
            hasAttemptedColdStartAppOpen = true
        }
        val ad = appOpenAd
        if (ad == null || !isAppOpenValid() || isShowingFullScreenAd || activity.isFinishing || activity.isDestroyed) {
            loadAppOpenAd(activity.applicationContext)
            onComplete()
            return
        }

        isShowingFullScreenAd = true
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                updateSlot(AdFormat.APP_OPEN, status = AdLoadStatus.SHOWING, eventMessage = "App Open test ad showing")
            }

            override fun onAdImpression() {
                updateSlot(AdFormat.APP_OPEN, incrementImpressions = true, eventMessage = "App Open impression recorded")
            }

            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd = false
                appOpenAd = null
                loadAppOpenAd(activity.applicationContext)
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd = false
                appOpenAd = null
                updateSlot(
                    format = AdFormat.APP_OPEN,
                    status = AdLoadStatus.FAILED,
                    lastError = adError.message,
                    eventMessage = "App Open show failed: ${adError.message}",
                    isErrorEvent = true
                )
                loadAppOpenAd(activity.applicationContext)
                onComplete()
            }
        }
        ad.show(activity)
    }

    // ==================== 2. INTERSTITIAL AD ====================

    fun loadInterstitialAd(context: Context) {
        val appContext = context.applicationContext
        if (isInterstitialLoading || interstitialAd != null) return
        isInterstitialLoading = true
        val startMs = System.currentTimeMillis()
        updateSlot(AdFormat.INTERSTITIAL, status = AdLoadStatus.LOADING, clearError = true)

        runOnMain {
            InterstitialAd.load(
                appContext,
                AdMobTestConfig.TEST_INTERSTITIAL_UNIT_ID,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        isInterstitialLoading = false
                        interstitialAd = ad
                        interstitialRetryCount = 0
                        val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                        updateSlot(
                            format = AdFormat.INTERSTITIAL,
                            status = AdLoadStatus.READY,
                            latencyMs = latency,
                            incrementLoads = true,
                            clearError = true,
                            eventMessage = "Interstitial test ad preloaded (${latency}ms)"
                        )
                    }

                    override fun onAdFailedToLoad(err: LoadAdError) {
                        isInterstitialLoading = false
                        interstitialAd = null
                        updateSlot(
                            format = AdFormat.INTERSTITIAL,
                            status = AdLoadStatus.FAILED,
                            lastError = err.message,
                            eventMessage = "Interstitial load failed (${err.code}): ${err.message}",
                            isErrorEvent = true
                        )
                        if (interstitialRetryCount < 3) {
                            interstitialRetryCount++
                            mainHandler.postDelayed({ loadInterstitialAd(appContext) }, 10_000L * interstitialRetryCount)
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
        val ad = interstitialAd
        if (ad == null || isShowingFullScreenAd || activity.isFinishing || activity.isDestroyed) {
            loadInterstitialAd(activity.applicationContext)
            onNotReady("Interstitial test ad is preloading right now. Try again in a moment.")
            return
        }

        isShowingFullScreenAd = true
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                updateSlot(AdFormat.INTERSTITIAL, status = AdLoadStatus.SHOWING, eventMessage = "Interstitial test ad opened")
            }

            override fun onAdImpression() {
                updateSlot(AdFormat.INTERSTITIAL, incrementImpressions = true, eventMessage = "Interstitial impression recorded")
            }

            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd = false
                interstitialAd = null
                loadInterstitialAd(activity.applicationContext)
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd = false
                interstitialAd = null
                updateSlot(
                    format = AdFormat.INTERSTITIAL,
                    status = AdLoadStatus.FAILED,
                    lastError = adError.message,
                    eventMessage = "Interstitial show failed: ${adError.message}",
                    isErrorEvent = true
                )
                loadInterstitialAd(activity.applicationContext)
                onNotReady(adError.message)
            }
        }
        ad.show(activity)
    }

    // ==================== 3. REWARDED VIDEO AD ====================

    fun loadRewardedAd(context: Context) {
        val appContext = context.applicationContext
        if (isRewardedLoading || rewardedAd != null) return
        isRewardedLoading = true
        val startMs = System.currentTimeMillis()
        updateSlot(AdFormat.REWARDED, status = AdLoadStatus.LOADING, clearError = true)

        runOnMain {
            RewardedAd.load(
                appContext,
                AdMobTestConfig.TEST_REWARDED_UNIT_ID,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        isRewardedLoading = false
                        rewardedAd = ad
                        rewardedRetryCount = 0
                        val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                        updateSlot(
                            format = AdFormat.REWARDED,
                            status = AdLoadStatus.READY,
                            latencyMs = latency,
                            incrementLoads = true,
                            clearError = true,
                            eventMessage = "Rewarded Video test ad preloaded (${latency}ms)"
                        )
                    }

                    override fun onAdFailedToLoad(err: LoadAdError) {
                        isRewardedLoading = false
                        rewardedAd = null
                        updateSlot(
                            format = AdFormat.REWARDED,
                            status = AdLoadStatus.FAILED,
                            lastError = err.message,
                            eventMessage = "Rewarded load failed (${err.code}): ${err.message}",
                            isErrorEvent = true
                        )
                        if (rewardedRetryCount < 3) {
                            rewardedRetryCount++
                            mainHandler.postDelayed({ loadRewardedAd(appContext) }, 8_000L * rewardedRetryCount)
                        }
                    }
                }
            )
        }
    }

    fun showRewardedAd(
        activity: Activity,
        onUserEarnedReward: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        val ad = rewardedAd
        if (ad == null) {
            loadRewardedAd(activity.applicationContext)
            onError("Rewarded Video ad is still loading. Auto-preload started — please tap again in 2 seconds.")
            return
        }
        if (isShowingFullScreenAd || activity.isFinishing || activity.isDestroyed) {
            onError("An ad is already on screen.")
            return
        }

        isShowingFullScreenAd = true
        var rewardGranted = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                updateSlot(AdFormat.REWARDED, status = AdLoadStatus.SHOWING, eventMessage = "Rewarded Video playing")
            }

            override fun onAdImpression() {
                updateSlot(AdFormat.REWARDED, incrementImpressions = true, eventMessage = "Rewarded Video impression verified")
            }

            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd = false
                rewardedAd = null
                loadRewardedAd(activity.applicationContext)
                if (!rewardGranted) {
                    onError("Watch the full Rewarded ad to unlock your extra benefit.")
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd = false
                rewardedAd = null
                updateSlot(
                    format = AdFormat.REWARDED,
                    status = AdLoadStatus.FAILED,
                    lastError = adError.message,
                    eventMessage = "Rewarded show failed: ${adError.message}",
                    isErrorEvent = true
                )
                loadRewardedAd(activity.applicationContext)
                onError(adError.message)
            }
        }
        ad.show(activity) { rewardItem ->
            rewardGranted = true
            updateSlot(
                format = AdFormat.REWARDED,
                eventMessage = "Reward earned (${rewardItem.amount} ${rewardItem.type})"
            )
            onUserEarnedReward()
        }
    }

    // ==================== 4. REWARDED INTERSTITIAL AD ====================

    fun loadRewardedInterstitialAd(context: Context) {
        val appContext = context.applicationContext
        if (isRewardedInterstitialLoading || rewardedInterstitialAd != null) return
        isRewardedInterstitialLoading = true
        val startMs = System.currentTimeMillis()
        updateSlot(AdFormat.REWARDED_INTERSTITIAL, status = AdLoadStatus.LOADING, clearError = true)

        runOnMain {
            RewardedInterstitialAd.load(
                appContext,
                AdMobTestConfig.TEST_REWARDED_INTERSTITIAL_UNIT_ID,
                AdRequest.Builder().build(),
                object : RewardedInterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedInterstitialAd) {
                        isRewardedInterstitialLoading = false
                        rewardedInterstitialAd = ad
                        rewardedInterstitialRetryCount = 0
                        val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                        updateSlot(
                            format = AdFormat.REWARDED_INTERSTITIAL,
                            status = AdLoadStatus.READY,
                            latencyMs = latency,
                            incrementLoads = true,
                            clearError = true,
                            eventMessage = "Rewarded Interstitial preloaded (${latency}ms)"
                        )
                    }

                    override fun onAdFailedToLoad(err: LoadAdError) {
                        isRewardedInterstitialLoading = false
                        rewardedInterstitialAd = null
                        updateSlot(
                            format = AdFormat.REWARDED_INTERSTITIAL,
                            status = AdLoadStatus.FAILED,
                            lastError = err.message,
                            eventMessage = "Rewarded Interstitial load failed (${err.code}): ${err.message}",
                            isErrorEvent = true
                        )
                        if (rewardedInterstitialRetryCount < 3) {
                            rewardedInterstitialRetryCount++
                            mainHandler.postDelayed({ loadRewardedInterstitialAd(appContext) }, 8_000L * rewardedInterstitialRetryCount)
                        }
                    }
                }
            )
        }
    }

    fun showRewardedInterstitialAd(
        activity: Activity,
        onUserEarnedReward: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        val ad = rewardedInterstitialAd
        if (ad == null) {
            loadRewardedInterstitialAd(activity.applicationContext)
            onError("Rewarded Interstitial ad is preloading. Please tap again in 2 seconds.")
            return
        }
        if (isShowingFullScreenAd || activity.isFinishing || activity.isDestroyed) {
            onError("An ad is already on screen.")
            return
        }

        isShowingFullScreenAd = true
        var rewardGranted = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                updateSlot(AdFormat.REWARDED_INTERSTITIAL, status = AdLoadStatus.SHOWING, eventMessage = "Rewarded Interstitial playing")
            }

            override fun onAdImpression() {
                updateSlot(AdFormat.REWARDED_INTERSTITIAL, incrementImpressions = true, eventMessage = "Rewarded Interstitial impression verified")
            }

            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd = false
                rewardedInterstitialAd = null
                loadRewardedInterstitialAd(activity.applicationContext)
                if (!rewardGranted) {
                    onError("Complete the Rewarded Interstitial to claim your Mega Boost.")
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd = false
                rewardedInterstitialAd = null
                updateSlot(
                    format = AdFormat.REWARDED_INTERSTITIAL,
                    status = AdLoadStatus.FAILED,
                    lastError = adError.message,
                    eventMessage = "Rewarded Interstitial show failed: ${adError.message}",
                    isErrorEvent = true
                )
                loadRewardedInterstitialAd(activity.applicationContext)
                onError(adError.message)
            }
        }
        ad.show(activity) { rewardItem ->
            rewardGranted = true
            updateSlot(
                format = AdFormat.REWARDED_INTERSTITIAL,
                eventMessage = "Mega reward earned (${rewardItem.amount} ${rewardItem.type})"
            )
            onUserEarnedReward()
        }
    }

    // ==================== 5. NATIVE ADVANCED AD ====================

    fun loadNativeAd(context: Context, forceReload: Boolean = false) {
        val appContext = context.applicationContext
        if (isNativeLoading) return
        if (!forceReload && _nativeAd.value != null) return

        isNativeLoading = true
        val startMs = System.currentTimeMillis()
        updateSlot(AdFormat.NATIVE_ADVANCED, status = AdLoadStatus.LOADING, clearError = true)

        runOnMain {
            val adLoader = AdLoader.Builder(appContext, AdMobTestConfig.TEST_NATIVE_ADVANCED_UNIT_ID)
                .forNativeAd { loadedAd ->
                    isNativeLoading = false
                    val previous = _nativeAd.value
                    _nativeAd.value = loadedAd
                    if (previous != null && previous !== loadedAd) {
                        mainHandler.postDelayed({
                            try {
                                previous.destroy()
                            } catch (e: Exception) {
                                Log.w(TAG, "Safe native ad destroy error", e)
                            }
                        }, 3000L)
                    }
                    val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                    updateSlot(
                        format = AdFormat.NATIVE_ADVANCED,
                        status = AdLoadStatus.READY,
                        latencyMs = latency,
                        incrementLoads = true,
                        clearError = true,
                        eventMessage = "Native Advanced test ad loaded (${latency}ms)"
                    )
                }
                .withAdListener(object : AdListener() {
                    override fun onAdFailedToLoad(err: LoadAdError) {
                        isNativeLoading = false
                        updateSlot(
                            format = AdFormat.NATIVE_ADVANCED,
                            status = AdLoadStatus.FAILED,
                            lastError = err.message,
                            eventMessage = "Native load failed (${err.code}): ${err.message}",
                            isErrorEvent = true
                        )
                    }

                    override fun onAdImpression() {
                        updateSlot(
                            format = AdFormat.NATIVE_ADVANCED,
                            incrementImpressions = true,
                            eventMessage = "Native card live impression recorded"
                        )
                    }

                    override fun onAdClicked() {
                        updateSlot(
                            format = AdFormat.NATIVE_ADVANCED,
                            eventMessage = "Native card CTA clicked"
                        )
                    }
                })
                .withNativeAdOptions(
                    NativeAdOptions.Builder()
                        .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                        .build()
                )
                .build()

            adLoader.loadAd(AdRequest.Builder().build())
        }
    }

    // ==================== 6. BANNER TELEMETRY HOOKS ====================

    fun recordBannerLoadStarted() {
        updateSlot(AdFormat.BANNER, status = AdLoadStatus.LOADING, clearError = true)
    }

    fun recordBannerLoadSuccess(latencyMs: Long) {
        updateSlot(
            format = AdFormat.BANNER,
            status = AdLoadStatus.READY,
            latencyMs = latencyMs.coerceAtLeast(1L),
            incrementLoads = true,
            clearError = true,
            eventMessage = "Adaptive Banner live (${latencyMs}ms)"
        )
    }

    fun recordBannerLoadFailed(error: LoadAdError) {
        updateSlot(
            format = AdFormat.BANNER,
            status = AdLoadStatus.FAILED,
            lastError = error.message,
            eventMessage = "Banner failed (${error.code}): ${error.message}",
            isErrorEvent = true
        )
    }

    fun recordBannerImpression() {
        updateSlot(
            format = AdFormat.BANNER,
            incrementImpressions = true,
            eventMessage = "Adaptive Banner impression recorded"
        )
    }
}
