package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AdminRole
import com.example.model.AppIconCatalog
import com.example.model.IconOrder
import com.example.model.IconOrderStatus
import com.example.model.PendingSensitiveAction
import com.example.ui.components.AnimatedRollingMetricText
import com.example.ui.components.AppIconArtwork
import com.example.ui.components.LiveStatusPulseDot
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantRose
import com.example.ui.theme.AerovantViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Admin Panel → Icon Purchase Requests.
 * Displays complete payment & order details with live icon preview and guarded atomic actions:
 * - Approve Payment & Activate Icon (dispatches instant launcher icon activation event)
 * - Reject Payment (with mandatory reason)
 * - Request More Information
 */
@Composable
fun AdminSectionIconPurchaseRequests(
    adminRole: AdminRole,
    iconOrders: List<IconOrder>,
    onRequestConfirm: (PendingSensitiveAction) -> Unit,
    onApproveAndActivate: (order: IconOrder, verificationNote: String) -> Unit,
    onReject: (order: IconOrder, reason: String) -> Unit,
    onRequestMoreInfo: (order: IconOrder, message: String) -> Unit,
    onSyncCatalog: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var selectedFilter by remember { mutableStateOf("PENDING") }
    var searchQuery by remember { mutableStateOf("") }
    var verificationNote by remember { mutableStateOf("Verified against UPI settlement statement") }
    var rejectionReason by remember { mutableStateOf("UTR could not be matched in bank/UPI records") }
    var moreInfoPrompt by remember { mutableStateOf("Please verify your 12-digit UTR and exact payment time.") }

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US) }

    val filteredOrders = remember(iconOrders, selectedFilter, searchQuery) {
        iconOrders.filter { order ->
            val st = IconOrderStatus.fromId(order.status)
            val matchesFilter = when (selectedFilter) {
                "PENDING" -> st == IconOrderStatus.PENDING_VERIFICATION ||
                    st == IconOrderStatus.PENDING_PAYMENT ||
                    st == IconOrderStatus.MORE_INFORMATION_REQUIRED
                "APPROVED" -> st == IconOrderStatus.APPROVED ||
                    st == IconOrderStatus.ACTIVATION_PENDING ||
                    st == IconOrderStatus.ACTIVE
                "FAILED" -> st == IconOrderStatus.ACTIVATION_FAILED
                "REJECTED" -> st == IconOrderStatus.PAYMENT_REJECTED || st == IconOrderStatus.REFUNDED
                else -> true
            }
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isBlank() ||
                order.orderId.lowercase().contains(q) ||
                order.userName.lowercase().contains(q) ||
                order.userId.lowercase().contains(q) ||
                order.iconName.lowercase().contains(q) ||
                order.transactionReference.lowercase().contains(q)
            matchesFilter && matchesSearch
        }
    }

    val pendingVerifyCount = iconOrders.count {
        IconOrderStatus.fromId(it.status) == IconOrderStatus.PENDING_VERIFICATION
    }
    val activeCount = iconOrders.count {
        IconOrderStatus.fromId(it.status) == IconOrderStatus.ACTIVE
    }
    val failedCount = iconOrders.count {
        IconOrderStatus.fromId(it.status) == IconOrderStatus.ACTIVATION_FAILED
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_icon_purchase_requests_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Summary Card
        Card(
            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Icon Purchase Requests & Instant Activation",
                            color = colorScheme.onSurface,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        Text(
                            "Verify actual UPI settlement before approving. Approval grants idempotent entitlement & triggers automatic Android launcher icon switching.",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatMiniPill("Pending Verify", "$pendingVerifyCount", AerovantAmber, Modifier.weight(1f), showPulse = pendingVerifyCount > 0)
                    StatMiniPill("Active Icons", "$activeCount", AerovantEmerald, Modifier.weight(1f), showPulse = activeCount > 0)
                    StatMiniPill("Failed Retry", "$failedCount", AerovantRose, Modifier.weight(1f), showPulse = false)
                }

                OutlinedButton(
                    onClick = {
                        onRequestConfirm(
                            PendingSensitiveAction(
                                title = "Sync 50-Icon Catalog to Firestore",
                                description = "Publishes all 50 original adaptive launcher icon definitions and alias mappings to Firestore icon_catalog.",
                                confirmLabel = "Sync Catalog",
                                requireFreshReauth = false,
                                onConfirm = onSyncCatalog
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sync 50-Icon Catalog to Firestore", fontSize = 12.sp)
                }
            }
        }

        // Search & Filter Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search by Order ID, User UID, Name, Icon, or UTR") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "PENDING" to "Pending ($pendingVerifyCount)",
                "APPROVED" to "Approved / Active ($activeCount)",
                "FAILED" to "Failed ($failedCount)",
                "REJECTED" to "Rejected",
                "ALL" to "All (${iconOrders.size})"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = selectedFilter == key,
                    onClick = { selectedFilter = key },
                    label = { AnimatedRollingMetricText(text = label, fontSize = 11.sp) }
                )
            }
        }

        // Default Admin Notes Card
        Card(
            colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceVariant.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Verification & Audit Notes", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = colorScheme.onSurface)
                OutlinedTextField(
                    value = verificationNote,
                    onValueChange = { if (it.length <= 200) verificationNote = it },
                    label = { Text("Approval Verification Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rejectionReason,
                    onValueChange = { if (it.length <= 240) rejectionReason = it },
                    label = { Text("Rejection Reason") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = moreInfoPrompt,
                    onValueChange = { if (it.length <= 240) moreInfoPrompt = it },
                    label = { Text("More Info Prompt") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (filteredOrders.isEmpty()) {
            Surface(
                color = colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "No icon purchase orders match the current filter.",
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            filteredOrders.forEach { order ->
                val st = IconOrderStatus.fromId(order.status)
                val iconSpec = AppIconCatalog.findById(order.iconId)
                val orderId = order.orderId.ifBlank { order.id }
                val purchaseDateStr = order.createdAt?.toDate()?.let { dateFormatter.format(it) }
                    ?: order.paymentDateTime.ifBlank { "Pending timestamp" }
                val canReview = adminRole.canApprovePayments() &&
                    (st == IconOrderStatus.PENDING_VERIFICATION || st == IconOrderStatus.MORE_INFORMATION_REQUIRED)

                Card(
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        when (st) {
                            IconOrderStatus.ACTIVE, IconOrderStatus.APPROVED -> AerovantEmerald.copy(alpha = 0.5f)
                            IconOrderStatus.PENDING_VERIFICATION -> AerovantAmber.copy(alpha = 0.6f)
                            IconOrderStatus.PAYMENT_REJECTED, IconOrderStatus.ACTIVATION_FAILED -> AerovantRose.copy(alpha = 0.6f)
                            else -> colorScheme.outline.copy(alpha = 0.35f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_icon_order_card_$orderId")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val statusTint = when (st) {
                            IconOrderStatus.ACTIVE, IconOrderStatus.APPROVED -> AerovantEmerald
                            IconOrderStatus.ACTIVATION_PENDING -> AerovantCyan
                            IconOrderStatus.PENDING_PAYMENT,
                            IconOrderStatus.PENDING_VERIFICATION,
                            IconOrderStatus.MORE_INFORMATION_REQUIRED -> AerovantAmber
                            IconOrderStatus.PAYMENT_REJECTED,
                            IconOrderStatus.ACTIVATION_FAILED -> AerovantRose
                            IconOrderStatus.REFUNDED -> AerovantViolet
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (iconSpec != null) {
                                AppIconArtwork(icon = iconSpec, size = 56.dp)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "Icon #${order.iconNumber}: ${order.iconName}",
                                    color = colorScheme.onSurface,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    "User: ${order.userName.ifBlank { order.userEmail.ifBlank { "Unknown" } }}",
                                    color = colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text("UID: ${order.userId}", color = colorScheme.onSurfaceVariant, fontSize = 10.sp)
                                Text("Order ID: $orderId", color = AerovantCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = AerovantViolet.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        "₹${order.amountInr}",
                                        color = AerovantCyan,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Surface(
                                    color = statusTint.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, statusTint.copy(alpha = 0.45f)),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        if (st.isRealtimeLive()) {
                                            LiveStatusPulseDot(
                                                color = statusTint,
                                                dotSize = 6.dp,
                                                pulseScale = 2.0f,
                                                durationMs = if (st.isPendingRealtime()) 1350 else 1850
                                            )
                                        }
                                        Text(
                                            st.label,
                                            color = statusTint,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // Structured Metadata Grid
                        Surface(
                            color = colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "UTR / Reference: ${order.transactionReference.ifBlank { "Not submitted yet" }}",
                                    color = colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    "Payment Status: ${order.paymentStatus}  •  Approval Status: ${order.approvalStatus}",
                                    color = colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp
                                )
                                Text(
                                    "Order Lifecycle: ${st.id}  •  Date: $purchaseDateStr",
                                    color = colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp
                                )
                                if (order.upiIdUsed.isNotBlank()) {
                                    Text("Merchant UPI: ${order.upiIdUsed}", color = colorScheme.onSurfaceVariant, fontSize = 10.sp)
                                }
                                if (order.notes.isNotBlank()) {
                                    Text("User Note: ${order.notes}", color = colorScheme.onSurfaceVariant, fontSize = 10.sp)
                                }
                                if (order.rejectionReason.isNotBlank()) {
                                    Text("Rejection: ${order.rejectionReason}", color = AerovantRose, fontSize = 11.sp)
                                }
                                if (order.activationError.isNotBlank()) {
                                    Text("Activation Error: ${order.activationError}", color = AerovantRose, fontSize = 11.sp)
                                }
                            }
                        }

                        if (canReview) {
                            Button(
                                onClick = {
                                    onRequestConfirm(
                                        PendingSensitiveAction(
                                            title = "Approve Payment & Activate Icon",
                                            description = "Confirm real UPI transaction ${order.transactionReference} (₹${order.amountInr}) was verified. This grants permanent entitlement for Icon #${order.iconNumber} (${order.iconName}) and triggers instant Android launcher icon activation on the user's device.",
                                            confirmLabel = "Approve & Activate Icon",
                                            requireFreshReauth = true,
                                            onConfirm = { onApproveAndActivate(order, verificationNote) }
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AerovantEmerald),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("admin_approve_icon_btn_$orderId")
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Approve Payment & Activate Icon", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onRequestConfirm(
                                            PendingSensitiveAction(
                                                title = "Reject Icon Payment",
                                                description = "Reject Order $orderId? The icon will remain locked and the rejection reason will be visible to the user.",
                                                confirmLabel = "Reject Payment",
                                                isDestructive = true,
                                                requireFreshReauth = true,
                                                onConfirm = { onReject(order, rejectionReason) }
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("admin_reject_icon_btn_$orderId")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = AerovantRose, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reject Payment", color = AerovantRose, fontSize = 11.sp)
                                }

                                OutlinedButton(
                                    onClick = {
                                        onRequestConfirm(
                                            PendingSensitiveAction(
                                                title = "Request More Information",
                                                description = "Send verification follow-up prompt to ${order.userName.ifBlank { order.userId }} for Order $orderId.",
                                                confirmLabel = "Send Request",
                                                requireFreshReauth = false,
                                                onConfirm = { onRequestMoreInfo(order, moreInfoPrompt) }
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("admin_more_info_icon_btn_$orderId")
                                ) {
                                    Icon(Icons.Rounded.HelpOutline, contentDescription = null, tint = AerovantAmber, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Request Info", color = AerovantAmber, fontSize = 11.sp)
                                }
                            }
                        } else if (st == IconOrderStatus.ACTIVE) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                LiveStatusPulseDot(
                                    color = AerovantEmerald,
                                    dotSize = 6.5.dp,
                                    durationMs = 1850
                                )
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AerovantEmerald, modifier = Modifier.size(16.dp))
                                Text(
                                    "Activated on user's Android launcher • Verified by ${order.approvedBy.take(10)}",
                                    color = AerovantEmerald,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else if (st == IconOrderStatus.ACTIVATION_PENDING || st == IconOrderStatus.APPROVED) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                LiveStatusPulseDot(
                                    color = AerovantCyan,
                                    dotSize = 6.5.dp,
                                    durationMs = 1300
                                )
                                Text(
                                    "Syncing launcher alias activation to user's device...",
                                    color = AerovantCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    showPulse: Boolean = false
) {
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedRollingMetricText(
                text = value,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (showPulse) {
                    LiveStatusPulseDot(
                        color = accent,
                        dotSize = 5.dp,
                        pulseScale = 1.9f,
                        durationMs = 1500
                    )
                }
                Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
            }
        }
    }
}
