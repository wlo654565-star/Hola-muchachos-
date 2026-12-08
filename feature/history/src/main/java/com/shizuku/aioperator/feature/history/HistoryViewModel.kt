package com.shizuku.aioperator.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shizuku.aioperator.domain.model.ChatMessage
import com.shizuku.aioperator.domain.model.OperationExecution
import com.shizuku.aioperator.domain.model.Report
import com.shizuku.aioperator.domain.repository.CommandRepository
import com.shizuku.aioperator.domain.repository.ReportRepository
import com.shizuku.aioperator.domain.repository.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers

class HistoryViewModel(
    private val commandRepository: CommandRepository,
    private val reportRepository: ReportRepository
) : ViewModel() {

    private val _chatHistory = MutableStateFlow<Result<List<ChatMessage>>>(Result.Loading)
    val chatHistory = _chatHistory.asStateFlow()

    private val _operationHistory = MutableStateFlow<Result<List<OperationExecution>>>(Result.Loading)
    val operationHistory = _operationHistory.asStateFlow()

    private val _reports = MutableStateFlow<Result<List<Report>>>(Result.Loading)
    val reports = _reports.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        viewModelScope.launch {
            _chatHistory.value = Result.Success(emptyList()) // Load from database
            _operationHistory.value = commandRepository.getOperationHistory(200)
            _reports.value = reportRepository.getAllReports(50)
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            // Clear from database
            _chatHistory.value = Result.Success(emptyList())
        }
    }

    fun clearOperationHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            // Clear from database
            _operationHistory.value = Result.Success(emptyList())
        }
    }

    fun clearReports() {
        viewModelScope.launch(Dispatchers.IO) {
            // Clear from database
            _reports.value = Result.Success(emptyList())
        }
    }

    fun exportHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            // Export to file
        }
    }
}
