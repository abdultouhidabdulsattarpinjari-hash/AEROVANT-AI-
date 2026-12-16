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
import com.example.model.AccountDeletionRequest
import com.example.model.AdminBroadcastNotification
import com.example.model.AdminRole
import com.example.model.AuditLogEntry
import com.example.model.PaymentRequest
import com.example.model.PaymentRequestStatus
import com.example.model.PendingSensitiveAction
import com.example.model.PlatformAdminConfig
import com.example.model.SupportTicket
import com.example.ui.components.AdminBarChartCard
import com.example.ui.components.AdminChartBar
import com.example.ui.components.AdminKpiTile
import com.example.ui.components.AdminPaginationBar
import com.example.ui.components.AdminRoleRestrictedCard
import com.example.ui.components.AdminSearchBox
import com.example.ui.components.AdminSectionHeader
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantRose
import com.example.ui.theme.AerovantViolet

private const val LOGS_PAGE_SIZE = 10

// =========================================================================
// SECTION 15: LAUNCH DATE MANAGEMENT (Owner Master Exclusive)
// =========================================================================
@Composable
fun AdminSectionLaunchDate(
    adminRole: AdminRole,
    platformConfig: PlatformAdminConfig,
    onRequestConfirm: (PendingSensitiveAction) -> Unit,
    onSavePlatformConfig: (PlatformAdminConfig) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    if (!adminRole.canManageRolesAndOwnerSettings()) {
        AdminRoleRestrictedCard(requiredRoleLabel = "Owner Master", sectionTitle = "Launch Date Management")
        return
    }

    var launchYear by remember(platformConfig.officialLaunchYear) { mutableStateOf(platformConfig.officialLaunchYear.toString()) }
    var launchDate by remember(platformConfig.officialLaunchDate) { mutableStateOf(platformConfig.officialLaunchDate) }
    var betaDate by remember(platformConfig.betaReleaseDate) { mutableStateOf(platformConfig.betaReleaseDate) }
    var comingSoonMsg by remember(platformConfig.comingSoonAnnouncement) { mutableStateOf(platformConfig.comingSoonAnnouncement) }
    var publicReleaseMsg by remember(platformConfig.publicReleaseAnnouncement) { mutableStateOf(platformConfig.publicReleaseAnnouncement) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AdminSectionHeader(
            sectionNumber = 15,
            title = "Launch Date Management",
            subtitle = "Configure the official public Google Play launch schedule displayed on the AAHAD 07 splash screen & roadmap.",
            badge = platformConfig.officialLaunchDate
        )

        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colorScheme.surface), border = BorderStroke(1.dp, AerovantAmber.copy(alpha = 0.45f))) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = launchYear,
                        onValueChange = { launchYear = it.filter(Char::isDigit).take(4) },
                        label = { Text("Launch Year") },
                        singleLine = true,
                        modifier = Modifier.weight(0.35f)
                    )
                    OutlinedTextField(
                        value = launchDate,
                        onValueChange = { launchDate = it },
                        label = { Text("Official Public Launch Date") },
                        singleLine = true,
                        modifier = Modifier.weight(0.65f).testTag("admin_launch_date_input")
                    )
                }
                OutlinedTextField(
                    value = betaDate,
                    onValueChange = { betaDate = it },
                    label = { Text("Beta Release Window") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = comingSoonMsg,
                    onValueChange = { comingSoonMsg = it },
                    label = { Text("Coming Soon Roadmap Notice") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = publicReleaseMsg,
                    onValueChange = { publicReleaseMsg = it },
                    label = { Text("Public Launch Headline") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val updated = platformConfig.copy(
                            officialLaunchYear = (launchYear.toIntOrNull() ?: 2027).coerceIn(2027, 2035),
                            officialLaunchDate = launchDate.trim().ifBlank { "2 December 2027" },
                            betaReleaseDate = betaDate.trim().ifBlank { "November 2027" },
                            comingSoonAnnouncement = comingSoonMsg.trim(),
                            publicReleaseAnnouncement = publicReleaseMsg.trim()
                        )
                        onRequestConfirm(
                            PendingSensitiveAction(
                                title = "Update Official Launch Schedule",
                                description = "Publish Official Launch Date '${updated.officialLaunchDate}' (Year ${updated.officialLaunchYear}) live across the app?",
                                confirmLabel = "Publish Launch Date",
                                onConfirm = { onSavePlatformConfig(updated) }
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_save_launch_date_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantAmber, contentColor = Color(0xFF0A0E17))
                ) {
                    Text("Save Official Launch Schedule", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// =========================================================================
// SECTION 16: APP ANNOUNCEMENT MANAGEMENT
// =========================================================================
@Composable
fun AdminSectionAnnouncements(
    platformConfig: PlatformAdminConfig,
    onRequestConfirm: (PendingSensitiveAction) -> Unit,
    onSavePlatformConfig: (PlatformAdminConfig) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var bannerActive by remember(platformConfig.announcementActive) { mutableStateOf(platformConfig.announcementActive) }
    var bannerText by remember(platformConfig.announcementBanner) { mutableStateOf(platformConfig.announcementBanner) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AdminSectionHeader(
            sectionNumber = 16,
            title = "App Announcement Management",
            subtitle = "Control the global in-app announcement banner displayed across the Dashboard.",
            badge = if (bannerActive) "Visible" else "Hidden"
        )

        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colorScheme.surface), border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.5f))) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Show Global Announcement Banner", fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                    Switch(checked = bannerActive, onCheckedChange = { bannerActive = it })
                }
                OutlinedTextField(
                    value = bannerText,
                    onValueChange = { bannerText = it.take(240) },
                    label = { Text("Announcement Text (max 240 chars)") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_announcement_input")
                )
                if (bannerActive && bannerText.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(10.dp), color = AerovantCyan.copy(alpha = 0.14f), border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.4f))) {
                        Text("Live Preview: $bannerText", color = AerovantCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(10.dp))
                    }
                }
                Button(
                    onClick = {
                        val updated = platformConfig.copy(
                            announcementActive = bannerActive,
                            announcementBanner = if (bannerActive) bannerText.trim() else ""
                        )
                        onRequestConfirm(
                            PendingSensitiveAction(
                                title = "Publish Global Announcement",
                                description = if (bannerActive) "Display announcement banner live to all signed-in users?" else "Hide global announcement banner?",
                                confirmLabel = "Save Announcement",
                                onConfirm = { onSavePlatformConfig(updated) }
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_save_announcement_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue)
                ) {
                    Text("Save Announcement Banner", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// =========================================================================
// SECTION 17: NOTIFICATIONS MANAGEMENT
// =========================================================================
@Composable
fun AdminSectionNotifications(
    notifications: List<AdminBroadcastNotification>,
    onRequestConfirm: (PendingSensitiveAction) -> Unit,
    onPublishNotification: (title: String, body: String, audience: String, priority: String) -> Unit,
    onToggleActive: (AdminBroadcastNotification, Boolean) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var titleInput by remember { mutableStateOf("") }
    var bodyInput by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf("ALL") }
    var priority by remember { mutableStateOf("NORMAL") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AdminSectionHeader(
            sectionNumber = 17,
            title = "Notifications Management",
            subtitle = "Compose and broadcast verified Firestore notifications by user audience & priority.",
            badge = "${notifications.count { it.active }} Active"
        )

        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colorScheme.surface), border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.5f))) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("COMPOSE BROADCAST", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it.take(140) },
                    label = { Text("Notification Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_notif_title_input")
                )
                OutlinedTextField(
                    value = bodyInput,
                    onValueChange = { bodyInput = it.take(1000) },
                    label = { Text("Notification Message Body") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_notif_body_input")
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL", "FREE", "PRO", "PENDING").forEach { aud ->
                        FilterChip(selected = audience == aud, onClick = { audience = aud }, label = { Text("Audience: $aud", fontSize = 10.sp) })
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("NORMAL", "HIGH", "CRITICAL").forEach { prio ->
                        FilterChip(selected = priority == prio, onClick = { priority = prio }, label = { Text(prio, fontSize = 10.sp) })
                    }
                }
                Button(
                    onClick = {
                        onRequestConfirm(
                            PendingSensitiveAction(
                                title = "Publish Broadcast Notification",
                                description = "Publish '${titleInput.trim()}' to $audience users with $priority priority?",
                                confirmLabel = "Publish Now",
                                onConfirm = {
                                    onPublishNotification(titleInput, bodyInput, audience, priority)
                                    titleInput = ""
                                    bodyInput = ""
                                }
                            )
                        )
                    },
                    enabled = titleInput.trim().length >= 2 && bodyInput.trim().length >= 4,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_publish_notif_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantViolet)
                ) {
                    Text("Publish Notification", fontWeight = FontWeight.Bold)
                }
            }
        }

        notifications.forEach { n ->
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = colorScheme.surface), border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f))) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(n.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Text(if (n.active) "ACTIVE" else "ARCHIVED", color = if (n.active) AerovantEmerald else colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(n.body, color = colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Audience: ${n.audience} • Priority: ${n.priority}", color = colorScheme.primary, fontSize = 10.sp)
                        OutlinedButton(
                            onClick = { onToggleActive(n, !n.active) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(if (n.active) "Archive" else "Reactivate", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// SECTION 18: REPORTS & ANALYTICS (Revenue, Support Tickets, Deletion Queue)
// =========================================================================
@Composable
fun AdminSectionReportsAndAnalytics(
    payments: List<PaymentRequest>,
    tickets: List<SupportTicket>,
    deletions: List<AccountDeletionRequest>,
    onReplyTicket: (ticketId: String, reply: String, status: String) -> Unit,
    onProcessDeletion: (requestId: String, status: String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val approvedCount = remember(payments) { payments.count { it.status == PaymentRequestStatus.APPROVED.id } }
    val pendingCount = remember(payments) { payments.count { it.status == PaymentRequestStatus.PENDING.id } }
    val rejectedCount = remember(payments) { payments.count { it.status == PaymentRequestStatus.REJECTED.id } }
    val refundedCount = remember(payments) { payments.count { it.status == PaymentRequestStatus.REFUNDED.id } }
    val approvedRev = remember(payments) { payments.filter { it.status == PaymentRequestStatus.APPROVED.id }.sumOf { it.amountInr } }
    var ticketReplyDraft by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AdminSectionHeader(
            sectionNumber = 18,
            title = "Reports & Analytics",
            subtitle = "Financial verification breakdown, support inbox, and privacy account-deletion compliance.",
            badge = "₹$approvedRev Verified"
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminKpiTile("Approved Rev", "₹$approvedRev", AerovantEmerald, "$approvedCount orders", Modifier.weight(1f))
            AdminKpiTile("Support / Del", "${tickets.size} / ${deletions.size}", AerovantCyan, "Tickets / Deletions", Modifier.weight(1f))
        }

        AdminBarChartCard(
            title = "Payment Verification Funnel",
            subtitle = "Real status counts across ${payments.size} submitted UPI payment requests",
            bars = listOf(
                AdminChartBar("Approved", approvedCount.toFloat(), "$approvedCount", AerovantEmerald),
                AdminChartBar("Pending", pendingCount.toFloat(), "$pendingCount", AerovantAmber),
                AdminChartBar("Rejected", rejectedCount.toFloat(), "$rejectedCount", AerovantRose),
                AdminChartBar("Refunded", refundedCount.toFloat(), "$refundedCount", AerovantViolet)
            )
        )

        // Support Tickets Inbox
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colorScheme.surface), border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.5f))) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SUPPORT TICKETS (${tickets.size})", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = ticketReplyDraft,
                    onValueChange = { ticketReplyDraft = it },
                    label = { Text("Support Reply Draft") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (tickets.isEmpty()) {
                    Text("No open support tickets.", color = colorScheme.onSurfaceVariant, fontSize = 12.sp)
                } else {
                    tickets.take(6).forEach { t ->
                        Surface(shape = RoundedCornerShape(10.dp), color = colorScheme.surfaceVariant) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${t.subject} (${t.status})", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = colorScheme.onSurface)
                                Text("${t.userEmail}: ${t.message}", fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onReplyTicket(t.id, ticketReplyDraft.ifBlank { "Reviewed by support." }, "IN_PROGRESS") }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                        Text("In Progress", fontSize = 10.sp)
                                    }
                                    Button(onClick = { onReplyTicket(t.id, ticketReplyDraft.ifBlank { "Resolved by support." }, "RESOLVED") }, colors = ButtonDefaults.buttonColors(containerColor = AerovantEmerald), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                        Text("Resolve", fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Account Deletion Queue
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colorScheme.surface), border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.5f))) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ACCOUNT DELETION COMPLIANCE QUEUE (${deletions.size})", style = MaterialTheme.typography.labelSmall, color = AerovantRose, fontWeight = FontWeight.Bold)
                if (deletions.isEmpty()) {
                    Text("No account deletion requests queued.", color = colorScheme.onSurfaceVariant, fontSize = 12.sp)
                } else {
                    deletions.take(6).forEach { d ->
                        Surface(shape = RoundedCornerShape(10.dp), color = colorScheme.surfaceVariant) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${d.userEmail.ifBlank { d.userId }} • ${d.status}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = colorScheme.onSurface)
                                Text("Reason: ${d.reason.ifBlank { "Not specified" }}", fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onProcessDeletion(d.id, "PROCESSING") }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Text("Processing", fontSize = 10.sp) }
                                    Button(onClick = { onProcessDeletion(d.id, "COMPLETED") }, colors = ButtonDefaults.buttonColors(containerColor = AerovantRose), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Text("Complete", fontSize = 10.sp) }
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
// SECTION 19: ADMIN ACTIVITY LOGS (Immutable Searchable Audit Timeline)
// =========================================================================
@Composable
fun AdminSectionActivityLogs(
    auditLogs: List<AuditLogEntry>
) {
    val colorScheme = MaterialTheme.colorScheme
    var search by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(0) }

    val filtered = remember(auditLogs, search) {
        val q = search.trim()
        if (q.isBlank()) auditLogs else auditLogs.filter {
            it.action.contains(q, true) || it.details.contains(q, true) || it.actorRole.contains(q, true) || it.targetId.contains(q, true)
        }
    }
    val paged = remember(filtered, page) {
        val safePage = page.coerceIn(0, ((filtered.size - 1).coerceAtLeast(0)) / LOGS_PAGE_SIZE)
        filtered.drop(safePage * LOGS_PAGE_SIZE).take(LOGS_PAGE_SIZE)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminSectionHeader(
            sectionNumber = 19,
            title = "Admin Activity Logs",
            subtitle = "Immutable, append-only Firestore audit trail for every payment, user, role, credit, and config action.",
            badge = "${auditLogs.size} Events"
        )
        AdminSearchBox(value = search, onValueChange = { search = it; page = 0 }, placeholder = "Filter by action, role, target ID, or details...", testTag = "admin_audit_search")
        AdminPaginationBar(currentPage = page, totalItems = filtered.size, pageSize = LOGS_PAGE_SIZE, onPageChange = { page = it })

        if (paged.isEmpty()) {
            Text("No audit log records found.", color = colorScheme.onSurfaceVariant, fontSize = 12.sp)
        } else {
            paged.forEach { entry ->
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = colorScheme.surface), border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.4f))) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(entry.action, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = colorScheme.primary)
                            Text(entry.actorRole.uppercase(), fontWeight = FontWeight.Bold, fontSize = 10.sp, color = AerovantAmber)
                        }
                        Text(entry.details, color = colorScheme.onSurface, fontSize = 11.sp)
                        Text("Actor: ${entry.actorUid.take(16)} • Target: ${entry.targetId.take(24)}", color = colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

// =========================================================================
// SECTION 20: APP SETTINGS & SECURITY (Owner Master Exclusive)
// =========================================================================
@Composable
fun AdminSectionAppSettings(
    adminRole: AdminRole,
    platformConfig: PlatformAdminConfig,
    onRequestConfirm: (PendingSensitiveAction) -> Unit,
    onSavePlatformConfig: (PlatformAdminConfig) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    if (!adminRole.canManageRolesAndOwnerSettings()) {
        AdminRoleRestrictedCard(requiredRoleLabel = "Owner Master", sectionTitle = "App Settings")
        return
    }

    var maintenanceMode by remember(platformConfig.maintenanceMode) { mutableStateOf(platformConfig.maintenanceMode) }
    var maintenanceMsg by remember(platformConfig.maintenanceMessage) { mutableStateOf(platformConfig.maintenanceMessage) }
    var guestMode by remember(platformConfig.guestModeEnabled) { mutableStateOf(platformConfig.guestModeEnabled) }
    var requireApproval by remember(platformConfig.requireNewUserApproval) { mutableStateOf(platformConfig.requireNewUserApproval) }
    var minVersion by remember(platformConfig.minAppVersion) { mutableStateOf(platformConfig.minAppVersion) }
    var latestVersion by remember(platformConfig.latestAppVersion) { mutableStateOf(platformConfig.latestAppVersion) }
    var sessionTimeout by remember(platformConfig.adminSessionTimeoutMinutes) { mutableStateOf(platformConfig.adminSessionTimeoutMinutes.toString()) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AdminSectionHeader(
            sectionNumber = 20,
            title = "App Settings",
            subtitle = "Global maintenance lock, guest access policy, registration approval gate, versioning & admin re-auth window.",
            badge = if (maintenanceMode) "MAINTENANCE" else "LIVE"
        )

        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colorScheme.surface), border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.5f))) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Maintenance Mode", fontWeight = FontWeight.Bold, color = if (maintenanceMode) AerovantRose else colorScheme.onSurface)
                        Text("Lock regular users out while keeping Admin/Owner access open.", fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it })
                }
                OutlinedTextField(value = maintenanceMsg, onValueChange = { maintenanceMsg = it }, label = { Text("Maintenance Banner Message") }, modifier = Modifier.fillMaxWidth())

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Guest Mode Enabled", fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                        Text("Allow unauthenticated guest preview with strict guest limits.", fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = guestMode, onCheckedChange = { guestMode = it })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Require New User Registration Approval", fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                        Text("Hold newly signed-up accounts in the Approval Queue until verified.", fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = requireApproval, onCheckedChange = { requireApproval = it })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = minVersion, onValueChange = { minVersion = it }, label = { Text("Min Version") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = latestVersion, onValueChange = { latestVersion = it }, label = { Text("Latest Version") }, singleLine = true, modifier = Modifier.weight(1f))
                }

                OutlinedTextField(
                    value = sessionTimeout,
                    onValueChange = { sessionTimeout = it.filter(Char::isDigit).take(2) },
                    label = { Text("Admin Re-Authentication Timeout (5–60 min)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val updated = platformConfig.copy(
                            maintenanceMode = maintenanceMode,
                            maintenanceMessage = maintenanceMsg.trim(),
                            guestModeEnabled = guestMode,
                            requireNewUserApproval = requireApproval,
                            minAppVersion = minVersion.trim().ifBlank { "1.0.0" },
                            latestAppVersion = latestVersion.trim().ifBlank { "2.0.0" },
                            adminSessionTimeoutMinutes = (sessionTimeout.toIntOrNull() ?: 15).coerceIn(5, 60)
                        )
                        onRequestConfirm(
                            PendingSensitiveAction(
                                title = "Save Global App Settings",
                                description = "Apply platform settings (Maintenance=$maintenanceMode, Guest=$guestMode, ApprovalGate=$requireApproval, Re-auth=${updated.adminSessionTimeoutMinutes}m)?",
                                confirmLabel = "Save Settings",
                                isDestructive = maintenanceMode,
                                onConfirm = { onSavePlatformConfig(updated) }
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_save_app_settings_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = if (maintenanceMode) AerovantRose else AerovantElectricBlue)
                ) {
                    Text("Save Global App Settings", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
