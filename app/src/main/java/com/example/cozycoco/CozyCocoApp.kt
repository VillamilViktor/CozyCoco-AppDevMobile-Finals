package com.example.cozycoco

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

class CozyCocoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Apply the saved theme (light / dark / system) before any screen opens
        AppCompatDelegate.setDefaultNightMode(SettingsStore(this).nightMode())
    }
}
