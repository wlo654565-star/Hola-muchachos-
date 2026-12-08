package com.shizuku.aioperator.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Delete
import androidx.room.Update
import com.shizuku.aioperator.database.entity.ReportEntity
import com.shizuku.aioperator.domain.model.ReportType
import kotlinx.coroutines.flow.Flow

@Dao
interface ReportDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(report: ReportEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reports: List<ReportEntity>)

    @Update
    suspend fun update(report: ReportEntity)

    @Delete
    suspend fun delete(report: ReportEntity)

    @Query("DELETE FROM reports WHERE generatedAt < :beforeTimestamp")
    suspend fun deleteOldReports(beforeTimestamp: Long)

    @Query("DELETE FROM reports WHERE type = :type")
    suspend fun deleteByType(type: ReportType)

    @Query("SELECT * FROM reports ORDER BY generatedAt DESC LIMIT :limit")
    fun getRecentReports(limit: Int): Flow<List<ReportEntity>>

    @Query("SELECT * FROM reports WHERE type = :type ORDER BY generatedAt DESC LIMIT :limit")
    fun getReportsByType(type: ReportType, limit: Int): Flow<List<ReportEntity>>

    @Query("SELECT * FROM reports WHERE id = :id")
    suspend fun getReportById(id: String): ReportEntity?

    @Query("SELECT COUNT(*) FROM reports")
    suspend fun getTotalReportCount(): Int

    @Query("SELECT * FROM reports ORDER BY generatedAt DESC LIMIT :limit OFFSET :offset")
    suspend fun getPagedReports(limit: Int, offset: Int): List<ReportEntity>
}
