package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardMembership
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AuthRepository
import com.example.data.PlatformCommerceRepository
import com.example.model.AdminDashboardSection
import com.example.model.AdminRole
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
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 14 core dashboard modules showcased on the AAHAD 07 Admin Control Center access screen.
 * Each module maps directly to a live Firestore-backed section inside AdminScreen and enforces RBAC.
 */
data class AdminControlCenterModule(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetSection: AdminDashboardSection,
    val icon: ImageVector,
    val accentColor: Color
) {
    fun isAccessibleBy(role: AdminRole): Boolean = targetSection.isAccessibleBy(role)
}

object AdminControlCenterCatalog {
    val modules: List<AdminControlCenterModule> = listOf(
        AdminControlCenterModule(
            id = "mod_users_approvals",
            title = "Users & Approvals",
            subtitle = "Accounts, roles & registration queue",
            targetSection = AdminDashboardSection.USER_MANAGEMENT,
            icon = Icons.Rounded.Group,
            accentColor = AerovantElectricBlue
        ),
        AdminControlCenterModule(
            id = "mod_payments",
            title = "Payments",
            subtitle = "Manual UPI proof & receipt approvals",
            targetSection = AdminDashboardSection.PAYMENT_VERIFICATION,
            icon = Icons.Rounded.Payments,
            accentColor = AerovantEmerald
        ),
        AdminControlCenterModule(
            id = "mod_plans_subscriptions",
            title = "Plans & Subscriptions",
            subtitle = "Pro Lite, Pro, Ultra & Advanced tiers",
            targetSection = AdminDashboardSection.SUBSCRIPTIONS,
            icon = Icons.Rounded.CardMembership,
            accentColor = AerovantViolet
        ),
        AdminControlCenterModule(
            id = "mod_credits",
            title = "Credits",
            subtitle = "Atomic wallet credits & reward caps",
            targetSection = AdminDashboardSection.CREDITS,
            icon = Icons.Rounded.AccountBalanceWallet,
            accentColor = AerovantAmber
        ),
        AdminControlCenterModule(
            id = "mod_ai_tools",
            title = "AI Tools",
            subtitle = "88+ core AI tools toggle & control",
            targetSection = AdminDashboardSection.AI_TOOLS,
            icon = Icons.Rounded.AutoAwesome,
            accentColor = AerovantCyan
        ),
        AdminControlCenterModule(
            id = "mod_coming_soon",
            title = "Coming Soon Tools",
            subtitle = "120+ planned 2027 roadmap tools",
            targetSection = AdminDashboardSection.COMING_SOON_TOOLS,
            icon = Icons.Rounded.RocketLaunch,
            accentColor = Color(0xFF38BDF8)
        ),
        AdminControlCenterModule(
            id = "mod_student_zone",
            title = "Student Zone",
            subtitle = "100 study tools pricing & availability",
            targetSection = AdminDashboardSection.STUDENT_ZONE,
            icon = Icons.Rounded.School,
            accentColor = Color(0xFF818CF8)
        ),
        AdminControlCenterModule(
            id = "mod_icon_orders",
            title = "Icon Purchase Requests",
            subtitle = "Verify UPI & trigger instant launcher icon activation",
            targetSection = AdminDashboardSection.ICON_PURCHASE_REQUESTS,
            icon = Icons.Rounded.Palette,
            accentColor = AerovantCyan
        ),
        AdminControlCenterModule(
            id = "mod_themes_icons",
            title = "Themes & Icons",
            subtitle = "108+ premium themes & 50 app icons",
            targetSection = AdminDashboardSection.THEME_STORE,
            icon = Icons.Rounded.Palette,
            accentColor = Color(0xFFF472B6)
        ),
        AdminControlCenterModule(
            id = "mod_api_providers",
            title = "API Providers",
            subtitle = "Server-side AI provider routing",
            targetSection = AdminDashboardSection.AI_PROVIDERS,
            icon = Icons.Rounded.CloudSync,
            accentColor = AerovantAmber
        ),
        AdminControlCenterModule(
            id = "mod_analytics",
            title = "Analytics",
            subtitle = "API usage, revenue & growth charts",
            targetSection = AdminDashboardSection.API_USAGE_COST,
            icon = Icons.Rounded.Analytics,
            accentColor = AerovantCyan
        ),
        AdminControlCenterModule(
            id = "mod_notifications",
            title = "Notifications",
            subtitle = "Announcements & broadcast alerts",
            targetSection = AdminDashboardSection.NOTIFICATIONS,
            icon = Icons.Rounded.NotificationsActive,
            accentColor = AerovantElectricBlue
        ),
        AdminControlCenterModule(
            id = "mod_launch_date",
            title = "Launch Date",
            subtitle = "2 December 2027 Play Store schedule",
            targetSection = AdminDashboardSection.LAUNCH_DATE,
            icon = Icons.Rounded.CalendarMonth,
            accentColor = AerovantEmerald
        ),
        AdminControlCenterModule(
            id = "mod_admin_settings",
            title = "Admin Settings",
            subtitle = "Global switches, staff & maintenance",
            targetSection = AdminDashboardSection.APP_SETTINGS,
            icon = Icons.Rounded.Settings,
            accentColor = AerovantViolet
        ),
        AdminControlCenterModule(
            id = "mod_security_audit",
            title = "Security & Audit Logs",
            subtitle = "Immutable admin activity trail",
            targetSection = AdminDashboardSection.ACTIVITY_LOGS,
            icon = Icons.Rounded.History,
            accentColor = AerovantRose
        )
    )

    fun roleBadgeLabel(role: AdminRole): String = when (role) {
        AdminRole.OWNER -> "OWNER"
        AdminRole.ADMIN -> "ADMIN"
        AdminRole.SUPPORT -> "ADMIN • SUPPORT"
        AdminRole.CONTENT_MANAGER -> "ADMIN • CONTENT"
        AdminRole.USER -> "UNAUTHORIZED"
    }
}

private enum class AccessVerificationState {
    VERIFYING,
    AUTHORIZED,
    DENIED
}

/**
 * AAHAD 07 – Dedicated In-App Admin Panel Access Screen ("ADMIN CONTROL CENTER").
 *
 * Security Architecture (Defense in Depth):
 * - Never relies solely on hidden navigation entries.
 * - Re-verifies Firebase Auth token claims (forceRefresh = true) and Firestore server staff/owner
 *   registry every time this screen opens and before launching the integrated Admin Dashboard.
 * - Immediately denies unauthorized, signed-out, or guest sessions even if navigated to directly.
 */
@Composable
fun AdminAccessCenterScreen(
    currentUser: FirebaseUser?,
    initialRole: AdminRole,
    isGuestMode: Boolean,
    authRepo: AuthRepository?,
    commerceRepo: PlatformCommerceRepository?,
    onVerifiedRoleUpdated: (AdminRole) -> Unit = {},
    onOpenAdminDashboard: (AdminDashboardSection) -> Unit,
    onShowMessage: (String) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val scope = rememberCoroutineScope()
    var verificationState by remember {
        mutableStateOf(
            if (isGuestMode || currentUser == null) AccessVerificationState.DENIED
            else AccessVerificationState.VERIFYING
        )
    }
    var verifiedRole by remember { mutableStateOf(initialRole) }
    var lastVerifiedMs by remember { mutableLongStateOf(0L) }
    var denialReason by remember { mutableStateOf("Verified Owner or Authorized Admin credentials are required.") }
    var isLaunchingDashboard by remember { mutableStateOf(false) }

    suspend fun runServerRoleVerification(): AdminRole {
        if (isGuestMode || currentUser == null) {
            verifiedRole = AdminRole.USER
            verificationState = AccessVerificationState.DENIED
            denialReason = "Guest and signed-out sessions cannot access the Admin Control Center."
            return AdminRole.USER
        }
        verificationState = AccessVerificationState.VERIFYING
        return try {
            val freshClaims = authRepo?.fetchVerifiedClaims(currentUser, forceRefresh = true)
            val resolvedRole = when {
                commerceRepo != null && freshClaims != null ->
                    commerceRepo.verifyServerStaffRoleForUid(currentUser.uid, freshClaims)
                freshClaims != null ->
                    AdminRole.fromId(freshClaims.role)
                else -> initialRole
            }
            verifiedRole = resolvedRole
            onVerifiedRoleUpdated(resolvedRole)
            if (resolvedRole.canAccessAdminPanel()) {
                lastVerifiedMs = System.currentTimeMillis()
                verificationState = AccessVerificationState.AUTHORIZED
            } else {
                verificationState = AccessVerificationState.DENIED
                denialReason = "Backend verification confirmed this account does not hold OWNER or ADMIN privileges."
            }
            resolvedRole
        } catch (e: Exception) {
            // Fail closed on verification failure unless already holding verified claims in session
            verifiedRole = AdminRole.USER
            verificationState = AccessVerificationState.DENIED
            denialReason = "Unable to verify admin authorization with Firebase security backend."
            AdminRole.USER
        }
    }

    LaunchedEffect(currentUser?.uid, isGuestMode) {
        runServerRoleVerification()
    }

    val pulseTransition = rememberInfiniteTransition(label = "aahad_shield_glow")
    val glowPulse by pulseTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF040814),
            AerovantDeepNavy,
            Color(0xFF0C1230),
            Color(0xFF060918)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("admin_access_center_screen")
    ) {
        // Subtle ambient navy/blue/violet aura behind header
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AerovantElectricBlue.copy(alpha = 0.18f * glowPulse),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.22f, size.height * 0.14f),
                    radius = size.minDimension * 0.65f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AerovantViolet.copy(alpha = 0.18f * glowPulse),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.82f, size.height * 0.28f),
                    radius = size.minDimension * 0.6f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top bar with Back + AAHAD 07 brand mark + refresh verification
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_access_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Profile Settings",
                        tint = AerovantTextPrimary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = AerovantNavyCard.copy(alpha = 0.88f),
                    border = BorderStroke(
                        1.dp,
                        Brush.horizontalGradient(listOf(AerovantElectricBlue, AerovantViolet, AerovantCyan))
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = AerovantCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "AAHAD 07",
                            color = AerovantTextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.6.sp,
                            fontSize = 12.sp
                        )
                    }
                }

                IconButton(
                    onClick = {
                        scope.launch {
                            val role = runServerRoleVerification()
                            if (role.canAccessAdminPanel()) {
                                onShowMessage("Firebase role re-verified: ${AdminControlCenterCatalog.roleBadgeLabel(role)}")
                            }
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_access_reverify_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Re-verify Firebase admin authorization",
                        tint = AerovantCyan
                    )
                }
            }

            when (verificationState) {
                AccessVerificationState.VERIFYING -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                color = AerovantCyan,
                                trackColor = AerovantNavySurface,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "Verifying Secure Authorization…",
                                color = AerovantTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "Checking Firebase Authentication token & backend staff registry",
                                color = AerovantTextSecondary,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                AccessVerificationState.DENIED -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_access_denied_card"),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = AerovantNavyCard.copy(alpha = 0.94f)),
                            border = BorderStroke(1.dp, AerovantRose.copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(26.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(AerovantRose.copy(alpha = 0.14f))
                                        .border(1.5.dp, AerovantRose.copy(alpha = 0.6f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Block,
                                        contentDescription = "Unauthorized access blocked",
                                        tint = AerovantRose,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                Text(
                                    text = "ACCESS DENIED",
                                    color = AerovantRose,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.4.sp,
                                    fontSize = 18.sp
                                )
                                Text(
                                    text = denialReason,
                                    color = AerovantTextSecondary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 19.sp
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AerovantNavySurface,
                                    border = BorderStroke(1.dp, AerovantNavyBorder)
                                ) {
                                    Text(
                                        text = "Protected by Firebase Authentication & Server-Side RBAC",
                                        color = AerovantTextMuted,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                                OutlinedButton(
                                    onClick = onBack,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_access_denied_back_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, AerovantNavyBorder)
                                ) {
                                    Text("Return to App", color = AerovantTextPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                AccessVerificationState.AUTHORIZED -> {
                    val roleBadge = AdminControlCenterCatalog.roleBadgeLabel(verifiedRole)
                    val isOwner = verifiedRole == AdminRole.OWNER
                    val unlockedCount = AdminControlCenterCatalog.modules.count { it.isAccessibleBy(verifiedRole) }
                    val verifiedTimeLabel = remember(lastVerifiedMs) {
                        if (lastVerifiedMs > 0L) {
                            SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(lastVerifiedMs))
                        } else {
                            "Active"
                        }
                    }

                    fun launchSectionVerified(target: AdminDashboardSection) {
                        if (isLaunchingDashboard) return
                        if (!target.isAccessibleBy(verifiedRole)) {
                            onShowMessage("Restricted: ${target.title} requires Owner Master privileges.")
                            return
                        }
                        isLaunchingDashboard = true
                        scope.launch {
                            val liveRole = runServerRoleVerification()
                            isLaunchingDashboard = false
                            if (liveRole.canAccessAdminPanel() && target.isAccessibleBy(liveRole)) {
                                onOpenAdminDashboard(target)
                            } else {
                                onShowMessage("Access denied by backend role verification.")
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // 1. Hero Security Shield Card ("ADMIN CONTROL CENTER")
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(26.dp),
                                colors = CardDefaults.cardColors(containerColor = AerovantNavyCard.copy(alpha = 0.92f)),
                                border = BorderStroke(
                                    1.2.dp,
                                    Brush.linearGradient(
                                        listOf(
                                            AerovantElectricBlue.copy(alpha = 0.85f),
                                            AerovantViolet.copy(alpha = 0.85f),
                                            AerovantCyan.copy(alpha = 0.7f)
                                        )
                                    )
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 22.dp, vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Premium glowing shield emblem
                                    Box(
                                        modifier = Modifier.size(94.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        AerovantElectricBlue.copy(alpha = 0.36f * glowPulse),
                                                        AerovantViolet.copy(alpha = 0.22f * glowPulse),
                                                        Color.Transparent
                                                    )
                                                ),
                                                radius = size.minDimension / 2f
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(70.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(
                                                            Color(0xFF1D4ED8),
                                                            AerovantViolet,
                                                            Color(0xFF0E7490)
                                                        )
                                                    )
                                                )
                                                .border(
                                                    1.5.dp,
                                                    Brush.linearGradient(listOf(AerovantCyan, Color.White.copy(alpha = 0.55f), AerovantViolet)),
                                                    CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AdminPanelSettings,
                                                contentDescription = "AAHAD 07 Security Shield",
                                                tint = Color.White,
                                                modifier = Modifier.size(36.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "AAHAD 07 • INTERNAL OPERATIONS",
                                        color = AerovantCyan,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        letterSpacing = 1.8.sp
                                    )

                                    Text(
                                        text = "ADMIN CONTROL CENTER",
                                        color = AerovantTextPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 23.sp,
                                        letterSpacing = 0.9.sp,
                                        textAlign = TextAlign.Center
                                    )

                                    Text(
                                        text = "Secure App Management",
                                        color = AerovantTextSecondary,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        textAlign = TextAlign.Center
                                    )

                                    // Authorized Role + Secure Access Status badges
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isOwner) AerovantAmber.copy(alpha = 0.14f) else AerovantViolet.copy(alpha = 0.16f),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isOwner) AerovantAmber.copy(alpha = 0.6f) else AerovantViolet.copy(alpha = 0.6f)
                                            )
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "AUTHORIZED ROLE",
                                                    color = AerovantTextMuted,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.8.sp
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.VerifiedUser,
                                                        contentDescription = null,
                                                        tint = if (isOwner) AerovantAmber else AerovantCyan,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = roleBadge,
                                                        color = if (isOwner) AerovantAmber else AerovantTextPrimary,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 13.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.testTag("admin_access_role_badge")
                                                    )
                                                }
                                            }
                                        }

                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp),
                                            color = AerovantEmerald.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.5f))
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "SECURE ACCESS STATUS",
                                                    color = AerovantTextMuted,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.8.sp
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Security,
                                                        contentDescription = null,
                                                        tint = AerovantEmerald,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = "VERIFIED • $verifiedTimeLabel",
                                                        color = AerovantEmerald,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 12.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.testTag("admin_access_status_badge")
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Permission scope notice
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = AerovantNavySurface.copy(alpha = 0.9f),
                                        border = BorderStroke(1.dp, AerovantNavyBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Shield,
                                                contentDescription = null,
                                                tint = AerovantCyan,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (isOwner) {
                                                    "Owner Master Clearance: Full access granted across all $unlockedCount control modules & 20 live dashboard sections."
                                                } else {
                                                    "Assigned Admin Permissions: $unlockedCount of ${AdminControlCenterCatalog.modules.size} modules unlocked via Firebase RBAC."
                                                },
                                                color = AerovantTextSecondary,
                                                fontSize = 11.sp,
                                                lineHeight = 16.sp
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    // Primary CTA Button: OPEN ADMIN DASHBOARD
                                    Button(
                                        onClick = { launchSectionVerified(AdminDashboardSection.OVERVIEW) },
                                        enabled = !isLaunchingDashboard,
                                        shape = RoundedCornerShape(16.dp),
                                        contentPadding = PaddingValues(0.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("open_admin_dashboard_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(
                                                            AerovantElectricBlue,
                                                            AerovantViolet
                                                        )
                                                    ),
                                                    shape = RoundedCornerShape(16.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isLaunchingDashboard) {
                                                CircularProgressIndicator(
                                                    color = Color.White,
                                                    strokeWidth = 2.5.dp,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            } else {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Text(
                                                        text = "OPEN ADMIN DASHBOARD",
                                                        color = Color.White,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        letterSpacing = 1.0.sp,
                                                        fontSize = 14.sp
                                                    )
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 2. Quick-Access Section Heading
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "ADMIN DASHBOARD SECTIONS",
                                        color = AerovantCyan,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.2.sp,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = "Tap any authorized module to jump directly into live management",
                                        color = AerovantTextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = AerovantNavyCard,
                                    border = BorderStroke(1.dp, AerovantNavyBorder)
                                ) {
                                    Text(
                                        text = "$unlockedCount/${AdminControlCenterCatalog.modules.size} Active",
                                        color = AerovantTextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        // 3. Two-Column Grid of All 14 Control Center Modules
                        val moduleRows = AdminControlCenterCatalog.modules.chunked(2)
                        items(moduleRows.size) { rowIndex ->
                            val rowItems = moduleRows[rowIndex]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { module ->
                                    val unlocked = module.isAccessibleBy(verifiedRole)
                                    AdminControlModuleCard(
                                        module = module,
                                        unlocked = unlocked,
                                        onClick = { launchSectionVerified(module.targetSection) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminControlModuleCard(
    module: AdminControlCenterModule,
    unlocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clickable(enabled = true) { onClick() }
            .testTag("admin_center_${module.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (unlocked) AerovantNavyCard.copy(alpha = 0.94f) else AerovantNavySurface.copy(alpha = 0.6f)
        ),
        border = BorderStroke(
            1.dp,
            if (unlocked) module.accentColor.copy(alpha = 0.42f) else AerovantNavyBorder.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (unlocked) module.accentColor.copy(alpha = 0.16f)
                            else AerovantNavyBorder.copy(alpha = 0.35f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (unlocked) module.icon else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (unlocked) module.accentColor else AerovantTextMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }

                if (!unlocked) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = AerovantAmber.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "OWNER",
                            color = AerovantAmber,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Text(
                text = module.title,
                color = if (unlocked) AerovantTextPrimary else AerovantTextMuted,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = module.subtitle,
                color = AerovantTextSecondary.copy(alpha = if (unlocked) 0.9f else 0.55f),
                fontSize = 11.sp,
                lineHeight = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
