package com.shizuku.aioperator.feature.systeminspector

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.domain.repository.SystemRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers

class SystemInspectorViewModel(
    private val systemRepository: SystemRepository
) : ViewModel() {

    private val _systemProperties = MutableStateFlow<Result<Map<String, String>>>(Result.Loading)
    val systemProperties = _systemProperties.asStateFlow()

    private val _runningProcesses = MutableStateFlow<Result<List<com.shizuku.aioperator.domain.repository.ProcessInfo>>>(Result.Loading)
    val runningProcesses = _runningProcesses.asStateFlow()

    private val _systemServices = MutableStateFlow<Result<List<com.shizuku.aioperator.domain.repository.ServiceInfo>>>(Result.Loading)
    val systemServices = _systemServices.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        viewModelScope.launch {
            _isLoading.value = true
            _systemProperties.value = systemRepository.getDeviceProperties()
            _runningProcesses.value = systemRepository.getRunningProcesses()
            _systemServices.value = systemRepository.getSystemServices()
            _isLoading.value = false
        }
    }
}
