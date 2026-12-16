package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AccountDeletionRequest
import com.example.model.AppIconCatalog
import com.example.model.PaymentRequest
import com.example.model.PlatformAdminConfig
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantNavyBorder
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary
import com.example.ui.theme.AerovantTextSecondary
import com.example.ui.theme.AerovantViolet

/**
 * Modular Profile & Settings section providing:
 * 1. App Icon Store (50 Icons) launcher
 * 2. Official 2027 Launch Roadmap & 120 Coming Soon Tools launcher (2 December 2027)
 * 3. Real UPI Payment Requests & Receipts Tracker
 * 4. Account Management -> Delete Account (or Clear Guest Data + Convert Guest Account)
 */
@Composable
fun ProfileCommerceAndAccountSection(
    isGuestMode: Boolean,
    adminRole: com.example.model.AdminRole = com.example.model.AdminRole.USER,
    selectedIconId: String,
    paymentRequests: List<PaymentRequest>,
    deletionRequests: List<AccountDeletionRequest>,
    platformConfig: PlatformAdminConfig,
    onOpenIconStore: () -> Unit,
    onOpenRoadmap: () -> Unit,
    onOpenAdminAccessCenter: () -> Unit = {},
    onSignInFromGuest: () -> Unit,
    onClearGuestData: () -> Unit,
    onRequestAccountDeletion: (reason: String, onDone: (Boolean, String) -> Unit) -> Unit,
    onSubmitDeletionSupportTicket: (String) -> Unit
) {
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteReason by remember { mutableStateOf("") }
    var deleteConfirmWord by remember { mutableStateOf("") }
    var deletionFeedback by remember { mutableStateOf<String?>(null) }

    val activeIcon = remember(selectedIconId) {
        AppIconCatalog.findById(selectedIconId) ?: AppIconCatalog.allIcons.first()
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. App Icon Store Launcher Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenIconStore() }
                .testTag("profile_open_icon_store_card"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
            border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(AerovantElectricBlue, AerovantViolet)))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    AppIconArtwork(icon = activeIcon, size = 46.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("App Icon Store (50 Icons)", color = AerovantTextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("Active: ${activeIcon.name} • Custom Studio ₹100 / Import ₹1,000", color = AerovantTextSecondary, fontSize = 11.sp)
                    }
                }
                Text("Open →", color = AerovantCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        // 2. Official 2027 Launch Schedule & 120 Coming Soon Tools
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenRoadmap() }
                .testTag("profile_open_roadmap_card"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
            border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.RocketLaunch, contentDescription = null, tint = AerovantCyan, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("2027 Roadmap & 120 Coming Soon", color = AerovantTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Official Public Play Store Launch: ${platformConfig.officialLaunchDate}", color = AerovantCyan, fontSize = 11.sp)
                    }
                }
                Text("View →", color = AerovantCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        // 3. Payment Verification Requests & Receipts
        if (!isGuestMode && paymentRequests.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                border = BorderStroke(1.dp, AerovantNavyBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = AerovantCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("MY UPI PAYMENT REQUESTS (${paymentRequests.size})", color = AerovantCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    paymentRequests.take(5).forEach { req ->
                        Surface(
                            color = AerovantNavySurface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(req.productName, color = AerovantTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    Text(
                                        "₹${req.amountInr} • ${req.status}",
                                        color = when (req.status) {
                                            "APPROVED" -> AerovantEmerald
                                            "REJECTED", "FAILED" -> Color(0xFFF87171)
                                            else -> AerovantAmber
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                                Text("Order: ${req.orderId} • UTR: ${req.utr}", color = AerovantTextMuted, fontSize = 10.sp)
                                if (req.receiptNumber.isNotBlank()) {
                                    Text("Receipt: ${req.receiptNumber}", color = AerovantEmerald, fontSize = 10.sp)
                                }
                                if (req.rejectionReason.isNotBlank()) {
                                    Text("Reason: ${req.rejectionReason}", color = Color(0xFFF87171), fontSize = 10.sp)
                                }
                                if (req.moreInfoMessage.isNotBlank()) {
                                    Text("Admin Requested Info: ${req.moreInfoMessage}", color = AerovantAmber, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3b. Profile -> Settings -> App Management -> Admin Panel (Strictly hidden for normal users & guests)
        if (!isGuestMode && adminRole.canAccessAdminPanel()) {
            val roleTag = if (adminRole == com.example.model.AdminRole.OWNER) "OWNER" else "ADMIN"
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_app_management_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                border = BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(listOf(AerovantElectricBlue, AerovantViolet))
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "SETTINGS → APP MANAGEMENT",
                        color = AerovantCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                    Surface(
                        onClick = onOpenAdminAccessCenter,
                        shape = RoundedCornerShape(14.dp),
                        color = AerovantNavySurface,
                        border = BorderStroke(1.dp, AerovantElectricBlue.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_app_management_admin_panel")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = "Admin Panel",
                                    tint = AerovantCyan,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "ADMIN PANEL",
                                            color = AerovantTextPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp,
                                            letterSpacing = 0.6.sp
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (adminRole == com.example.model.AdminRole.OWNER) {
                                                AerovantAmber.copy(alpha = 0.18f)
                                            } else {
                                                AerovantViolet.copy(alpha = 0.24f)
                                            }
                                        ) {
                                            Text(
                                                text = roleTag,
                                                color = if (adminRole == com.example.model.AdminRole.OWNER) AerovantAmber else AerovantCyan,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "AAHAD 07 Admin Control Center • Secure App Management",
                                        color = AerovantTextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open Admin Panel",
                                tint = AerovantCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Account Management (Delete Account for Signed-In Users OR Guest Data Controls)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("account_management_card"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
            border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "SETTINGS → ACCOUNT MANAGEMENT",
                    color = AerovantTextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                if (isGuestMode) {
                    Text(
                        "You are using a temporary Guest session. Guest favorites and previews are local and may be lost when the session ends. Create a free account to transfer eligible favorites.",
                        color = AerovantTextSecondary,
                        fontSize = 12.sp
                    )
                    Button(
                        onClick = onSignInFromGuest,
                        colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("guest_convert_account_btn")
                    ) {
                        Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Create Account & Transfer Guest Data", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onClearGuestData,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("clear_guest_data_btn")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFF87171), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Clear Guest Data", color = Color(0xFFF87171), fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Text(
                        "Permanently delete your AEROVANT profile, preferences, saved custom themes, and authentication login. Statutory financial transaction records are retained anonymized per legal accounting rules.",
                        color = AerovantTextSecondary,
                        fontSize = 12.sp
                    )

                    if (deletionRequests.isNotEmpty()) {
                        val latest = deletionRequests.first()
                        Surface(color = AerovantNavySurface, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                "Latest Deletion Request (${latest.supportReference}): ${latest.status}",
                                color = AerovantAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (!deletionFeedback.isNullOrBlank()) {
                        Text(deletionFeedback!!, color = AerovantAmber, fontSize = 11.sp)
                        OutlinedButton(
                            onClick = { onSubmitDeletionSupportTicket(deletionFeedback!!) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Contact Deletion Support", fontSize = 12.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        border = BorderStroke(1.dp, Color(0xFFEF4444)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("delete_account_button")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Delete Account", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = AerovantNavyCard,
            title = {
                Text("Confirm Permanent Account Deletion", color = AerovantTextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "This action permanently deletes or anonymizes:\n• Personal profile & login credentials\n• Preferences & saved custom themes\n• Eligible creations & study history\n\nRetained per law:\n• Statutory UPI payment & invoice records remain anonymized for legal/accounting compliance.",
                        color = AerovantTextSecondary,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = deleteReason,
                        onValueChange = { if (it.length <= 200) deleteReason = it },
                        label = { Text("Reason (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = deleteConfirmWord,
                        onValueChange = { deleteConfirmWord = it },
                        label = { Text("Type DELETE to confirm") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_delete_account_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onRequestAccountDeletion(deleteReason) { _, msg ->
                            deletionFeedback = msg
                        }
                    },
                    enabled = deleteConfirmWord.trim().equals("DELETE", ignoreCase = true),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    modifier = Modifier.testTag("confirm_delete_account_submit")
                ) {
                    Text("Delete Permanently", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = AerovantTextMuted)
                }
            }
        )
    }
}
