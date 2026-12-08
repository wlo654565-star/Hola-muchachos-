package com.shizuku.aioperator

import android.app.Application
import android.content.Context
import androidx.lifecycle.ProcessLifecycleOwner
import rikka.shizuku.Shizuku

class ShizukuAIApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Initialize Shizuku
        Shizuku.init(this)

        // Start Shizuku service if permission granted
        if (Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            Shizuku.start()
        }

        // Register lifecycle callbacks
        ProcessLifecycleOwner.get().lifecycle.addObserver(AppLifecycleObserver())
    }

    companion object {
        @Suppress("UNUSED_PARAMETER")
        fun getInstance(context: Context): ShizukuAIApplication {
            return context.applicationContext as ShizukuAIApplication
        }
    }
}

class AppLifecycleObserver : androidx.lifecycle.DefaultLifecycleObserver {
    override fun onStart(owner: androidx.lifecycle.LifecycleOwner) {
        // App came to foreground
    }

    override fun onStop(owner: androidx.lifecycle.LifecycleObserver) {
        // App went to background
    }
}
