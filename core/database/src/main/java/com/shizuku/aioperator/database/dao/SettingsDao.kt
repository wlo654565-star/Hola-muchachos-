package com.shizuku.aioperator.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Delete
import androidx.room.Update
import com.shizuku.aioperator.database.entity.SettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SettingsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(setting: SettingsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(settings: List<SettingsEntity>)

    @Update
    suspend fun update(setting: SettingsEntity)

    @Delete
    suspend fun delete(setting: SettingsEntity)

    @Query("SELECT * FROM app_settings WHERE key = :key")
    suspend fun getSetting(key: String): SettingsEntity?

    @Query("SELECT value FROM app_settings WHERE key = :key")
    suspend fun getSettingValue(key: String): String?

    @Query("SELECT * FROM app_settings")
    fun getAllSettings(): Flow<List<SettingsEntity>>

    @Query("SELECT * FROM app_settings WHERE key LIKE :prefix || '%'")
    fun getSettingsByPrefix(prefix: String): Flow<List<SettingsEntity>>

    @Query("DELETE FROM app_settings WHERE key = :key")
    suspend fun deleteSetting(key: String)

    @Query("DELETE FROM app_settings WHERE key LIKE :prefix || '%'")
    suspend fun deleteSettingsByPrefix(prefix: String): Int
}
