package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.model.AccountApprovalStatus
import com.example.model.AccountDeletionRequest
import com.example.model.AdminRole
import com.example.model.AuditLogEntry
import com.example.model.ComingSoonCatalog
import com.example.model.PaymentConfig
import com.example.model.PaymentProductType
import com.example.model.PaymentRequest
import com.example.model.PaymentRequestStatus
import com.example.model.PlatformAdminConfig
import com.example.model.ReferenceImageLibrary
import com.example.model.SupportTicket
import com.example.model.ToolLifecycleStatus
import com.example.model.UserWallet
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantNavyBorder
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary
import com.example.ui.theme.AerovantViolet

/**
 * Payment Verification & Merchant UPI Config Panel for authorized Admins & Owner Master.
 * Supports: Search/Filter, Approve (atomic UTR check), Reject (mandatory reason),
 * Request More Info, Mark Refunded, and live UPI ID configuration.
 */
@Composable
fun AdminPaymentsPanel(
    adminRole: AdminRole,
    paymentRequests: List<PaymentRequest>,
    paymentConfig: PaymentConfig,
    onApprove: (PaymentRequest) -> Unit,
    onReject: (PaymentRequest, String) -> Unit,
    onRequestMoreInfo: (PaymentRequest, String) -> Unit,
    onRefund: (PaymentRequest, String) -> Unit,
    onSavePaymentConfig: (PaymentConfig) -> Unit,
    onReconcileCustomImportEntitlements: () -> Unit = {}
) {
    var statusFilter by remember { mutableStateOf<String?>(PaymentRequestStatus.PENDING.id) }
    var productFilter by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var reasonDraft by remember { mutableStateOf("") }

    // Merchant UPI Configuration editor state
    var upiIdInput by remember(paymentConfig.upiId) { mutableStateOf(paymentConfig.upiId) }
    var merchantNameInput by remember(paymentConfig.merchantDisplayName) { mutableStateOf(paymentConfig.merchantDisplayName) }
    var singleThemePriceInput by remember(paymentConfig.individualThemePriceInr) { mutableStateOf(paymentConfig.individualThemePriceInr.toString()) }
    var manualUpiEnabled by remember(paymentConfig.manualUpiEnabled) { mutableStateOf(paymentConfig.manualUpiEnabled) }

    val filtered = remember(paymentRequests, statusFilter, productFilter, searchQuery) {
        paymentRequests.filter { req ->
            val matchStatus = statusFilter == null || req.status.equals(statusFilter, ignoreCase = true)
            val matchProduct = productFilter == null || req.productType.equals(productFilter, ignoreCase = true)
            val q = searchQuery.trim()
            val matchQ = q.isBlank() ||
                req.utr.contains(q, ignoreCase = true) ||
                req.orderId.contains(q, ignoreCase = true) ||
                req.userId.contains(q, ignoreCase = true) ||
                req.userEmail.contains(q, ignoreCase = true) ||
                req.productName.contains(q, ignoreCase = true)
            matchStatus && matchProduct && matchQ
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Admin-Configurable UPI Payment Settings (NEVER hardcoded in APK)
        Card(
            colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MERCHANT UPI CONFIGURATION", color = AerovantCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                OutlinedTextField(
                    value = upiIdInput,
                    onValueChange = { upiIdInput = it },
                    label = { Text("Admin UPI ID (e.g. aerovant@upi)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_upi_id_input")
                )
                OutlinedTextField(
                    value = merchantNameInput,
                    onValueChange = { merchantNameInput = it },
                    label = { Text("Merchant Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = singleThemePriceInput,
                    onValueChange = { singleThemePriceInput = it.filter(Char::isDigit).take(4) },
                    label = { Text("Single Theme Price (INR)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Manual UPI Verification Enabled", color = AerovantTextPrimary, fontSize = 12.sp)
                    Switch(checked = manualUpiEnabled, onCheckedChange = { manualUpiEnabled = it })
                }
                Button(
                    onClick = {
                        onSavePaymentConfig(
                            paymentConfig.copy(
                                upiId = upiIdInput.trim(),
                                merchantDisplayName = merchantNameInput.trim(),
                                individualThemePriceInr = singleThemePriceInput.toIntOrNull()?.coerceIn(9, 999) ?: 29,
                                manualUpiEnabled = manualUpiEnabled
                            )
                        )
                    },
                    enabled = adminRole.canApprovePayments(),
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_save_upi_config_btn")
                ) {
                    Text("Save UPI Payment Settings", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (adminRole.canApprovePayments()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("CUSTOMER ENTITLEMENT RECONCILIATION", color = AerovantEmerald, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(
                        "Scan past approved 'custom_import' payment requests in Firestore and ensure corresponding wallet access flags and user entitlement documents are active without double-charging.",
                        color = AerovantTextMuted,
                        fontSize = 11.sp
                    )
                    Button(
                        onClick = onReconcileCustomImportEntitlements,
                        colors = ButtonDefaults.buttonColors(containerColor = AerovantEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_reconcile_entitlements_btn")
                    ) {
                        Text("Reconcile Custom Import Entitlements", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        // Payment Request Search & Filters
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search by UTR, Order ID, User ID, Email or Product") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_payment_search")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text("All (${paymentRequests.size})", fontSize = 11.sp) })
            PaymentRequestStatus.entries.forEach { st ->
                val count = paymentRequests.count { it.status.equals(st.id, ignoreCase = true) }
                FilterChip(
                    selected = statusFilter == st.id,
                    onClick = { statusFilter = st.id },
                    label = { Text("${st.label} ($count)", fontSize = 11.sp) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = productFilter == null, onClick = { productFilter = null }, label = { Text("All Products", fontSize = 11.sp) })
            PaymentProductType.entries.forEach { pt ->
                FilterChip(
                    selected = productFilter == pt.id,
                    onClick = { productFilter = pt.id },
                    label = { Text(pt.label, fontSize = 11.sp) }
                )
            }
        }

        OutlinedTextField(
            value = reasonDraft,
            onValueChange = { reasonDraft = it },
            label = { Text("Rejection / More Info / Refund Reason Note") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_payment_reason_input")
        )

        if (filtered.isEmpty()) {
            Text("No payment requests match this filter.", color = AerovantTextMuted, fontSize = 13.sp)
        } else {
            filtered.forEach { req ->
                val isPendingLike = req.status == PaymentRequestStatus.PENDING.id ||
                    req.status == PaymentRequestStatus.MORE_INFO_REQUIRED.id ||
                    req.status == PaymentRequestStatus.PROCESSING.id
                Card(
                    colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AerovantNavyBorder),
                    modifier = Modifier.testTag("admin_payment_card_${req.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(req.productName, color = AerovantTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text("₹${req.amountInr} • ${req.status}", color = AerovantCyan, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        }
                        Text("Req: ${req.paymentRequestId} • Order: ${req.orderId}", color = AerovantTextMuted, fontSize = 11.sp)
                        Text("User: ${req.userEmail.ifBlank { req.userId }} (UID: ${req.userId.take(12)}...)", color = AerovantTextMuted, fontSize = 11.sp)
                        Text("UTR: ${req.utr} • Date: ${req.paymentDateTime} • UPI: ${req.upiIdUsed}", color = AerovantAmber, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        if (req.screenshotUri.isNotBlank()) {
                            Text("Screenshot attached: Yes", color = AerovantEmerald, fontSize = 10.sp)
                        }
                        if (req.notes.isNotBlank()) {
                            Text("User Note: ${req.notes}", color = AerovantTextPrimary, fontSize = 11.sp)
                        }
                        if (req.receiptNumber.isNotBlank()) {
                            Text("Receipt: ${req.receiptNumber} • Approved by: ${req.approvedBy.take(10)}", color = AerovantEmerald, fontSize = 11.sp)
                        }

                        if (adminRole.canApprovePayments()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isPendingLike) {
                                    Button(
                                        onClick = { onApprove(req) },
                                        colors = ButtonDefaults.buttonColors(containerColor = AerovantEmerald),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("approve_payment_${req.id}")
                                    ) {
                                        Text("APPROVE", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { onReject(req, reasonDraft.ifBlank { "Payment UTR could not be verified in bank settlement." }) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("REJECT", color = Color(0xFFF87171), fontSize = 11.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { onRequestMoreInfo(req, reasonDraft.ifBlank { "Please share clear UTR receipt details matching the order amount." }) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("MORE INFO", color = AerovantAmber, fontSize = 11.sp)
                                    }
                                }
                                if (req.status == PaymentRequestStatus.APPROVED.id) {
                                    OutlinedButton(
                                        onClick = { onRefund(req, reasonDraft.ifBlank { "Refund processed via support." }) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("MARK REFUNDED", color = AerovantViolet, fontSize = 11.sp)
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

/**
 * Users, Account Approvals, Owner-Only Role Assignment & Account Deletion Requests Panel.
 */
@Composable
fun AdminUsersAndApprovalsPanel(
    adminRole: AdminRole,
    users: List<UserWallet>,
    deletionRequests: List<AccountDeletionRequest>,
    onUpdateAccountStatus: (UserWallet, AccountApprovalStatus, String) -> Unit,
    onAssignRoleAsOwner: (UserWallet, AdminRole) -> Unit,
    onUpdateDeletionStatus: (String, String) -> Unit
) {
    var userSearch by remember { mutableStateOf("") }
    var moderationReason by remember { mutableStateOf("") }

    val filteredUsers = remember(users, userSearch) {
        val q = userSearch.trim()
        if (q.isBlank()) users else users.filter {
            it.displayName.contains(q, ignoreCase = true) ||
                it.email.contains(q, ignoreCase = true) ||
                it.phoneNumber.contains(q, ignoreCase = true) ||
                it.userId.contains(q, ignoreCase = true)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("USERS & APPROVAL REQUESTS (${users.size})", color = AerovantCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        OutlinedTextField(
            value = userSearch,
            onValueChange = { userSearch = it },
            label = { Text("Search users by name, email, mobile, or UID") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = moderationReason,
            onValueChange = { moderationReason = it },
            label = { Text("Reason note (for Reject / Suspend / More Info)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        filteredUsers.take(40).forEach { u ->
            val isTargetOwner = u.isOwner || u.role.equals("owner", ignoreCase = true)
            Card(
                colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (isTargetOwner) AerovantViolet else AerovantNavyBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            u.displayName.ifBlank { "Aerovant User" },
                            color = AerovantTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Surface(
                            color = if (isTargetOwner) AerovantViolet.copy(alpha = 0.25f) else AerovantNavySurface,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                "${u.role.uppercase()} • ${u.accountStatus}",
                                color = if (isTargetOwner) AerovantViolet else AerovantCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text("UID: ${u.userId.take(14)}... • Login: ${u.loginMethod} • Plan: ${u.planId.uppercase()} (${u.creditsBalance} cr)", color = AerovantTextMuted, fontSize = 11.sp)
                    if (!isTargetOwner) {
                        Text("Contact: ${u.email.ifBlank { "No email" }} • Mobile: ${u.phoneNumber.ifBlank { "N/A" }}", color = AerovantTextMuted, fontSize = 11.sp)
                    } else {
                        Text("Owner Master Identity Protected (Permanent Approval)", color = AerovantViolet, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }

                    if (!isTargetOwner && adminRole.canManageUsers()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(onClick = { onUpdateAccountStatus(u, AccountApprovalStatus.APPROVED, "Approved by admin") }) {
                                Text("Approve", color = AerovantEmerald, fontSize = 10.sp)
                            }
                            OutlinedButton(onClick = { onUpdateAccountStatus(u, AccountApprovalStatus.REJECTED, moderationReason.ifBlank { "Registration details incomplete." }) }) {
                                Text("Reject", color = Color(0xFFF87171), fontSize = 10.sp)
                            }
                            OutlinedButton(onClick = { onUpdateAccountStatus(u, AccountApprovalStatus.MORE_INFORMATION_REQUIRED, moderationReason.ifBlank { "Please verify mobile/profile info." }) }) {
                                Text("More Info", color = AerovantAmber, fontSize = 10.sp)
                            }
                            OutlinedButton(onClick = { onUpdateAccountStatus(u, AccountApprovalStatus.SUSPENDED, moderationReason.ifBlank { "Policy review hold." }) }) {
                                Text("Suspend", color = Color(0xFFF87171), fontSize = 10.sp)
                            }
                        }
                    }

                    // Owner-Only Staff Role Assignment
                    if (!isTargetOwner && adminRole.canManageRolesAndOwnerSettings()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(AdminRole.USER, AdminRole.CONTENT_MANAGER, AdminRole.SUPPORT, AdminRole.ADMIN).forEach { r ->
                                FilterChip(
                                    selected = u.role.equals(r.id, ignoreCase = true),
                                    onClick = { onAssignRoleAsOwner(u, r) },
                                    label = { Text("Set ${r.label}", fontSize = 10.sp) }
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text("ACCOUNT DELETION REQUESTS (${deletionRequests.size})", color = AerovantAmber, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        if (deletionRequests.isEmpty()) {
            Text("No pending account deletion requests.", color = AerovantTextMuted, fontSize = 12.sp)
        } else {
            deletionRequests.forEach { del ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${del.supportReference} • Status: ${del.status}", color = AerovantTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("UID: ${del.userId} • Reason: ${del.reason}", color = AerovantTextMuted, fontSize = 11.sp)
                        Text(del.retentionNote, color = AerovantAmber, fontSize = 10.sp)
                        if (adminRole.canManageUsers()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onUpdateDeletionStatus(del.id, "COMPLETED") }) {
                                    Text("Mark Completed", color = AerovantEmerald, fontSize = 10.sp)
                                }
                                OutlinedButton(onClick = { onUpdateDeletionStatus(del.id, "FAILED") }) {
                                    Text("Flag Support", color = Color(0xFFF87171), fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 2027 Launch Schedule, Rewarded Ads Settings, Feature Flags, Reference Image Library,
 * Coming Soon Tool Statuses, Support Tickets, and Immutable Audit Logs Panel.
 */
@Composable
fun AdminPlatformOpsAndCompliancePanel(
    adminRole: AdminRole,
    platformConfig: PlatformAdminConfig,
    supportTickets: List<SupportTicket>,
    auditLogs: List<AuditLogEntry>,
    onSavePlatformConfig: (PlatformAdminConfig) -> Unit,
    onUpdateToolStatus: (String, ToolLifecycleStatus) -> Unit,
    onReplyTicket: (String, String, String) -> Unit
) {
    var launchDate by remember(platformConfig.officialLaunchDate) { mutableStateOf(platformConfig.officialLaunchDate) }
    var betaDate by remember(platformConfig.betaReleaseDate) { mutableStateOf(platformConfig.betaReleaseDate) }
    var announcement by remember(platformConfig.announcementBanner) { mutableStateOf(platformConfig.announcementBanner) }
    var adsPerTheme by remember(platformConfig.rewardedAdsPerTheme) { mutableStateOf(platformConfig.rewardedAdsPerTheme.toString()) }
    var maxAdsDay by remember(platformConfig.maxRewardedAdsPerDay) { mutableStateOf(platformConfig.maxRewardedAdsPerDay.toString()) }
    var maintenanceMode by remember(platformConfig.maintenanceMode) { mutableStateOf(platformConfig.maintenanceMode) }
    var guestModeEnabled by remember(platformConfig.guestModeEnabled) { mutableStateOf(platformConfig.guestModeEnabled) }
    var rewardedAdsEnabled by remember(platformConfig.rewardedAdsEnabled) { mutableStateOf(platformConfig.rewardedAdsEnabled) }
    var ticketReplyDraft by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 2027 Official Launch Schedule & Platform Flags (Owner/Admin configurable, audited)
        Card(
            colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("2027 LAUNCH SCHEDULE, ADS & FEATURE FLAGS", color = AerovantViolet, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                OutlinedTextField(
                    value = launchDate,
                    onValueChange = { launchDate = it },
                    label = { Text("Official Public Launch Date (Target: 2 December 2027)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = betaDate,
                    onValueChange = { betaDate = it },
                    label = { Text("Beta Release Window") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = announcement,
                    onValueChange = { announcement = it },
                    label = { Text("Global Announcement Banner") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = adsPerTheme,
                        onValueChange = { adsPerTheme = it.filter(Char::isDigit).take(2) },
                        label = { Text("Ads/Theme") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxAdsDay,
                        onValueChange = { maxAdsDay = it.filter(Char::isDigit).take(2) },
                        label = { Text("Max Ads/Day") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Rewarded Ads Theme Unlock Enabled", color = AerovantTextPrimary, fontSize = 12.sp)
                    Switch(checked = rewardedAdsEnabled, onCheckedChange = { rewardedAdsEnabled = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Guest Login Enabled", color = AerovantTextPrimary, fontSize = 12.sp)
                    Switch(checked = guestModeEnabled, onCheckedChange = { guestModeEnabled = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Maintenance Mode", color = AerovantTextPrimary, fontSize = 12.sp)
                    Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it })
                }
                Button(
                    onClick = {
                        onSavePlatformConfig(
                            platformConfig.copy(
                                officialLaunchDate = launchDate.trim().ifBlank { "2 December 2027" },
                                betaReleaseDate = betaDate.trim().ifBlank { "November 2027" },
                                announcementBanner = announcement.trim(),
                                rewardedAdsPerTheme = adsPerTheme.toIntOrNull()?.coerceIn(1, 50) ?: 10,
                                maxRewardedAdsPerDay = maxAdsDay.toIntOrNull()?.coerceIn(1, 50) ?: 10,
                                rewardedAdsEnabled = rewardedAdsEnabled,
                                guestModeEnabled = guestModeEnabled,
                                maintenanceMode = maintenanceMode
                            )
                        )
                    },
                    enabled = adminRole.canApprovePayments(),
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantViolet),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save & Audit Platform Schedule/Config", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Reference Image Library Copyright Audit Summary (158 built-in original records)
        Card(
            colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "REFERENCE IMAGE LIBRARY (${ReferenceImageLibrary.builtInRecords.size} AUDITED ASSETS)",
                    color = AerovantEmerald,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Text(
                    "108 Original Theme References + 50 Original 4K Adaptive Icon References • 100% Owner-Created / Zero Copied Copyrighted IP.",
                    color = AerovantTextMuted,
                    fontSize = 11.sp
                )
                ReferenceImageLibrary.builtInRecords.take(6).forEach { rec ->
                    Text(
                        "• [${rec.id}] ${rec.assetName} (${rec.licenseStatus}, ${rec.resolution})",
                        color = AerovantTextPrimary,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // Sample Coming Soon Tool Status Controls (120 Roadmap Tools)
        Card(
            colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("120 COMING SOON TOOLS LIFECYCLE CONTROL", color = AerovantAmber, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                ComingSoonCatalog.allTools.take(6).forEach { tool ->
                    val status = ComingSoonCatalog.effectiveStatus(tool, platformConfig.toolStatusOverrides)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tool.name, color = AerovantTextPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        OutlinedButton(
                            onClick = {
                                val next = when (status) {
                                    ToolLifecycleStatus.COMING_SOON -> ToolLifecycleStatus.BETA
                                    ToolLifecycleStatus.BETA -> ToolLifecycleStatus.WORKING
                                    ToolLifecycleStatus.WORKING -> ToolLifecycleStatus.MAINTENANCE
                                    else -> ToolLifecycleStatus.COMING_SOON
                                }
                                onUpdateToolStatus(tool.id, next)
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(status.label, fontSize = 10.sp, color = AerovantCyan)
                        }
                    }
                }
            }
        }

        // Support Tickets
        if (adminRole.canManageSupport()) {
            Text("SUPPORT TICKETS (${supportTickets.size})", color = AerovantCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            if (supportTickets.isNotEmpty()) {
                OutlinedTextField(
                    value = ticketReplyDraft,
                    onValueChange = { ticketReplyDraft = it },
                    label = { Text("Quick Support Reply") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                supportTickets.take(10).forEach { t ->
                    Card(colors = CardDefaults.cardColors(containerColor = AerovantNavyCard), shape = RoundedCornerShape(12.dp)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${t.subject} [${t.status}]", color = AerovantTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("${t.category} • ${t.userEmail}: ${t.message}", color = AerovantTextMuted, fontSize = 11.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onReplyTicket(t.id, ticketReplyDraft.ifBlank { "Reviewed by AEROVANT support." }, "RESOLVED") }) {
                                    Text("Resolve", color = AerovantEmerald, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Immutable Audit Logs
        Text("IMMUTABLE AUDIT LOGS (${auditLogs.size})", color = AerovantCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        auditLogs.take(20).forEach { log ->
            Card(colors = CardDefaults.cardColors(containerColor = AerovantNavyCard), shape = RoundedCornerShape(10.dp)) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("${log.action} • ${log.actorRole.uppercase()}", color = AerovantCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text(log.details, color = AerovantTextPrimary, fontSize = 11.sp)
                }
            }
        }
    }
}
