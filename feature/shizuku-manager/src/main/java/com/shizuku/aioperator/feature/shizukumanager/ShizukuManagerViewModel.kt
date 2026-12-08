package com.shizuku.aioperator.feature.shizukumanager

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shizuku.aioperator.core.shizuku.ShizukuManager
import com.shizuku.aioperator.domain.model.ShizukuStatus
import com.shizuku.aioperator.domain.repository.PermissionStatus
import com.shizuku.aioperator.domain.repository.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers

class ShizukuManagerViewModel(
    private val shizukuManager: ShizukuManager
) : ViewModel() {

    private val _status = MutableStateFlow<Result<ShizukuStatus>>(Result.Loading)
    val status = _status.asStateFlow()

    private val _permission = MutableStateFlow<Result<PermissionStatus>>(Result.Loading)
    val permission = _permission.asStateFlow()

    private val _connectionLog = MutableStateFlow<List<String>>(emptyList())
    val connectionLog = _connectionLog.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    init {
        observeShizuku()
    }

    private fun observeShizuku() {
        viewModelScope.launch {
            shizukuManager.status.collect { result ->
                _status.value = result
            }
        }
        viewModelScope.launch {
            shizukuManager.permission.collect { result ->
                _permission.value = result
            }
        }
        viewModelScope.launch {
            shizukuManager.connectionLog.collect { log ->
                _connectionLog.value = log
            }
        }
    }

    fun requestPermission() {
        viewModelScope.launch {
            _isLoading.value = true
            shizukuManager.requestPermission()
            _isLoading.value = false
        }
    }

    fun connect() {
        viewModelScope.launch {
            _isLoading.value = true
            shizukuManager.connect()
            _isLoading.value = false
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            _isLoading.value = true
            shizukuManager.disconnect()
            _isLoading.value = false
        }
    }

    fun openShizukuApp() {
        shizukuManager.openShizukuApp()
    }

    fun openShizukuSettings() {
        shizukuManager.openShizukuSettings()
    }

    fun clearLog() {
        shizukuManager.clearLog()
    }

    fun executeTestCommand() {
        viewModelScope.launch(Dispatchers.IO) {
            val result = shizukuManager.executeCommand("shizuku --version && shizuku --api-level && echo 'Test OK'")
            // Result handled by log observer
        }
    }
}
