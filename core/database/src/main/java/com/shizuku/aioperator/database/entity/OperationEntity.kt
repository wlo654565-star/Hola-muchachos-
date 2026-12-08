package com.shizuku.aioperator.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.shizuku.aioperator.database.converters.Converters
import com.shizuku.aioperator.domain.model.ActionStatus
import com.shizuku.aioperator.domain.model.OperationExecution
import com.shizuku.aioperator.domain.model.RiskLevel
import kotlinx.serialization.Serializable

@Entity(
    tableName = "operation_executions",
    indices = [Index("operationId"), Index("startedAt"), Index("status")]
)
@Serializable
data class OperationEntity(
    @PrimaryKey
    val executionId: String,
    val operationId: String,
    val operationName: String,
    @TypeConverters(Converters::class)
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
    companion object {
        fun fromExecution(execution: OperationExecution): OperationEntity {
            return OperationEntity(
                executionId = execution.executionId,
                operationId = execution.operationId,
                operationName = execution.operationName,
                parameters = execution.parameters,
                status = execution.status,
                output = execution.output,
                error = execution.error,
                riskLevel = execution.riskLevel,
                startedAt = execution.startedAt,
                completedAt = execution.completedAt,
                duration = execution.duration,
                initiatedBy = execution.initiatedBy,
                confirmationToken = execution.confirmationToken
            )
        }

        fun toExecution(entity: OperationEntity): OperationExecution {
            return OperationExecution(
                executionId = entity.executionId,
                operationId = entity.operationId,
                operationName = entity.operationName,
                parameters = entity.parameters,
                status = entity.status,
                output = entity.output,
                error = entity.error,
                riskLevel = entity.riskLevel,
                startedAt = entity.startedAt,
                completedAt = entity.completedAt,
                duration = entity.duration,
                initiatedBy = entity.initiatedBy,
                confirmationToken = entity.confirmationToken
            )
        }
    }
}
