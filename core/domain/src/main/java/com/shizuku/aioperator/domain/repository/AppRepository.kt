package com.shizuku.aioperator.domain.repository

import com.shizuku.aioperator.domain.model.AppInfo
import com.shizuku.aioperator.domain.model.AppComponents
import kotlinx.coroutines.flow.Flow

interface AppRepository {
    suspend fun getAllApps(forceRefresh: Boolean = false): Result<List<AppInfo>>
    suspend fun getSystemApps(forceRefresh: Boolean = false): Result<List<AppInfo>>
    suspend fun getUserApps(forceRefresh: Boolean = false): Result<List<AppInfo>>
    suspend fun getDisabledApps(forceRefresh: Boolean = false): Result<List<AppInfo>>
    suspend fun getAppByPackageName(packageName: String): Result<AppInfo>
    suspend fun searchApps(query: String): Result<List<AppInfo>>
    suspend fun getAppPermissions(packageName: String): Result<List<String>>
    suspend fun getAppComponents(packageName: String): Result<AppComponents>
    suspend fun getAppSize(packageName: String): Result<Long>
    fun observeAllApps(): Flow<Result<List<AppInfo>>>
    fun observeSystemApps(): Flow<Result<List<AppInfo>>>
    fun observeUserApps(): Flow<Result<List<AppInfo>>>
    suspend fun enableApp(packageName: String): Result<Boolean>
    suspend fun disableApp(packageName: String): Result<Boolean>
    suspend fun uninstallApp(packageName: String): Result<Boolean>
    suspend fun clearAppData(packageName: String): Result<Boolean>
    suspend fun clearAppCache(packageName: String): Result<Boolean>
    suspend fun forceStopApp(packageName: String): Result<Boolean>
}
