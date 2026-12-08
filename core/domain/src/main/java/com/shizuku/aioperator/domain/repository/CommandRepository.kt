package com.shizuku.aioperator.domain.repository

import com.shizuku.aioperator.domain.model.ActionReference
import com.shizuku.aioperator.domain.model.OperationDefinition
import com.shizuku.aioperator.domain.model.RiskLevel
import kotlinx.coroutines.flow.Flow

interface CommandRepository {
    suspend fun getWhitelistedOperations(): Result<List<OperationDefinition>>
    suspend fun executeOperation(
        operationId: String,
        parameters: Map<String, String>,
        confirmationToken: String? = null
    ): Result<OperationResult>
    suspend fun validateOperation(operationId: String, parameters: Map<String, String>): Result<ValidationResult>
    suspend fun getOperationHistory(limit: Int = 100): Result<List<OperationExecution>>
    suspend fun addToWhitelist(operation: OperationDefinition): Result<Boolean>
    suspend fun removeFromWhitelist(operationId: String): Result<Boolean>
    suspend fun updateWhitelistOperation(operation: OperationDefinition): Result<Boolean>
    suspend fun getExecutionLog(executionId: String): Result<OperationExecution>
    fun observeWhitelistedOperations(): Flow<Result<List<OperationDefinition>>>
    fun observeExecutionHistory(): Flow<Result<List<OperationExecution>>>
    suspend fun cancelOperation(executionId: String): Result<Boolean>
    suspend fun retryOperation(executionId: String): Result<OperationResult>
}

data class OperationResult(
    val executionId: String,
    val operationId: String,
    val status: ActionStatus,
    val output: String = "",
    val error: String? = null,
    val startedAt: Long = System.currentTimeMillis(),
    val completedAt: Long = 0,
    val duration: Long = 0,
    val riskLevel: RiskLevel,
    val parameters: Map<String, String> = emptyMap(),
    val metadata: Map<String, String> = emptyMap()
) {
    val isSuccessful: Boolean get() = status == ActionStatus.SUCCESS
    val formattedDuration: String get() = formatDuration(duration)
}

data class ValidationResult(
    val isValid: Boolean,
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val missingPermissions: List<String> = emptyList(),
    val estimatedRisk: RiskLevel = RiskLevel.LOW,
    val requiresConfirmation: Boolean = true
)

data class OperationExecution(
    val executionId: String,
    val operationId: String,
    val operationName: String,
    val parameters: Map<String, String>,
    val status: ActionStatus,
    val output: String,
    val error: String?,
    val riskLevel: RiskLevel,
    val startedAt: Long,
    val completedAt: Long,
    val duration: Long,
    val initiatedBy: String = "user",
    val confirmationToken: String? = null
) {
    val isCompleted: Boolean get() = status in setOf(ActionStatus.SUCCESS, ActionStatus.FAILED, ActionStatus.CANCELLED)
    val formattedDate: String get() = android.text.format.DateFormat.format("yyyy-MM-dd HH:mm:ss", startedAt).toString()
    val formattedDuration: String get() = formatDuration(duration)
}

private fun formatDuration(millis: Long): String {
    return when {
        millis < 1000 -> "${millis}ms"
        millis < 60_000 -> String.format("%.1fs", millis / 1000.0)
        millis < 3_600_000 -> String.format("%dm %ds", millis / 60_000, (millis % 60_000) / 1000)
        else -> String.format("%dh %dm", millis / 3_600_000, (millis % 3_600_000) / 60_000)
    }
}

enum class ActionStatus {
    PENDING,
    CONFIRMED,
    EXECUTING,
    SUCCESS,
    FAILED,
    CANCELLED
}
