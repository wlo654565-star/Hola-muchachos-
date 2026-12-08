package com.shizuku.aioperator.domain.repository

import com.shizuku.aioperator.domain.model.StorageInfo
import com.shizuku.aioperator.domain.model.FileInfo
import com.shizuku.aioperator.domain.model.FolderInfo
import com.shizuku.aioperator.domain.model.DuplicateGroup
import com.shizuku.aioperator.domain.model.ExtensionStat
import kotlinx.coroutines.flow.Flow

interface StorageRepository {
    suspend fun getStorageVolumes(): Result<List<StorageInfo>>
    suspend fun analyzeStorage(path: String, maxDepth: Int = 3): Result<StorageInfo>
    suspend fun findLargeFiles(path: String, minSize: Long = 100 * 1024 * 1024): Result<List<FileInfo>>
    suspend fun findDuplicateFiles(path: String): Result<List<DuplicateGroup>>
    suspend fun getFilesByExtension(path: String): Result<Map<String, ExtensionStat>>
    suspend fun getTopFolders(path: String, limit: Int = 20): Result<List<FolderInfo>>
    suspend fun scanDownloadsFolder(): Result<StorageInfo>
    suspend fun getFileHash(filePath: String, algorithm: String = "SHA-256"): Result<String>
    suspend fun deleteFile(filePath: String): Result<Boolean>
    suspend fun moveFile(sourcePath: String, destPath: String): Result<Boolean>
    suspend fun copyFile(sourcePath: String, destPath: String): Result<Boolean>
    fun observeStorageVolumes(): Flow<Result<List<StorageInfo>>>
    suspend fun generateCleanupReport(storageInfo: StorageInfo): Result<CleanupReport>
}

data class CleanupReport(
    val totalSpaceFreed: Long,
    val largeFiles: List<FileInfo>,
    val duplicateGroups: List<DuplicateGroup>,
    val emptyFolders: List<String>,
    val cacheFolders: List<FolderInfo>,
    val tempFiles: List<FileInfo>,
    val oldDownloads: List<FileInfo>,
    val recommendations: List<CleanupRecommendation>,
    val generatedAt: Long = System.currentTimeMillis()
) {
    val formattedSpaceFreed: String get() = formatSize(totalSpaceFreed)
}

data class CleanupRecommendation(
    val type: CleanupType,
    val description: String,
    val estimatedSpaceFreed: Long,
    val riskLevel: com.shizuku.aioperator.domain.model.RiskLevel,
    val actionRequired: String
) {
    val formattedSpaceFreed: String get() = formatSize(estimatedSpaceFreed)
}

enum class CleanupType {
    LARGE_FILES,
    DUPLICATES,
    EMPTY_FOLDERS,
    CACHE,
    TEMP_FILES,
    OLD_DOWNLOADS,
    APP_CACHE,
    SYSTEM_LOGS
}

private fun formatSize(bytes: Long): String {
    return when {
        bytes >= 1_099_511_627_776L -> String.format("%.2f TB", bytes / 1_099_511_627_776.0)
        bytes >= 1_073_741_824L -> String.format("%.2f GB", bytes / 1_073_741_824.0)
        bytes >= 1_048_576L -> String.format("%.2f MB", bytes / 1_048_576.0)
        bytes >= 1_024L -> String.format("%.2f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
}
