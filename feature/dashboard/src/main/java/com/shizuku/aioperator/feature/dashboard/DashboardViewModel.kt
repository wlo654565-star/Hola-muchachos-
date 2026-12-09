package com.shizuku.aioperator.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shizuku.aioperator.domain.model.AppInfo
import com.shizuku.aioperator.domain.model.ShizukuStatus
import com.shizuku.aioperator.domain.model.SystemInfo
import com.shizuku.aioperator.domain.repository.AppRepository
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.domain.repository.ShimShizukuRepository
import com.shizuku.aioperator.domain.repository.SystemRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DashboardViewModel(
    private val appRepository: AppRepository,
    private val systemRepository: SystemRepository,
    private val shizukuRepository: ShimShizukuRepository
) : ViewModel() {

    private val _systemInfo = MutableStateFlow<Result<SystemInfo>>(Result.Loading)
    val systemInfo = _systemInfo.asStateFlow()

    private val _shizukuStatus = MutableStateFlow<Result<ShizukuStatus>>(Result.Loading)
    val shizukuStatus = _shizukuStatus.asStateFlow()

    private val _appCounts = MutableStateFlow(AppCounts())
    val appCounts = _appCounts.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    init {
        loadData()
    }

    fun loadData(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                refreshAll(forceRefresh)
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    private suspend fun refreshAll(forceRefresh: Boolean) {
        withContext(Dispatchers.IO) {
            _systemInfo.value = systemRepository.getSystemInfo(forceRefresh)
            _shizukuStatus.value = shizukuRepository.observeShizukuStatus().first()

            val apps: List<AppInfo> = appRepository.getAllApps(forceRefresh).getOrElse(emptyList())
            _appCounts.value = AppCounts(
                total = apps.size,
                system = apps.count { it.isSystemApp },
                user = apps.count { !it.isSystemApp },
                disabled = apps.count { !it.isEnabled }
            )
        }
    }

    data class AppCounts(
        val total: Int = 0,
        val system: Int = 0,
        val user: Int = 0,
        val disabled: Int = 0
    )
}
