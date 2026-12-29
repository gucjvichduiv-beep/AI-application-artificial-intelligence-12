package com.example

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

class AetherApp : Application() {
    override fun onCreate() {
        super.onCreate()
        initFirebase()
    }

    private fun initFirebase() {
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                val options = FirebaseOptions.Builder()
                    .setApplicationId("1:181477736066:android:7e4320af2efaf6901d7e9b")
                    .setApiKey("AIzaSyCcGS5LX8h6Y-CsfBiDzboTh75J1pRkF1s")
                    .setProjectId("gen-lang-client-0230997110")
                    .setStorageBucket("gen-lang-client-0230997110.firebasestorage.app")
                    .build()
                FirebaseApp.initializeApp(this, options)
                Log.d("AetherApp", "FirebaseApp initialized successfully with options")
            } else {
                Log.d("AetherApp", "FirebaseApp already initialized by provider")
            }
        } catch (e: Exception) {
            Log.w("AetherApp", "Firebase initialization fallback: ${e.message}")
            try {
                FirebaseApp.initializeApp(this)
            } catch (ignored: Exception) {
                Log.e("AetherApp", "FirebaseApp auto-init failed: ${ignored.message}")
            }
        }
    }
}
