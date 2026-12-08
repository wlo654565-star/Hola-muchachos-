package com.shizuku.aioperator.feature.commandcenter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shizuku.aioperator.domain.model.OperationDefinition
import com.shizuku.aioperator.domain.model.OperationExecution
import com.shizuku.aioperator.domain.model.RiskLevel
import com.shizuku.aioperator.domain.repository.CommandRepository
import com.shizuku.aioperator.domain.repository.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers

class CommandCenterViewModel(
    private val commandRepository: CommandRepository
) : ViewModel() {

    private val _operations = MutableStateFlow<Result<List<OperationDefinition>>>(Result.Loading)
    val operations = _operations.asStateFlow()

    private val _history = MutableStateFlow<Result<List<OperationExecution>>>(Result.Loading)
    val history = _history.asStateFlow()

    private val _isExecuting = MutableStateFlow(false)
    val isExecuting = _isExecuting.asStateFlow()

    private val _selectedOperation = MutableStateFlow<OperationDefinition?>(null)
    val selectedOperation = _selectedOperation.asStateFlow()

    init {
        loadOperations()
        loadHistory()
    }

    fun loadOperations() {
        viewModelScope.launch {
            _operations.value = commandRepository.getWhitelistedOperations()
        }
    }

    fun loadHistory() {
        viewModelScope.launch {
            _history.value = commandRepository.getOperationHistory(100)
        }
    }

    fun selectOperation(operation: OperationDefinition) {
        _selectedOperation.value = operation
    }

    fun executeOperation(operationId: String, parameters: Map<String, String>, confirmed: Boolean) {
        if (!confirmed) return
        viewModelScope.launch(Dispatchers.IO) {
            _isExecuting.value = true
            val result = commandRepository.executeOperation(operationId, parameters, if (confirmed) "confirmed" else null)
            result.onSuccess { executionResult ->
                loadHistory()
            }.onError { error ->
                // Error handled in result
            }
            _isExecuting.value = false
        }
    }

    fun retryExecution(executionId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            commandRepository.retryOperation(executionId)
            loadHistory()
        }
    }
}
