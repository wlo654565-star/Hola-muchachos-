package com.shizuku.aioperator.feature.actioncenter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shizuku.aioperator.domain.model.AppInfo
import com.shizuku.aioperator.domain.model.RiskLevel
import com.shizuku.aioperator.domain.repository.AppRepository
import com.shizuku.aioperator.domain.repository.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers

class ActionCenterViewModel(
    private val appRepository: AppRepository
) : ViewModel() {

    private val _apps = MutableStateFlow<Result<List<AppInfo>>>(Result.Loading)
    val apps = _apps.asStateFlow()

    private val _selectedApp = MutableStateFlow<AppInfo?>(null)
    val selectedApp = _selectedApp.asStateFlow()

    private val _isExecuting = MutableStateFlow(false)
    val isExecuting = _isExecuting.asStateFlow()

    private val _lastResult = MutableStateFlow<String>("")
    val lastResult = _lastResult.asStateFlow()

    init {
        loadApps()
    }

    fun loadApps() {
        viewModelScope.launch {
            _apps.value = appRepository.getAllApps(false)
        }
    }

    fun selectApp(app: AppInfo) {
        _selectedApp.value = app
    }

    fun clearSelection() {
        _selectedApp.value = null
    }

    fun enableApp(packageName: String, confirmed: Boolean) {
        if (!confirmed) return
        viewModelScope.launch {
            _isExecuting.value = true
            val result = appRepository.enableApp(packageName)
            result.onSuccess { success ->
                _lastResult.value = if (success) "App habilitada correctamente" else "Error habilitando app"
                loadApps()
            }.onError { error ->
                _lastResult.value = "Error: ${error.message}"
            }
            _isExecuting.value = false
        }
    }

    fun disableApp(packageName: String, confirmed: Boolean) {
        if (!confirmed) return
        viewModelScope.launch {
            _isExecuting.value = true
            val result = appRepository.disableApp(packageName)
            result.onSuccess { success ->
                _lastResult.value = if (success) "App deshabilitada correctamente" else "Error deshabilitando app"
                loadApps()
            }.onError { error ->
                _lastResult.value = "Error: ${error.message}"
            }
            _isExecuting.value = false
        }
    }

    fun forceStopApp(packageName: String) {
        viewModelScope.launch {
            _isExecuting.value = true
            val result = appRepository.forceStopApp(packageName)
            result.onSuccess { success ->
                _lastResult.value = if (success) "App detenida correctamente" else "Error deteniendo app"
            }.onError { error ->
                _lastResult.value = "Error: ${error.message}"
            }
            _isExecuting.value = false
        }
    }

    fun clearAppCache(packageName: String) {
        viewModelScope.launch {
            _isExecuting.value = true
            val result = appRepository.clearAppCache(packageName)
            result.onSuccess { success ->
                _lastResult.value = if (success) "Caché limpiada correctamente" else "Error limpiando caché"
            }.onError { error ->
                _lastResult.value = "Error: ${error.message}"
            }
            _isExecuting.value = false
        }
    }
}
