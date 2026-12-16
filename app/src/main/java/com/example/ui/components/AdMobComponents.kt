package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button as AndroidButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ads.AdFormat
import com.example.ads.AdLoadStatus
import com.example.ads.AdMobManager
import com.example.ads.AdMobTestConfig
import com.example.ads.UnityAdsConfig
import com.example.ads.UnityAdsManager
import com.example.ads.UnityPlacementFormat
import com.example.model.AdBenefitPolicy
import com.example.model.AdWatchBenefit
import com.example.model.StreakRewardPolicy
import com.example.model.UserWallet
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantDeepNavy
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantNavyBorder
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantRose
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary
import com.example.ui.theme.AerovantTextSecondary
import com.example.ui.theme.AerovantViolet
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView

fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

@Composable
fun AdMobBannerStrip(
    modifier: Modifier = Modifier,
    adUnitId: String = AdMobTestConfig.TEST_ADAPTIVE_BANNER_UNIT_ID,
    label: String = "LIVE TEST BANNER"
) {
    val context = LocalContext.current
    val inventory by AdMobManager.inventoryState.collectAsState()
    val bannerSlot = inventory.slots[AdFormat.BANNER]

    androidx.compose.runtime.LaunchedEffect(Unit) {
        AdMobManager.initializeAndPreloadAll(context)
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val adWidthDp = maxWidth.value.toInt().coerceIn(300, 720)

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = AerovantNavyCard,
            border = BorderStroke(1.dp, AerovantNavyBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (bannerSlot?.status == AdLoadStatus.READY) AerovantEmerald else AerovantAmber
                                )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = AerovantTextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = when (bannerSlot?.status) {
                            AdLoadStatus.READY -> "Live • ${bannerSlot.lastLatencyMs}ms"
                            AdLoadStatus.FAILED -> "Retrying"
                            else -> "Preloading..."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (bannerSlot?.status == AdLoadStatus.READY) AerovantEmerald else AerovantCyan,
                        fontSize = 10.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                AndroidView(
                    modifier = Modifier.fillMaxWidth(),
                    factory = { ctx ->
                        val targetSize = if (adUnitId == AdMobTestConfig.TEST_FIXED_BANNER_UNIT_ID) {
                            AdSize.BANNER
                        } else {
                            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, adWidthDp)
                        }
                        val startTime = System.currentTimeMillis()
                        AdView(ctx).apply {
                            setAdUnitId(adUnitId)
                            setAdSize(targetSize)
                            adListener = object : AdListener() {
                                override fun onAdLoaded() {
                                    val elapsed = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
                                    AdMobManager.recordBannerLoadSuccess(elapsed)
                                }

                                override fun onAdFailedToLoad(err: LoadAdError) {
                                    AdMobManager.recordBannerLoadFailed(err)
                                }

                                override fun onAdImpression() {
                                    AdMobManager.recordBannerImpression()
                                }
                            }
                            AdMobManager.recordBannerLoadStarted()
                            loadAd(AdRequest.Builder().build())
                        }
                    },
                    onRelease = { adView ->
                        try {
                            adView.destroy()
                        } catch (e: Exception) {
                            Log.w("AdMobBannerStrip", "Safe adView destroy error", e)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun AdMobNativeAdCard(
    modifier: Modifier = Modifier,
    onOpenAdHub: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val nativeAd by AdMobManager.nativeAd.collectAsState()
    val inventory by AdMobManager.inventoryState.collectAsState()
    val nativeSlot = inventory.slots[AdFormat.NATIVE_ADVANCED]

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(listOf(AerovantNavyBorder, AerovantCyan.copy(alpha = 0.4f)))
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = AerovantAmber.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "AD • NATIVE TEST",
                            style = MaterialTheme.typography.labelSmall,
                            color = AerovantAmber,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (nativeAd != null) "Loaded (${nativeSlot?.lastLatencyMs ?: 0}ms)" else "Loading Native...",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (nativeAd != null) AerovantEmerald else AerovantTextMuted,
                        fontSize = 10.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onOpenAdHub != null) {
                        Text(
                            text = "Extra Benefits →",
                            style = MaterialTheme.typography.labelSmall,
                            color = AerovantCyan,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable { onOpenAdHub() }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = { AdMobManager.loadNativeAd(context, forceReload = true) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reload native ad",
                            tint = AerovantCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val loadedAd = nativeAd
            if (loadedAd == null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = AerovantNavySurface
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = nativeSlot?.lastError?.let { "Retrying Native Advanced unit..." }
                                ?: "Preloading AdMob Native Advanced test asset...",
                            style = MaterialTheme.typography.bodySmall,
                            color = AerovantTextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        OutlinedButton(
                            onClick = { AdMobManager.loadNativeAd(context, forceReload = true) },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Load", color = AerovantCyan, fontSize = 11.sp)
                        }
                    }
                }
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxWidth(),
                    factory = { ctx -> buildProgrammaticNativeAdView(ctx) },
                    update = { adView ->
                        if (adView.tag !== loadedAd) {
                            bindNativeAdToView(adView, loadedAd)
                            adView.tag = loadedAd
                        }
                    }
                )
            }
        }
    }
}

private fun dpToPx(context: Context, dp: Float): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, context.resources.displayMetrics).toInt()

private fun buildProgrammaticNativeAdView(context: Context): NativeAdView {
    val root = NativeAdView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    val container = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        background = GradientDrawable().apply {
            setColor(AndroidColor.parseColor("#111B33"))
            cornerRadius = dpToPx(context, 12f).toFloat()
        }
        val pad = dpToPx(context, 12f)
        setPadding(pad, pad, pad, pad)
    }

    val headerRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    val iconView = ImageView(context).apply {
        val sz = dpToPx(context, 42f)
        layoutParams = LinearLayout.LayoutParams(sz, sz).apply {
            marginEnd = dpToPx(context, 10f)
        }
        scaleType = ImageView.ScaleType.CENTER_CROP
    }

    val titleColumn = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }

    val headlineView = TextView(context).apply {
        setTextColor(AndroidColor.parseColor("#F4F7FB"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        setTypeface(null, Typeface.BOLD)
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
    }

    val metaView = TextView(context).apply {
        setTextColor(AndroidColor.parseColor("#8CA0C4"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }

    titleColumn.addView(headlineView)
    titleColumn.addView(metaView)

    val ctaButton = AndroidButton(context).apply {
        isAllCaps = false
        setTextColor(AndroidColor.parseColor("#04101C"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        setTypeface(null, Typeface.BOLD)
        background = GradientDrawable().apply {
            setColor(AndroidColor.parseColor("#00E5FF"))
            cornerRadius = dpToPx(context, 10f).toFloat()
        }
        val hPad = dpToPx(context, 12f)
        val vPad = dpToPx(context, 6f)
        setPadding(hPad, vPad, hPad, vPad)
        minHeight = dpToPx(context, 34f)
        minimumHeight = dpToPx(context, 34f)
    }

    headerRow.addView(iconView)
    headerRow.addView(titleColumn)
    headerRow.addView(ctaButton)

    val bodyView = TextView(context).apply {
        setTextColor(AndroidColor.parseColor("#B8C7E0"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dpToPx(context, 8f)
        }
    }

    val mediaView = MediaView(context).apply {
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dpToPx(context, 130f)
        ).apply {
            topMargin = dpToPx(context, 8f)
        }
    }

    container.addView(headerRow)
    container.addView(bodyView)
    container.addView(mediaView)
    root.addView(container)

    root.iconView = iconView
    root.headlineView = headlineView
    root.advertiserView = metaView
    root.callToActionView = ctaButton
    root.bodyView = bodyView
    root.mediaView = mediaView

    return root
}

private fun bindNativeAdToView(adView: NativeAdView, ad: NativeAd) {
    (adView.headlineView as? TextView)?.text = ad.headline ?: "Google AdMob Test Ad"

    val metaView = adView.advertiserView as? TextView
    val ratingText = ad.starRating?.let { "★ ${"%.1f".format(it)}" }
    val advertiserText = ad.advertiser ?: ad.store ?: "Sponsored Test Unit"
    if (metaView != null) {
        metaView.text = listOfNotNull(advertiserText, ratingText).joinToString(" • ")
        metaView.visibility = View.VISIBLE
    }

    val bodyView = adView.bodyView as? TextView
    if (bodyView != null) {
        if (ad.body.isNullOrBlank()) {
            bodyView.visibility = View.GONE
        } else {
            bodyView.text = ad.body
            bodyView.visibility = View.VISIBLE
        }
    }

    val iconView = adView.iconView as? ImageView
    val iconDrawable = ad.icon?.drawable
    if (iconView != null) {
        if (iconDrawable != null) {
            iconView.setImageDrawable(iconDrawable)
            iconView.visibility = View.VISIBLE
        } else {
            iconView.visibility = View.GONE
        }
    }

    val ctaView = adView.callToActionView as? AndroidButton
    if (ctaView != null) {
        if (ad.callToAction.isNullOrBlank()) {
            ctaView.visibility = View.GONE
        } else {
            ctaView.text = ad.callToAction
            ctaView.visibility = View.VISIBLE
        }
    }

    val mediaView = adView.mediaView
    if (mediaView != null) {
        val mediaContent = ad.mediaContent
        if (mediaContent != null && mediaContent.aspectRatio > 0f) {
            mediaView.mediaContent = mediaContent
            mediaView.visibility = View.VISIBLE
        } else {
            mediaView.visibility = View.GONE
        }
    }

    adView.setNativeAd(ad)
}

@Composable
fun AdMobRealtimeHubDialog(
    userWallet: UserWallet?,
    onLaunchRewardedBenefit: (AdWatchBenefit) -> Unit,
    onLaunchUnityRewarded: ((AdWatchBenefit) -> Unit)? = null,
    onLaunchUnityInterstitial: (() -> Unit)? = null,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val inventory by AdMobManager.inventoryState.collectAsState()
    val unityInventory by UnityAdsManager.inventoryState.collectAsState()
    var unityTestModeChecked by remember { mutableStateOf(UnityAdsManager.isTestModeSaved(context)) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        AdMobManager.initializeAndPreloadAll(context)
        UnityAdsManager.initialize(context)
    }

    val totalReadyCount = inventory.readyCount + unityInventory.readyCount
    val totalSlotsCount = inventory.totalSlotsCount + unityInventory.totalSlotsCount
    val combinedPercent = if (totalSlotsCount == 0) 0 else ((totalReadyCount * 100) / totalSlotsCount).coerceIn(0, 100)
    val totalCombinedImpressions = inventory.totalImpressions + unityInventory.totalImpressions

    val adsWatchedToday = AdBenefitPolicy.effectiveAdsWatchedToday(
        adsWatchedToday = userWallet?.adsWatchedToday ?: 0L,
        lastAdDate = userWallet?.lastAdDate.orEmpty(),
        todayDate = StreakRewardPolicy.todayDateString()
    )
    val watermarkPasses = userWallet?.watermarkFreePasses ?: 0L
    val freeToolPasses = userWallet?.freeToolPasses ?: 0L

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = AerovantDeepNavy,
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(listOf(AerovantCyan, AerovantViolet))
            )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AerovantNavyCard)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LiveTv,
                                contentDescription = null,
                                tint = AerovantCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "All Ads Live Suite (Unity + AdMob)",
                                style = MaterialTheme.typography.titleMedium,
                                color = AerovantTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Unity (${UnityAdsConfig.GAME_ID}) & ${inventory.adapterSummary}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (inventory.sdkInitialized || unityInventory.sdkInitialized) AerovantEmerald else AerovantAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                AdMobManager.preloadAll(context)
                                UnityAdsManager.initialize(context)
                                UnityAdsManager.preloadAll(forceReload = true)
                                onShowToast("Preloading all Unity & AdMob formats in real time...")
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Preload all ads",
                                tint = AerovantCyan
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("admob_hub_close")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close AdMob Hub",
                                tint = AerovantTextPrimary
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Live Preload & Passes Summary Card
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                            border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "REAL-TIME AD READINESS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AerovantCyan,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = AerovantEmerald.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "$totalReadyCount/$totalSlotsCount Ready • $totalCombinedImpressions Impr.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AerovantEmerald,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                LinearProgressIndicator(
                                    progress = { combinedPercent / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = AerovantEmerald,
                                    trackColor = AerovantNavySurface
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Extra Benefits Wallet Inventory Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AdPassMetricPill(
                                        label = "Credits",
                                        value = if (userWallet?.isOwner == true) "∞" else "${userWallet?.creditsBalance ?: 50}",
                                        accent = AerovantAmber,
                                        modifier = Modifier.weight(1f)
                                    )
                                    AdPassMetricPill(
                                        label = "Free Tool Passes",
                                        value = "$freeToolPasses",
                                        accent = AerovantCyan,
                                        modifier = Modifier.weight(1f)
                                    )
                                    AdPassMetricPill(
                                        label = "HD Clean Passes",
                                        value = "$watermarkPasses",
                                        accent = AerovantViolet,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Daily Ad Milestone Strip
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = AerovantNavySurface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Daily Ad Watch Milestones ($adsWatchedToday/${AdBenefitPolicy.DAILY_AD_LIMIT})",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = AerovantTextPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Auto-Bonus",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AerovantAmber
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "3rd Ad: +50 Cr  •  5th Ad: +100 Cr & +1 Free Pass  •  10th Ad: +200 Cr & +2 Passes",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AerovantTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Extra Benefits Watch Section (Rewarded + Rewarded Interstitial)
                    item {
                        Text(
                            text = "WATCH ADS FOR EXTRA BENEFITS",
                            style = MaterialTheme.typography.labelSmall,
                            color = AerovantTextMuted,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    items(AdWatchBenefit.entries) { benefit ->
                        val targetFormat = if (benefit.usesRewardedInterstitial) {
                            AdFormat.REWARDED_INTERSTITIAL
                        } else {
                            AdFormat.REWARDED
                        }
                        val slot = inventory.slots[targetFormat]
                        val unityRewardedReady = unityInventory.slots[UnityPlacementFormat.REWARDED]?.status == AdLoadStatus.READY
                        val isReady = (slot?.status == AdLoadStatus.READY) || unityRewardedReady
                        val statusText = when {
                            slot?.status == AdLoadStatus.READY -> slot.status.label
                            unityRewardedReady -> "Unity Ready"
                            else -> slot?.status?.label ?: "Queued"
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ad_benefit_${benefit.id}"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                            border = BorderStroke(
                                1.dp,
                                if (isReady) AerovantEmerald.copy(alpha = 0.45f) else AerovantNavyBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.linearGradient(
                                                if (benefit.usesRewardedInterstitial) {
                                                    listOf(AerovantViolet, AerovantElectricBlue)
                                                } else {
                                                    listOf(AerovantEmerald, AerovantCyan)
                                                }
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (benefit.usesRewardedInterstitial) Icons.Default.Stars else Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = benefit.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = AerovantTextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = AerovantAmber.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = benefit.badgeText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AerovantAmber,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = benefit.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AerovantTextSecondary,
                                        fontSize = 11.sp
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${benefit.adFormatLabel} • $statusText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isReady) AerovantEmerald else AerovantCyan,
                                        fontSize = 10.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Button(
                                    onClick = { onLaunchRewardedBenefit(benefit) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isReady) AerovantEmerald else AerovantElectricBlue
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isReady) "Watch" else "Watch Ad",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // 2b. Unity Ads Placements (Game ID: 800527232)
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                            border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("unity_ads_suite_card")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "UNITY ADS PLACEMENTS (${UnityAdsConfig.GAME_ID})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AerovantCyan,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp
                                        )
                                        Text(
                                            text = unityInventory.statusSummary,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (unityInventory.sdkInitialized) AerovantEmerald else AerovantAmber,
                                            fontSize = 10.sp
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Test Mode",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AerovantTextSecondary,
                                            fontSize = 10.sp
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Switch(
                                            checked = unityTestModeChecked,
                                            onCheckedChange = { enabled ->
                                                unityTestModeChecked = enabled
                                                val appliedNow = UnityAdsManager.setTestModePreference(context, enabled)
                                                onShowToast(
                                                    if (appliedNow) {
                                                        "Unity Test Mode ${if (enabled) "enabled" else "disabled"}!"
                                                    } else {
                                                        "Unity Test Mode saved (${if (enabled) "ON" else "OFF"}) — restart app to switch SDK mode."
                                                    }
                                                )
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = AerovantEmerald
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                UnityPlacementFormat.entries.forEach { format ->
                                    val slot = unityInventory.slots[format]
                                    val status = slot?.status ?: AdLoadStatus.IDLE
                                    val statusColor = when (status) {
                                        AdLoadStatus.READY -> AerovantEmerald
                                        AdLoadStatus.SHOWING -> AerovantCyan
                                        AdLoadStatus.LOADING -> AerovantAmber
                                        AdLoadStatus.FAILED -> AerovantAmber
                                        AdLoadStatus.IDLE -> AerovantTextMuted
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = AerovantNavySurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = format.displayName,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = AerovantTextPrimary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Surface(
                                                        shape = RoundedCornerShape(5.dp),
                                                        color = statusColor.copy(alpha = 0.16f)
                                                    ) {
                                                        Text(
                                                            text = if (status == AdLoadStatus.FAILED) "No-Fill / Fallback" else status.label,
                                                            color = statusColor,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "${format.placementId} • ${slot?.lastLatencyMs ?: 0}ms • ${slot?.impressions ?: 0} impr.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AerovantTextMuted,
                                                    fontSize = 10.sp
                                                )
                                            }

                                            when (format) {
                                                UnityPlacementFormat.REWARDED -> {
                                                    Button(
                                                        onClick = {
                                                            if (onLaunchUnityRewarded != null) {
                                                                onLaunchUnityRewarded(AdWatchBenefit.MEGA_CREDITS)
                                                            } else {
                                                                onLaunchRewardedBenefit(AdWatchBenefit.MEGA_CREDITS)
                                                            }
                                                        },
                                                        shape = RoundedCornerShape(8.dp),
                                                        colors = ButtonDefaults.buttonColors(containerColor = AerovantEmerald),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                        modifier = Modifier.height(32.dp)
                                                    ) {
                                                        Text("Watch +25 Cr", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                UnityPlacementFormat.INTERSTITIAL -> {
                                                    OutlinedButton(
                                                        onClick = {
                                                            if (onLaunchUnityInterstitial != null) {
                                                                onLaunchUnityInterstitial()
                                                            } else if (activity != null) {
                                                                UnityAdsManager.showInterstitialAd(
                                                                    activity = activity,
                                                                    onComplete = { onShowToast("Unity Interstitial completed!") },
                                                                    onNotReady = { msg -> onShowToast(msg) }
                                                                )
                                                            }
                                                        },
                                                        shape = RoundedCornerShape(8.dp),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                        modifier = Modifier.height(32.dp)
                                                    ) {
                                                        Text("Show", color = AerovantCyan, fontSize = 11.sp)
                                                    }
                                                }
                                                UnityPlacementFormat.BANNER -> {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = "Unity Banner integrated",
                                                        tint = if (status == AdLoadStatus.READY) AerovantEmerald else AerovantCyan,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. All 6 Official AdMob Test Formats Matrix
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "ALL 6 ADMOB TEST FORMATS (LIVE STATUS)",
                            style = MaterialTheme.typography.labelSmall,
                            color = AerovantTextMuted,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    items(AdMobTestConfig.allSlots) { descriptor ->
                        val slot = inventory.slots[descriptor.format]
                        val status = slot?.status ?: AdLoadStatus.IDLE
                        val statusColor = when (status) {
                            AdLoadStatus.READY -> AerovantEmerald
                            AdLoadStatus.SHOWING -> AerovantCyan
                            AdLoadStatus.LOADING -> AerovantAmber
                            AdLoadStatus.FAILED -> AerovantRose
                            AdLoadStatus.IDLE -> AerovantTextMuted
                        }

                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                            border = BorderStroke(1.dp, AerovantNavyBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = descriptor.format.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = AerovantTextPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = statusColor.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = status.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = statusColor,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${descriptor.testUnitId} • ${slot?.lastLatencyMs ?: 0}ms • ${slot?.impressions ?: 0} impr.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AerovantTextMuted,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                when (descriptor.format) {
                                    AdFormat.APP_OPEN -> {
                                        OutlinedButton(
                                            onClick = {
                                                if (activity != null) {
                                                    AdMobManager.showAppOpenAdIfReady(activity) {
                                                        onShowToast("App Open test ad cycle completed.")
                                                    }
                                                } else {
                                                    AdMobManager.loadAppOpenAd(context)
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text("Show", color = AerovantCyan, fontSize = 11.sp)
                                        }
                                    }
                                    AdFormat.INTERSTITIAL -> {
                                        OutlinedButton(
                                            onClick = {
                                                if (activity != null) {
                                                    AdMobManager.showInterstitialAd(
                                                        activity = activity,
                                                        onComplete = { onShowToast("Interstitial test ad completed & reloaded!") },
                                                        onNotReady = { msg -> onShowToast(msg) }
                                                    )
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Default.Fullscreen, contentDescription = null, tint = AerovantCyan, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Show", color = AerovantCyan, fontSize = 11.sp)
                                        }
                                    }
                                    AdFormat.REWARDED -> {
                                        OutlinedButton(
                                            onClick = { onLaunchRewardedBenefit(AdWatchBenefit.CREDITS_PACK) },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text("Watch", color = AerovantEmerald, fontSize = 11.sp)
                                        }
                                    }
                                    AdFormat.REWARDED_INTERSTITIAL -> {
                                        OutlinedButton(
                                            onClick = { onLaunchRewardedBenefit(AdWatchBenefit.MEGA_CREDITS) },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text("Watch", color = AerovantViolet, fontSize = 11.sp)
                                        }
                                    }
                                    AdFormat.NATIVE_ADVANCED -> {
                                        OutlinedButton(
                                            onClick = { AdMobManager.loadNativeAd(context, forceReload = true) },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text("Reload", color = AerovantCyan, fontSize = 11.sp)
                                        }
                                    }
                                    AdFormat.BANNER -> {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Live embedded banner",
                                            tint = AerovantEmerald,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Live Embedded Fixed/Adaptive Banner & Native Preview
                    item {
                        AdMobBannerStrip(
                            adUnitId = AdMobTestConfig.TEST_FIXED_BANNER_UNIT_ID,
                            label = "LIVE FIXED 320x50 TEST BANNER"
                        )
                    }

                    item {
                        AdMobNativeAdCard()
                    }

                    // 5. Real-Time Ad Telemetry Log (Unity + AdMob)
                    if (inventory.recentEvents.isNotEmpty() || unityInventory.recentEvents.isNotEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                                border = BorderStroke(1.dp, AerovantNavyBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "REAL-TIME AD TELEMETRY FEED (UNITY + ADMOB)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AerovantCyan,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    unityInventory.recentEvents.take(5).forEach { ev ->
                                        Text(
                                            text = "[${ev.timestamp}] ${ev.format.displayName}: ${ev.message}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (ev.isError) AerovantAmber else AerovantEmerald,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        )
                                    }
                                    inventory.recentEvents.take(6).forEach { ev ->
                                        Text(
                                            text = "[${ev.timestamp}] ${ev.format.displayName}: ${ev.message}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (ev.isError) AerovantAmber else AerovantTextSecondary,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdPassMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = AerovantNavySurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = AerovantTextMuted,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
