package com.shizuku.aioperator.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Delete
import androidx.room.Update
import com.shizuku.aioperator.database.entity.OperationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OperationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(execution: OperationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(executions: List<OperationEntity>)

    @Update
    suspend fun update(execution: OperationEntity)

    @Delete
    suspend fun delete(execution: OperationEntity)

    @Query("DELETE FROM operation_executions WHERE startedAt < :beforeTimestamp")
    suspend fun deleteOldExecutions(beforeTimestamp: Long)

    @Query("DELETE FROM operation_executions WHERE operationId = :operationId")
    suspend fun deleteByOperationId(operationId: String)

    @Query("SELECT * FROM operation_executions ORDER BY startedAt DESC LIMIT :limit")
    fun getRecentExecutions(limit: Int): Flow<List<OperationEntity>>

    @Query("SELECT * FROM operation_executions WHERE operationId = :operationId ORDER BY startedAt DESC LIMIT :limit")
    fun getExecutionsByOperation(operationId: String, limit: Int): Flow<List<OperationEntity>>

    @Query("SELECT * FROM operation_executions WHERE executionId = :executionId")
    suspend fun getExecutionById(executionId: String): OperationEntity?

    @Query("SELECT * FROM operation_executions WHERE status IN ('EXECUTING', 'PENDING', 'CONFIRMED')")
    fun getRunningExecutions(): Flow<List<OperationEntity>>

    @Query("SELECT COUNT(*) FROM operation_executions")
    suspend fun getTotalExecutionCount(): Int

    @Query("SELECT COUNT(*) FROM operation_executions WHERE status = 'FAILED'")
    suspend fun getFailedExecutionCount(): Int

    @Query("SELECT * FROM operation_executions ORDER BY startedAt DESC LIMIT :limit OFFSET :offset")
    suspend fun getPagedExecutions(limit: Int, offset: Int): List<OperationEntity>
}
