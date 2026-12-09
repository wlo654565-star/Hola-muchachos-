package com.shizuku.aioperator

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.shizuku.aioperator.core.di.AppContainer
import com.shizuku.aioperator.core.di.ContainerProvider

class ShizukuAIApplication : Application(), ContainerProvider {

    override val container: AppContainer by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AppContainer(this)
    }

    override fun onCreate() {
        super.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(AppLifecycleObserver())
    }
}

class AppLifecycleObserver : DefaultLifecycleObserver {

    override fun onStart(owner: LifecycleOwner) {
        // La aplicación pasó a primer plano.
    }

    override fun onStop(owner: LifecycleOwner) {
        // La aplicación pasó a segundo plano.
    }
}
