package com.shizuku.aioperator.core.di

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.shizuku.aioperator.core.ai.LocalAIEngine
import com.shizuku.aioperator.core.database.AppDatabase
import com.shizuku.aioperator.core.security.SecurityManager
import com.shizuku.aioperator.core.shizuku.ShizukuManager
import com.shizuku.aioperator.data.ai.AIRepositoryImpl
import com.shizuku.aioperator.data.app.AppRepositoryImpl
import com.shizuku.aioperator.data.command.CommandRepositoryImpl
import com.shizuku.aioperator.data.report.ReportRepositoryImpl
import com.shizuku.aioperator.data.shizuku.ShizukuRepositoryImpl
import com.shizuku.aioperator.data.storage.StorageRepositoryImpl
import com.shizuku.aioperator.data.system.SystemRepositoryImpl
import com.shizuku.aioperator.domain.repository.AIRepository
import com.shizuku.aioperator.domain.repository.AppRepository
import com.shizuku.aioperator.domain.repository.CommandRepository
import com.shizuku.aioperator.domain.repository.ReportRepository
import com.shizuku.aioperator.domain.repository.ShimRepository
import com.shizuku.aioperator.domain.repository.ShimShizukuRepository
import com.shizuku.aioperator.domain.repository.StorageRepository
import com.shizuku.aioperator.domain.repository.SystemRepository
import com.shizuku.aioperator.feature.aioperator.AIOperatorViewModel
import com.shizuku.aioperator.feature.apanalyzer.AppAnalyzerViewModel
import com.shizuku.aioperator.feature.actioncenter.ActionCenterViewModel
import com.shizuku.aioperator.feature.commandcenter.CommandCenterViewModel
import com.shizuku.aioperator.feature.dashboard.DashboardViewModel
import com.shizuku.aioperator.feature.history.HistoryViewModel
import com.shizuku.aioperator.feature.reportgenerator.ReportGeneratorViewModel
import com.shizuku.aioperator.feature.settings.SettingsViewModel
import com.shizuku.aioperator.feature.shizukumanager.ShizukuManagerViewModel
import com.shizuku.aioperator.feature.storageanalyzer.StorageAnalyzerViewModel
import com.shizuku.aioperator.feature.systeminspector.SystemInspectorViewModel
import com.shizuku.aioperator.feature.systemmonitor.SystemMonitorViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers

class AppContainer(private val application: Application) {

    val coroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    // Database
    val database: AppDatabase = AppDatabase.getInstance(application)

    // Security
    val securityManager: SecurityManager = SecurityManager(application)

    // Shizuku
    val shizukuManager: ShizukuManager = ShizukuManager(application, coroutineScope)
    val shizukuRepository: ShizukuRepositoryImpl = ShizukuRepositoryImpl(application, coroutineScope)

    // Repositories
    val appRepository: AppRepository = AppRepositoryImpl(application, shizukuRepository)
    val systemRepository: SystemRepository = SystemRepositoryImpl(application, shizukuRepository)
    val storageRepository: StorageRepository = StorageRepositoryImpl(application, shizukuRepository)
    val aiRepository: AIRepository = AIRepositoryImpl(application, appRepository as AppRepositoryImpl, systemRepository as SystemRepositoryImpl, storageRepository as StorageRepositoryImpl, CommandRepositoryImpl(application, shizukuRepository))
    val commandRepository: CommandRepository = CommandRepositoryImpl(application, shizukuRepository)
    val reportRepository: ReportRepository = ReportRepositoryImpl(application, appRepository as AppRepositoryImpl, systemRepository as SystemRepositoryImpl, storageRepository as StorageRepositoryImpl, commandRepository as CommandRepositoryImpl)

    // Shim adapters for cross-module dependencies
    val shimAppRepository: ShimRepository = object : ShimRepository {
        override fun getAllApps(forceRefresh: Boolean = false) = appRepository.getAllApps(forceRefresh)
        override fun getSystemApps(forceRefresh: Boolean = false) = appRepository.getSystemApps(forceRefresh)
        override fun getUserApps(forceRefresh: Boolean = false) = appRepository.getUserApps(forceRefresh)
        override fun getDisabledApps(forceRefresh: Boolean = false) = appRepository.getDisabledApps(forceRefresh)
    }

    val shimShizukuRepository: ShimShizukuRepository = object : ShimShizukuRepository {
        override fun observeShizukuStatus() = shizukuRepository.observeShizukuStatus()
    }

    // ViewModel Factories
    val mainViewModelFactory = ViewModelProvider.Factory { modelClass ->
        // MainActivity doesn't need a ViewModel
        throw IllegalArgumentException("Unknown ViewModel")
    }

    val dashboardViewModelFactory = ViewModelProvider.Factory { modelClass ->
        if (modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
            DashboardViewModel(appRepository as AppRepositoryImpl, systemRepository as SystemRepositoryImpl, shimShizukuRepository)
        } else {
            throw IllegalArgumentException("Unknown ViewModel")
        }
    }

    val aiOperatorViewModelFactory = ViewModelProvider.Factory { modelClass ->
        if (modelClass.isAssignableFrom(AIOperatorViewModel::class.java)) {
            AIOperatorViewModel(aiRepository)
        } else {
            throw IllegalArgumentException("Unknown ViewModel")
        }
    }

    val appAnalyzerViewModelFactory = ViewModelProvider.Factory { modelClass ->
        if (modelClass.isAssignableFrom(AppAnalyzerViewModel::class.java)) {
            AppAnalyzerViewModel(appRepository as AppRepositoryImpl)
        } else {
            throw IllegalArgumentException("Unknown ViewModel")
        }
    }

    val systemMonitorViewModelFactory = ViewModelProvider.Factory { modelClass ->
        if (modelClass.isAssignableFrom(SystemMonitorViewModel::class.java)) {
            SystemMonitorViewModel(systemRepository as SystemRepositoryImpl)
        } else {
            throw IllegalArgumentException("Unknown ViewModel")
        }
    }

    val storageAnalyzerViewModelFactory = ViewModelProvider.Factory { modelClass ->
        if (modelClass.isAssignableFrom(StorageAnalyzerViewModel::class.java)) {
            StorageAnalyzerViewModel(storageRepository as StorageRepositoryImpl)
        } else {
            throw IllegalArgumentException("Unknown ViewModel")
        }
    }

    val shizukuManagerViewModelFactory = ViewModelProvider.Factory { modelClass ->
        if (modelClass.isAssignableFrom(ShizukuManagerViewModel::class.java)) {
            ShizukuManagerViewModel(shizukuManager)
        } else {
            throw IllegalArgumentException("Unknown ViewModel")
        }
    }

    val actionCenterViewModelFactory = ViewModelProvider.Factory { modelClass ->
        if (modelClass.isAssignableFrom(ActionCenterViewModel::class.java)) {
            ActionCenterViewModel(appRepository as AppRepositoryImpl)
        } else {
            throw IllegalArgumentException("Unknown ViewModel")
        }
    }

    val commandCenterViewModelFactory = ViewModelProvider.Factory { modelClass ->
        if (modelClass.isAssignableFrom(CommandCenterViewModel::class.java)) {
            CommandCenterViewModel(commandRepository as CommandRepositoryImpl)
        } else {
            throw IllegalArgumentException("Unknown ViewModel")
        }
    }

    val historyViewModelFactory = ViewModelProvider.Factory { modelClass ->
        if (modelClass.isAssignableFrom(HistoryViewModel::class.java)) {
            HistoryViewModel(commandRepository as CommandRepositoryImpl, reportRepository as ReportRepositoryImpl)
        } else {
            throw IllegalArgumentException("Unknown ViewModel")
        }
    }

    val settingsViewModelFactory = ViewModelProvider.Factory { modelClass ->
        if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
            SettingsViewModel(securityManager)
        } else {
            throw IllegalArgumentException("Unknown ViewModel")
        }
    }

    val reportGeneratorViewModelFactory = ViewModelProvider.Factory { modelClass ->
        if (modelClass.isAssignableFrom(ReportGeneratorViewModel::class.java)) {
            ReportGeneratorViewModel(reportRepository as ReportRepositoryImpl)
        } else {
            throw IllegalArgumentException("Unknown ViewModel")
        }
    }

    val systemInspectorViewModelFactory = ViewModelProvider.Factory { modelClass ->
        if (modelClass.isAssignableFrom(SystemInspectorViewModel::class.java)) {
            SystemInspectorViewModel(systemRepository as SystemRepositoryImpl)
        } else {
            throw IllegalArgumentException("Unknown ViewModel")
        }
    }

    fun cleanup() {
        coroutineScope.coroutineContext.cancelChildren()
        shizukuManager.cleanup()
    }
}

// Extension to get container from Context
fun Context.getContainer(): AppContainer {
    val app = applicationContext as ShizukuAIApplication
    return app.container
}

// Shim interfaces for cross-module dependencies
interface ShimRepository {
    fun getAllApps(forceRefresh: Boolean = false): com.shizuku.aioperator.domain.repository.Result<List<com.shizuku.aioperator.domain.model.AppInfo>>
    fun getSystemApps(forceRefresh: Boolean = false): com.shizuku.aioperator.domain.repository.Result<List<com.shizuku.aioperator.domain.model.AppInfo>>
    fun getUserApps(forceRefresh: Boolean = false): com.shizuku.aioperator.domain.repository.Result<List<com.shizuku.aioperator.domain.model.AppInfo>>
    fun getDisabledApps(forceRefresh: Boolean = false): com.shizuku.aioperator.domain.repository.Result<List<com.shizuku.aioperator.domain.model.AppInfo>>
}

interface ShimShizukuRepository {
    fun observeShizukuStatus(): kotlinx.coroutines.flow.Flow<com.shizuku.aioperator.domain.repository.Result<com.shizuku.aioperator.domain.model.ShizukuStatus>>
}
