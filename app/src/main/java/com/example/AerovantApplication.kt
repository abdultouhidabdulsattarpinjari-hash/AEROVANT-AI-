package com.example

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp

class AerovantApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
            Log.d("AerovantApp", "FirebaseApp initialized successfully in Application.onCreate()")
        } catch (e: Exception) {
            Log.e("AerovantApp", "Failed to initialize Firebase in Application", e)
        }
        // Ad SDKs initialize lazily on demand when ad surfaces or rewarded ads are requested,
        // avoiding premature WebView/Chromium startup overhead and seed loader noise.
    }
}
