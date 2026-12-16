package com.example.ads

import android.app.Activity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

enum class AdNetworkProvider(val displayName: String) {
    ADMOB_REWARDED("AdMob Rewarded"),
    ADMOB_REWARDED_INTERSTITIAL("AdMob Rewarded Interstitial"),
    UNITY_REWARDED("Unity Rewarded")
}

object RewardedAdCoordinator {
    private const val PREPARE_TIMEOUT_MS = 7_500L

    private val coordinatorScope by lazy {
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    }

    private var activePrepareJob: Job? = null

    private val _isPreparing = MutableStateFlow(false)
    val isPreparing: StateFlow<Boolean> = _isPreparing.asStateFlow()

    private val _preparingMessage = MutableStateFlow("Preparing rewarded video ad...")
    val preparingMessage: StateFlow<String> = _preparingMessage.asStateFlow()

    fun cancelPreparation() {
        activePrepareJob?.cancel()
        activePrepareJob = null
        _isPreparing.value = false
    }

    fun hasAnyRewardedAdReady(): Boolean {
        return AdMobManager.isRewardedReady() ||
            AdMobManager.isRewardedInterstitialReady() ||
            UnityAdsManager.isRewardedAdReady()
    }

    fun pickReadyProvider(
        preferRewardedInterstitial: Boolean,
        preferUnityFirst: Boolean = false
    ): AdNetworkProvider? {
        return when {
            preferUnityFirst -> when {
                UnityAdsManager.isRewardedAdReady() -> AdNetworkProvider.UNITY_REWARDED
                AdMobManager.isRewardedReady() -> AdNetworkProvider.ADMOB_REWARDED
                AdMobManager.isRewardedInterstitialReady() -> AdNetworkProvider.ADMOB_REWARDED_INTERSTITIAL
                else -> null
            }
            preferRewardedInterstitial -> when {
                AdMobManager.isRewardedInterstitialReady() -> AdNetworkProvider.ADMOB_REWARDED_INTERSTITIAL
                UnityAdsManager.isRewardedAdReady() -> AdNetworkProvider.UNITY_REWARDED
                AdMobManager.isRewardedReady() -> AdNetworkProvider.ADMOB_REWARDED
                else -> null
            }
            else -> when {
                AdMobManager.isRewardedReady() -> AdNetworkProvider.ADMOB_REWARDED
                UnityAdsManager.isRewardedAdReady() -> AdNetworkProvider.UNITY_REWARDED
                AdMobManager.isRewardedInterstitialReady() -> AdNetworkProvider.ADMOB_REWARDED_INTERSTITIAL
                else -> null
            }
        }
    }

    fun launchRewardedAd(
        activity: Activity,
        preferRewardedInterstitial: Boolean = false,
        preferUnityFirst: Boolean = false,
        onUserEarnedReward: (AdNetworkProvider) -> Unit,
        onError: (String) -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            onError("Screen is unavailable to display the rewarded ad.")
            return
        }

        val immediate = pickReadyProvider(
            preferRewardedInterstitial = preferRewardedInterstitial,
            preferUnityFirst = preferUnityFirst
        )
        if (immediate != null) {
            showProvider(
                activity = activity,
                provider = immediate,
                onUserEarnedReward = onUserEarnedReward,
                onError = onError
            )
            return
        }

        // No provider ready yet — start preloading both AdMob and Unity and wait briefly for fill
        activePrepareJob?.cancel()
        _isPreparing.value = true
        _preparingMessage.value = if (preferUnityFirst) {
            "Connecting Unity & AdMob rewarded ad..."
        } else {
            "Loading rewarded video ad for your free AI credits..."
        }

        AdMobManager.initializeAndPreloadAll(activity)
        AdMobManager.loadRewardedAd(activity)
        AdMobManager.loadRewardedInterstitialAd(activity)
        UnityAdsManager.initialize(activity)
        UnityAdsManager.loadRewardedAd(forceReload = true)

        activePrepareJob = coordinatorScope.launch {
            val readyProvider = withTimeoutOrNull(PREPARE_TIMEOUT_MS) {
                combine(
                    AdMobManager.inventoryState,
                    UnityAdsManager.inventoryState
                ) { _, _ ->
                    pickReadyProvider(
                        preferRewardedInterstitial = preferRewardedInterstitial,
                        preferUnityFirst = preferUnityFirst
                    )
                }.firstOrNull { it != null }
            }

            _isPreparing.value = false
            activePrepareJob = null

            if (activity.isFinishing || activity.isDestroyed) return@launch

            if (readyProvider != null) {
                showProvider(
                    activity = activity,
                    provider = readyProvider,
                    onUserEarnedReward = onUserEarnedReward,
                    onError = onError
                )
            } else {
                onError("Rewarded ad is still loading or unavailable on this network. Please try again in a few seconds.")
            }
        }
    }

    private fun showProvider(
        activity: Activity,
        provider: AdNetworkProvider,
        onUserEarnedReward: (AdNetworkProvider) -> Unit,
        onError: (String) -> Unit
    ) {
        when (provider) {
            AdNetworkProvider.ADMOB_REWARDED -> {
                AdMobManager.showRewardedAd(
                    activity = activity,
                    onUserEarnedReward = { onUserEarnedReward(AdNetworkProvider.ADMOB_REWARDED) },
                    onError = { err ->
                        if (UnityAdsManager.isRewardedAdReady()) {
                            UnityAdsManager.showRewardedAd(
                                activity = activity,
                                onUserEarnedReward = { onUserEarnedReward(AdNetworkProvider.UNITY_REWARDED) },
                                onError = onError
                            )
                        } else {
                            onError(err)
                        }
                    }
                )
            }

            AdNetworkProvider.ADMOB_REWARDED_INTERSTITIAL -> {
                AdMobManager.showRewardedInterstitialAd(
                    activity = activity,
                    onUserEarnedReward = { onUserEarnedReward(AdNetworkProvider.ADMOB_REWARDED_INTERSTITIAL) },
                    onError = { err ->
                        if (UnityAdsManager.isRewardedAdReady()) {
                            UnityAdsManager.showRewardedAd(
                                activity = activity,
                                onUserEarnedReward = { onUserEarnedReward(AdNetworkProvider.UNITY_REWARDED) },
                                onError = onError
                            )
                        } else if (AdMobManager.isRewardedReady()) {
                            AdMobManager.showRewardedAd(
                                activity = activity,
                                onUserEarnedReward = { onUserEarnedReward(AdNetworkProvider.ADMOB_REWARDED) },
                                onError = onError
                            )
                        } else {
                            onError(err)
                        }
                    }
                )
            }

            AdNetworkProvider.UNITY_REWARDED -> {
                UnityAdsManager.showRewardedAd(
                    activity = activity,
                    onUserEarnedReward = { onUserEarnedReward(AdNetworkProvider.UNITY_REWARDED) },
                    onNotReadyOrFallback = { _ ->
                        when {
                            AdMobManager.isRewardedReady() -> AdMobManager.showRewardedAd(
                                activity = activity,
                                onUserEarnedReward = { onUserEarnedReward(AdNetworkProvider.ADMOB_REWARDED) },
                                onError = onError
                            )
                            AdMobManager.isRewardedInterstitialReady() -> AdMobManager.showRewardedInterstitialAd(
                                activity = activity,
                                onUserEarnedReward = { onUserEarnedReward(AdNetworkProvider.ADMOB_REWARDED_INTERSTITIAL) },
                                onError = onError
                            )
                            else -> onError("Unity & AdMob rewarded ads are reloading. Please try again.")
                        }
                    },
                    onError = onError
                )
            }
        }
    }
}
