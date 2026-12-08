package com.shizuku.aioperator.feature.systemmonitor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.domain.repository.SystemRepository
import com.shizuku.aioperator.domain.model.SystemInfo
import com.shizuku.aioperator.domain.repository.RamInfo
import com.shizuku.aioperator.domain.repository.CpuInfo
import com.shizuku.aioperator.domain.repository.BatteryInfo
import com.shizuku.aioperator.domain.repository.SensorInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers

class SystemMonitorViewModel(
    private val systemRepository: SystemRepository
) : ViewModel() {

    private val _systemInfo = MutableStateFlow<Result<SystemInfo>>(Result.Loading)
    val systemInfo = _systemInfo.asStateFlow()

    private val _ramInfo = MutableStateFlow<Result<RamInfo>>(Result.Loading)
    val ramInfo = _ramInfo.asStateFlow()

    private val _cpuInfo = MutableStateFlow<Result<CpuInfo>>(Result.Loading)
    val cpuInfo = _cpuInfo.asStateFlow()

    private val _batteryInfo = MutableStateFlow<Result<BatteryInfo>>(Result.Loading)
    val batteryInfo = _batteryInfo.asStateFlow()

    private val _sensors = MutableStateFlow<Result<List<SensorInfo>>>(Result.Loading)
    val sensors = _sensors.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    init {
        refreshAll()
    }

    fun refreshAll() {
        viewModelScope.launch {
            _isRefreshing.value = true
            _systemInfo.value = systemRepository.getSystemInfo(true)
            _ramInfo.value = systemRepository.getRamInfo()
            _cpuInfo.value = systemRepository.getCpuInfo()
            _batteryInfo.value = systemRepository.getBatteryInfo()
            _sensors.value = systemRepository.getSensorInfo()
            _isRefreshing.value = false
        }
    }
}
