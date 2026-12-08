package com.shizuku.aioperator.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shizuku.aioperator.domain.model.ShizukuStatus
import com.shizuku.aioperator.domain.model.SystemInfo
import com.shizuku.aioperator.domain.repository.AppRepository
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.domain.repository.ShimRepository
import com.shizuku.aioperator.domain.repository.SystemRepository
import com.shizuku.aioperator.domain.repository.ShimShizukuRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers

class DashboardViewModel(
    private val appRepository: AppRepository,
    private val systemRepository: SystemRepository,
    private val shizukuRepository: ShimShizukuRepository
) : ViewModel() {

    private val _systemInfo = MutableStateFlow<Result<SystemInfo>>(Result.Loading)
    val systemInfo = _systemInfo.asStateFlow()

    private val _shizukuStatus = MutableStateFlow<Result<ShizukuStatus>>(Result.Loading)
    val shizukuStatus = _shizukuStatus.asStateFlow()

    private val _appCounts = MutableStateFlow<AppCounts>(AppCounts())
    val appCounts = _appCounts.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    init {
        loadData()
    }

    fun loadData(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _isRefreshing.value = true
            refreshAll(forceRefresh)
            _isRefreshing.value = false
        }
    }

    private fun refreshAll(forceRefresh: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val systemInfoResult = systemRepository.getSystemInfo(forceRefresh)
            _systemInfo.postValue(systemInfoResult)

            val shizukuStatusResult = shizukuRepository.observeShizukuStatus().value ?: Result.Loading
            _shizukuStatus.postValue(shizukuStatusResult)

            val appsResult = appRepository.getAllApps(forceRefresh)
            appsResult.onSuccess { apps ->
                _appCounts.postValue(AppCounts(
                    total = apps.size,
                    system = apps.count { it.isSystemApp },
                    user = apps.count { !it.isSystemApp },
                    disabled = apps.count { !it.isEnabled }
                ))
            }
        }
    }

    data class AppCounts(
        val total: Int = 0,
        val system: Int = 0,
        val user: Int = 0,
        val disabled: Int = 0
    )
}

// Shim interfaces to avoid circular dependencies
interface ShimRepository {
    fun getAllApps(forceRefresh: Boolean = false): Result<List<com.shizuku.aioperator.domain.model.AppInfo>>
    fun getSystemApps(forceRefresh: Boolean = false): Result<List<com.shizuku.aioperator.domain.model.AppInfo>>
    fun getUserApps(forceRefresh: Boolean = false): Result<List<com.shizuku.aioperator.domain.model.AppInfo>>
    fun getDisabledApps(forceRefresh: Boolean = false): Result<List<com.shizuku.aioperator.domain.model.AppInfo>>
}

interface ShimShizukuRepository {
    fun observeShizukuStatus(): kotlinx.coroutines.flow.Flow<Result<com.shizuku.aioperator.domain.model.ShizukuStatus>>
}
