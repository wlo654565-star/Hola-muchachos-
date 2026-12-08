package com.shizuku.aioperator.feature.storageanalyzer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shizuku.aioperator.domain.model.StorageInfo
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.domain.repository.StorageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers

class StorageAnalyzerViewModel(
    private val storageRepository: StorageRepository
) : ViewModel() {

    private val _volumes = MutableStateFlow<Result<List<StorageInfo>>>(Result.Loading)
    val volumes = _volumes.asStateFlow()

    private val _currentAnalysis = MutableStateFlow<Result<StorageInfo>?>(null)
    val currentAnalysis = _currentAnalysis.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning = _isScanning.asStateFlow()

    private val _selectedPath = MutableStateFlow<String>("/storage/emulated/0")
    val selectedPath = _selectedPath.asStateFlow()

    init {
        loadVolumes()
    }

    fun loadVolumes() {
        viewModelScope.launch {
            _volumes.value = storageRepository.getStorageVolumes()
        }
    }

    fun analyzeStorage(path: String) {
        viewModelScope.launch {
            _isScanning.value = true
            _selectedPath.value = path
            _currentAnalysis.value = storageRepository.analyzeStorage(path, 3)
            _isScanning.value = false
        }
    }

    fun scanDownloads() {
        viewModelScope.launch {
            _isScanning.value = true
            _currentAnalysis.value = storageRepository.scanDownloadsFolder()
            _isScanning.value = false
        }
    }

    fun generateCleanupReport(storageInfo: StorageInfo) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = storageRepository.generateCleanupReport(storageInfo)
            // Handle result
        }
    }
}
