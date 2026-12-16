package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.CheckoutItemDraft
import com.example.model.PaymentConfig
import com.example.model.PaymentValidation
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Real Manual UPI Payment Form with strict PENDING Admin Verification.
 * - Displays admin-configured UPI ID (never hardcoded in APK)
 * - Generates unique Order ID
 * - Validates 10–30 char alphanumeric UTR
 * - Uses zero-permission Android Photo Picker (PickVisualMedia) for optional screenshot
 * - NEVER collects UPI PIN, OTP, or bank password
 * - NEVER unlocks entitlement on submit or dialog dismissal
 */
@Composable
fun PaymentCheckoutDialog(
    draft: CheckoutItemDraft,
    paymentConfig: PaymentConfig,
    onSubmitUpiRequest: (
        orderId: String,
        utr: String,
        paymentDateTime: String,
        screenshotUri: String,
        notes: String,
        onComplete: (Boolean, String) -> Unit
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val orderId = remember(draft.productId, draft.amountInr, draft.customMetadata["orderId"]) {
        draft.customMetadata["orderId"]?.takeIf { it.isNotBlank() } ?: PaymentValidation.generateOrderId()
    }
    val defaultTimestamp = remember {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
    }

    var utrInput by remember { mutableStateOf("") }
    var paymentDateTime by remember { mutableStateOf(defaultTimestamp) }
    var screenshotUri by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var copiedBanner by remember { mutableStateOf(false) }

    val screenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            screenshotUri = uri.toString()
        }
    }

    val upiIdConfigured = paymentConfig.upiId.trim()
    val hasValidUpiConfig = upiIdConfigured.isNotBlank()

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 20.dp)
                .testTag("upi_payment_checkout_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = AerovantNavyCard,
            tonalElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = AerovantCyan)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("UPI Payment Verification", color = AerovantTextPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text("Order ID: $orderId", color = AerovantCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    IconButton(onClick = { if (!isSubmitting) onDismiss() }) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = AerovantTextMuted)
                    }
                }

                // Product & Exact INR Amount Summary
                Card(
                    colors = CardDefaults.cardColors(containerColor = AerovantNavySurface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AerovantElectricBlue.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                draft.productName,
                                color = AerovantTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "₹${draft.amountInr} INR",
                                color = AerovantCyan,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                        }
                        draft.includedBenefits.forEach { benefit ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(benefit, color = AerovantTextPrimary, fontSize = 11.sp)
                            }
                        }
                        if (draft.policyDisclosure.isNotBlank()) {
                            Text(draft.policyDisclosure, color = Color(0xFFFBBF24), fontSize = 11.sp)
                        }
                    }
                }

                // Admin-Configured UPI ID Box (Never Hardcoded!)
                Card(
                    colors = CardDefaults.cardColors(containerColor = AerovantNavySurface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Merchant: ${paymentConfig.merchantDisplayName}", color = AerovantTextMuted, fontSize = 11.sp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Admin-Configured UPI ID", color = AerovantTextMuted, fontSize = 10.sp)
                                Text(
                                    text = if (hasValidUpiConfig) upiIdConfigured else "Not yet configured by Admin",
                                    color = if (hasValidUpiConfig) AerovantCyan else Color(0xFFF87171),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                )
                            }
                            if (hasValidUpiConfig) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(upiIdConfigured))
                                        copiedBanner = true
                                    }
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy UPI ID", modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (copiedBanner) "Copied" else "Copy", fontSize = 11.sp)
                                }
                            }
                        }
                        if (hasValidUpiConfig) {
                            OutlinedButton(
                                onClick = {
                                    val upiUri = Uri.Builder()
                                        .scheme("upi")
                                        .authority("pay")
                                        .appendQueryParameter("pa", upiIdConfigured)
                                        .appendQueryParameter("pn", paymentConfig.merchantDisplayName)
                                        .appendQueryParameter("am", draft.amountInr.toString())
                                        .appendQueryParameter("cu", "INR")
                                        .appendQueryParameter("tn", "AEROVANT $orderId")
                                        .build()
                                    val payIntent = Intent(Intent.ACTION_VIEW, upiUri)
                                    val launched = runCatching {
                                        context.startActivity(Intent.createChooser(payIntent, "Pay ₹${draft.amountInr} using UPI"))
                                        true
                                    }.getOrDefault(false)
                                    if (!launched) {
                                        validationError = "No UPI app detected on this device. Copy the UPI ID above to pay from another UPI app, then enter the UTR below."
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pay_using_upi_btn")
                            ) {
                                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Pay ₹${draft.amountInr} using UPI App", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            }
                        }
                        Text(paymentConfig.upiInstructions, color = AerovantTextMuted, fontSize = 11.sp)
                    }
                }

                // UTR & Payment Details Form (NEVER asks for UPI PIN, OTP, or bank password)
                OutlinedTextField(
                    value = utrInput,
                    onValueChange = {
                        utrInput = it.filter { ch -> ch.isLetterOrDigit() }.take(30)
                        validationError = null
                    },
                    label = { Text("UPI Reference / UTR Number (10–30 alphanumeric)") },
                    placeholder = { Text("e.g. 432198765432") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upi_utr_input")
                )

                OutlinedTextField(
                    value = paymentDateTime,
                    onValueChange = { if (it.length <= 40) paymentDateTime = it },
                    label = { Text("Payment Date & Time") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        screenshotPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upi_screenshot_picker_btn")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (screenshotUri.isBlank()) "Attach Payment Screenshot (Optional • Photo Picker)"
                        else "Payment Screenshot Attached ✓",
                        fontSize = 12.sp
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 240) notes = it },
                    label = { Text("Optional Note (Sender Name / UPI App)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Security & No-Auto-Unlock Compliance Notice
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E293B), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Safety & Verification Policy: AEROVANT never asks for your UPI PIN, OTP, or bank password. Submitting this form creates a PENDING request — your plan/theme/icon activates ONLY after an authorized administrator verifies your UTR against actual payment records. ${paymentConfig.refundHelpText}",
                        color = AerovantTextMuted,
                        fontSize = 10.sp
                    )
                }

                if (!validationError.isNullOrBlank()) {
                    Text(validationError!!, color = Color(0xFFF87171), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        if (!hasValidUpiConfig) {
                            validationError = "Merchant UPI ID is not configured yet. Please contact the administrator."
                            return@Button
                        }
                        if (!PaymentValidation.isValidUtr(utrInput)) {
                            validationError = "Enter a valid 10–30 character alphanumeric UTR / Reference Number."
                            return@Button
                        }
                        isSubmitting = true
                        onSubmitUpiRequest(
                            orderId,
                            utrInput,
                            paymentDateTime,
                            screenshotUri,
                            notes
                        ) { ok, msg ->
                            isSubmitting = false
                            if (!ok) validationError = msg
                        }
                    },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_upi_payment_btn")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Submit Payment for Verification (PENDING)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
