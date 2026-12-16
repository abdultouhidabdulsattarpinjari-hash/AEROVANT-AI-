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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.StudentToolRegistry
import com.example.data.ToolRegistry
import com.example.model.AccountApprovalStatus
import com.example.model.AccountDeletionRequest
import com.example.model.AdminDashboardSection
import com.example.model.AdminRole
import com.example.model.AerovantThemeCatalog
import com.example.model.AppIconCatalog
import com.example.model.ComingSoonCatalog
import com.example.model.PaymentConfig
import com.example.model.PaymentRequest
import com.example.model.PaymentRequestStatus
import com.example.model.PendingSensitiveAction
import com.example.model.PlatformAdminConfig
import com.example.model.SubscriptionTier
import com.example.model.SupportTicket
import com.example.model.UserWallet
import com.example.ui.components.AdminBarChartCard
import com.example.ui.components.AdminChartBar
import com.example.ui.components.AdminHorizontalBreakdownCard
import com.example.ui.components.AdminKpiTile
import com.example.ui.components.AdminPaginationBar
import com.example.ui.components.AdminSearchBox
import com.example.ui.components.AdminSectionHeader
import com.example.ui.components.AnimatedRollingMetricText
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantRose
import com.example.ui.theme.AerovantViolet

private const val ADMIN_PAGE_SIZE = 8

// =========================================================================
// SECTION 1: DASHBOARD OVERVIEW
// =========================================================================
@Composable
fun AdminSectionOverview(
    users: List<UserWallet>,
    payments: List<PaymentRequest>,
    deletions: List<AccountDeletionRequest>,
    tickets: List<SupportTicket>,
    platformConfig: PlatformAdminConfig,
    onJumpToSection: (AdminDashboardSection) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val pendingPayments = remember(payments) { payments.count { it.status == PaymentRequestStatus.PENDING.id } }
    val approvedRevenueInr = remember(payments) {
        payments.filter { it.status == PaymentRequestStatus.APPROVED.id }.sumOf { it.amountInr }
    }
    val pendingUsers = remember(users) { users.count { it.accountStatus == AccountApprovalStatus.PENDING.id } }
    val paidUsers = remember(users) { users.count { SubscriptionTier.fromId(it.planId).isPro || it.isOwner } }
    val freeUsers = (users.size - paidUsers).coerceAtLeast(0)
    val openTickets = remember(tickets) { tickets.count { it.status != "RESOLVED" } }
    val pendingDeletions = remember(deletions) { deletions.count { it.status == "PENDING" } }
    val totalActiveTools = remember { ToolRegistry.allTools.size + StudentToolRegistry.allTools.size }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AdminSectionHeader(
            sectionNumber = 1,
            title = "Dashboard Overview",
            subtitle = "Live platform KPIs, verified payment revenue, user distribution & operational queues.",
            badge = "Target: ${platformConfig.officialLaunchDate}"
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminKpiTile("Total Users", "${users.size}", AerovantCyan, "$paidUsers Paid • $freeUsers Free", Modifier.weight(1f))
            AdminKpiTile("Verified Rev", "₹$approvedRevenueInr", AerovantEmerald, "$pendingPayments pending", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminKpiTile("Active Tools", "$totalActiveTools", AerovantElectricBlue, "${ComingSoonCatalog.allTools.size} Coming Soon", Modifier.weight(1f))
            AdminKpiTile("Action Queue", "${pendingPayments + pendingUsers + pendingDeletions}", AerovantAmber, "$openTickets open tickets", Modifier.weight(1f))
        }

        // Live Canvas Chart: Platform Catalog & Operations
        AdminBarChartCard(
            title = "Platform Inventory Overview",
            subtitle = "Live counts across registered tools, themes, icons, and active users",
            bars = listOf(
                AdminChartBar("Core AI", ToolRegistry.allTools.size.toFloat(), "${ToolRegistry.allTools.size}", AerovantCyan),
                AdminChartBar("Student", StudentToolRegistry.allTools.size.toFloat(), "${StudentToolRegistry.allTools.size}", AerovantElectricBlue),
                AdminChartBar("Roadmap", ComingSoonCatalog.allTools.size.toFloat(), "${ComingSoonCatalog.allTools.size}", AerovantAmber),
                AdminChartBar("Themes", AerovantThemeCatalog.allThemes.size.toFloat(), "${AerovantThemeCatalog.allThemes.size}", AerovantViolet),
                AdminChartBar("Icons", AppIconCatalog.allIcons.size.toFloat(), "${AppIconCatalog.allIcons.size}", AerovantEmerald)
            )
        )

        AdminHorizontalBreakdownCard(
            title = "User Tier Distribution (${users.size} Accounts)",
            rows = listOf(
                AdminChartBar("Free Plan Accounts", freeUsers.toFloat(), "$freeUsers", AerovantCyan),
                AdminChartBar("Paid / Pro Subscribers", (paidUsers - users.count { it.isOwner }).coerceAtLeast(0).toFloat(), "${(paidUsers - users.count { it.isOwner }).coerceAtLeast(0)}", AerovantViolet),
                AdminChartBar("Verified Owner Accounts", users.count { it.isOwner }.toFloat(), "${users.count { it.isOwner }}", AerovantAmber)
            )
        )

        // Quick-Jump Action Queue Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
            border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("QUICK JUMP QUEUES", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onJumpToSection(AdminDashboardSection.PAYMENT_VERIFICATION) },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AerovantAmber, contentColor = Color(0xFF0A0E17))
                    ) {
                        AnimatedRollingMetricText(
                            text = "Payments ($pendingPayments)",
                            color = Color(0xFF0A0E17),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = { onJumpToSection(AdminDashboardSection.USER_APPROVAL) },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue)
                    ) {
                        AnimatedRollingMetricText(
                            text = "Approvals ($pendingUsers)",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// SECTION 2: USER MANAGEMENT (Search, Filter, Pagination & Owner Staff Roles)
// =========================================================================
@Composable
fun AdminSectionUserManagement(
    adminRole: AdminRole,
    users: List<UserWallet>,
    onRequestConfirm: (PendingSensitiveAction) -> Unit,
    onAssignStaffRole: (UserWallet, AdminRole) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var search by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableIntStateOf(0) }

    val filtered = remember(users, search, roleFilter) {
        val q = search.trim()
        users.filter { u ->
            val matchRole = roleFilter == null || u.role.equals(roleFilter, ignoreCase = true)
            val matchQ = q.isBlank() ||
                u.email.contains(q, ignoreCase = true) ||
                u.displayName.contains(q, ignoreCase = true) ||
                u.userId.contains(q, ignoreCase = true)
            matchRole && matchQ
        }
    }
    val paged = remember(filtered, page) {
        val safePage = page.coerceIn(0, ((filtered.size - 1).coerceAtLeast(0)) / ADMIN_PAGE_SIZE)
        filtered.drop(safePage * ADMIN_PAGE_SIZE).take(ADMIN_PAGE_SIZE)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminSectionHeader(
            sectionNumber = 2,
            title = "User Management",
            subtitle = "Search accounts, inspect entitlements, and assign staff roles (Owner Master exclusive).",
            badge = "${users.size} Users"
        )

        AdminSearchBox(
            value = search,
            onValueChange = { search = it; page = 0 },
            placeholder = "Search by name, email, or Firebase UID...",
            testTag = "admin_users_search_input"
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(selected = roleFilter == null, onClick = { roleFilter = null; page = 0 }, label = { Text("All", fontSize = 11.sp) })
            AdminRole.entries.forEach { role ->
                FilterChip(
                    selected = roleFilter == role.id,
                    onClick = { roleFilter = role.id; page = 0 },
                    label = { Text(role.label, fontSize = 11.sp) }
                )
            }
        }

        AdminPaginationBar(currentPage = page, totalItems = filtered.size, pageSize = ADMIN_PAGE_SIZE, onPageChange = { page = it })

        if (paged.isEmpty()) {
            Text("No users matched your search filter.", color = colorScheme.onSurfaceVariant, fontSize = 12.sp)
        } else {
            paged.forEach { u ->
                val isOwnerDoc = u.isOwner || u.role.equals("owner", ignoreCase = true)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.dp, if (isOwnerDoc) AerovantViolet.copy(alpha = 0.65f) else colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(u.displayName.ifBlank { "Unnamed User" }, color = colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(u.email.ifBlank { u.userId }, color = colorScheme.onSurfaceVariant, fontSize = 11.sp)
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isOwnerDoc) AerovantViolet.copy(alpha = 0.2f) else colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = if (isOwnerDoc) "OWNER MASTER" else u.role.uppercase(),
                                    color = if (isOwnerDoc) AerovantViolet else colorScheme.primary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = "Plan: ${u.planId.uppercase()} • Credits: ${if (isOwnerDoc) "∞" else u.creditsBalance} • Status: ${u.accountStatus}",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )

                        if (isOwnerDoc) {
                            Text(
                                text = "Permanent Owner Master account — protected against role modification or suspension.",
                                color = AerovantViolet,
                                fontSize = 10.sp
                            )
                        } else if (adminRole.canManageRolesAndOwnerSettings()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(AdminRole.USER, AdminRole.CONTENT_MANAGER, AdminRole.SUPPORT, AdminRole.ADMIN).forEach { targetRole ->
                                    val isCurrent = u.role.equals(targetRole.id, ignoreCase = true)
                                    OutlinedButton(
                                        onClick = {
                                            onRequestConfirm(
                                                PendingSensitiveAction(
                                                    title = "Assign Staff Role",
                                                    description = "Change role of ${u.displayName.ifBlank { u.email }} to ${targetRole.label}? Only verified Owner Master accounts may assign staff privileges.",
                                                    confirmLabel = "Assign ${targetRole.label}",
                                                    isDestructive = targetRole == AdminRole.ADMIN,
                                                    onConfirm = { onAssignStaffRole(u, targetRole) }
                                                )
                                            )
                                        },
                                        enabled = !isCurrent,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(targetRole.label, fontSize = 10.sp)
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

// =========================================================================
// SECTION 3: USER REGISTRATION APPROVAL, OWNER ACCOUNT & ADMIN MANAGEMENT
// =========================================================================
private enum class ApprovalDashboardQueue(val id: String, val label: String) {
    PENDING("PENDING", "Pending Registrations"),
    APPROVED("APPROVED", "Approved Users"),
    MORE_INFO("MORE_INFORMATION_REQUIRED", "More Info Required"),
    REJECTED("REJECTED", "Rejected Users"),
    SUSPENDED("SUSPENDED", "Suspended Users"),
    OWNER_ACCOUNT("OWNER_ACCOUNT", "Owner Account"),
    ADMIN_MANAGEMENT("ADMIN_MANAGEMENT", "Admin Management")
}

@Composable
fun AdminSectionUserApproval(
    adminRole: AdminRole,
    users: List<UserWallet>,
    onRequestConfirm: (PendingSensitiveAction) -> Unit,
    onUpdateAccountStatus: (UserWallet, AccountApprovalStatus, String, Boolean) -> Unit,
    onAssignStaffRole: (UserWallet, AdminRole) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var selectedQueue by remember { mutableStateOf(ApprovalDashboardQueue.PENDING) }
    var search by remember { mutableStateOf("") }
    var reasonDraft by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(0) }

    val pendingCount = remember(users) {
        users.count { !it.isOwner && AccountApprovalStatus.fromId(it.accountStatus) == AccountApprovalStatus.PENDING }
    }
    val ownerAccounts = remember(users) {
        users.filter { it.isOwner || it.role.equals(AdminRole.OWNER.id, ignoreCase = true) }
    }
    val filtered = remember(users, selectedQueue, search) {
        val q = search.trim()
        val base = when (selectedQueue) {
            ApprovalDashboardQueue.PENDING -> users.filter {
                !it.isOwner && AccountApprovalStatus.fromId(it.accountStatus) == AccountApprovalStatus.PENDING
            }
            ApprovalDashboardQueue.APPROVED -> users.filter {
                !it.isOwner && AccountApprovalStatus.fromId(it.accountStatus) == AccountApprovalStatus.APPROVED
            }
            ApprovalDashboardQueue.MORE_INFO -> users.filter {
                !it.isOwner && AccountApprovalStatus.fromId(it.accountStatus) == AccountApprovalStatus.MORE_INFORMATION_REQUIRED
            }
            ApprovalDashboardQueue.REJECTED -> users.filter {
                !it.isOwner && AccountApprovalStatus.fromId(it.accountStatus) == AccountApprovalStatus.REJECTED
            }
            ApprovalDashboardQueue.SUSPENDED -> users.filter {
                !it.isOwner && AccountApprovalStatus.fromId(it.accountStatus) == AccountApprovalStatus.SUSPENDED
            }
            ApprovalDashboardQueue.OWNER_ACCOUNT -> ownerAccounts
            ApprovalDashboardQueue.ADMIN_MANAGEMENT -> users.filter { u ->
                !u.isOwner && (
                    !u.role.equals(AdminRole.USER.id, ignoreCase = true) ||
                        AccountApprovalStatus.fromId(u.accountStatus) == AccountApprovalStatus.APPROVED
                    )
            }.sortedByDescending { !it.role.equals(AdminRole.USER.id, ignoreCase = true) }
        }
        if (q.isBlank()) base else base.filter { u ->
            u.email.contains(q, ignoreCase = true) ||
                u.displayName.contains(q, ignoreCase = true) ||
                u.userId.contains(q, ignoreCase = true) ||
                u.loginMethod.contains(q, ignoreCase = true)
        }
    }
    val paged = remember(filtered, page) {
        val safePage = page.coerceIn(0, ((filtered.size - 1).coerceAtLeast(0)) / ADMIN_PAGE_SIZE)
        filtered.drop(safePage * ADMIN_PAGE_SIZE).take(ADMIN_PAGE_SIZE)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminSectionHeader(
            sectionNumber = 3,
            title = "User Registration Approval",
            subtitle = "Strict onboarding gate: approve, reject, request info, suspend, restore users & inspect Owner/Admin privileges.",
            badge = "$pendingCount Pending"
        )

        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .testTag("admin_approval_queue_tabs"),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ApprovalDashboardQueue.entries.forEach { queue ->
                val count = when (queue) {
                    ApprovalDashboardQueue.PENDING -> users.count { !it.isOwner && AccountApprovalStatus.fromId(it.accountStatus) == AccountApprovalStatus.PENDING }
                    ApprovalDashboardQueue.APPROVED -> users.count { !it.isOwner && AccountApprovalStatus.fromId(it.accountStatus) == AccountApprovalStatus.APPROVED }
                    ApprovalDashboardQueue.MORE_INFO -> users.count { !it.isOwner && AccountApprovalStatus.fromId(it.accountStatus) == AccountApprovalStatus.MORE_INFORMATION_REQUIRED }
                    ApprovalDashboardQueue.REJECTED -> users.count { !it.isOwner && AccountApprovalStatus.fromId(it.accountStatus) == AccountApprovalStatus.REJECTED }
                    ApprovalDashboardQueue.SUSPENDED -> users.count { !it.isOwner && AccountApprovalStatus.fromId(it.accountStatus) == AccountApprovalStatus.SUSPENDED }
                    ApprovalDashboardQueue.OWNER_ACCOUNT -> ownerAccounts.size
                    ApprovalDashboardQueue.ADMIN_MANAGEMENT -> users.count { !it.isOwner && !it.role.equals(AdminRole.USER.id, ignoreCase = true) }
                }
                FilterChip(
                    selected = selectedQueue == queue,
                    onClick = { selectedQueue = queue; page = 0 },
                    label = { AnimatedRollingMetricText(text = "${queue.label} ($count)", fontSize = 11.sp) },
                    modifier = Modifier.testTag("admin_approval_tab_${queue.id.lowercase()}")
                )
            }
        }

        AdminSearchBox(
            value = search,
            onValueChange = { search = it; page = 0 },
            placeholder = "Search by name, email, login method, or UID...",
            testTag = "admin_approval_search_input"
        )

        if (selectedQueue != ApprovalDashboardQueue.OWNER_ACCOUNT && selectedQueue != ApprovalDashboardQueue.ADMIN_MANAGEMENT) {
            OutlinedTextField(
                value = reasonDraft,
                onValueChange = { reasonDraft = it },
                label = { Text("Audit Reason / Admin Note (required for Reject, Suspend, More Info)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_approval_reason_input")
            )
        }

        if (selectedQueue == ApprovalDashboardQueue.ADMIN_MANAGEMENT && !adminRole.canManageRolesAndOwnerSettings()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AerovantViolet.copy(alpha = 0.14f)),
                border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = "Read-only view: Only the verified Owner account can appoint or revoke Admin privileges or modify staff roles.",
                    color = colorScheme.onSurface,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        AdminPaginationBar(
            currentPage = page,
            totalItems = filtered.size,
            pageSize = ADMIN_PAGE_SIZE,
            onPageChange = { page = it }
        )

        if (paged.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = "No accounts currently in ${selectedQueue.label}.",
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            paged.forEach { u ->
                val isOwnerDoc = u.isOwner || u.role.equals(AdminRole.OWNER.id, ignoreCase = true)
                val normalizedStatus = if (isOwnerDoc) AccountApprovalStatus.APPROVED else AccountApprovalStatus.fromId(u.accountStatus)
                val statusColor = when (normalizedStatus) {
                    AccountApprovalStatus.APPROVED -> AerovantEmerald
                    AccountApprovalStatus.PENDING -> AerovantAmber
                    AccountApprovalStatus.MORE_INFORMATION_REQUIRED -> AerovantCyan
                    AccountApprovalStatus.REJECTED, AccountApprovalStatus.SUSPENDED -> AerovantRose
                }
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (isOwnerDoc) AerovantViolet.copy(alpha = 0.7f) else colorScheme.outline.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = u.displayName.ifBlank { u.email.ifBlank { u.userId } },
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = if (isOwnerDoc) "OWNER • PERMANENT" else normalizedStatus.id,
                                color = if (isOwnerDoc) AerovantViolet else statusColor,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            )
                        }
                        Text(
                            text = "Email: ${u.email} • Role: ${u.role.uppercase()} • Login: ${u.loginMethod.ifBlank { "Google" }}",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                        if (u.accountStatusReason.isNotBlank() && !isOwnerDoc) {
                            Text("Admin note: ${u.accountStatusReason}", color = AerovantAmber, fontSize = 11.sp)
                        }

                        if (isOwnerDoc) {
                            Text(
                                text = "Permanent Owner Entitlements: ALL PLANS • ALL CURRENT & FUTURE THEMES • ALL CURRENT & FUTURE ICONS • FULL ADMIN PANEL • NO PAYMENT OR APPROVAL REQUIRED.",
                                color = AerovantCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Protected at server & security-rules level: normal Admins cannot suspend, reject, or alter Owner privileges.",
                                color = AerovantViolet,
                                fontSize = 10.sp
                            )
                        } else if (selectedQueue == ApprovalDashboardQueue.ADMIN_MANAGEMENT) {
                            if (adminRole.canManageRolesAndOwnerSettings()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        AdminRole.USER,
                                        AdminRole.CONTENT_MANAGER,
                                        AdminRole.SUPPORT,
                                        AdminRole.ADMIN
                                    ).forEach { targetRole ->
                                        val isCurrent = u.role.equals(targetRole.id, ignoreCase = true)
                                        OutlinedButton(
                                            onClick = {
                                                onRequestConfirm(
                                                    PendingSensitiveAction(
                                                        title = "Assign Staff Role",
                                                        description = "Change role of ${u.displayName.ifBlank { u.email }} to ${targetRole.label}? Audited under Owner authority.",
                                                        confirmLabel = "Assign ${targetRole.label}",
                                                        isDestructive = targetRole == AdminRole.ADMIN || targetRole == AdminRole.USER,
                                                        onConfirm = { onAssignStaffRole(u, targetRole) }
                                                    )
                                                )
                                            },
                                            enabled = !isCurrent,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(targetRole.label, fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (normalizedStatus == AccountApprovalStatus.PENDING) {
                                    Button(
                                        onClick = {
                                            onRequestConfirm(
                                                PendingSensitiveAction(
                                                    title = "Approve Account",
                                                    description = "Approve registration for ${u.email.ifBlank { u.userId }} and grant app access?",
                                                    confirmLabel = "Approve",
                                                    onConfirm = {
                                                        onUpdateAccountStatus(
                                                            u,
                                                            AccountApprovalStatus.APPROVED,
                                                            reasonDraft.ifBlank { "Approved by Admin" },
                                                            false
                                                        )
                                                    }
                                                )
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = AerovantEmerald),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) { Text("Approve", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                }

                                if (normalizedStatus == AccountApprovalStatus.REJECTED ||
                                    normalizedStatus == AccountApprovalStatus.SUSPENDED ||
                                    normalizedStatus == AccountApprovalStatus.MORE_INFORMATION_REQUIRED
                                ) {
                                    Button(
                                        onClick = {
                                            onRequestConfirm(
                                                PendingSensitiveAction(
                                                    title = "Restore User Account",
                                                    description = "Restore ${u.email.ifBlank { u.userId }} to APPROVED status?",
                                                    confirmLabel = "Restore Access",
                                                    onConfirm = {
                                                        onUpdateAccountStatus(
                                                            u,
                                                            AccountApprovalStatus.APPROVED,
                                                            reasonDraft.ifBlank { "Restored by Admin" },
                                                            true
                                                        )
                                                    }
                                                )
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = AerovantCyan),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) { Text("Restore", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black) }
                                }

                                if (normalizedStatus != AccountApprovalStatus.MORE_INFORMATION_REQUIRED) {
                                    OutlinedButton(
                                        onClick = {
                                            onRequestConfirm(
                                                PendingSensitiveAction(
                                                    title = "Request More Information",
                                                    description = "Mark ${u.email.ifBlank { u.userId }} as More Info Required? Reason: ${reasonDraft.ifBlank { "(required - enter reason above)" }}",
                                                    confirmLabel = "Send Request",
                                                    onConfirm = {
                                                        onUpdateAccountStatus(
                                                            u,
                                                            AccountApprovalStatus.MORE_INFORMATION_REQUIRED,
                                                            reasonDraft,
                                                            false
                                                        )
                                                    }
                                                )
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("More Info", fontSize = 11.sp) }
                                }

                                if (normalizedStatus != AccountApprovalStatus.REJECTED) {
                                    OutlinedButton(
                                        onClick = {
                                            onRequestConfirm(
                                                PendingSensitiveAction(
                                                    title = "Reject Registration",
                                                    description = "Reject account for ${u.email.ifBlank { u.userId }}? Reason: ${reasonDraft.ifBlank { "(required - enter reason above)" }}",
                                                    confirmLabel = "Reject",
                                                    isDestructive = true,
                                                    onConfirm = {
                                                        onUpdateAccountStatus(
                                                            u,
                                                            AccountApprovalStatus.REJECTED,
                                                            reasonDraft,
                                                            false
                                                        )
                                                    }
                                                )
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("Reject", color = AerovantRose, fontSize = 11.sp) }
                                }

                                if (normalizedStatus != AccountApprovalStatus.SUSPENDED) {
                                    OutlinedButton(
                                        onClick = {
                                            onRequestConfirm(
                                                PendingSensitiveAction(
                                                    title = "Suspend User Account",
                                                    description = "Suspend access for ${u.email.ifBlank { u.userId }}? Reason: ${reasonDraft.ifBlank { "(required - enter reason above)" }}",
                                                    confirmLabel = "Suspend",
                                                    isDestructive = true,
                                                    onConfirm = {
                                                        onUpdateAccountStatus(
                                                            u,
                                                            AccountApprovalStatus.SUSPENDED,
                                                            reasonDraft,
                                                            false
                                                        )
                                                    }
                                                )
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("Suspend", color = AerovantAmber, fontSize = 11.sp) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// SECTION 4: SUBSCRIPTION MANAGEMENT
// =========================================================================
@Composable
fun AdminSectionSubscriptions(
    users: List<UserWallet>,
    onRequestConfirm: (PendingSensitiveAction) -> Unit,
    onUpdateSubscription: (UserWallet, SubscriptionTier, Int, String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var search by remember { mutableStateOf("") }
    var durationDaysInput by remember { mutableStateOf("30") }
    var reasonInput by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(0) }

    val filtered = remember(users, search) {
        val q = search.trim()
        users.filter { u ->
            !u.isOwner && (q.isBlank() || u.email.contains(q, true) || u.displayName.contains(q, true) || u.userId.contains(q, true))
        }
    }
    val paged = remember(filtered, page) {
        val safePage = page.coerceIn(0, ((filtered.size - 1).coerceAtLeast(0)) / ADMIN_PAGE_SIZE)
        filtered.drop(safePage * ADMIN_PAGE_SIZE).take(ADMIN_PAGE_SIZE)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminSectionHeader(
            sectionNumber = 4,
            title = "Subscription Management",
            subtitle = "Inspect active plans and apply verified upgrades, renewals, or revocations directly in Firestore.",
            badge = "${users.count { SubscriptionTier.fromId(it.planId).isPro }} Active Paid"
        )

        AdminSearchBox(value = search, onValueChange = { search = it; page = 0 }, placeholder = "Search subscriber by email or UID...", testTag = "admin_sub_search_input")

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = durationDaysInput,
                onValueChange = { durationDaysInput = it.filter(Char::isDigit).take(4) },
                label = { Text("Days") },
                singleLine = true,
                modifier = Modifier.weight(0.32f)
            )
            OutlinedTextField(
                value = reasonInput,
                onValueChange = { reasonInput = it },
                label = { Text("Audit Reason (min 4 chars)") },
                singleLine = true,
                modifier = Modifier.weight(0.68f).testTag("admin_sub_reason_input")
            )
        }

        AdminPaginationBar(currentPage = page, totalItems = filtered.size, pageSize = ADMIN_PAGE_SIZE, onPageChange = { page = it })

        paged.forEach { u ->
            val currentTier = SubscriptionTier.fromId(u.planId)
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(u.displayName.ifBlank { u.email.ifBlank { u.userId } }, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
                        Text(currentTier.displayName, color = if (currentTier.isPro) AerovantViolet else colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SubscriptionTier.entries.forEach { tier ->
                            FilterChip(
                                selected = currentTier == tier,
                                onClick = {
                                    val days = durationDaysInput.toIntOrNull() ?: if (tier == SubscriptionTier.ONE_DAY) 1 else 30
                                    onRequestConfirm(
                                        PendingSensitiveAction(
                                            title = "Update Subscription Tier",
                                            description = "Set ${u.email.ifBlank { u.userId }} from ${currentTier.displayName} to ${tier.displayName} ($days days)?",
                                            confirmLabel = "Apply ${tier.displayName}",
                                            isDestructive = tier == SubscriptionTier.FREE,
                                            onConfirm = { onUpdateSubscription(u, tier, days, reasonInput) }
                                        )
                                    )
                                },
                                label = { Text(tier.displayName, fontSize = 10.sp) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// SECTION 5: PAYMENT VERIFICATION
// =========================================================================
@Composable
fun AdminSectionPaymentVerification(
    adminRole: AdminRole,
    paymentRequests: List<PaymentRequest>,
    paymentConfig: PaymentConfig,
    onRequestConfirm: (PendingSensitiveAction) -> Unit,
    onApprove: (PaymentRequest) -> Unit,
    onReject: (PaymentRequest, String) -> Unit,
    onRequestMoreInfo: (PaymentRequest, String) -> Unit,
    onRefund: (PaymentRequest, String) -> Unit,
    onSavePaymentConfig: (PaymentConfig) -> Unit,
    onReconcileCustomImportEntitlements: () -> Unit = {}
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminSectionHeader(
            sectionNumber = 5,
            title = "Payment Verification",
            subtitle = "Verify manual UPI UTRs atomically (duplicate UTRs blocked), issue refunds & manage merchant UPI config.",
            badge = "${paymentRequests.count { it.status == PaymentRequestStatus.PENDING.id }} Pending"
        )
        AdminPaymentsPanel(
            adminRole = adminRole,
            paymentRequests = paymentRequests,
            paymentConfig = paymentConfig,
            onApprove = { req ->
                onRequestConfirm(
                    PendingSensitiveAction(
                        title = "Approve UPI Payment",
                        description = "Verify UTR ${req.utr} (₹${req.amountInr}) and activate '${req.productName}' for ${req.userEmail.ifBlank { req.userId }}?",
                        confirmLabel = "Approve & Activate",
                        onConfirm = { onApprove(req) }
                    )
                )
            },
            onReject = { req, reason ->
                onRequestConfirm(
                    PendingSensitiveAction(
                        title = "Reject UPI Payment",
                        description = "Reject Order ${req.orderId} (UTR ${req.utr})? Reason: $reason",
                        confirmLabel = "Reject Payment",
                        isDestructive = true,
                        onConfirm = { onReject(req, reason) }
                    )
                )
            },
            onRequestMoreInfo = onRequestMoreInfo,
            onRefund = { req, reason ->
                onRequestConfirm(
                    PendingSensitiveAction(
                        title = "Mark Payment Refunded",
                        description = "Mark Order ${req.orderId} (₹${req.amountInr}) as Refunded? Reason: $reason",
                        confirmLabel = "Mark Refunded",
                        isDestructive = true,
                        onConfirm = { onRefund(req, reason) }
                    )
                )
            },
            onSavePaymentConfig = { cfg ->
                onRequestConfirm(
                    PendingSensitiveAction(
                        title = "Save Merchant UPI Configuration",
                        description = "Update merchant UPI ID to '${cfg.upiId}' and display name to '${cfg.merchantDisplayName}'?",
                        confirmLabel = "Save UPI Config",
                        onConfirm = { onSavePaymentConfig(cfg) }
                    )
                )
            },
            onReconcileCustomImportEntitlements = {
                onRequestConfirm(
                    PendingSensitiveAction(
                        title = "Reconcile Custom Import Entitlements",
                        description = "Scan past approved custom_import payment requests in Firestore and restore any missing user entitlement documents or wallet flags?",
                        confirmLabel = "Run Reconciliation",
                        onConfirm = onReconcileCustomImportEntitlements
                    )
                )
            }
        )
    }
}

// =========================================================================
// SECTION 6: CREDITS MANAGEMENT
// =========================================================================
@Composable
fun AdminSectionCredits(
    users: List<UserWallet>,
    onRequestConfirm: (PendingSensitiveAction) -> Unit,
    onAdjustCredits: (UserWallet, Int, String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var search by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("100") }
    var reasonInput by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(0) }

    val totalCirculating = remember(users) { users.filter { !it.isOwner }.sumOf { it.creditsBalance.toLong() } }
    val filtered = remember(users, search) {
        val q = search.trim()
        users.filter { u ->
            !u.isOwner && (q.isBlank() || u.email.contains(q, true) || u.displayName.contains(q, true) || u.userId.contains(q, true))
        }
    }
    val paged = remember(filtered, page) {
        val safePage = page.coerceIn(0, ((filtered.size - 1).coerceAtLeast(0)) / ADMIN_PAGE_SIZE)
        filtered.drop(safePage * ADMIN_PAGE_SIZE).take(ADMIN_PAGE_SIZE)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminSectionHeader(
            sectionNumber = 6,
            title = "Credits Management",
            subtitle = "Atomically grant or deduct user credits with mandatory audit trail entries.",
            badge = "$totalCirculating Cr Total"
        )

        AdminSearchBox(value = search, onValueChange = { search = it; page = 0 }, placeholder = "Search user to adjust credits...", testTag = "admin_credits_search_input")

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = amountInput,
                onValueChange = { amountInput = it.filter { ch -> ch.isDigit() || ch == '-' }.take(7) },
                label = { Text("Delta (+/-)") },
                singleLine = true,
                modifier = Modifier.weight(0.35f).testTag("admin_credits_amount_input")
            )
            OutlinedTextField(
                value = reasonInput,
                onValueChange = { reasonInput = it },
                label = { Text("Audit Reason (min 4 chars)") },
                singleLine = true,
                modifier = Modifier.weight(0.65f).testTag("admin_credits_reason_input")
            )
        }

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(50, 100, 500, 1000, -50).forEach { preset ->
                FilterChip(
                    selected = amountInput == preset.toString(),
                    onClick = { amountInput = preset.toString() },
                    label = { Text(if (preset > 0) "+$preset Cr" else "$preset Cr", fontSize = 11.sp) }
                )
            }
        }

        AdminPaginationBar(currentPage = page, totalItems = filtered.size, pageSize = ADMIN_PAGE_SIZE, onPageChange = { page = it })

        paged.forEach { u ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(u.displayName.ifBlank { u.email.ifBlank { u.userId } }, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
                        Text("Balance: ${u.creditsBalance} Cr • Spent: ${u.lifetimeCreditsSpent} Cr", color = colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    }
                    Button(
                        onClick = {
                            val delta = amountInput.toIntOrNull() ?: 0
                            onRequestConfirm(
                                PendingSensitiveAction(
                                    title = if (delta >= 0) "Grant Credits" else "Deduct Credits",
                                    description = "Apply $delta credits to ${u.email.ifBlank { u.userId }} (Current: ${u.creditsBalance})? Reason: $reasonInput",
                                    confirmLabel = "Apply $delta Cr",
                                    isDestructive = delta < 0,
                                    onConfirm = { onAdjustCredits(u, delta, reasonInput) }
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Apply", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// =========================================================================
// SECTION 7: REWARDED ADS MANAGEMENT
// =========================================================================
@Composable
fun AdminSectionRewardedAds(
    platformConfig: PlatformAdminConfig,
    onRequestConfirm: (PendingSensitiveAction) -> Unit,
    onSavePlatformConfig: (PlatformAdminConfig) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var enabled by remember(platformConfig.rewardedAdsEnabled) { mutableStateOf(platformConfig.rewardedAdsEnabled) }
    var adsPerTheme by remember(platformConfig.rewardedAdsPerTheme) { mutableStateOf(platformConfig.rewardedAdsPerTheme.toString()) }
    var maxAdsPerDay by remember(platformConfig.maxRewardedAdsPerDay) { mutableStateOf(platformConfig.maxRewardedAdsPerDay.toString()) }
    var policyNote by remember(platformConfig.adPlacementsNote) { mutableStateOf(platformConfig.adPlacementsNote) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AdminSectionHeader(
            sectionNumber = 7,
            title = "Rewarded Ads Management",
            subtitle = "Configure rewarded ad theme unlock thresholds, daily user limits, and placement rules.",
            badge = if (enabled) "Active" else "Paused"
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
            border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Rewarded Ad Theme Unlocks", fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                        Text("Allow users to watch rewarded ads for standard themes & credits.", fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = adsPerTheme,
                        onValueChange = { adsPerTheme = it.filter(Char::isDigit).take(2) },
                        label = { Text("Ads per Theme") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxAdsPerDay,
                        onValueChange = { maxAdsPerDay = it.filter(Char::isDigit).take(2) },
                        label = { Text("Max Ads / Day") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = policyNote,
                    onValueChange = { policyNote = it },
                    label = { Text("Ad Placements & Compliance Note") },
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val updated = platformConfig.copy(
                            rewardedAdsEnabled = enabled,
                            rewardedAdsPerTheme = (adsPerTheme.toIntOrNull() ?: 10).coerceIn(1, 50),
                            maxRewardedAdsPerDay = (maxAdsPerDay.toIntOrNull() ?: 10).coerceIn(1, 50),
                            adPlacementsNote = policyNote.trim()
                        )
                        onRequestConfirm(
                            PendingSensitiveAction(
                                title = "Save Rewarded Ads Policy",
                                description = "Update Rewarded Ads config (enabled=$enabled, ads/theme=${updated.rewardedAdsPerTheme}, max/day=${updated.maxRewardedAdsPerDay})?",
                                confirmLabel = "Save Ad Settings",
                                onConfirm = { onSavePlatformConfig(updated) }
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_save_ads_config_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue)
                ) {
                    Text("Save Rewarded Ads Settings", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
