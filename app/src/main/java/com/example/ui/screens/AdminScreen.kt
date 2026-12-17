package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AuthRepository
import com.example.data.IconCommerceRepository
import com.example.data.PlatformCommerceRepository
import com.example.model.AdminDashboardSection
import com.example.model.AdminRole
import com.example.model.AdminSectionGroup
import com.example.model.AdminSecurityGateState
import com.example.model.AdminSessionState
import com.example.model.AuditLogEntry
import com.example.model.IconOrderStatus
import com.example.model.PaymentConfig
import com.example.model.PaymentRequestStatus
import com.example.model.PendingSensitiveAction
import com.example.model.PlatformAdminConfig
import com.example.ui.components.AdminConfirmActionDialog
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantRose
import com.example.ui.theme.AerovantViolet
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

/**
 * AAHAD 07 – Integrated Admin Dashboard with Password/Re-Auth Gate, MFA Status, Rate Limiting,
 * Session Expiration, and Instant App Icon Purchase Approval.
 */
@Composable
fun AdminScreen(
    actorUid: String = "",
    adminRole: AdminRole = AdminRole.USER,
    initialSection: AdminDashboardSection = AdminDashboardSection.OVERVIEW,
    authRepo: AuthRepository? = null,
    commerceRepo: PlatformCommerceRepository? = null,
    iconCommerceRepo: IconCommerceRepository? = null,
    paymentConfig: PaymentConfig = PaymentConfig(),
    platformConfig: PlatformAdminConfig = PlatformAdminConfig(),
    studentCostOverrides: Map<String, Int> = emptyMap(),
    onUpdateStudentToolCost: (toolId: String, newCost: Int) -> Unit = { _, _ -> },
    onShowMessage: (String) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme

    // Strict defense-in-depth RBAC gate (normal users NEVER see admin controls)
    if (!adminRole.canAccessAdminPanel() || actorUid.isBlank()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colorScheme.background)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = "Access denied", tint = AerovantRose, modifier = Modifier.size(48.dp))
                Text("Access Restricted", color = colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(
                    "Verified Owner Master or Administrator Firebase claims are required.",
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            }
        }
        return
    }

    // Live Firestore streams (scoped strictly to verified admin session)
    val allPayments by remember(commerceRepo) {
        commerceRepo?.observeAllPaymentRequests()
    }?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) }

    val allUsers by remember(commerceRepo) {
        commerceRepo?.observeAllUsersForAdmin()
    }?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) }

    val allDeletions by remember(commerceRepo) {
        commerceRepo?.observeAllDeletionRequests()
    }?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) }

    val supportTickets by remember(commerceRepo) {
        commerceRepo?.observeSupportTickets()
    }?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) }

    val auditLogs by remember(commerceRepo) {
        commerceRepo?.observeAuditLogs()
    }?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) }

    val allIconOrders by remember(iconCommerceRepo) {
        iconCommerceRepo?.observeAllIconOrdersForAdmin()
    }?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) }

    val adminSecurityLogs by remember(iconCommerceRepo) {
        iconCommerceRepo?.observeAdminAuditLogs()
    }?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) }

    val broadcastNotifications by remember(commerceRepo) {
        commerceRepo?.observeAdminNotifications()
    }?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) }

    var selectedSection by remember(initialSection) {
        mutableStateOf(
            if (initialSection.isAccessibleBy(adminRole)) initialSection else AdminDashboardSection.OVERVIEW
        )
    }
    var pendingConfirm by remember { mutableStateOf<PendingSensitiveAction?>(null) }
    var isReauthenticating by remember { mutableStateOf(false) }

    val mfaEnrolledCount = remember(actorUid) {
        runCatching {
            FirebaseAuth.getInstance().currentUser?.multiFactor?.enrolledFactors?.size ?: 0
        }.getOrDefault(0)
    }

    // Elevated Admin session + rate-limiting security gate (zero hardcoded passwords)
    var securityGate by remember(actorUid, platformConfig.adminSessionTimeoutMinutes, mfaEnrolledCount) {
        mutableStateOf(
            AdminSecurityGateState(
                sessionVerifiedAtMs = System.currentTimeMillis(),
                sessionTimeoutMinutes = platformConfig.adminSessionTimeoutMinutes,
                mfaEnrolledCount = mfaEnrolledCount
            )
        )
    }

    var sessionState by remember(actorUid, adminRole, platformConfig.adminSessionTimeoutMinutes) {
        mutableStateOf(
            AdminSessionState(
                actorUid = actorUid,
                role = adminRole,
                lastVerifiedAtMs = System.currentTimeMillis(),
                sessionTimeoutMinutes = platformConfig.adminSessionTimeoutMinutes
            )
        )
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val pendingPaymentsCount = allPayments.count { it.status == PaymentRequestStatus.PENDING.id }
    val pendingIconOrdersCount = allIconOrders.count {
        IconOrderStatus.fromId(it.status) == IconOrderStatus.PENDING_VERIFICATION
    }

    fun triggerReauthSession() {
        val nowMs = System.currentTimeMillis()
        if (securityGate.isLockedOut(nowMs)) {
            val secs = securityGate.lockoutRemainingSeconds(nowMs)
            onShowMessage("Admin re-authentication temporarily locked for ${secs}s due to repeated failures.")
            return
        }
        val repo = authRepo
        if (repo == null) {
            onShowMessage("Re-authentication service unavailable.")
            return
        }
        if (isReauthenticating) return
        isReauthenticating = true
        scope.launch {
            val res = repo.reauthenticateWithGoogleForAdmin(context)
            isReauthenticating = false
            res.onSuccess { freshClaims ->
                val verifiedRole = commerceRepo?.verifyServerStaffRoleForUid(actorUid, freshClaims) ?: adminRole
                if (verifiedRole.canAccessAdminPanel()) {
                    val verifiedNow = System.currentTimeMillis()
                    securityGate = securityGate.recordVerifiedUnlock(verifiedNow)
                    sessionState = sessionState.copy(
                        role = verifiedRole,
                        lastVerifiedAtMs = verifiedNow
                    )
                    iconCommerceRepo?.logAdminSecurityEvent(
                        actorUid = actorUid,
                        actorRole = verifiedRole,
                        action = "ADMIN_SESSION_REAUTHENTICATED",
                        summary = "Privileged session re-verified via Firebase Auth (MFA factors: ${securityGate.mfaEnrolledCount}).",
                        severity = "INFO"
                    )
                    onShowMessage("Admin session re-verified (${sessionState.sessionTimeoutMinutes}m elevated window).")
                } else {
                    securityGate = securityGate.recordFailedAttempt()
                    iconCommerceRepo?.logAdminSecurityEvent(
                        actorUid = actorUid,
                        actorRole = AdminRole.USER,
                        action = "ADMIN_ROLE_REVOKED_ON_REAUTH",
                        summary = "Server verification revoked admin privileges during re-authentication.",
                        severity = "CRITICAL"
                    )
                    onShowMessage("Server verification revoked admin permissions.")
                    onBack()
                }
            }.onFailure { err ->
                val updatedGate = securityGate.recordFailedAttempt()
                securityGate = updatedGate
                val severity = if (updatedGate.isLockedOut()) "CRITICAL" else "WARNING"
                iconCommerceRepo?.logAdminSecurityEvent(
                    actorUid = actorUid,
                    actorRole = adminRole,
                    action = if (updatedGate.isLockedOut()) "ADMIN_REAUTH_LOCKOUT" else "ADMIN_REAUTH_FAILED",
                    summary = "Failed admin re-authentication attempt #${updatedGate.failedAttempts}. Locked: ${updatedGate.isLockedOut()}.",
                    severity = severity
                )
                onShowMessage(
                    if (updatedGate.isLockedOut()) {
                        "Too many failed attempts. Admin verification locked for ${updatedGate.lockoutRemainingSeconds()}s."
                    } else {
                        err.message ?: "Re-authentication failed (${updatedGate.failedAttempts}/${AdminSecurityGateState.MAX_FAILED_ATTEMPTS})."
                    }
                )
            }
        }
    }

    // Confirmation & Re-Authentication Dialog
    pendingConfirm?.let { action ->
        AdminConfirmActionDialog(
            action = action,
            sessionValid = sessionState.isElevatedWindowValid() && securityGate.isSessionActive(),
            isReauthenticating = isReauthenticating,
            onReauthenticateNow = { triggerReauthSession() },
            onDismiss = { pendingConfirm = null }
        )
    }

    @Composable
    fun SectionNavList(onPicked: (AdminDashboardSection) -> Unit) {
        LazyColumn(
            modifier = Modifier.fillMaxHeight(),
            contentPadding = PaddingValues(vertical = 10.dp, horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text("AAHAD 07 ADMIN", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = colorScheme.primary)
                    Text("20 Integrated Modules • ${adminRole.label}", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            }

            AdminSectionGroup.entries.forEach { group ->
                val groupSections = AdminDashboardSection.all20Sections.filter { it.group == group }
                item(key = "grp_${group.name}") {
                    Text(
                        text = group.title.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 4.dp)
                    )
                }
                items(groupSections, key = { it.id }) { sec ->
                    val allowed = sec.isAccessibleBy(adminRole)
                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = "${sec.number}. ${sec.title}",
                                fontSize = 12.sp,
                                fontWeight = if (selectedSection == sec) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        badge = {
                            if (!allowed) {
                                Icon(Icons.Rounded.Lock, contentDescription = "Owner only", modifier = Modifier.size(14.dp), tint = AerovantRose)
                            } else if (sec == AdminDashboardSection.PAYMENT_VERIFICATION && pendingPaymentsCount > 0) {
                                Text("$pendingPaymentsCount", color = AerovantAmber, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            } else if (sec == AdminDashboardSection.ICON_PURCHASE_REQUESTS && pendingIconOrdersCount > 0) {
                                Text("$pendingIconOrdersCount", color = AerovantCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        },
                        selected = selectedSection == sec,
                        onClick = { onPicked(sec) },
                        modifier = Modifier.testTag("admin_nav_section_${sec.id}")
                    )
                }
            }
        }
    }

    @Composable
    fun MainAdminContentPane(isWide: Boolean, modifier: Modifier = Modifier) {
        val isSessionFresh = sessionState.isElevatedWindowValid()
        val remainingMin = sessionState.remainingMinutes()

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(colorScheme.background)
                .testTag("admin_control_center")
        ) {
            // Top Bar with Role Badge + Live Session Security Controls
            Surface(
                color = colorScheme.surface,
                shadowElevation = 2.dp,
                border = BorderStroke(0.5.dp, colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit Admin Panel", tint = colorScheme.onSurface)
                        }
                        if (!isWide) {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_open_drawer_button")
                            ) {
                                Icon(Icons.Rounded.Menu, contentDescription = "Open 20 Admin Sections", tint = colorScheme.primary)
                            }
                        }
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "AAHAD 07 ADMIN",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colorScheme.onSurface,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                                Surface(
                                    color = if (adminRole == AdminRole.OWNER) AerovantViolet.copy(alpha = 0.22f) else AerovantCyan.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = adminRole.label.uppercase(),
                                        color = if (adminRole == AdminRole.OWNER) AerovantViolet else AerovantCyan,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Section ${selectedSection.number}/${AdminDashboardSection.all20Sections.size} • ${selectedSection.title} • ${if (securityGate.hasMfaEnrolled()) "MFA Active" else "MFA Recommended"}",
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Elevated Session Indicator + Re-Verify / Lock
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSessionFresh && securityGate.isSessionActive()) AerovantEmerald.copy(alpha = 0.14f) else AerovantAmber.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, if (isSessionFresh && securityGate.isSessionActive()) AerovantEmerald.copy(alpha = 0.45f) else AerovantAmber.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .clickable {
                                    if (isSessionFresh && securityGate.isSessionActive()) {
                                        sessionState = sessionState.copy(lastVerifiedAtMs = 0L)
                                        securityGate = securityGate.lockSession()
                                        scope.launch {
                                            iconCommerceRepo?.logAdminSecurityEvent(
                                                actorUid = actorUid,
                                                actorRole = adminRole,
                                                action = "ADMIN_SESSION_LOCKED",
                                                summary = "Administrator manually locked elevated session.",
                                                severity = "INFO"
                                            )
                                        }
                                        onShowMessage("Admin session locked. Re-authentication required for sensitive changes.")
                                    } else {
                                        triggerReauthSession()
                                    }
                                }
                                .testTag("admin_session_security_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSessionFresh && securityGate.isSessionActive()) Icons.Rounded.VerifiedUser else Icons.Rounded.Lock,
                                    contentDescription = "Admin session status",
                                    tint = if (isSessionFresh && securityGate.isSessionActive()) AerovantEmerald else AerovantAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isSessionFresh && securityGate.isSessionActive()) "${remainingMin}m" else "Re-Auth",
                                    color = if (isSessionFresh && securityGate.isSessionActive()) AerovantEmerald else AerovantAmber,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Horizontal Quick-Access Strip for all 20 Sections (on compact screens)
                    if (!isWide) {
                        Spacer(Modifier.height(6.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            items(AdminDashboardSection.all20Sections, key = { it.id }) { sec ->
                                val isSelected = selectedSection == sec
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedSection = sec },
                                    modifier = Modifier.heightIn(min = 36.dp).testTag("admin_chip_${sec.id}"),
                                    label = {
                                        Text(
                                            text = "${sec.number}. ${sec.shortTitle}",
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colorScheme.primary,
                                        selectedLabelColor = colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Active Section Body (Real Firestore-connected content)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "active_section_${selectedSection.id}") {
                    when (selectedSection) {
                        AdminDashboardSection.OVERVIEW -> AdminSectionOverview(
                            users = allUsers,
                            payments = allPayments,
                            deletions = allDeletions,
                            tickets = supportTickets,
                            platformConfig = platformConfig,
                            onJumpToSection = { selectedSection = it }
                        )

                        AdminDashboardSection.USER_MANAGEMENT -> AdminSectionUserManagement(
                            adminRole = adminRole,
                            users = allUsers,
                            onRequestConfirm = { pendingConfirm = it },
                            onAssignStaffRole = { target, newRole ->
                                scope.launch {
                                    commerceRepo?.updateUserRoleAsOwner(target, newRole, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage(it) }
                                        ?.onFailure { onShowMessage(it.message ?: "Role assignment failed.") }
                                }
                            }
                        )

                        AdminDashboardSection.USER_APPROVAL -> AdminSectionUserApproval(
                            adminRole = adminRole,
                            users = allUsers,
                            onRequestConfirm = { pendingConfirm = it },
                            onUpdateAccountStatus = { target, status, reason, isRestore ->
                                scope.launch {
                                    commerceRepo?.updateUserAccountStatus(
                                        targetUser = target,
                                        newStatus = status,
                                        reason = reason,
                                        actorUid = actorUid,
                                        actorRole = adminRole,
                                        isRestore = isRestore
                                    )
                                        ?.onSuccess { onShowMessage(it) }
                                        ?.onFailure { onShowMessage(it.message ?: "Account status update failed.") }
                                }
                            },
                            onAssignStaffRole = { target, newRole ->
                                scope.launch {
                                    commerceRepo?.updateUserRoleAsOwner(target, newRole, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage(it) }
                                        ?.onFailure { onShowMessage(it.message ?: "Role assignment failed.") }
                                }
                            }
                        )

                        AdminDashboardSection.SUBSCRIPTIONS -> AdminSectionSubscriptions(
                            users = allUsers,
                            onRequestConfirm = { pendingConfirm = it },
                            onUpdateSubscription = { target, tier, days, reason ->
                                scope.launch {
                                    commerceRepo?.updateUserSubscriptionAsAdmin(target, tier, days, reason, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage(it) }
                                        ?.onFailure { onShowMessage(it.message ?: "Subscription update failed.") }
                                }
                            }
                        )

                        AdminDashboardSection.PAYMENT_VERIFICATION -> AdminSectionPaymentVerification(
                            adminRole = adminRole,
                            paymentRequests = allPayments,
                            paymentConfig = paymentConfig,
                            onRequestConfirm = { pendingConfirm = it },
                            onApprove = { req ->
                                scope.launch {
                                    commerceRepo?.approvePaymentRequest(req, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage(it) }
                                        ?.onFailure { onShowMessage(it.message ?: "Approval failed.") }
                                }
                            },
                            onReject = { req, reason ->
                                scope.launch {
                                    commerceRepo?.rejectPaymentRequest(req, reason, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage("Payment rejected.") }
                                        ?.onFailure { onShowMessage(it.message ?: "Rejection failed.") }
                                }
                            },
                            onRequestMoreInfo = { req, msg ->
                                scope.launch {
                                    commerceRepo?.requestMorePaymentInfo(req, msg, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage("Requested more info from user.") }
                                        ?.onFailure { onShowMessage(it.message ?: "Action failed.") }
                                }
                            },
                            onRefund = { req, reason ->
                                scope.launch {
                                    commerceRepo?.markPaymentRefunded(req, reason, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage("Payment marked refunded.") }
                                        ?.onFailure { onShowMessage(it.message ?: "Refund update failed.") }
                                }
                            },
                            onSavePaymentConfig = { cfg ->
                                scope.launch {
                                    commerceRepo?.updatePaymentConfig(cfg, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage("Merchant UPI config saved.") }
                                        ?.onFailure { onShowMessage(it.message ?: "UPI save failed.") }
                                }
                            },
                            onReconcileCustomImportEntitlements = {
                                scope.launch {
                                    commerceRepo?.reconcileCustomImportEntitlements(actorUid, adminRole)
                                        ?.onSuccess { count -> onShowMessage("Entitlement reconciliation complete: $count customer entitlement(s) synchronized.") }
                                        ?.onFailure { onShowMessage("Reconciliation failed: ${it.message}") }
                                }
                            }
                        )

                        AdminDashboardSection.ICON_PURCHASE_REQUESTS -> AdminSectionIconPurchaseRequests(
                            adminRole = adminRole,
                            iconOrders = allIconOrders,
                            onRequestConfirm = { pendingConfirm = it },
                            onApproveAndActivate = { order, note ->
                                scope.launch {
                                    iconCommerceRepo?.approveIconOrderAndActivate(order, actorUid, adminRole, note)
                                        ?.onSuccess { onShowMessage(it) }
                                        ?.onFailure { onShowMessage(it.message ?: "Icon approval failed.") }
                                }
                            },
                            onReject = { order, reason ->
                                scope.launch {
                                    iconCommerceRepo?.rejectIconOrder(order, reason, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage(it) }
                                        ?.onFailure { onShowMessage(it.message ?: "Icon rejection failed.") }
                                }
                            },
                            onRequestMoreInfo = { order, prompt ->
                                scope.launch {
                                    iconCommerceRepo?.requestMoreInfoForIconOrder(order, prompt, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage(it) }
                                        ?.onFailure { onShowMessage(it.message ?: "Request info failed.") }
                                }
                            },
                            onSyncCatalog = {
                                scope.launch {
                                    iconCommerceRepo?.syncIconCatalogToFirestore(actorUid, adminRole)
                                        ?.onSuccess { count -> onShowMessage("Synced $count icons to Firestore icon_catalog.") }
                                        ?.onFailure { onShowMessage(it.message ?: "Catalog sync failed.") }
                                }
                            }
                        )

                        AdminDashboardSection.CREDITS -> AdminSectionCredits(
                            users = allUsers,
                            onRequestConfirm = { pendingConfirm = it },
                            onAdjustCredits = { target, delta, reason ->
                                scope.launch {
                                    commerceRepo?.adjustUserCreditsAsAdmin(target, delta, reason, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage(it) }
                                        ?.onFailure { onShowMessage(it.message ?: "Credit update failed.") }
                                }
                            }
                        )

                        AdminDashboardSection.REWARDED_ADS -> AdminSectionRewardedAds(
                            platformConfig = platformConfig,
                            onRequestConfirm = { pendingConfirm = it },
                            onSavePlatformConfig = { cfg ->
                                scope.launch {
                                    commerceRepo?.updatePlatformAdminConfig(cfg, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage("Rewarded Ads config saved.") }
                                        ?.onFailure { onShowMessage(it.message ?: "Save failed.") }
                                }
                            }
                        )

                        AdminDashboardSection.AI_TOOLS -> AdminSectionAiTools(
                            platformConfig = platformConfig,
                            onRequestConfirm = { pendingConfirm = it },
                            onToggleCoreTool = { id, name, disable ->
                                scope.launch {
                                    commerceRepo?.toggleCatalogDisabledId(
                                        configField = "disabledCoreToolIds",
                                        itemId = id,
                                        itemName = name,
                                        currentlyDisabledIds = platformConfig.disabledCoreToolIds,
                                        disable = disable,
                                        actorUid = actorUid,
                                        actorRole = adminRole
                                    )?.onSuccess { onShowMessage(it) }
                                        ?.onFailure { onShowMessage(it.message ?: "Update failed.") }
                                }
                            },
                            onToggleSecurityTool = { id, name, disable ->
                                scope.launch {
                                    commerceRepo?.toggleCatalogDisabledId(
                                        configField = "disabledSecurityToolIds",
                                        itemId = id,
                                        itemName = name,
                                        currentlyDisabledIds = platformConfig.disabledSecurityToolIds,
                                        disable = disable,
                                        actorUid = actorUid,
                                        actorRole = adminRole
                                    )?.onSuccess { onShowMessage(it) }
                                        ?.onFailure { onShowMessage(it.message ?: "Update failed.") }
                                }
                            }
                        )

                        AdminDashboardSection.COMING_SOON_TOOLS -> AdminSectionComingSoonTools(
                            platformConfig = platformConfig,
                            onRequestConfirm = { pendingConfirm = it },
                            onUpdateToolStatus = { id, _, status ->
                                scope.launch {
                                    commerceRepo?.updateComingSoonToolStatus(id, status, platformConfig, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage(it) }
                                        ?.onFailure { onShowMessage(it.message ?: "Status update failed.") }
                                }
                            }
                        )

                        AdminDashboardSection.STUDENT_ZONE -> AdminSectionStudentZone(
                            platformConfig = platformConfig,
                            studentCostOverrides = studentCostOverrides,
                            onUpdateStudentToolCost = onUpdateStudentToolCost,
                            onRequestConfirm = { pendingConfirm = it },
                            onToggleStudentTool = { id, name, disable ->
                                scope.launch {
                                    commerceRepo?.toggleCatalogDisabledId(
                                        configField = "disabledStudentToolIds",
                                        itemId = id,
                                        itemName = name,
                                        currentlyDisabledIds = platformConfig.disabledStudentToolIds,
                                        disable = disable,
                                        actorUid = actorUid,
                                        actorRole = adminRole
                                    )?.onSuccess { onShowMessage(it) }
                                        ?.onFailure { onShowMessage(it.message ?: "Update failed.") }
                                }
                            }
                        )

                        AdminDashboardSection.THEME_STORE -> AdminSectionThemeStore(
                            platformConfig = platformConfig,
                            onRequestConfirm = { pendingConfirm = it },
                            onToggleTheme = { id, name, disable ->
                                scope.launch {
                                    commerceRepo?.toggleCatalogDisabledId(
                                        configField = "disabledThemeIds",
                                        itemId = id,
                                        itemName = name,
                                        currentlyDisabledIds = platformConfig.disabledThemeIds,
                                        disable = disable,
                                        actorUid = actorUid,
                                        actorRole = adminRole
                                    )?.onSuccess { onShowMessage(it) }
                                        ?.onFailure { onShowMessage(it.message ?: "Update failed.") }
                                }
                            },
                            onToggleCustomStudio = { enable ->
                                scope.launch {
                                    commerceRepo?.updatePlatformAdminConfig(
                                        platformConfig.copy(customThemeStudioEnabled = enable),
                                        actorUid,
                                        adminRole
                                    )?.onSuccess { onShowMessage("Custom Theme Studio updated.") }
                                        ?.onFailure { onShowMessage(it.message ?: "Update failed.") }
                                }
                            }
                        )

                        AdminDashboardSection.ICON_STORE -> AdminSectionIconStore(
                            platformConfig = platformConfig,
                            onRequestConfirm = { pendingConfirm = it },
                            onToggleIcon = { id, name, disable ->
                                scope.launch {
                                    commerceRepo?.toggleCatalogDisabledId(
                                        configField = "disabledIconIds",
                                        itemId = id,
                                        itemName = name,
                                        currentlyDisabledIds = platformConfig.disabledIconIds,
                                        disable = disable,
                                        actorUid = actorUid,
                                        actorRole = adminRole
                                    )?.onSuccess { onShowMessage(it) }
                                        ?.onFailure { onShowMessage(it.message ?: "Update failed.") }
                                }
                            },
                            onToggleIconStoreGlobal = { enable ->
                                scope.launch {
                                    commerceRepo?.updatePlatformAdminConfig(
                                        platformConfig.copy(iconStoreEnabled = enable),
                                        actorUid,
                                        adminRole
                                    )?.onSuccess { onShowMessage("App Icon Store visibility updated.") }
                                        ?.onFailure { onShowMessage(it.message ?: "Update failed.") }
                                }
                            }
                        )

                        AdminDashboardSection.AI_PROVIDERS -> AdminSectionAiProviders(
                            adminRole = adminRole,
                            platformConfig = platformConfig,
                            onRequestConfirm = { pendingConfirm = it },
                            onToggleProvider = { id, name, disable ->
                                scope.launch {
                                    commerceRepo?.toggleCatalogDisabledId(
                                        configField = "disabledProviderIds",
                                        itemId = id,
                                        itemName = name,
                                        currentlyDisabledIds = platformConfig.disabledProviderIds,
                                        disable = disable,
                                        actorUid = actorUid,
                                        actorRole = adminRole
                                    )?.onSuccess { onShowMessage(it) }
                                        ?.onFailure { onShowMessage(it.message ?: "Update failed.") }
                                }
                            }
                        )

                        AdminDashboardSection.API_USAGE_COST -> AdminSectionApiUsageAndCost(
                            users = allUsers,
                            platformConfig = platformConfig
                        )

                        AdminDashboardSection.LAUNCH_DATE -> AdminSectionLaunchDate(
                            adminRole = adminRole,
                            platformConfig = platformConfig,
                            onRequestConfirm = { pendingConfirm = it },
                            onSavePlatformConfig = { cfg ->
                                scope.launch {
                                    commerceRepo?.updatePlatformAdminConfig(cfg, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage("Official Launch Date updated.") }
                                        ?.onFailure { onShowMessage(it.message ?: "Save failed.") }
                                }
                            }
                        )

                        AdminDashboardSection.ANNOUNCEMENTS -> AdminSectionAnnouncements(
                            platformConfig = platformConfig,
                            onRequestConfirm = { pendingConfirm = it },
                            onSavePlatformConfig = { cfg ->
                                scope.launch {
                                    commerceRepo?.updatePlatformAdminConfig(cfg, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage("App Announcement updated.") }
                                        ?.onFailure { onShowMessage(it.message ?: "Save failed.") }
                                }
                            }
                        )

                        AdminDashboardSection.NOTIFICATIONS -> AdminSectionNotifications(
                            notifications = broadcastNotifications,
                            onRequestConfirm = { pendingConfirm = it },
                            onPublishNotification = { title, body, audience, priority ->
                                scope.launch {
                                    commerceRepo?.publishAdminNotification(title, body, audience, priority, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage(it) }
                                        ?.onFailure { onShowMessage(it.message ?: "Publish failed.") }
                                }
                            },
                            onToggleActive = { notif, active ->
                                scope.launch {
                                    commerceRepo?.setAdminNotificationActive(notif, active, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage(it) }
                                        ?.onFailure { onShowMessage(it.message ?: "Update failed.") }
                                }
                            }
                        )

                        AdminDashboardSection.REPORTS_ANALYTICS -> AdminSectionReportsAndAnalytics(
                            payments = allPayments,
                            tickets = supportTickets,
                            deletions = allDeletions,
                            onReplyTicket = { id, reply, status ->
                                scope.launch {
                                    commerceRepo?.replySupportTicket(id, reply, status, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage("Support ticket updated to $status.") }
                                        ?.onFailure { onShowMessage(it.message ?: "Ticket update failed.") }
                                }
                            },
                            onProcessDeletion = { reqId, status ->
                                scope.launch {
                                    commerceRepo?.updateDeletionRequestStatus(reqId, status, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage("Deletion request marked $status.") }
                                        ?.onFailure { onShowMessage(it.message ?: "Update failed.") }
                                }
                            }
                        )

                        AdminDashboardSection.ACTIVITY_LOGS -> {
                            val combinedLogs = remember(auditLogs, adminSecurityLogs) {
                                val mappedSecurity = adminSecurityLogs.map { entry ->
                                    AuditLogEntry(
                                        id = "sec_${entry.id}",
                                        actorUid = entry.actorUid,
                                        actorRole = entry.actorRole,
                                        action = "[${entry.severity}] ${entry.action}",
                                        targetId = entry.targetId,
                                        details = entry.summary,
                                        createdAt = entry.createdAt
                                    )
                                }
                                (mappedSecurity + auditLogs).sortedByDescending { it.createdAt?.seconds ?: 0L }
                            }
                            AdminSectionActivityLogs(auditLogs = combinedLogs)
                        }

                        AdminDashboardSection.APP_SETTINGS -> AdminSectionAppSettings(
                            adminRole = adminRole,
                            platformConfig = platformConfig,
                            onRequestConfirm = { pendingConfirm = it },
                            onSavePlatformConfig = { cfg ->
                                scope.launch {
                                    commerceRepo?.updatePlatformAdminConfig(cfg, actorUid, adminRole)
                                        ?.onSuccess { onShowMessage("Global App Settings saved.") }
                                        ?.onFailure { onShowMessage(it.message ?: "Save failed.") }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 760.dp
        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                Surface(
                    modifier = Modifier.width(268.dp).fillMaxHeight(),
                    color = colorScheme.surface,
                    border = BorderStroke(0.5.dp, colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    SectionNavList { sec -> selectedSection = sec }
                }
                MainAdminContentPane(isWide = true, modifier = Modifier.weight(1f))
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(modifier = Modifier.width(296.dp)) {
                        SectionNavList { sec ->
                            selectedSection = sec
                            scope.launch { drawerState.close() }
                        }
                    }
                }
            ) {
                MainAdminContentPane(isWide = false, modifier = Modifier.fillMaxSize())
            }
        }
    }
}
