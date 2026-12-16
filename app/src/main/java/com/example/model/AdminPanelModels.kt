package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AdminSectionGroup(val title: String) {
    EXECUTIVE("Executive & Analytics"),
    USERS_BILLING("Users, Billing & Ads"),
    AI_CATALOGS("AI Tools & Stores"),
    LAUNCH_COMMS("Launch & Comms"),
    SECURITY_SYSTEM("Audit & Settings")
}

/**
 * Complete 20-section AAHAD 07 Integrated Admin Dashboard taxonomy.
 * Each section enforces its minimum required RBAC role.
 */
enum class AdminDashboardSection(
    val number: Int,
    val id: String,
    val title: String,
    val shortTitle: String,
    val group: AdminSectionGroup,
    val minRole: AdminRole = AdminRole.ADMIN
) {
    OVERVIEW(1, "overview", "Dashboard Overview", "Overview", AdminSectionGroup.EXECUTIVE, AdminRole.CONTENT_MANAGER),
    USER_MANAGEMENT(2, "user_management", "User Management", "Users", AdminSectionGroup.USERS_BILLING, AdminRole.ADMIN),
    USER_APPROVAL(3, "user_approval", "User Registration Approval", "Approvals", AdminSectionGroup.USERS_BILLING, AdminRole.ADMIN),
    SUBSCRIPTIONS(4, "subscriptions", "Subscription Management", "Subscriptions", AdminSectionGroup.USERS_BILLING, AdminRole.ADMIN),
    PAYMENT_VERIFICATION(5, "payment_verification", "Payment Verification", "Payments", AdminSectionGroup.USERS_BILLING, AdminRole.ADMIN),
    ICON_PURCHASE_REQUESTS(6, "icon_purchase_requests", "Icon Purchase Requests", "Icon Orders", AdminSectionGroup.USERS_BILLING, AdminRole.ADMIN),
    CREDITS(7, "credits", "Credits Management", "Credits", AdminSectionGroup.USERS_BILLING, AdminRole.ADMIN),
    REWARDED_ADS(8, "rewarded_ads", "Rewarded Ads Management", "Rewarded Ads", AdminSectionGroup.USERS_BILLING, AdminRole.ADMIN),
    AI_TOOLS(9, "ai_tools", "AI Tools Management", "AI Tools", AdminSectionGroup.AI_CATALOGS, AdminRole.CONTENT_MANAGER),
    COMING_SOON_TOOLS(10, "coming_soon_tools", "Coming Soon Tools Management", "Coming Soon", AdminSectionGroup.AI_CATALOGS, AdminRole.CONTENT_MANAGER),
    STUDENT_ZONE(11, "student_zone", "Student Zone Management", "Student Zone", AdminSectionGroup.AI_CATALOGS, AdminRole.CONTENT_MANAGER),
    THEME_STORE(12, "theme_store", "Theme Store Management", "Theme Store", AdminSectionGroup.AI_CATALOGS, AdminRole.CONTENT_MANAGER),
    ICON_STORE(13, "icon_store", "App Icon Store Management", "Icon Store", AdminSectionGroup.AI_CATALOGS, AdminRole.CONTENT_MANAGER),
    AI_PROVIDERS(14, "ai_providers", "AI API Provider Management", "AI Providers", AdminSectionGroup.AI_CATALOGS, AdminRole.OWNER),
    API_USAGE_COST(15, "api_usage_cost", "API Usage & Cost Analytics", "API Usage", AdminSectionGroup.EXECUTIVE, AdminRole.ADMIN),
    LAUNCH_DATE(16, "launch_date", "Launch Date Management", "Launch Date", AdminSectionGroup.LAUNCH_COMMS, AdminRole.OWNER),
    ANNOUNCEMENTS(17, "announcements", "App Announcement Management", "Announcements", AdminSectionGroup.LAUNCH_COMMS, AdminRole.ADMIN),
    NOTIFICATIONS(18, "notifications", "Notifications Management", "Notifications", AdminSectionGroup.LAUNCH_COMMS, AdminRole.ADMIN),
    REPORTS_ANALYTICS(19, "reports_analytics", "Reports & Analytics", "Reports", AdminSectionGroup.EXECUTIVE, AdminRole.SUPPORT),
    ACTIVITY_LOGS(20, "activity_logs", "Admin Activity Logs", "Audit Logs", AdminSectionGroup.SECURITY_SYSTEM, AdminRole.ADMIN),
    APP_SETTINGS(21, "app_settings", "App Settings", "App Settings", AdminSectionGroup.SECURITY_SYSTEM, AdminRole.OWNER);

    fun isAccessibleBy(role: AdminRole): Boolean = role.level >= minRole.level

    companion object {
        val all20Sections: List<AdminDashboardSection> = entries.toList()
    }
}

/**
 * Real broadcast notification stored in Firestore `admin_notifications/{id}`.
 */
@Keep
@IgnoreExtraProperties
data class AdminBroadcastNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val audience: String = "ALL", // ALL, FREE, PRO, PENDING
    val priority: String = "NORMAL", // NORMAL, HIGH, CRITICAL
    val active: Boolean = true,
    val createdBy: String = "",
    val createdByRole: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/**
 * Tracks verified admin session freshness for re-authentication on sensitive mutations.
 */
data class AdminSessionState(
    val actorUid: String = "",
    val role: AdminRole = AdminRole.USER,
    val lastVerifiedAtMs: Long = 0L,
    val sessionTimeoutMinutes: Int = 15
) {
    fun isElevatedWindowValid(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (actorUid.isBlank() || !role.canAccessAdminPanel() || lastVerifiedAtMs <= 0L) return false
        val windowMs = sessionTimeoutMinutes.coerceIn(5, 60) * 60_000L
        return (nowMs - lastVerifiedAtMs) in 0L..windowMs
    }

    fun remainingMinutes(nowMs: Long = System.currentTimeMillis()): Int {
        if (!isElevatedWindowValid(nowMs)) return 0
        val windowMs = sessionTimeoutMinutes.coerceIn(5, 60) * 60_000L
        val remainingMs = (windowMs - (nowMs - lastVerifiedAtMs)).coerceAtLeast(0L)
        return ((remainingMs + 59_999L) / 60_000L).toInt()
    }
}

/**
 * Confirmation payload required before executing sensitive admin actions.
 */
data class PendingSensitiveAction(
    val title: String,
    val description: String,
    val confirmLabel: String = "Confirm",
    val isDestructive: Boolean = false,
    val requireFreshReauth: Boolean = true,
    val onConfirm: () -> Unit
)
