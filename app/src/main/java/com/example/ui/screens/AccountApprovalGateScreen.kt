package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AccountApprovalStatus
import com.example.model.UserEntitlementSnapshot
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantDeepNavy
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantRose
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary
import com.example.ui.theme.AerovantViolet

/**
 * Full-screen loading state shown briefly right after sign-in while server-side
 * account approval status and entitlements are verified. Prevents any flash of
 * protected application screens before authorization completes.
 */
@Composable
fun AccountStatusVerifyingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(AerovantDeepNavy, Color(0xFF0B132B), Color(0xFF111936))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
            border = BorderStroke(1.dp, AerovantElectricBlue.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .testTag("account_status_verifying_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(AerovantElectricBlue.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "Verifying Account Authorization",
                        tint = AerovantCyan,
                        modifier = Modifier.size(34.dp)
                    )
                }
                CircularProgressIndicator(
                    color = AerovantCyan,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "VERIFYING ACCOUNT STATUS",
                    color = AerovantTextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    letterSpacing = 0.8.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Checking backend authorization and account approval status...",
                    color = AerovantTextMuted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Mandatory security gate rendered for ANY signed-in user whose backend-verified
 * accountStatus is NOT APPROVED (PENDING, MORE_INFORMATION_REQUIRED, REJECTED, or SUSPENDED).
 *
 * Strictly restricts access to ONLY:
 *  - Account status display + Refresh Status
 *  - Support contact (creates real `support_tickets` document)
 *  - Account deletion request (creates real `account_deletion_requests` document)
 *  - Sign out
 */
@Composable
fun AccountApprovalGateScreen(
    entitlement: UserEntitlementSnapshot,
    displayName: String,
    email: String,
    loginMethod: String,
    isRefreshing: Boolean,
    snackbarHostState: SnackbarHostState,
    onRefreshStatus: () -> Unit,
    onSubmitSupport: (subject: String, message: String) -> Unit,
    onRequestAccountDeletion: (reason: String, onDone: (Boolean, String) -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    var showSupportDialog by remember { mutableStateOf(false) }
    var supportSubject by remember { mutableStateOf("Account Approval Inquiry") }
    var supportMessage by remember { mutableStateOf("") }

    var showDeletionDialog by remember { mutableStateOf(false) }
    var deletionReason by remember { mutableStateOf("") }
    var isDeletingAccount by remember { mutableStateOf(false) }

    val statusConfig = remember(entitlement.accountStatus) {
        when (entitlement.accountStatus) {
            AccountApprovalStatus.PENDING -> ApprovalGateCopy(
                heading = "ACCOUNT UNDER REVIEW",
                leadText = "Your registration has been submitted successfully.",
                bodyText = "Your account is waiting for administrator approval. You will receive access once your registration is approved.",
                statusLine = "Status: PENDING APPROVAL",
                accentColor = AerovantAmber,
                icon = Icons.Default.HourglassTop
            )
            AccountApprovalStatus.MORE_INFORMATION_REQUIRED -> ApprovalGateCopy(
                heading = "MORE INFORMATION REQUIRED",
                leadText = "An administrator requested additional details to verify your registration.",
                bodyText = "Please review the administrator note below and contact support with the requested verification information. Tap Refresh Status once reviewed.",
                statusLine = "Status: MORE INFORMATION REQUIRED",
                accentColor = AerovantCyan,
                icon = Icons.Default.Info
            )
            AccountApprovalStatus.REJECTED -> ApprovalGateCopy(
                heading = "REGISTRATION REJECTED",
                leadText = "Your registration could not be approved at this time.",
                bodyText = "Access to AEROVANT AI Tools remains restricted for this account. You may contact support if you believe this was a mistake or request account deletion below.",
                statusLine = "Status: REJECTED",
                accentColor = AerovantRose,
                icon = Icons.Default.GppBad
            )
            AccountApprovalStatus.SUSPENDED -> ApprovalGateCopy(
                heading = "ACCOUNT SUSPENDED",
                leadText = "This account has been suspended by an administrator.",
                bodyText = "All AI tools, chat, credits, subscriptions, and protected features are disabled while your account is suspended. Contact support for review.",
                statusLine = "Status: SUSPENDED",
                accentColor = AerovantRose,
                icon = Icons.Default.Block
            )
            AccountApprovalStatus.APPROVED -> ApprovalGateCopy(
                heading = "ACCOUNT APPROVED",
                leadText = "Your account is approved.",
                bodyText = "Tap Refresh Status to continue into AEROVANT AI Tools.",
                statusLine = "Status: APPROVED",
                accentColor = AerovantCyan,
                icon = Icons.Default.Security
            )
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = AerovantDeepNavy,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            AerovantDeepNavy,
                            Color(0xFF0A1229),
                            Color(0xFF121735)
                        )
                    )
                )
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Brand badge
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AerovantElectricBlue.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = "AEROVANT Security Gate",
                            tint = AerovantCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "AEROVANT AI TOOLS • ACCESS CONTROL",
                            color = AerovantCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }

                // Main Status Card
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                    border = BorderStroke(1.dp, statusConfig.accentColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_approval_gate_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(statusConfig.accentColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = statusConfig.icon,
                                contentDescription = statusConfig.heading,
                                tint = statusConfig.accentColor,
                                modifier = Modifier.size(38.dp)
                            )
                        }

                        Text(
                            text = statusConfig.heading,
                            color = AerovantTextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            letterSpacing = 0.7.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("approval_gate_heading")
                        )

                        // Explicit Status Pill
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = statusConfig.accentColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, statusConfig.accentColor.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = statusConfig.statusLine,
                                color = statusConfig.accentColor,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                letterSpacing = 0.5.sp,
                                modifier = Modifier
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                                    .testTag("approval_gate_status_label")
                            )
                        }

                        Text(
                            text = statusConfig.leadText,
                            color = AerovantTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )

                        Text(
                            text = statusConfig.bodyText,
                            color = AerovantTextMuted,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp
                        )

                        // Administrator note / reason if provided
                        if (entitlement.statusReason.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AerovantNavySurface,
                                border = BorderStroke(1.dp, statusConfig.accentColor.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "ADMINISTRATOR NOTE",
                                        color = statusConfig.accentColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp
                                    )
                                    Text(
                                        text = entitlement.statusReason,
                                        color = AerovantTextPrimary,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            color = AerovantNavySurface,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )

                        // Signed-in account summary
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (displayName.isNotBlank()) {
                                AccountMetaRow(label = "Account", value = displayName)
                            }
                            if (email.isNotBlank()) {
                                AccountMetaRow(label = "Email", value = email)
                            }
                            AccountMetaRow(
                                label = "Sign-In Method",
                                value = loginMethod.ifBlank { "Firebase Auth" }
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Primary Action: Refresh Status
                        Button(
                            onClick = onRefreshStatus,
                            enabled = !isRefreshing,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AerovantElectricBlue,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("approval_refresh_status_button")
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Checking Server Status...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh Status",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Refresh Status", fontWeight = FontWeight.Bold)
                            }
                        }

                        // Secondary Allowed Action: Contact Support
                        OutlinedButton(
                            onClick = { showSupportDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("approval_contact_support_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SupportAgent,
                                contentDescription = "Contact Support",
                                tint = AerovantCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Contact Support",
                                color = AerovantCyan,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Row for Sign Out + Account Deletion Request
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, AerovantTextMuted.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("approval_sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Sign Out",
                                    tint = AerovantTextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Sign Out",
                                    color = AerovantTextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            OutlinedButton(
                                onClick = { showDeletionDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, AerovantRose.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("approval_delete_account_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteForever,
                                    contentDescription = "Request Account Deletion",
                                    tint = AerovantRose,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Delete Account",
                                    color = AerovantRose,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Protected features (AI Chat, AI Tools, Video Studio, Credits, Premium Themes & Subscriptions) remain locked until backend administrator approval.",
                    color = AerovantTextMuted,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }

    // Contact Support Dialog
    if (showSupportDialog) {
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            containerColor = AerovantNavyCard,
            titleContentColor = AerovantTextPrimary,
            textContentColor = AerovantTextPrimary,
            title = { Text("Contact Approval Support", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Send a message directly to the AEROVANT review team. Include any requested verification details.",
                        color = AerovantTextMuted,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = supportSubject,
                        onValueChange = { supportSubject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AerovantCyan,
                            unfocusedBorderColor = AerovantTextMuted.copy(alpha = 0.4f),
                            focusedTextColor = AerovantTextPrimary,
                            unfocusedTextColor = AerovantTextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("approval_support_subject_input")
                    )
                    OutlinedTextField(
                        value = supportMessage,
                        onValueChange = { supportMessage = it },
                        label = { Text("Message / Verification Details") },
                        minLines = 3,
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AerovantCyan,
                            unfocusedBorderColor = AerovantTextMuted.copy(alpha = 0.4f),
                            focusedTextColor = AerovantTextPrimary,
                            unfocusedTextColor = AerovantTextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("approval_support_message_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (supportMessage.trim().length >= 5) {
                            onSubmitSupport(
                                supportSubject.trim().ifBlank { "Account Approval Inquiry" },
                                supportMessage.trim()
                            )
                            supportMessage = ""
                            showSupportDialog = false
                        }
                    },
                    enabled = supportMessage.trim().length >= 5,
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                    modifier = Modifier.testTag("approval_support_submit_button")
                ) {
                    Text("Submit Ticket")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSupportDialog = false }) {
                    Text("Cancel", color = AerovantTextMuted)
                }
            }
        )
    }

    // Account Deletion Request Dialog
    if (showDeletionDialog) {
        AlertDialog(
            onDismissRequest = { if (!isDeletingAccount) showDeletionDialog = false },
            containerColor = AerovantNavyCard,
            titleContentColor = AerovantTextPrimary,
            textContentColor = AerovantTextPrimary,
            title = { Text("Request Account Deletion", fontWeight = FontWeight.Bold, color = AerovantRose) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "This submits an official account deletion request and removes your pending profile data.",
                        color = AerovantTextMuted,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = deletionReason,
                        onValueChange = { deletionReason = it },
                        label = { Text("Reason (optional)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AerovantRose,
                            unfocusedBorderColor = AerovantTextMuted.copy(alpha = 0.4f),
                            focusedTextColor = AerovantTextPrimary,
                            unfocusedTextColor = AerovantTextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("approval_deletion_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isDeletingAccount = true
                        onRequestAccountDeletion(
                            deletionReason.trim().ifBlank { "User withdrew pending registration" }
                        ) { _, _ ->
                            isDeletingAccount = false
                            showDeletionDialog = false
                        }
                    },
                    enabled = !isDeletingAccount,
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantRose),
                    modifier = Modifier.testTag("approval_deletion_confirm_button")
                ) {
                    Text(if (isDeletingAccount) "Submitting..." else "Confirm Deletion")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeletionDialog = false },
                    enabled = !isDeletingAccount
                ) {
                    Text("Cancel", color = AerovantTextMuted)
                }
            }
        )
    }
}

@Composable
private fun AccountMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = AerovantTextMuted,
            fontSize = 12.sp
        )
        Text(
            text = value,
            color = AerovantTextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

private data class ApprovalGateCopy(
    val heading: String,
    val leadText: String,
    val bodyText: String,
    val statusLine: String,
    val accentColor: Color,
    val icon: ImageVector
)
