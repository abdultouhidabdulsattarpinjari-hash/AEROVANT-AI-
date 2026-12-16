package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SupportAgent
import com.example.model.AppIconCatalog
import com.example.model.AppIconCategory
import com.example.model.CustomIconRequest
import com.example.model.CustomImportEntitlement
import com.example.model.CustomImportedEmblem
import com.example.model.IconEmblemShape
import com.example.model.IconEntitlement
import com.example.model.IconOrder
import com.example.model.IconOrderStatus
import com.example.model.IconStoreServiceType
import com.example.model.OwnerEntitlementPolicy
import com.example.model.PaymentProductType
import com.example.model.PaymentRequest
import com.example.model.PremiumAppIcon
import com.example.model.UserWallet
import com.example.ui.components.AnimatedRollingMetricText
import com.example.ui.components.AppIconArtwork
import com.example.ui.components.CustomImportStudio
import com.example.ui.components.LiveStatusPulseDot
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantDeepNavy
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary
import com.example.ui.theme.AerovantViolet

/**
 * 50-Icon App Icon Store + Real Android Launcher Icon Switcher + Custom Icon Studio + Purchase History.
 * Exact INR Pricing:
 * - Icon 1: ₹9 | Icon 2: ₹19 | Icon 3: ₹29 | Icon 4: ₹39 | Icon 5: ₹49 | Icons 6–50: ₹50 each
 * - Custom App Icon Design: ₹100
 * - Custom Import Service: ₹1,000 (explicit manual-service disclosure)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconStoreScreen(
    wallet: UserWallet?,
    hasOwnerMasterAccess: Boolean,
    isGuestMode: Boolean,
    userPaymentRequests: List<PaymentRequest>,
    userIconOrders: List<IconOrder> = emptyList(),
    userIconEntitlements: List<IconEntitlement> = emptyList(),
    activeLauncherIconId: String = "icon_01",
    iconActivationBanner: String? = null,
    onDismissActivationBanner: () -> Unit = {},
    onBuyIcon: (PremiumAppIcon) -> Unit,
    onApplyIcon: (String) -> Unit,
    onRetryActivation: (IconOrder) -> Unit = {},
    onContactSupport: (String) -> Unit = {},
    onRequestCustomService: (IconStoreServiceType, CustomIconRequest) -> Unit,
    onSignInFromGuest: () -> Unit,
    onBack: () -> Unit,
    isCustomImportUnlocked: Boolean = false,
    customImportEntitlement: CustomImportEntitlement? = null,
    customImportedEmblems: List<CustomImportedEmblem> = emptyList(),
    activeCustomEmblem: CustomImportedEmblem? = null,
    onSaveCustomEmblem: (CustomImportedEmblem) -> Unit = {},
    onDeleteCustomEmblem: (String) -> Unit = {},
    onApplyCustomEmblem: (CustomImportedEmblem) -> Unit = {},
    onRestorePreviousIcon: () -> Unit = {}
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf<AppIconCategory?>(null) }
    var lightAdaptivePreview by remember { mutableStateOf(false) }
    val activeIconId = activeLauncherIconId.ifBlank { wallet?.selectedIconId ?: "icon_01" }
    var previewIcon by remember {
        mutableStateOf(
            AppIconCatalog.findById(activeIconId) ?: AppIconCatalog.allIcons.first()
        )
    }

    val activeEntitlementIconIds = remember(userIconEntitlements) {
        userIconEntitlements
            .filter { it.status.equals("ACTIVE", ignoreCase = true) }
            .map { it.iconId.lowercase() }
            .toSet()
    }
    val latestOrderByIconId = remember(userIconOrders) {
        userIconOrders.groupBy { it.iconId.lowercase() }.mapValues { it.value.first() }
    }
    val customServicePurchases = remember(userPaymentRequests) {
        userPaymentRequests.filter {
            it.productType == PaymentProductType.APP_ICON.id ||
                it.productType == PaymentProductType.CUSTOM_ICON.id ||
                it.productType == PaymentProductType.CUSTOM_IMPORT.id
        }
    }
    val totalHistoryCount = userIconOrders.size + customServicePurchases.size

    Scaffold(
        containerColor = AerovantDeepNavy,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        AnimatedRollingMetricText(
                            text = "App Icon Store (50 Icons)",
                            color = AerovantTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            if (hasOwnerMasterAccess) "Owner Master • All 50+ Icons Unlocked"
                            else "Original 4K Adaptive Emblems • ₹9 to ₹50",
                            color = AerovantCyan,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("icon_store_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AerovantTextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AerovantNavyCard)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = AerovantNavyCard,
                contentColor = AerovantCyan
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { AnimatedRollingMetricText(text = "50 Icons", fontSize = 12.sp) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Custom Studio", fontSize = 12.sp) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { AnimatedRollingMetricText(text = "History ($totalHistoryCount)", fontSize = 12.sp) })
            }

            if (!iconActivationBanner.isNullOrBlank()) {
                Surface(
                    color = Color(0xFF064E3B),
                    border = BorderStroke(1.dp, Color(0xFF34D399)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("icon_activation_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(20.dp))
                        Text(iconActivationBanner, color = Color.White, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = onDismissActivationBanner, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss activation notice", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    val filteredIcons = remember(selectedCategory) {
                        if (selectedCategory == null) AppIconCatalog.allIcons
                        else AppIconCatalog.allIcons.filter { it.category == selectedCategory }
                    }
                    val isPreviewOwned = previewIcon.id == "icon_01" ||
                        OwnerEntitlementPolicy.isIconUnlocked(previewIcon.id, wallet, hasOwnerMasterAccess) ||
                        activeEntitlementIconIds.contains(previewIcon.id.lowercase())
                    val isPreviewApplied = activeIconId.equals(previewIcon.id, ignoreCase = true)
                    val previewOrder = latestOrderByIconId[previewIcon.id.lowercase()]
                    val previewOrderStatus = previewOrder?.let { IconOrderStatus.fromId(it.status) }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("icon_store_grid"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (activeCustomEmblem != null) {
                            item {
                                Surface(
                                    color = AerovantEmerald.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth().testTag("active_custom_emblem_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("Active Custom Emblem: ${activeCustomEmblem.name}", color = AerovantEmerald, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            Text("Applied to your in-app studio & launcher shortcut", color = AerovantTextMuted, fontSize = 10.sp)
                                        }
                                        OutlinedButton(
                                            onClick = onRestorePreviousIcon,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.height(32.dp).testTag("restore_icon_btn")
                                        ) {
                                            Text("Restore Catalog Icon", fontSize = 10.sp, color = AerovantCyan)
                                        }
                                    }
                                }
                            }
                        }

                        // Selected Icon Adaptive Preview Card
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, AerovantElectricBlue.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        AppIconArtwork(
                                            icon = previewIcon,
                                            lightAdaptiveFrame = lightAdaptivePreview,
                                            size = 82.dp
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                "Icon #${previewIcon.number} • ${previewIcon.name}",
                                                color = AerovantTextPrimary,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 16.sp
                                            )
                                            Text(previewIcon.subtitle, color = AerovantTextMuted, fontSize = 12.sp)
                                            Text(
                                                "${previewIcon.resolutionLabel} • Price: ₹${previewIcon.priceInr}",
                                                color = AerovantCyan,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (previewOrderStatus != null) {
                                                val previewColor = iconOrderStatusColor(previewOrderStatus)
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    if (previewOrderStatus.isRealtimeLive()) {
                                                        LiveStatusPulseDot(
                                                            color = previewColor,
                                                            dotSize = 6.dp,
                                                            durationMs = if (previewOrderStatus.isPendingRealtime()) 1400 else 1850
                                                        )
                                                    }
                                                    Text(
                                                        "Order ${previewOrder.orderId}: ${previewOrderStatus.label}",
                                                        color = previewColor,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Light Adaptive Frame Preview", color = AerovantTextMuted, fontSize = 12.sp)
                                        Switch(
                                            checked = lightAdaptivePreview,
                                            onCheckedChange = { lightAdaptivePreview = it }
                                        )
                                    }

                                    Text(
                                        "Real Android Launcher Icon: All 50 icons are packaged as native adaptive launcher aliases. Once an Admin verifies your payment, your Android home screen & app drawer icon switches automatically with zero data loss.",
                                        color = AerovantTextMuted,
                                        fontSize = 10.sp
                                    )

                                    if (previewOrder != null && previewOrderStatus == IconOrderStatus.ACTIVATION_FAILED) {
                                        Surface(
                                            color = Color(0xFF7F1D1D).copy(alpha = 0.35f),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, Color(0xFFF87171))
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    "Activation failed: ${previewOrder.activationError.ifBlank { "Launcher temporarily rejected the icon switch." }} Your entitlement is preserved and you will NOT be charged again.",
                                                    color = Color(0xFFFECACA),
                                                    fontSize = 11.sp
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(
                                                        onClick = { onRetryActivation(previewOrder) },
                                                        colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("retry_icon_activation_btn")
                                                    ) {
                                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("Retry Activation", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            onContactSupport("Icon Activation Failed for Order ${previewOrder.orderId} (${previewOrder.iconName})")
                                                        }
                                                    ) {
                                                        Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Support", fontSize = 11.sp)
                                                    }
                                                }
                                            }
                                        }
                                    } else if (isPreviewOwned && !isGuestMode) {
                                        Button(
                                            onClick = { onApplyIcon(previewIcon.id) },
                                            enabled = !isPreviewApplied || activeCustomEmblem != null,
                                            colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(46.dp)
                                                .testTag("apply_icon_button")
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                if (isPreviewApplied && activeCustomEmblem == null) "Active Android Launcher Icon ✓"
                                                else "Switch Android Launcher Icon",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (activeCustomEmblem != null) {
                                            OutlinedButton(
                                                onClick = onRestorePreviousIcon,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(42.dp)
                                                    .testTag("restore_previous_icon_btn")
                                            ) {
                                                Icon(Icons.Default.Refresh, contentDescription = null, tint = AerovantCyan, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Restore Previous Launcher Icon", fontSize = 12.sp, color = AerovantCyan, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    } else if (previewOrderStatus == IconOrderStatus.PENDING_VERIFICATION ||
                                        previewOrderStatus == IconOrderStatus.ACTIVATION_PENDING
                                    ) {
                                        OutlinedButton(
                                            onClick = { selectedTab = 2 },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(46.dp)
                                                .testTag("icon_order_pending_btn")
                                        ) {
                                            LiveStatusPulseDot(
                                                color = iconOrderStatusColor(previewOrderStatus),
                                                dotSize = 7.dp,
                                                durationMs = 1400
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                "${previewOrderStatus.label} • View Order ${previewOrder.orderId}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                if (isGuestMode) onSignInFromGuest() else onBuyIcon(previewIcon)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = AerovantViolet),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(46.dp)
                                                .testTag("buy_icon_button")
                                        ) {
                                            Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                if (isGuestMode) "Sign In to Buy Icon (₹${previewIcon.priceInr})"
                                                else "Purchase Icon #${previewIcon.number} • ₹${previewIcon.priceInr} (UPI Verification)",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Category Filter Chips
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null },
                                    label = { AnimatedRollingMetricText(text = "All 50", fontSize = 11.sp) }
                                )
                                AppIconCategory.entries.forEach { cat ->
                                    val catCount = remember(cat) { AppIconCatalog.allIcons.count { it.category == cat } }
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                        label = { AnimatedRollingMetricText(text = "${cat.displayName} ($catCount)", fontSize = 11.sp) }
                                    )
                                }
                            }
                        }

                        // 2-Column 50 Icons Grid
                        val rows = filteredIcons.chunked(2)
                        items(rows.size) { idx ->
                            val pair = rows[idx]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { icon ->
                                    val owned = icon.id == "icon_01" ||
                                        OwnerEntitlementPolicy.isIconUnlocked(icon.id, wallet, hasOwnerMasterAccess) ||
                                        activeEntitlementIconIds.contains(icon.id.lowercase())
                                    val active = activeIconId.equals(icon.id, ignoreCase = true)
                                    val orderStatus = latestOrderByIconId[icon.id.lowercase()]?.let { IconOrderStatus.fromId(it.status) }
                                    IconCatalogTile(
                                        icon = icon,
                                        isSelected = previewIcon.id == icon.id,
                                        isOwned = owned,
                                        isActive = active,
                                        orderStatus = orderStatus,
                                        lightAdaptivePreview = lightAdaptivePreview,
                                        onClick = { previewIcon = icon },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                1 -> {
                    var studioSubTab by remember { mutableIntStateOf(0) }
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = studioSubTab == 0,
                                onClick = { studioSubTab = 0 },
                                label = {
                                    Text(
                                        if (hasOwnerMasterAccess || isCustomImportUnlocked) "Custom Import Studio (Unlocked ✓)"
                                        else "Custom Import Studio (₹1,000)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            )
                            FilterChip(
                                selected = studioSubTab == 1,
                                onClick = { studioSubTab = 1 },
                                label = { Text("Design Brief Concept (₹100)", fontSize = 11.sp) }
                            )
                        }
                        if (studioSubTab == 0) {
                            CustomImportStudio(
                                wallet = wallet,
                                hasOwnerMasterAccess = hasOwnerMasterAccess,
                                isGuestMode = isGuestMode,
                                userPaymentRequests = userPaymentRequests,
                                customImportEntitlement = customImportEntitlement,
                                customImportedEmblems = customImportedEmblems,
                                onSaveCustomEmblem = onSaveCustomEmblem,
                                onDeleteCustomEmblem = onDeleteCustomEmblem,
                                onApplyCustomEmblem = onApplyCustomEmblem,
                                onRequestUnlockService = { svc ->
                                    onRequestCustomService(
                                        svc,
                                        CustomIconRequest(
                                            serviceType = svc.id,
                                            conceptName = "Custom Import Service",
                                            notes = "Unlock request for Custom Import Studio."
                                        )
                                    )
                                },
                                onSignInFromGuest = onSignInFromGuest,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            CustomIconStudioTab(
                                isGuestMode = isGuestMode,
                                hasOwnerMasterAccess = hasOwnerMasterAccess,
                                onRequestCustomService = onRequestCustomService,
                                onSignInFromGuest = onSignInFromGuest
                            )
                        }
                    }
                }

                2 -> IconPurchaseHistoryTab(
                    iconOrders = userIconOrders,
                    activeIconId = activeIconId,
                    customPurchases = customServicePurchases,
                    onApplyIcon = onApplyIcon,
                    onRetryActivation = onRetryActivation,
                    onContactSupport = onContactSupport
                )
            }
        }
    }
}

private fun iconOrderStatusColor(status: IconOrderStatus): Color = when (status) {
    IconOrderStatus.ACTIVE, IconOrderStatus.APPROVED -> Color(0xFF34D399)
    IconOrderStatus.ACTIVATION_PENDING -> AerovantCyan
    IconOrderStatus.PENDING_PAYMENT, IconOrderStatus.PENDING_VERIFICATION, IconOrderStatus.MORE_INFORMATION_REQUIRED -> Color(0xFFFBBF24)
    IconOrderStatus.PAYMENT_REJECTED, IconOrderStatus.ACTIVATION_FAILED -> Color(0xFFF87171)
    IconOrderStatus.REFUNDED -> Color(0xFFA78BFA)
}

@Composable
private fun IconCatalogTile(
    icon: PremiumAppIcon,
    isSelected: Boolean,
    isOwned: Boolean,
    isActive: Boolean,
    orderStatus: IconOrderStatus?,
    lightAdaptivePreview: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeText = when {
        isActive -> "ACTIVE"
        orderStatus == IconOrderStatus.ACTIVATION_FAILED -> "RETRY"
        orderStatus == IconOrderStatus.PENDING_VERIFICATION -> "PENDING"
        orderStatus == IconOrderStatus.ACTIVATION_PENDING -> "SYNCING"
        isOwned -> "OWNED"
        else -> "₹${icon.priceInr}"
    }
    val badgeTint = when {
        isActive -> AerovantCyan
        orderStatus == IconOrderStatus.ACTIVATION_FAILED -> Color(0xFFF87171)
        orderStatus == IconOrderStatus.PENDING_VERIFICATION || orderStatus == IconOrderStatus.ACTIVATION_PENDING -> Color(0xFFFBBF24)
        isOwned -> Color(0xFF34D399)
        else -> Color(0xFFE879F9)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (isSelected || isActive) 2.dp else 1.dp,
            color = when {
                isActive -> AerovantCyan
                isSelected -> AerovantElectricBlue
                else -> AerovantNavySurface
            }
        ),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("icon_tile_${icon.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("#${icon.number}", color = AerovantTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Surface(
                    color = badgeTint.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val hasLivePulse = isActive ||
                            orderStatus?.isPendingRealtime() == true ||
                            orderStatus == IconOrderStatus.ACTIVE
                        if (hasLivePulse) {
                            LiveStatusPulseDot(
                                color = badgeTint,
                                dotSize = 5.5.dp,
                                pulseScale = 2.0f,
                                durationMs = if (isActive) 1850 else 1350
                            )
                        } else {
                            Icon(
                                if (isOwned) Icons.Default.Verified else Icons.Default.Lock,
                                contentDescription = null,
                                tint = badgeTint,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            badgeText,
                            color = if (isOwned || isActive) badgeTint else Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            AppIconArtwork(
                icon = icon,
                lightAdaptiveFrame = lightAdaptivePreview,
                size = 64.dp
            )

            Text(
                text = icon.name,
                color = AerovantTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = icon.subtitle,
                color = AerovantTextMuted,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CustomIconStudioTab(
    isGuestMode: Boolean,
    hasOwnerMasterAccess: Boolean,
    onRequestCustomService: (IconStoreServiceType, CustomIconRequest) -> Unit,
    onSignInFromGuest: () -> Unit
) {
    var conceptName by remember { mutableStateOf("My Custom Emblem") }
    var selectedShape by remember { mutableStateOf(IconEmblemShape.APEX_A) }
    var primaryHex by remember { mutableLongStateOf(0xFF38BDF8) }
    var accentHex by remember { mutableLongStateOf(0xFFF472B6) }
    var bgHex by remember { mutableLongStateOf(0xFF0A1024) }
    var notes by remember { mutableStateOf("") }
    var pickedArtworkUri by remember { mutableStateOf("") }
    var ownershipConfirmed by remember { mutableStateOf(false) }

    // Google Play Policy compliant zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedArtworkUri = uri.toString()
        }
    }

    val swatches = listOf(0xFF38BDF8, 0xFF8B5CF6, 0xFFFACC15, 0xFF10B981, 0xFFF43F5E, 0xFFFF9933, 0xFFFFFFFF)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("custom_icon_studio_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Custom Icon Studio Concept Preview", color = AerovantTextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    AppIconArtwork(
                        emblem = selectedShape,
                        bgStart = Color(bgHex),
                        bgEnd = Color(primaryHex).copy(alpha = 0.55f),
                        foregroundPrimary = Color(primaryHex),
                        foregroundAccent = Color(accentHex),
                        size = 92.dp
                    )
                    OutlinedTextField(
                        value = conceptName,
                        onValueChange = { if (it.length <= 60) conceptName = it },
                        label = { Text("Concept Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconEmblemShape.entries.forEach { sh ->
                            FilterChip(
                                selected = selectedShape == sh,
                                onClick = { selectedShape = sh },
                                label = { Text(sh.name.replace('_', ' '), fontSize = 10.sp) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Primary:", color = AerovantTextMuted, fontSize = 11.sp)
                        swatches.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(if (primaryHex == hex) 2.5.dp else 1.dp, Color.White, CircleShape)
                                    .clickable { primaryHex = hex }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Accent:", color = AerovantTextMuted, fontSize = 11.sp)
                        swatches.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(if (accentHex == hex) 2.5.dp else 1.dp, Color.White, CircleShape)
                                    .clickable { accentHex = hex }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (pickedArtworkUri.isBlank()) "Attach Owner-Licensed Reference Art (Photo Picker)"
                            else "Reference Image Selected ✓",
                            fontSize = 12.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = ownershipConfirmed, onCheckedChange = { ownershipConfirmed = it })
                        Text(
                            "I confirm my concept & uploaded artwork are 100% original or properly licensed with zero copyrighted logos/characters.",
                            color = AerovantTextMuted,
                            fontSize = 11.sp
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { if (it.length <= 400) notes = it },
                        label = { Text("Design / Integration Notes (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Service 1: Custom App Icon Design (₹100)
        item {
            val svc = IconStoreServiceType.CUSTOM_ICON_DESIGN
            CustomIconServiceCard(
                service = svc,
                hasOwnerMasterAccess = hasOwnerMasterAccess,
                enabled = ownershipConfirmed || isGuestMode,
                buttonLabel = when {
                    isGuestMode -> "Sign In to Request (₹${svc.priceInr})"
                    hasOwnerMasterAccess -> "Owner Master: Submit Free Concept Brief"
                    else -> "Request Custom Icon Design • ₹${svc.priceInr} (UPI)"
                },
                onAction = {
                    if (isGuestMode) {
                        onSignInFromGuest()
                    } else {
                        onRequestCustomService(
                            svc,
                            CustomIconRequest(
                                serviceType = svc.id,
                                conceptName = conceptName,
                                shapeId = selectedShape.id,
                                primaryColorHex = primaryHex,
                                accentColorHex = accentHex,
                                backgroundColorHex = bgHex,
                                userArtworkUri = pickedArtworkUri,
                                ownershipConfirmed = ownershipConfirmed,
                                notes = notes
                            )
                        )
                    }
                }
            )
        }

        // Service 2: Custom Import Service (₹1,000) with explicit manual-service disclaimer
        item {
            val svc = IconStoreServiceType.CUSTOM_IMPORT_SERVICE
            CustomIconServiceCard(
                service = svc,
                hasOwnerMasterAccess = hasOwnerMasterAccess,
                enabled = ownershipConfirmed || isGuestMode,
                buttonLabel = when {
                    isGuestMode -> "Sign In to Request (₹${svc.priceInr})"
                    hasOwnerMasterAccess -> "Owner Master: Submit Custom Import Brief"
                    else -> "Request Custom Import Service • ₹${svc.priceInr} (UPI)"
                },
                onAction = {
                    if (isGuestMode) {
                        onSignInFromGuest()
                    } else {
                        onRequestCustomService(
                            svc,
                            CustomIconRequest(
                                serviceType = svc.id,
                                conceptName = conceptName,
                                shapeId = selectedShape.id,
                                primaryColorHex = primaryHex,
                                accentColorHex = accentHex,
                                backgroundColorHex = bgHex,
                                userArtworkUri = pickedArtworkUri,
                                ownershipConfirmed = ownershipConfirmed,
                                notes = notes
                            )
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun CustomIconServiceCard(
    service: IconStoreServiceType,
    hasOwnerMasterAccess: Boolean,
    enabled: Boolean,
    buttonLabel: String,
    onAction: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, AerovantElectricBlue.copy(alpha = 0.4f))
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (service == IconStoreServiceType.CUSTOM_ICON_DESIGN) Icons.Default.Brush else Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = AerovantCyan
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(service.title, color = AerovantTextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Text(
                    if (hasOwnerMasterAccess) "OWNER FREE" else "₹${service.priceInr}",
                    color = AerovantCyan,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }
            Text(service.summary, color = AerovantTextPrimary, fontSize = 12.sp)
            Text(service.scopeDisclaimer, color = Color(0xFFFBBF24), fontSize = 11.sp)
            Button(
                onClick = onAction,
                enabled = enabled,
                colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text(buttonLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun IconPurchaseHistoryTab(
    iconOrders: List<IconOrder>,
    activeIconId: String,
    customPurchases: List<PaymentRequest>,
    onApplyIcon: (String) -> Unit,
    onRetryActivation: (IconOrder) -> Unit,
    onContactSupport: (String) -> Unit
) {
    if (iconOrders.isEmpty() && customPurchases.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.History, contentDescription = null, tint = AerovantTextMuted, modifier = Modifier.size(36.dp))
                Text("No App Icon purchase requests yet.", color = AerovantTextMuted, fontSize = 13.sp)
            }
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.testTag("icon_purchase_history_list")
    ) {
        items(iconOrders, key = { "order_${it.orderId.ifBlank { it.id }}" }) { order ->
            val st = IconOrderStatus.fromId(order.status)
            val iconSpec = AppIconCatalog.findById(order.iconId)
            val isCurrentlyActive = activeIconId.equals(order.iconId, ignoreCase = true)
            Card(
                colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, iconOrderStatusColor(st).copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (iconSpec != null) {
                            AppIconArtwork(icon = iconSpec, size = 46.dp)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "Icon #${order.iconNumber}: ${order.iconName}",
                                color = AerovantTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                "Order: ${order.orderId.ifBlank { order.id }} • ₹${order.amountInr}",
                                color = AerovantTextMuted,
                                fontSize = 11.sp
                            )
                            if (order.transactionReference.isNotBlank()) {
                                Text("UTR: ${order.transactionReference}", color = AerovantCyan, fontSize = 10.sp)
                            }
                        }
                        val statusColor = iconOrderStatusColor(st)
                        val isLiveOrder = st.isRealtimeLive() || isCurrentlyActive
                        Surface(
                            color = statusColor.copy(alpha = 0.2f),
                            border = if (isLiveOrder) BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)) else null,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                if (isLiveOrder) {
                                    LiveStatusPulseDot(
                                        color = statusColor,
                                        dotSize = 6.dp,
                                        pulseScale = 2.1f,
                                        durationMs = if (st.isPendingRealtime()) 1350 else 1850
                                    )
                                }
                                Text(
                                    st.id,
                                    color = statusColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (st.isRealtimeLive() || isCurrentlyActive) {
                            LiveStatusPulseDot(
                                color = iconOrderStatusColor(st),
                                dotSize = 5.dp,
                                pulseScale = 2.0f,
                                durationMs = if (st.isPendingRealtime()) 1400 else 1900
                            )
                        }
                        Text(
                            "Payment: ${order.paymentStatus} • Approval: ${order.approvalStatus}",
                            color = AerovantTextMuted,
                            fontSize = 10.sp
                        )
                    }

                    if (order.rejectionReason.isNotBlank()) {
                        Text("Rejection Reason: ${order.rejectionReason}", color = Color(0xFFF87171), fontSize = 11.sp)
                    }
                    if (order.moreInfoMessage.isNotBlank()) {
                        Text("Admin Request: ${order.moreInfoMessage}", color = Color(0xFFFBBF24), fontSize = 11.sp)
                    }
                    if (order.activationError.isNotBlank()) {
                        Text("Activation Error: ${order.activationError}", color = Color(0xFFF87171), fontSize = 11.sp)
                    }

                    if (st == IconOrderStatus.ACTIVATION_FAILED) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onRetryActivation(order) },
                                colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Retry Activation (Free)", fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    onContactSupport("Retry launcher activation needed for Order ${order.orderId} (${order.iconName})")
                                }
                            ) {
                                Text("Support", fontSize = 11.sp)
                            }
                        }
                    } else if (st == IconOrderStatus.ACTIVE || st == IconOrderStatus.APPROVED || st == IconOrderStatus.ACTIVATION_PENDING) {
                        Button(
                            onClick = { onApplyIcon(order.iconId) },
                            enabled = !isCurrentlyActive,
                            colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (isCurrentlyActive) "Active Android Launcher Icon ✓" else "Apply Launcher Icon Now",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        items(customPurchases, key = { "legacy_${it.id}" }) { req ->
            val reqStatusUpper = req.status.uppercase()
            val reqIsLive = reqStatusUpper.contains("PENDING") ||
                reqStatusUpper == "APPROVED" ||
                reqStatusUpper == "ACTIVE"
            val reqColor = when {
                reqStatusUpper == "APPROVED" || reqStatusUpper == "ACTIVE" -> Color(0xFF34D399)
                reqStatusUpper.contains("PENDING") -> Color(0xFFFBBF24)
                reqStatusUpper.contains("REJECT") || reqStatusUpper.contains("FAIL") -> Color(0xFFF87171)
                else -> AerovantCyan
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                shape = RoundedCornerShape(14.dp),
                border = if (reqIsLive) BorderStroke(1.dp, reqColor.copy(alpha = 0.4f)) else null
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(req.productName, color = AerovantTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (reqIsLive) {
                                LiveStatusPulseDot(
                                    color = reqColor,
                                    dotSize = 6.dp,
                                    pulseScale = 2.0f
                                )
                            }
                            Text("₹${req.amountInr} • ${req.status}", color = reqColor, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                    Text("Order: ${req.orderId} • UTR: ${req.utr}", color = AerovantTextMuted, fontSize = 11.sp)
                    if (req.rejectionReason.isNotBlank()) {
                        Text("Note: ${req.rejectionReason}", color = Color(0xFFF87171), fontSize = 11.sp)
                    }
                    if (req.receiptNumber.isNotBlank()) {
                        Text("Receipt: ${req.receiptNumber}", color = Color(0xFF34D399), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
