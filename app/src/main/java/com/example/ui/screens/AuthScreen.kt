package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AuthRepository
import com.example.data.GoogleSignInResult
import com.example.data.PhoneVerificationEvent
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantDeepNavy
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantNavyBorder
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary
import com.example.ui.theme.AerovantTextSecondary
import com.example.ui.theme.AerovantViolet
import com.example.util.CountryDialCode
import com.example.util.PhoneNumberUtils
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class PhoneAuthStep {
    ENTER_PHONE,
    ENTER_OTP
}

@Composable
fun AuthScreen(
    authRepo: AuthRepository,
    commerceRepo: com.example.data.PlatformCommerceRepository? = null,
    guestModeEnabled: Boolean = false,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onAdminAuthSuccess: (FirebaseUser, com.example.model.AdminRole) -> Unit = { user, _ -> onAuthSuccess(user) },
    onContinueAsGuest: () -> Unit = {},
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentStep by remember { mutableStateOf(PhoneAuthStep.ENTER_PHONE) }
    var selectedCountry by remember { mutableStateOf(PhoneNumberUtils.supportedCountries.first()) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var showEmailForm by remember { mutableStateOf(false) }
    var isEmailSignUp by remember { mutableStateOf(false) }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var showGuestInfoDialog by remember { mutableStateOf(false) }

    var rawPhoneInput by remember { mutableStateOf("") }
    var displayNameInput by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }

    var sentPhoneE164 by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendSecondsLeft by remember { mutableIntStateOf(0) }

    var isLoading by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var inlineError by remember { mutableStateOf<String?>(null) }

    // Silent Credential Manager auto sign-in attempt on launch
    LaunchedEffect(Unit) {
        val autoUser = authRepo.attemptAutoSignIn(context)
        if (autoUser != null) {
            onAuthSuccess(autoUser)
        }
    }

    // Resend countdown timer while waiting on OTP step
    LaunchedEffect(currentStep, resendSecondsLeft) {
        if (currentStep == PhoneAuthStep.ENTER_OTP && resendSecondsLeft > 0) {
            delay(1000L)
            resendSecondsLeft -= 1
        }
    }

    fun triggerGoogleSignIn() {
        if (isLoading || isGoogleLoading) return
        inlineError = null
        isGoogleLoading = true
        scope.launch {
            when (val res = authRepo.signInWithGoogle(context)) {
                is GoogleSignInResult.Success -> {
                    isGoogleLoading = false
                    onAuthSuccess(res.user)
                }
                is GoogleSignInResult.Cancelled -> {
                    isGoogleLoading = false
                }
                is GoogleSignInResult.Error -> {
                    isGoogleLoading = false
                    inlineError = res.message
                    onError(res.message)
                }
            }
        }
    }

    if (currentStep == PhoneAuthStep.ENTER_OTP) {
        BackHandler(enabled = !isLoading) {
            currentStep = PhoneAuthStep.ENTER_PHONE
            otpCode = ""
            inlineError = null
        }
    }

    fun triggerSendOtp(isResend: Boolean = false) {
        val formattedE164 = if (isResend && sentPhoneE164.isNotBlank()) {
            sentPhoneE164
        } else {
            PhoneNumberUtils.formatToE164(selectedCountry.dialCode, rawPhoneInput)
        }

        if (!PhoneNumberUtils.isValidE164(formattedE164)) {
            val msg = "Enter a valid phone number (e.g., ${selectedCountry.dialCode} ${selectedCountry.exampleLocal})."
            inlineError = msg
            onError(msg)
            return
        }

        inlineError = null
        isLoading = true
        sentPhoneE164 = formattedE164

        authRepo.startPhoneNumberVerification(
            context = context,
            phoneNumberE164 = formattedE164,
            resendToken = if (isResend) resendToken else null
        ) { event ->
            when (event) {
                is PhoneVerificationEvent.CodeSent -> {
                    isLoading = false
                    verificationId = event.verificationId
                    resendToken = event.resendToken
                    resendSecondsLeft = 60
                    otpCode = ""
                    currentStep = PhoneAuthStep.ENTER_OTP
                }
                is PhoneVerificationEvent.InstantVerified -> {
                    isLoading = false
                    onAuthSuccess(event.user)
                }
                is PhoneVerificationEvent.AutoRetrievalTimeout -> {
                    verificationId = event.verificationId
                }
                is PhoneVerificationEvent.Failed -> {
                    isLoading = false
                    inlineError = event.message
                    onError(event.message)
                }
            }
        }
    }

    fun triggerVerifyOtp() {
        val vId = verificationId
        val cleanOtp = PhoneNumberUtils.filterOtpDigits(otpCode)
        if (vId.isNullOrBlank()) {
            val msg = "Verification session expired. Request a new OTP code."
            inlineError = msg
            onError(msg)
            return
        }
        if (cleanOtp.length != 6) {
            val msg = "Please enter the full 6-digit verification code."
            inlineError = msg
            onError(msg)
            return
        }

        inlineError = null
        isLoading = true
        scope.launch {
            val result = authRepo.verifyOtpAndSignIn(
                verificationId = vId,
                smsCode = cleanOtp,
                displayName = displayNameInput
            )
            isLoading = false
            result.onSuccess { user ->
                onAuthSuccess(user)
            }.onFailure { err ->
                val msg = err.message ?: "OTP verification failed. Please try again."
                inlineError = msg
                onError(msg)
            }
        }
    }

    if (showCountryPicker) {
        CountryPickerDialog(
            selected = selectedCountry,
            onSelect = {
                selectedCountry = it
                showCountryPicker = false
            },
            onDismiss = { showCountryPicker = false }
        )
    }

    if (showGuestInfoDialog) {
        AlertDialog(
            onDismissRequest = { showGuestInfoDialog = false },
            containerColor = AerovantNavyCard,
            title = {
                Text(
                    text = "Continue as Guest",
                    color = AerovantTextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Explore the dashboard, browse 100+ AI tools, preview 108 themes & 50 icons, view plans, and try guest-permitted tools.",
                        color = AerovantTextSecondary,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Guest Limits & Temporary Data Notice:\n• Temporary session only — favorites, previews, and local history may be lost when the guest session ends or you clear guest data.\n• No Pro unlocks, premium theme unlocks, paid icon unlocks, purchases, or admin access.\n• You can create an account anytime to transfer eligible guest favorites.",
                        color = AerovantTextMuted,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showGuestInfoDialog = false
                        onContinueAsGuest()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                    modifier = Modifier.testTag("confirm_guest_session_button")
                ) {
                    Text("Start Guest Session", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGuestInfoDialog = false }) {
                    Text("Cancel", color = AerovantTextSecondary)
                }
            }
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        color = AerovantDeepNavy
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Branding Header
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        AerovantCyan.copy(alpha = 0.14f),
                                        AerovantViolet.copy(alpha = 0.16f)
                                    )
                                )
                            )
                            .border(
                                width = 2.dp,
                                brush = Brush.linearGradient(
                                    listOf(AerovantCyan, AerovantElectricBlue, AerovantViolet)
                                ),
                                shape = RoundedCornerShape(20.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Aerovant AI Emblem",
                            tint = AerovantCyan,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "AEROVANT AI",
                        style = MaterialTheme.typography.headlineMedium,
                        color = AerovantTextPrimary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Text(
                        text = "NEXT-GENERATION AI SUPER APP",
                        style = MaterialTheme.typography.labelSmall,
                        color = AerovantCyan,
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Google & Phone Access • 89+ AI & Student Studios • Cloud Sync",
                        style = MaterialTheme.typography.bodySmall,
                        color = AerovantTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }

                // Auth Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                    border = BorderStroke(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(AerovantCyan.copy(alpha = 0.45f), AerovantNavyBorder)
                        )
                    )
                ) {
                    AnimatedContent(
                        targetState = currentStep,
                        label = "phone_auth_step"
                    ) { step ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (step) {
                                PhoneAuthStep.ENTER_PHONE -> {
                                    // Instant Google Sign-In Button
                                    Button(
                                        onClick = { triggerGoogleSignIn() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("google_sign_in_button"),
                                        enabled = !isLoading && !isGoogleLoading,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = Color(0xFF0F172A),
                                            disabledContainerColor = Color.White.copy(alpha = 0.65f),
                                            disabledContentColor = Color(0xFF475569)
                                        )
                                    ) {
                                        if (isGoogleLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = Color(0xFF0F172A),
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text("Signing in with Google...", fontWeight = FontWeight.SemiBold)
                                        } else {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color(0xFF4285F4).copy(alpha = 0.14f),
                                                modifier = Modifier.size(26.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "G",
                                                        color = Color(0xFF1D4ED8),
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 15.sp
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = "Continue with Google",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    // Option 2: Continue with Email
                                    OutlinedButton(
                                        onClick = {
                                            showEmailForm = !showEmailForm
                                            inlineError = null
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("email_sign_in_toggle_button"),
                                        enabled = !isLoading && !isGoogleLoading,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.6f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AerovantTextPrimary)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Email,
                                            contentDescription = null,
                                            tint = AerovantCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (showEmailForm) "Hide Email Form" else "Continue with Email",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }

                                    AnimatedVisibility(visible = showEmailForm) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(AerovantNavySurface)
                                                .border(1.dp, AerovantNavyBorder, RoundedCornerShape(14.dp))
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (isEmailSignUp) "Create Email Account" else "Sign in with Email",
                                                    color = AerovantTextPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp
                                                )
                                                TextButton(onClick = { isEmailSignUp = !isEmailSignUp }) {
                                                    Text(
                                                        text = if (isEmailSignUp) "Have an account? Sign In" else "New? Create Account",
                                                        color = AerovantCyan,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                            }

                                            OutlinedTextField(
                                                value = emailInput,
                                                onValueChange = { emailInput = it; inlineError = null },
                                                label = { Text("Email Address") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("email_auth_input"),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = AerovantCyan,
                                                    unfocusedBorderColor = AerovantNavyBorder,
                                                    focusedTextColor = AerovantTextPrimary,
                                                    unfocusedTextColor = AerovantTextPrimary
                                                )
                                            )

                                            OutlinedTextField(
                                                value = passwordInput,
                                                onValueChange = { passwordInput = it; inlineError = null },
                                                label = { Text("Password (6+ chars)") },
                                                singleLine = true,
                                                visualTransformation = PasswordVisualTransformation(),
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("password_auth_input"),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = AerovantCyan,
                                                    unfocusedBorderColor = AerovantNavyBorder,
                                                    focusedTextColor = AerovantTextPrimary,
                                                    unfocusedTextColor = AerovantTextPrimary
                                                )
                                            )

                                            Button(
                                                onClick = {
                                                    if (isLoading || isGoogleLoading) return@Button
                                                    inlineError = null
                                                    isLoading = true
                                                    scope.launch {
                                                        val res = if (isEmailSignUp) {
                                                            authRepo.signUpWithEmail(emailInput, passwordInput, displayNameInput)
                                                        } else {
                                                            authRepo.signInWithEmail(emailInput, passwordInput)
                                                        }
                                                        isLoading = false
                                                        res.onSuccess { onAuthSuccess(it) }
                                                            .onFailure { err ->
                                                                val msg = err.message ?: "Email authentication failed."
                                                                inlineError = msg
                                                                onError(msg)
                                                            }
                                                    }
                                                },
                                                enabled = !isLoading && !isGoogleLoading,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("email_auth_submit_button")
                                            ) {
                                                Text(
                                                    text = if (isEmailSignUp) "Create Account with Email" else "Sign In with Email",
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    // Option 3: Continue as Guest
                                    if (guestModeEnabled) {
                                        OutlinedButton(
                                            onClick = { showGuestInfoDialog = true },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("guest_sign_in_button"),
                                            enabled = !isLoading && !isGoogleLoading,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, AerovantNavyBorder),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AerovantTextSecondary)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PersonOutline,
                                                contentDescription = null,
                                                tint = AerovantTextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Continue as Guest (Explore & Preview)",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }

                                    // Option 4: Secure Authorized Admin / Owner Portal Sign-In
                                    // Verified strictly via Firebase Auth Google Sign-In + forced server claims & Firestore registry
                                    TextButton(
                                        onClick = {
                                            if (isLoading || isGoogleLoading) return@TextButton
                                            inlineError = null
                                            isGoogleLoading = true
                                            scope.launch {
                                                when (val res = authRepo.signInWithGoogle(context)) {
                                                    is GoogleSignInResult.Success -> {
                                                        val freshClaims = authRepo.fetchVerifiedClaims(res.user, forceRefresh = true)
                                                        val serverRole = commerceRepo?.verifyServerStaffRoleForUid(res.user.uid, freshClaims)
                                                            ?: com.example.model.AdminRole.fromId(freshClaims.role)
                                                        isGoogleLoading = false
                                                        if (serverRole.canAccessAdminPanel()) {
                                                            onAdminAuthSuccess(res.user, serverRole)
                                                        } else {
                                                            authRepo.signOut(context)
                                                            val msg = "Access denied: This account is not authorized for the Admin Panel."
                                                            inlineError = msg
                                                            onError(msg)
                                                        }
                                                    }
                                                    is GoogleSignInResult.Cancelled -> {
                                                        isGoogleLoading = false
                                                    }
                                                    is GoogleSignInResult.Error -> {
                                                        isGoogleLoading = false
                                                        inlineError = res.message
                                                        onError(res.message)
                                                    }
                                                }
                                            }
                                        },
                                        enabled = !isLoading && !isGoogleLoading,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("admin_portal_sign_in_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Security,
                                            contentDescription = "Authorized Admin Sign-In",
                                            tint = AerovantViolet,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Authorized Admin Sign-In (Server Verified)",
                                            color = AerovantViolet,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        HorizontalDivider(
                                            modifier = Modifier.weight(1f),
                                            color = AerovantNavyBorder
                                        )
                                        Text(
                                            text = "OR PHONE OTP",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AerovantTextMuted,
                                            fontSize = 10.sp,
                                            letterSpacing = 1.sp
                                        )
                                        HorizontalDivider(
                                            modifier = Modifier.weight(1f),
                                            color = AerovantNavyBorder
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Phone,
                                            contentDescription = null,
                                            tint = AerovantCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Sign in with Phone Number",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = AerovantTextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Text(
                                        text = "We'll send a one-time SMS verification code to authenticate your workspace.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AerovantTextSecondary
                                    )

                                    // Country Code + Phone Input Row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            onClick = { if (!isLoading && !isGoogleLoading) showCountryPicker = true },
                                            shape = RoundedCornerShape(14.dp),
                                            color = AerovantNavySurface,
                                            border = BorderStroke(1.dp, AerovantNavyBorder),
                                            modifier = Modifier
                                                .height(56.dp)
                                                .testTag("country_code_picker")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${selectedCountry.flagEmoji} ${selectedCountry.dialCode}",
                                                    color = AerovantTextPrimary,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 15.sp
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.ArrowDropDown,
                                                    contentDescription = "Select country code",
                                                    tint = AerovantCyan,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        OutlinedTextField(
                                            value = rawPhoneInput,
                                            onValueChange = { input ->
                                                val sanitized = input.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }
                                                rawPhoneInput = sanitized
                                                inlineError = null
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("phone_number_input"),
                                            label = { Text("Mobile Number") },
                                            placeholder = {
                                                Text(
                                                    selectedCountry.exampleLocal,
                                                    color = AerovantTextMuted
                                                )
                                            },
                                            singleLine = true,
                                            enabled = !isLoading && !isGoogleLoading,
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Phone,
                                                imeAction = ImeAction.Done
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onDone = { triggerSendOtp(isResend = false) }
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = AerovantCyan,
                                                unfocusedBorderColor = AerovantNavyBorder,
                                                focusedTextColor = AerovantTextPrimary,
                                                unfocusedTextColor = AerovantTextPrimary,
                                                focusedLabelColor = AerovantCyan,
                                                unfocusedLabelColor = AerovantTextSecondary,
                                                cursorColor = AerovantCyan
                                            )
                                        )
                                    }

                                    // Optional Name Input
                                    OutlinedTextField(
                                        value = displayNameInput,
                                        onValueChange = { displayNameInput = it.take(40) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("display_name_input"),
                                        label = { Text("Your Name (Optional)") },
                                        placeholder = { Text("e.g., Rahul Sharma", color = AerovantTextMuted) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Person,
                                                contentDescription = null,
                                                tint = AerovantTextMuted
                                            )
                                        },
                                        singleLine = true,
                                        enabled = !isLoading && !isGoogleLoading,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(
                                            onDone = { triggerSendOtp(isResend = false) }
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = AerovantCyan,
                                            unfocusedBorderColor = AerovantNavyBorder,
                                            focusedTextColor = AerovantTextPrimary,
                                            unfocusedTextColor = AerovantTextPrimary,
                                            focusedLabelColor = AerovantCyan,
                                            unfocusedLabelColor = AerovantTextSecondary,
                                            cursorColor = AerovantCyan
                                        )
                                    )

                                    // Quick Test Number Prefill Chips (single-line horizontal scroll, never wraps across lines)
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Quick Test Numbers",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AerovantTextMuted,
                                            fontSize = 11.sp
                                        )
                                        val testNumbers = listOf(
                                            Triple("🇮🇳 +91", "9876543210", "IN"),
                                            Triple("🇺🇸 +1", "6505551234", "US"),
                                            Triple("🇬🇧 +44", "7911123456", "GB")
                                        )
                                        LazyRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(testNumbers) { (label, number, iso) ->
                                                Surface(
                                                    onClick = {
                                                        if (!isLoading && !isGoogleLoading) {
                                                            val matchCountry = PhoneNumberUtils.supportedCountries.find { it.isoCode == iso }
                                                            if (matchCountry != null) {
                                                                selectedCountry = matchCountry
                                                            }
                                                            rawPhoneInput = number
                                                            inlineError = null
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = AerovantNavySurface,
                                                    border = BorderStroke(1.dp, AerovantNavyBorder),
                                                    modifier = Modifier.testTag("test_number_chip_$iso")
                                                ) {
                                                    Text(
                                                        text = "$label $number",
                                                        color = AerovantCyan,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    AnimatedVisibility(visible = inlineError != null) {
                                        AuthErrorBanner(message = inlineError.orEmpty())
                                    }

                                    Button(
                                        onClick = { triggerSendOtp(isResend = false) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("send_otp_button"),
                                        enabled = !isLoading && !isGoogleLoading && rawPhoneInput.isNotBlank(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AerovantElectricBlue,
                                            contentColor = Color.White,
                                            disabledContainerColor = AerovantNavySurface,
                                            disabledContentColor = AerovantTextMuted
                                        )
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(22.dp),
                                                color = Color.White,
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text("Sending OTP...", fontWeight = FontWeight.SemiBold)
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.Sms,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = "Send OTP Code",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                PhoneAuthStep.ENTER_OTP -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = null,
                                                tint = AerovantCyan,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Verify 6-Digit OTP",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = AerovantTextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        TextButton(
                                            onClick = {
                                                currentStep = PhoneAuthStep.ENTER_PHONE
                                                otpCode = ""
                                                inlineError = null
                                            },
                                            enabled = !isLoading,
                                            modifier = Modifier.testTag("edit_phone_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = null,
                                                tint = AerovantCyan,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Change", color = AerovantCyan, fontSize = 13.sp)
                                        }
                                    }

                                    Text(
                                        text = "Enter the 6-digit SMS code sent to ${PhoneNumberUtils.formatForDisplay(sentPhoneE164)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AerovantTextSecondary
                                    )

                                    // 6-Digit OTP Box Field
                                    OtpSixDigitInput(
                                        otp = otpCode,
                                        enabled = !isLoading,
                                        onOtpChange = { value ->
                                            otpCode = PhoneNumberUtils.filterOtpDigits(value)
                                            inlineError = null
                                        },
                                        onDone = { triggerVerifyOtp() }
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (resendSecondsLeft > 0) {
                                                "Resend available in ${resendSecondsLeft}s"
                                            } else {
                                                "Didn't receive the code?"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AerovantTextMuted,
                                            fontSize = 12.sp
                                        )

                                        TextButton(
                                            onClick = { triggerSendOtp(isResend = true) },
                                            enabled = !isLoading && resendSecondsLeft == 0,
                                            modifier = Modifier.testTag("resend_otp_button")
                                        ) {
                                            Text(
                                                text = "Resend OTP",
                                                color = if (resendSecondsLeft == 0) AerovantCyan else AerovantTextMuted,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }

                                    AnimatedVisibility(visible = inlineError != null) {
                                        AuthErrorBanner(message = inlineError.orEmpty())
                                    }

                                    Button(
                                        onClick = { triggerVerifyOtp() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("verify_otp_button"),
                                        enabled = !isLoading && otpCode.length == 6,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AerovantElectricBlue,
                                            contentColor = Color.White,
                                            disabledContainerColor = AerovantNavySurface,
                                            disabledContentColor = AerovantTextMuted
                                        )
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(22.dp),
                                                color = Color.White,
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text("Verifying Code...", fontWeight = FontWeight.SemiBold)
                                        } else {
                                            Text(
                                                text = "Verify & Continue",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Compact Feature Highlights
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(AerovantNavyCard.copy(alpha = 0.7f))
                        .border(1.dp, AerovantNavyBorder, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FeatureRow(
                        icon = Icons.Default.Bolt,
                        iconColor = AerovantCyan,
                        title = "89+ Live Working AI Tools",
                        subtitle = "Social Media, YouTube, Student Zone & Cinema Studios"
                    )
                    FeatureRow(
                        icon = Icons.Default.Security,
                        iconColor = AerovantElectricBlue,
                        title = "Google & Phone Cloud Security",
                        subtitle = "Encrypted Firebase login with personal credit wallet & sync"
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "By signing in, you agree to Aerovant Terms of Service & Privacy Policy",
                    style = MaterialTheme.typography.bodySmall,
                    color = AerovantTextMuted,
                    textAlign = TextAlign.Center,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun OtpSixDigitInput(
    otp: String,
    enabled: Boolean,
    onOtpChange: (String) -> Unit,
    onDone: () -> Unit
) {
    BasicTextField(
        value = otp,
        onValueChange = onOtpChange,
        enabled = enabled,
        singleLine = true,
        textStyle = TextStyle(color = Color.Transparent, fontSize = 1.sp),
        cursorBrush = SolidColor(Color.Transparent),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("otp_code_input"),
        decorationBox = { innerTextField ->
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    repeat(6) { index ->
                        val char = otp.getOrNull(index)?.toString() ?: ""
                        val isFocused = otp.length == index || (otp.length == 6 && index == 5)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AerovantNavySurface)
                                .border(
                                    width = if (isFocused) 1.8.dp else 1.dp,
                                    color = when {
                                        char.isNotEmpty() -> AerovantCyan
                                        isFocused -> AerovantElectricBlue
                                        else -> AerovantNavyBorder
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = char,
                                style = MaterialTheme.typography.titleLarge,
                                color = AerovantTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Box(modifier = Modifier.matchParentSize()) {
                    innerTextField()
                }
            }
        }
    )
}

@Composable
private fun AuthErrorBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFEF4444).copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = Color(0xFFFCA5A5),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFECACA),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun CountryPickerDialog(
    selected: CountryDialCode,
    onSelect: (CountryDialCode) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            PhoneNumberUtils.supportedCountries
        } else {
            PhoneNumberUtils.supportedCountries.filter {
                it.name.lowercase().contains(q) ||
                    it.dialCode.contains(q) ||
                    it.isoCode.lowercase().contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AerovantNavyCard,
        titleContentColor = AerovantTextPrimary,
        title = { Text("Select Country Code", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search country or +91", color = AerovantTextMuted) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = AerovantCyan)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AerovantCyan,
                        unfocusedBorderColor = AerovantNavyBorder,
                        focusedTextColor = AerovantTextPrimary,
                        unfocusedTextColor = AerovantTextPrimary
                    )
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { "${it.isoCode}_${it.dialCode}" }) { country ->
                        val isSelected = country.isoCode == selected.isoCode
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelect(country) },
                            color = if (isSelected) AerovantCyan.copy(alpha = 0.14f) else AerovantNavySurface,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${country.flagEmoji}  ${country.name}",
                                    color = AerovantTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    text = country.dialCode,
                                    color = AerovantCyan,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Close", color = AerovantTextPrimary)
            }
        }
    )
}

@Composable
private fun FeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = AerovantTextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AerovantTextSecondary,
                fontSize = 11.sp
            )
        }
    }
}
