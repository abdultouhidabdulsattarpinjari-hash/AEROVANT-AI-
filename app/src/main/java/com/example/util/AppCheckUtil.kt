package com.example.util

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

// App Check contract keys defined by the Firebase SDK and runtime harness.
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

// Local metadata prefs to distinguish harness-injected debug tokens from standalone device launches.
private const val META_PREFS = "aerovant_appcheck_meta"
private const val KEY_HAS_HARNESS_TOKEN = "has_harness_debug_token"
private const val LEGACY_INVALID_DEBUG_TOKEN = "AEROVANT-DEBUG-TOKEN-2026-SECRET"

/**
 * Configures Firebase App Check before Compose UI, ViewModels, or Firebase AI calls run.
 *
 * - In AI Studio / test harness debug launches: persists FIREBASE_APPCHECK_DEBUG_TOKEN
 *   synchronously with commit() and installs DebugAppCheckProviderFactory.
 * - On standalone physical Android devices (Debug or Release APK without harness token):
 *   installs RecaptchaAppCheckProviderFactory using the provisioned recaptcha_site_key so
 *   Firebase AI Logic calls do not fail with "Firebase App Check token is invalid."
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        // 1. Ensure FirebaseApp is initialized
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val debugPrefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        val metaPrefs = context.getSharedPreferences(META_PREFS, Context.MODE_PRIVATE)

        // Clean up any previously persisted invalid placeholder token from older builds.
        if (debugPrefs.getString(DEBUG_SECRET_KEY, null) == LEGACY_INVALID_DEBUG_TOKEN) {
            debugPrefs.edit().remove(DEBUG_SECRET_KEY).commit()
            metaPrefs.edit().putBoolean(KEY_HAS_HARNESS_TOKEN, false).commit()
            Log.w(TAG, "Removed legacy invalid App Check debug placeholder token.")
        }

        val appCheck = FirebaseAppCheck.getInstance()

        if (BuildConfig.DEBUG) {
            val intentDebugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!intentDebugToken.isNullOrBlank()) {
                // CRITICAL: Use commit() synchronously before DebugAppCheckProviderFactory reads it.
                debugPrefs.edit()
                    .putString(DEBUG_SECRET_KEY, intentDebugToken)
                    .commit()
                metaPrefs.edit()
                    .putBoolean(KEY_HAS_HARNESS_TOKEN, true)
                    .commit()
                appCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                Log.d(TAG, "App Check debug secret configured from launch Intent.")
                return
            }

            val hasStoredHarnessToken = metaPrefs.getBoolean(KEY_HAS_HARNESS_TOKEN, false) &&
                !debugPrefs.getString(DEBUG_SECRET_KEY, null).isNullOrBlank()

            if (hasStoredHarnessToken) {
                appCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                Log.d(TAG, "DebugAppCheckProviderFactory installed with persisted harness token.")
                return
            }

            // Standalone device launch (no emulator harness debug token): use reCAPTCHA Enterprise if available.
            if (installRecaptchaProvider(context, appCheck)) {
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed for standalone device debug build.")
            } else {
                appCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                Log.w(TAG, "No debug token or recaptcha_site_key found; fell back to DebugAppCheckProviderFactory.")
            }
        } else {
            if (!installRecaptchaProvider(context, appCheck)) {
                Log.e(TAG, "recaptcha_site_key missing or blank in release build.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

private fun installRecaptchaProvider(context: Context, appCheck: FirebaseAppCheck): Boolean {
    val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
    if (resId == 0) {
        Log.e(TAG, "recaptcha_site_key string resource not found in package.")
        return false
    }
    val siteKey = context.getString(resId)
    if (siteKey.isBlank()) {
        Log.e(TAG, "recaptcha_site_key resource string is blank.")
        return false
    }
    appCheck.installAppCheckProviderFactory(
        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
    )
    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
    return true
}
