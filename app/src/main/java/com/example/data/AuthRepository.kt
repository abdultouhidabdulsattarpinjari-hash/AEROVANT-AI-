package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

private const val TAG = "AuthRepository"

data class VerifiedAuthClaims(
    val isOwner: Boolean = false,
    val role: String = "user",
    val isApproved: Boolean = false
)

internal tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

sealed class PhoneVerificationEvent {
    data class CodeSent(
        val verificationId: String,
        val resendToken: PhoneAuthProvider.ForceResendingToken
    ) : PhoneVerificationEvent()

    data class InstantVerified(val user: FirebaseUser) : PhoneVerificationEvent()
    data class Failed(val message: String) : PhoneVerificationEvent()
    data class AutoRetrievalTimeout(val verificationId: String) : PhoneVerificationEvent()
}

sealed class GoogleSignInResult {
    data class Success(val user: FirebaseUser) : GoogleSignInResult()
    data object Cancelled : GoogleSignInResult()
    data class Error(val message: String) : GoogleSignInResult()
}

class AuthRepository(
    val auth: FirebaseAuth = Firebase.auth
) {
    val currentUser: FirebaseUser?
        get() = auth.currentUser

    /**
     * Reads verified Firebase Auth custom claims minted exclusively by the backend.
     * Never uses client-side email string comparisons as a security mechanism.
     */
    suspend fun fetchVerifiedClaims(
        user: FirebaseUser? = auth.currentUser,
        forceRefresh: Boolean = false
    ): VerifiedAuthClaims {
        if (user == null) return VerifiedAuthClaims()
        return try {
            val tokenResult = user.getIdToken(forceRefresh).await()
            val claims = tokenResult.claims
            val ownerClaim = claims["owner"] == true ||
                (claims["role"] as? String).equals("owner", ignoreCase = true)
            val roleClaim = (claims["role"] as? String)?.lowercase()
                ?: if (ownerClaim) "owner" else "user"
            val approvedClaim = ownerClaim || claims["approved"] == true
            VerifiedAuthClaims(
                isOwner = ownerClaim,
                role = roleClaim,
                isApproved = approvedClaim
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to refresh auth claims: ${e.message}")
            VerifiedAuthClaims()
        }
    }

    suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }
        return try {
            val res = auth.signInWithEmailAndPassword(cleanEmail, password).await()
            val user = res.user ?: return Result.failure(IllegalStateException("Signed-in session was empty."))
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Email sign-in failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Email sign-in failed.", e))
        }
    }

    suspend fun signUpWithEmail(
        email: String,
        password: String,
        displayName: String = ""
    ): Result<FirebaseUser> {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }
        return try {
            val res = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = res.user ?: return Result.failure(IllegalStateException("Created user session was empty."))
            val cleanName = displayName.trim()
            if (cleanName.isNotBlank()) {
                runCatching {
                    user.updateProfile(
                        UserProfileChangeRequest.Builder()
                            .setDisplayName(cleanName)
                            .build()
                    ).await()
                }
            }
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Email sign-up failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Account creation failed.", e))
        }
    }

    suspend fun deleteCurrentAuthUser(context: Context? = null): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("No authenticated user to delete."))
        return try {
            user.delete().await()
            if (context != null) {
                runCatching {
                    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Auth account deletion requires recent login or backend cleanup: ${e.message}")
            Result.failure(e)
        }
    }

    fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    /**
     * Silent auto sign-in on startup using Credential Manager GetGoogleIdOption (one option per request).
     */
    suspend fun attemptAutoSignIn(context: Context): FirebaseUser? {
        auth.currentUser?.let { return it }
        val activity = context.findActivity() ?: return null
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return null
        }
        if (clientId.isBlank()) return null

        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val result = credentialManager.getCredential(activity, request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val authResult = auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                authResult.user
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            null
        } catch (e: Exception) {
            Log.d(TAG, "Silent auto sign-in skipped: ${e.message}")
            null
        }
    }

    /**
     * Interactive Google Sign-In via Jetpack Credential Manager (GetSignInWithGoogleOption).
     */
    suspend fun signInWithGoogle(context: Context): GoogleSignInResult {
        val activity = context.findActivity()
            ?: return GoogleSignInResult.Error("Unable to launch Google Sign-In without an Activity context.")

        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return GoogleSignInResult.Error("Google Sign-In configuration missing: default_web_client_id not found.")
        }
        if (clientId.isBlank()) {
            return GoogleSignInResult.Error("Google Sign-In Web Client ID is empty.")
        }

        val credentialManager = CredentialManager.create(context)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val response = credentialManager.getCredential(activity, request)
            val cred = response.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val authResult = auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                val user = authResult.user
                    ?: return GoogleSignInResult.Error("Signed-in user session was empty.")
                GoogleSignInResult.Success(user)
            } else {
                GoogleSignInResult.Error("Unexpected credential type received from Google.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            GoogleSignInResult.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credentials found on device: ${e.message}", e)
            GoogleSignInResult.Error("No Google account found on this device. Please add a Google account in Settings.")
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            GoogleSignInResult.Error(e.localizedMessage ?: "Google Sign-In failed. Please try again.")
        }
    }

    /**
     * Fresh Google re-authentication + forced Firebase ID token refresh for sensitive Admin/Owner actions.
     * Never uses hardcoded passwords or client-side email matching.
     */
    suspend fun reauthenticateWithGoogleForAdmin(context: Context): Result<VerifiedAuthClaims> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("No active signed-in session found."))
        val activity = context.findActivity()
            ?: return Result.failure(IllegalStateException("Unable to launch re-authentication without an Activity context."))
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return Result.failure(IllegalStateException("Google Sign-In configuration missing."))
        }
        if (clientId.isBlank()) {
            return Result.failure(IllegalStateException("Google Sign-In Web Client ID is empty."))
        }

        val credentialManager = CredentialManager.create(context)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val response = credentialManager.getCredential(activity, request)
            val cred = response.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val firebaseCred = GoogleAuthProvider.getCredential(token, null)
                currentUser.reauthenticate(firebaseCred).await()
                val freshClaims = fetchVerifiedClaims(currentUser, forceRefresh = true)
                Result.success(freshClaims)
            } else {
                Result.failure(IllegalStateException("Unexpected credential received during re-authentication."))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Admin re-authentication cancelled: ${e.message}")
            Result.failure(IllegalStateException("Re-authentication cancelled."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Admin re-authentication failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Re-authentication failed.", e))
        }
    }

    fun startPhoneNumberVerification(
        context: Context,
        phoneNumberE164: String,
        resendToken: PhoneAuthProvider.ForceResendingToken? = null,
        onEvent: (PhoneVerificationEvent) -> Unit
    ) {
        val activity = context.findActivity()
        if (activity == null) {
            onEvent(PhoneVerificationEvent.Failed("Unable to access host screen for verification."))
            return
        }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                Log.d(TAG, "Phone verification auto-completed for $phoneNumberE164")
                auth.signInWithCredential(credential)
                    .addOnSuccessListener { result ->
                        val user = result.user
                        if (user != null) {
                            onEvent(PhoneVerificationEvent.InstantVerified(user))
                        } else {
                            onEvent(PhoneVerificationEvent.Failed("Phone verification completed, but user session is empty."))
                        }
                    }
                    .addOnFailureListener { err ->
                        Log.e(TAG, "Auto-sign-in after phone verification failed", err)
                        onEvent(PhoneVerificationEvent.Failed(mapPhoneAuthError(err)))
                    }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.e(TAG, "Phone verification failed: ${e.message}", e)
                onEvent(PhoneVerificationEvent.Failed(mapPhoneAuthError(e)))
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                Log.d(TAG, "Verification code sent to $phoneNumberE164")
                onEvent(PhoneVerificationEvent.CodeSent(verificationId, token))
            }

            override fun onCodeAutoRetrievalTimeOut(verificationId: String) {
                Log.d(TAG, "SMS auto-retrieval timed out; awaiting manual OTP entry.")
                onEvent(PhoneVerificationEvent.AutoRetrievalTimeout(verificationId))
            }
        }

        try {
            val builder = PhoneAuthOptions.newBuilder(auth)
                .setPhoneNumber(phoneNumberE164)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(callbacks)

            if (resendToken != null) {
                builder.setForceResendingToken(resendToken)
            }

            PhoneAuthProvider.verifyPhoneNumber(builder.build())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initiate PhoneAuthProvider.verifyPhoneNumber", e)
            onEvent(PhoneVerificationEvent.Failed(mapPhoneAuthError(e)))
        }
    }

    suspend fun verifyOtpAndSignIn(
        verificationId: String,
        smsCode: String,
        displayName: String = ""
    ): Result<FirebaseUser> {
        return try {
            val credential = PhoneAuthProvider.getCredential(verificationId, smsCode.trim())
            val authResult = auth.signInWithCredential(credential).await()
            val user = authResult.user
                ?: return Result.failure(IllegalStateException("Signed-in user session was empty."))

            val cleanName = displayName.trim()
            if (cleanName.isNotBlank() && user.displayName.isNullOrBlank()) {
                try {
                    user.updateProfile(
                        UserProfileChangeRequest.Builder()
                            .setDisplayName(cleanName)
                            .build()
                    ).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Optional profile displayName update skipped: ${e.message}")
                }
            }

            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "OTP verification failed", e)
            Result.failure(IllegalStateException(mapPhoneAuthError(e), e))
        }
    }

    suspend fun signOut(context: Context? = null, onComplete: () -> Unit = {}) {
        withContext(NonCancellable) {
            if (context != null) {
                try {
                    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w("Auth", "Failed to clear credential state: ${e.message}")
                }
            }
            auth.signOut()
            onComplete()
        }
    }

    private fun mapPhoneAuthError(e: Throwable): String {
        val code = (e as? FirebaseAuthException)?.errorCode.orEmpty()
        val msg = e.localizedMessage.orEmpty()
        return when {
            code == "ERROR_OPERATION_NOT_ALLOWED" ||
                msg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ||
                msg.contains("not allowed", ignoreCase = true) ->
                "Phone OTP is not enabled in Firebase Console yet. Tap \"Sign in with Google\" above for instant access, or enable Phone under Firebase Console → Authentication → Sign-in method."
            code == "ERROR_INVALID_PHONE_NUMBER" ->
                "Invalid phone number format. Please include your country code (e.g., +91)."
            code == "ERROR_INVALID_VERIFICATION_CODE" ||
                (e is FirebaseAuthInvalidCredentialsException && msg.contains("verification code", ignoreCase = true)) ->
                "Incorrect verification code. Please check the 6-digit SMS code and try again."
            code == "ERROR_SESSION_EXPIRED" ->
                "Verification code expired. Tap Resend OTP to receive a fresh code."
            e is FirebaseTooManyRequestsException || code == "ERROR_TOO_MANY_REQUESTS" ->
                "Too many SMS requests right now. Please wait a moment or use Sign in with Google above."
            msg.contains("missing", ignoreCase = true) && msg.contains("recaptcha", ignoreCase = true) ->
                "Unable to open verification challenge on this screen. Try Sign in with Google above."
            else -> msg.ifBlank { "Phone verification failed. Please check your connection or use Google Sign-In." }
        }
    }
}
