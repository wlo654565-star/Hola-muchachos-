package com.shizuku.aioperator.domain.repository

import com.shizuku.aioperator.domain.model.AppInfo
import com.shizuku.aioperator.domain.model.ShizukuStatus
import kotlinx.coroutines.flow.Flow

interface ShimRepository {
    suspend fun getAllApps(forceRefresh: Boolean = false): Result<List<AppInfo>>
    suspend fun getSystemApps(forceRefresh: Boolean = false): Result<List<AppInfo>>
    suspend fun getUserApps(forceRefresh: Boolean = false): Result<List<AppInfo>>
    suspend fun getDisabledApps(forceRefresh: Boolean = false): Result<List<AppInfo>>
}

interface ShimShizukuRepository {
    fun observeShizukuStatus(): Flow<Result<ShizukuStatus>>
}
