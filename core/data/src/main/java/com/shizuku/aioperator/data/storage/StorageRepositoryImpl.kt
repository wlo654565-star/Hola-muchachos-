package com.shizuku.aioperator.data.storage

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import com.shizuku.aioperator.domain.model.CleanupRecommendation
import com.shizuku.aioperator.domain.model.CleanupReport
import com.shizuku.aioperator.domain.model.CleanupType
import com.shizuku.aioperator.domain.model.DuplicateGroup
import com.shizuku.aioperator.domain.model.ExtensionStat
import com.shizuku.aioperator.domain.model.FileInfo
import com.shizuku.aioperator.domain.model.FolderInfo
import com.shizuku.aioperator.domain.model.RiskLevel
import com.shizuku.aioperator.domain.model.StorageInfo
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.domain.repository.StorageRepository
import com.shizuku.aioperator.data.shizuku.ShizukuRepositoryImpl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.file.Files
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

class StorageRepositoryImpl(
    private val context: Context,
    private val shizukuRepository: ShizukuRepositoryImpl
) : StorageRepository {

    private val hashCache = ConcurrentHashMap<String, String>()

    override suspend fun getStorageVolumes(): Result<List<StorageInfo>> {
        return withContext(Dispatchers.IO) {
            try {
                val volumes = mutableListOf<StorageInfo>()

                // Internal storage
                val internalStorage = Environment.getDataDirectory()
                val internalStat = StatFs(internalStorage.path)
                volumes.add(StorageInfo(
                    path = internalStorage.path,
                    name = "Internal Storage",
                    totalSpace = internalStat.totalBytes,
                    freeSpace = internalStat.freeBytes,
                    usableSpace = internalStat.availableBytes,
                    isPrimary = true
                ))

                // External storage
                val externalStorage = Environment.getExternalStorageDirectory()
                if (externalStorage.exists() && externalStorage.path != internalStorage.path) {
                    val externalStat = StatFs(externalStorage.path)
                    volumes.add(StorageInfo(
                        path = externalStorage.path,
                        name = "External Storage",
                        totalSpace = externalStat.totalBytes,
                        freeSpace = externalStat.freeBytes,
                        usableSpace = externalStat.availableBytes,
                        isRemovable = Environment.isExternalStorageRemovable()
                    ))
                }

                // Additional volumes
                val volumeDir = File("/storage")
                if (volumeDir.exists()) {
                    volumeDir.listFiles()?.forEach { dir ->
                        if (dir.isDirectory && dir.path != internalStorage.path && dir.path != externalStorage.path) {
                            try {
                                val stat = StatFs(dir.path)
                                volumes.add(StorageInfo(
                                    path = dir.path,
                                    name = dir.name,
                                    totalSpace = stat.totalBytes,
                                    freeSpace = stat.freeBytes,
                                    usableSpace = stat.availableBytes,
                                    isRemovable = true
                                ))
                            } catch (e: Exception) {
                                // Ignore
                            }
                        }
                    }
                }

                Result.Success(volumes)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun analyzeStorage(path: String, maxDepth: Int = 3): Result<StorageInfo> {
        return withContext(Dispatchers.IO) {
            try {
                val root = File(path)
                if (!root.exists() || !root.isDirectory) {
                    return@withContext Result.Error(IllegalArgumentException("Invalid path: $path"))
                }

                val startTime = System.currentTimeMillis()
                val files = mutableListOf<FileInfo>()
                val folders = mutableListOf<FolderInfo>()
                val largeFiles = mutableListOf<FileInfo>()
                val extensionStats = mutableMapOf<String, ExtensionStat>()
                var totalSize = 0L
                var fileCount = 0
                var folderCount = 0

                analyzeDirectory(root, 0, maxDepth, files, folders, largeFiles, extensionStats)

                val largeFilesList = largeFiles.sortedByDescending { it.size }.take(100)
                val topFolders = folders.sortedByDescending { it.totalSize }.take(20)
                val duplicateGroups = findDuplicates(files)

                val scanDuration = System.currentTimeMillis() - startTime

                val storageInfo = StorageInfo(
                    path = path,
                    name = root.name,
                    totalSpace = getTotalSpace(path),
                    freeSpace = getFreeSpace(path),
                    usableSpace = getUsableSpace(path),
                    files = files,
                    folders = topFolders,
                    largeFiles = largeFilesList,
                    duplicateGroups = duplicateGroups,
                    extensionStats = extensionStats,
                    scanDuration = scanDuration
                )

                Result.Success(storageInfo)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    private fun analyzeDirectory(
        dir: File,
        depth: Int,
        maxDepth: Int,
        files: MutableList<FileInfo>,
        folders: MutableList<FolderInfo>,
        largeFiles: MutableList<FileInfo>,
        extensionStats: MutableMap<String, ExtensionStat>
    ): FolderInfo {
        if (depth > maxDepth) return FolderInfo(dir.path, dir.name, 0, 0, 0, 0)

        var totalSize = 0L
        var fileCount = 0
        var folderCount = 0
        var largestFile: FileInfo? = null
        val subFolders = mutableListOf<FolderInfo>()

        val children = dir.listFiles() ?: emptyArray()

        for (child in children) {
            if (child.isFile) {
                val fileInfo = createFileInfo(child)
                files.add(fileInfo)
                fileCount++
                totalSize += fileInfo.size

                if (fileInfo.size > 100 * 1024 * 1024) { // 100MB
                    largeFiles.add(fileInfo)
                }

                if (largestFile == null || fileInfo.size > largestFile.size) {
                    largestFile = fileInfo
                }

                // Extension stats
                val ext = fileInfo.extension.lowercase()
                val current = extensionStats[ext] ?: ExtensionStat(ext, 0, 0, 0f)
                extensionStats[ext] = current.copy(
                    count = current.count + 1,
                    totalSize = current.totalSize + fileInfo.size
                )
            } else if (child.isDirectory) {
                val subFolder = analyzeDirectory(child, depth + 1, maxDepth, files, folders, largeFiles, extensionStats)
                subFolders.add(subFolder)
                folderCount++
                totalSize += subFolder.totalSize
                fileCount += subFolder.fileCount
                folderCount += subFolder.folderCount
            }
        }

        val folderInfo = FolderInfo(
            path = dir.path,
            name = dir.name,
            totalSize = totalSize,
            fileCount = fileCount,
            folderCount = folderCount,
            lastModified = dir.lastModified(),
            largestFile = largestFile,
            subFolders = subFolders
        )

        folders.add(folderInfo)
        return folderInfo
    }

    private fun createFileInfo(file: File): FileInfo {
        val name = file.name
        val extension = if (name.contains(".")) name.substringAfterLast(".") else ""
        val mimeType = getMimeType(extension)
        val hash = if (file.length() < 50 * 1024 * 1024) getFileHash(file.path) else "" // Only hash files < 50MB

        return FileInfo(
            path = file.path,
            name = name,
            size = file.length(),
            lastModified = file.lastModified(),
            isDirectory = false,
            extension = extension,
            mimeType = mimeType,
            hash = hash,
            permissions = getPermissions(file),
            isHidden = name.startsWith(".")
        )
    }

    private fun getMimeType(extension: String): String {
        return when (extension.lowercase()) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "mp4" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "mp3" -> "audio/mpeg"
            "wav" -> "audio/wav"
            "pdf" -> "application/pdf"
            "zip" -> "application/zip"
            "apk" -> "application/vnd.android.package-archive"
            "txt" -> "text/plain"
            "json" -> "application/json"
            "xml" -> "application/xml"
            "html" -> "text/html"
            "css" -> "text/css"
            "js" -> "application/javascript"
            "kt", "java" -> "text/x-source-code"
            else -> "application/octet-stream"
        }
    }

    private fun getPermissions(file: File): String {
        val perms = StringBuilder()
        perms.append(if (file.canRead()) "r" else "-")
        perms.append(if (file.canWrite()) "w" else "-")
        perms.append(if (file.canExecute()) "x" else "-")
        return perms.toString()
    }

    private fun getFileHash(filePath: String): String {
        return hashCache.computeIfAbsent(filePath) {
            try {
                val digest = MessageDigest.getInstance("SHA-256")
                val fis = FileInputStream(filePath)
                val buffer = ByteArray(8192)
                var bytesRead: Int
                while (fis.read(buffer).also { bytesRead = it } != -1) {
                    digest.update(buffer, 0, bytesRead)
                }
                fis.close()
                digest.digest().joinToString("") { "%02x".format(it) }
            } catch (e: Exception) {
                ""
            }
        }
    }

    override suspend fun findLargeFiles(path: String, minSize: Long = 100 * 1024 * 1024): Result<List<FileInfo>> {
        return analyzeStorage(path).map { storageInfo ->
            storageInfo.files.filter { it.size >= minSize }.sortedByDescending { it.size }
        }
    }

    override suspend fun findDuplicateFiles(path: String): Result<List<DuplicateGroup>> {
        return analyzeStorage(path).map { storageInfo ->
            findDuplicates(storageInfo.files)
        }
    }

    private fun findDuplicates(files: List<FileInfo>): List<DuplicateGroup> {
        val hashMap = mutableMapOf<String, MutableList<FileInfo>>()

        for (file in files) {
            if (file.hash.isNotBlank()) {
                hashMap.getOrPut(file.hash) { mutableListOf() }.add(file)
            }
        }

        return hashMap.values
            .filter { it.size > 1 }
            .map { group ->
                val wastedSpace = group.drop(1).sumOf { it.size }
                DuplicateGroup(
                    hash = group.first().hash,
                    files = group,
                    totalWastedSpace = wastedSpace
                )
            }
            .sortedByDescending { it.totalWastedSpace }
    }

    override suspend fun getFilesByExtension(path: String): Result<Map<String, ExtensionStat>> {
        return analyzeStorage(path).map { storageInfo ->
            val totalSize = storageInfo.extensionStats.values.sumOf { it.totalSize }
            storageInfo.extensionStats.mapValues { (_, stat) ->
                stat.copy(percentage = if (totalSize > 0) stat.totalSize.toFloat() / totalSize * 100 else 0f)
            }
        }
    }

    override suspend fun getTopFolders(path: String, limit: Int = 20): Result<List<FolderInfo>> {
        return analyzeStorage(path).map { storageInfo ->
            storageInfo.folders.sortedByDescending { it.totalSize }.take(limit)
        }
    }

    override suspend fun scanDownloadsFolder(): Result<StorageInfo> {
        val downloadsPath = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).path
        return analyzeStorage(downloadsPath, 2)
    }

    override suspend fun getFileHash(filePath: String, algorithm: String = "SHA-256"): Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                Result.Success(getFileHash(filePath))
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun deleteFile(filePath: String): Result<Boolean> {
        return shizukuRepository.executeCommand("rm -f '$filePath'")
            .map { it.isSuccessful }
    }

    override suspend fun moveFile(sourcePath: String, destPath: String): Result<Boolean> {
        return shizukuRepository.executeCommand("mv '$sourcePath' '$destPath'")
            .map { it.isSuccessful }
    }

    override suspend fun copyFile(sourcePath: String, destPath: String): Result<Boolean> {
        return shizukuRepository.executeCommand("cp -r '$sourcePath' '$destPath'")
            .map { it.isSuccessful }
    }

    override suspend fun generateCleanupReport(storageInfo: StorageInfo): Result<CleanupReport> {
        return withContext(Dispatchers.IO) {
            try {
                val recommendations = mutableListOf<CleanupRecommendation>()
                var totalSpaceFreed = 0L

                // Large files
                if (storageInfo.largeFiles.isNotEmpty()) {
                    val space = storageInfo.largeFiles.sumOf { it.size }
                    totalSpaceFreed += space
                    recommendations.add(CleanupRecommendation(
                        type = CleanupType.LARGE_FILES,
                        description = "Found ${storageInfo.largeFiles.size} large files (>100MB)",
                        estimatedSpaceFreed = space,
                        riskLevel = RiskLevel.MEDIUM,
                        actionRequired = "Review and delete unnecessary large files"
                    ))
                }

                // Duplicates
                if (storageInfo.duplicateGroups.isNotEmpty()) {
                    val space = storageInfo.duplicateGroups.sumOf { it.totalWastedSpace }
                    totalSpaceFreed += space
                    recommendations.add(CleanupRecommendation(
                        type = CleanupType.DUPLICATES,
                        description = "Found ${storageInfo.duplicateGroups.size} duplicate groups",
                        estimatedSpaceFreed = space,
                        riskLevel = RiskLevel.LOW,
                        actionRequired = "Remove duplicate files keeping one copy"
                    ))
                }

                // Empty folders
                val emptyFolders = findEmptyFolders(storageInfo.folders)
                if (emptyFolders.isNotEmpty()) {
                    recommendations.add(CleanupRecommendation(
                        type = CleanupType.EMPTY_FOLDERS,
                        description = "Found ${emptyFolders.size} empty folders",
                        estimatedSpaceFreed = 0,
                        riskLevel = RiskLevel.LOW,
                        actionRequired = "Delete empty folders"
                    ))
                }

                // Cache folders
                val cacheFolders = storageInfo.folders.filter { it.name.lowercase().contains("cache") }
                if (cacheFolders.isNotEmpty()) {
                    val space = cacheFolders.sumOf { it.totalSize }
                    totalSpaceFreed += space
                    recommendations.add(CleanupRecommendation(
                        type = CleanupType.CACHE,
                        description = "Found ${cacheFolders.size} cache folders",
                        estimatedSpaceFreed = space,
                        riskLevel = RiskLevel.LOW,
                        actionRequired = "Clear cache folders"
                    ))
                }

                Result.Success(CleanupReport(
                    totalSpaceFreed = totalSpaceFreed,
                    largeFiles = storageInfo.largeFiles,
                    duplicateGroups = storageInfo.duplicateGroups,
                    emptyFolders = emptyFolders,
                    cacheFolders = cacheFolders,
                    tempFiles = emptyList(),
                    oldDownloads = emptyList(),
                    recommendations = recommendations
                ))
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    private fun findEmptyFolders(folders: List<FolderInfo>): List<String> {
        val empty = mutableListOf<String>()
        for (folder in folders) {
            if (folder.fileCount == 0 && folder.folderCount == 0) {
                empty.add(folder.path)
            }
            empty.addAll(findEmptyFolders(folder.subFolders))
        }
        return empty
    }

    override fun observeStorageVolumes() = kotlinx.coroutines.flow.flow {
        while (true) {
            emit(getStorageVolumes())
            kotlinx.coroutines.delay(30_000)
        }
    }.flattenMerge()

    private fun getTotalSpace(path: String): Long {
        return try {
            StatFs(path).totalBytes
        } catch (e: Exception) {
            0
        }
    }

    private fun getFreeSpace(path: String): Long {
        return try {
            StatFs(path).freeBytes
        } catch (e: Exception) {
            0
        }
    }

    private fun getUsableSpace(path: String): Long {
        return try {
            StatFs(path).availableBytes
        } catch (e: Exception) {
            0
        }
    }
}
