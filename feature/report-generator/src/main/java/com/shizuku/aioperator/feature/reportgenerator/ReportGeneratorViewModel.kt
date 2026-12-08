package com.shizuku.aioperator.feature.reportgenerator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shizuku.aioperator.domain.model.Report
import com.shizuku.aioperator.domain.model.ReportType
import com.shizuku.aioperator.domain.model.ExportFormat
import com.shizuku.aioperator.domain.repository.ReportRepository
import com.shizuku.aioperator.domain.repository.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers

class ReportGeneratorViewModel(
    private val reportRepository: ReportRepository
) : ViewModel() {

    private val _reports = MutableStateFlow<Result<List<Report>>>(Result.Loading)
    val reports = _reports.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating = _isGenerating.asStateFlow()

    private val _lastGenerated = MutableStateFlow<Report?>(null)
    val lastGenerated = _lastGenerated.asStateFlow()

    init {
        loadReports()
    }

    fun loadReports() {
        viewModelScope.launch {
            _reports.value = reportRepository.getAllReports(50)
        }
    }

    fun generateReport(type: ReportType) {
        viewModelScope.launch {
            _isGenerating.value = true
            val result = reportRepository.generateReport(type)
            result.onSuccess { report ->
                _lastGenerated.value = report
                loadReports()
            }.onError { error ->
                // Handle error
            }
            _isGenerating.value = false
        }
    }

    fun exportReport(report: Report, format: ExportFormat) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = reportRepository.exportReport(report, format)
            result.onSuccess { path ->
                // Show success
            }.onError { error ->
                // Handle error
            }
        }
    }

    fun deleteReport(reportId: String) {
        viewModelScope.launch {
            val result = reportRepository.deleteReport(reportId)
            result.onSuccess { _ ->
                loadReports()
            }
        }
    }
}
