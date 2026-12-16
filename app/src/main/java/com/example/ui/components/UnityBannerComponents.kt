package com.example.ui.components

import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ads.AdMobManager
import com.example.ads.AdMobTestConfig
import com.example.ads.UnityAdsConfig
import com.example.ads.UnityAdsManager
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantNavyBorder
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextSecondary
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize

/**
 * Lifecycle-safe Unity Banner Ad Strip (Game ID: 800527232 • BP_Banner_Android)
 * with automatic real-time AdMob Banner fallback whenever Unity returns NO_FILL.
 */
@Composable
fun UnityBannerStrip(
    modifier: Modifier = Modifier,
    placementId: String = UnityAdsConfig.BANNER_PLACEMENT_ID,
    showMetaBadge: Boolean = true,
    onRemoveAdsClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val isInitialized by UnityAdsManager.isInitialized.collectAsState()
    val initError by UnityAdsManager.initializationError.collectAsState()

    var isUnityLoaded by remember { mutableStateOf(false) }
    var isFallbackLoaded by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }

    val isBiddingOnlyPlacement = remember(placementId) {
        UnityAdsConfig.isHeaderBiddingPlacement(placementId)
    }
    val anyBannerLive = isUnityLoaded || isFallbackLoaded
    val shouldUseFallbackBanner = isBiddingOnlyPlacement ||
        (!isUnityLoaded && (loadError != null || initError != null))

    LaunchedEffect(isInitialized, isBiddingOnlyPlacement) {
        if (!isBiddingOnlyPlacement && !isInitialized) {
            UnityAdsManager.initialize(context)
        } else if (!isBiddingOnlyPlacement) {
            loadError = null
        }
    }

    // Background retry every 20s only for non-bidding waterfall placements that receive NO_FILL
    LaunchedEffect(loadError, isInitialized, isBiddingOnlyPlacement) {
        val isBiddingErr = loadError?.contains("Header bidding", ignoreCase = true) == true ||
            loadError?.contains("adMarkup", ignoreCase = true) == true
        if (!isBiddingOnlyPlacement && !isBiddingErr && isInitialized && !isUnityLoaded && loadError != null) {
            kotlinx.coroutines.delay(20_000L)
            loadError = null
            refreshKey++
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("unity_banner_strip"),
        shape = RoundedCornerShape(14.dp),
        color = AerovantNavyCard,
        border = BorderStroke(
            1.dp,
            if (anyBannerLive) AerovantEmerald.copy(alpha = 0.55f) else AerovantNavyBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showMetaBadge) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = when {
                                anyBannerLive -> AerovantEmerald
                                loadError != null || initError != null -> AerovantAmber
                                else -> AerovantCyan
                            },
                            modifier = Modifier.size(7.dp)
                        ) {}

                        Text(
                            text = when {
                                isUnityLoaded -> "UNITY ADS • LIVE"
                                isFallbackLoaded -> "UNITY + ADMOB • LIVE"
                                else -> "UNITY ADS"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (anyBannerLive) AerovantEmerald else AerovantCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp
                        )

                        Text("•", color = AerovantTextMuted, fontSize = 10.sp)

                        Text(
                            text = placementId,
                            style = MaterialTheme.typography.labelSmall,
                            color = AerovantTextMuted,
                            fontSize = 10.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (onRemoveAdsClick != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AerovantAmber.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, AerovantAmber.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .clickable { onRemoveAdsClick() }
                                    .testTag("remove_ads_banner_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WorkspacePremium,
                                        contentDescription = "Remove banner ads",
                                        tint = AerovantAmber,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "Remove Ads",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AerovantAmber,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        } else if (!anyBannerLive) {
                            Text(
                                text = if (isInitialized) "Loading..." else "Connecting...",
                                style = MaterialTheme.typography.labelSmall,
                                color = AerovantTextSecondary,
                                fontSize = 10.sp
                            )
                        }

                        IconButton(
                            onClick = {
                                isUnityLoaded = false
                                isFallbackLoaded = false
                                loadError = null
                                if (!isInitialized) {
                                    UnityAdsManager.initialize(context)
                                }
                                refreshKey++
                            },
                            modifier = Modifier
                                .size(24.dp)
                                .testTag("unity_banner_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh Banner",
                                tint = AerovantCyan,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .background(AerovantNavySurface, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (!anyBannerLive) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = AerovantCyan,
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = when {
                                shouldUseFallbackBanner -> "Loading live fallback banner..."
                                isInitialized -> "Loading real-time Banner Ad..."
                                else -> "Connecting Unity Ads SDK..."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = AerovantTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                // Live AdMob fallback banner when Unity placement returns NO_FILL
                if (shouldUseFallbackBanner) {
                    AndroidView(
                        modifier = Modifier
                            .width(320.dp)
                            .height(50.dp)
                            .testTag("unity_fallback_admob_banner"),
                        factory = { ctx ->
                            val startMs = System.currentTimeMillis()
                            AdMobManager.recordBannerLoadStarted()
                            AdView(ctx).apply {
                                setAdUnitId(AdMobTestConfig.TEST_FIXED_BANNER_UNIT_ID)
                                setAdSize(AdSize.BANNER)
                                adListener = object : AdListener() {
                                    override fun onAdLoaded() {
                                        val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                                        AdMobManager.recordBannerLoadSuccess(elapsed)
                                        mainHandler.post { isFallbackLoaded = true }
                                    }

                                    override fun onAdFailedToLoad(err: LoadAdError) {
                                        AdMobManager.recordBannerLoadFailed(err)
                                        mainHandler.post { isFallbackLoaded = false }
                                    }

                                    override fun onAdImpression() {
                                        AdMobManager.recordBannerImpression()
                                    }
                                }
                                loadAd(AdRequest.Builder().build())
                            }
                        },
                        onRelease = { adView ->
                            try {
                                adView.destroy()
                            } catch (e: Throwable) {
                                Log.w("UnityBannerStrip", "Error destroying fallback banner", e)
                            }
                        }
                    )
                }

                // Primary Unity BannerView integration
                val hostActivity = context.findActivity()
                if (hostActivity != null && isInitialized && !shouldUseFallbackBanner) {
                    androidx.compose.runtime.key(refreshKey) {
                        AndroidView(
                            factory = { ctx ->
                                val startMs = System.currentTimeMillis()
                                UnityAdsManager.recordBannerLoading()
                                FrameLayout(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.WRAP_CONTENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT
                                    )
                                    val bannerView = BannerView(
                                        hostActivity,
                                        placementId,
                                        UnityBannerSize(320, 50)
                                    )
                                    bannerView.listener = object : BannerView.IListener {
                                        override fun onBannerLoaded(bannerAdView: BannerView?) {
                                            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                                            UnityAdsManager.recordBannerLoaded(elapsed)
                                            mainHandler.post {
                                                isUnityLoaded = true
                                                isFallbackLoaded = false
                                                loadError = null
                                            }
                                            Log.d("UnityBannerStrip", "Unity Banner loaded for $placementId")
                                        }

                                        override fun onBannerShown(bannerAdView: BannerView?) {
                                            UnityAdsManager.recordBannerShown()
                                            Log.d("UnityBannerStrip", "Unity Banner shown: $placementId")
                                        }

                                        override fun onBannerFailedToLoad(
                                            bannerAdView: BannerView?,
                                            errorInfo: BannerErrorInfo?
                                        ) {
                                            val errMsg = errorInfo?.errorMessage ?: "Banner load failed"
                                            UnityAdsManager.recordBannerFailed(errMsg)
                                            mainHandler.post {
                                                isUnityLoaded = false
                                                loadError = errMsg
                                            }
                                            Log.w("UnityBannerStrip", "Unity Banner failed ($errMsg); switching to live AdMob banner fallback.")
                                        }

                                        override fun onBannerClick(bannerAdView: BannerView?) {
                                            Log.d("UnityBannerStrip", "Unity Banner clicked: $placementId")
                                        }

                                        override fun onBannerLeftApplication(bannerAdView: BannerView?) {
                                            Log.d("UnityBannerStrip", "Unity Banner left application: $placementId")
                                        }
                                    }
                                    val childParams = FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.WRAP_CONTENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT,
                                        Gravity.CENTER
                                    )
                                    addView(bannerView, childParams)
                                    bannerView.load()
                                }
                            },
                            onRelease = { container ->
                                try {
                                    for (i in 0 until container.childCount) {
                                        val child = container.getChildAt(i)
                                        if (child is BannerView) {
                                            child.listener = null
                                            child.destroy()
                                        }
                                    }
                                    container.removeAllViews()
                                    Log.d("UnityBannerStrip", "Cleaned up Unity BannerView")
                                } catch (e: Throwable) {
                                    Log.w("UnityBannerStrip", "Error destroying Unity BannerView", e)
                                }
                            },
                            modifier = Modifier
                                .width(320.dp)
                                .height(50.dp)
                                .testTag("unity_banner_view")
                        )
                    }
                }
            }
        }
    }
}
