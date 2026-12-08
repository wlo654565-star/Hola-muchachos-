package com.shizuku.aioperator.data.app

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.shizuku.aioperator.domain.model.AppCategory
import com.shizuku.aioperator.domain.model.AppComponents
import com.shizuku.aioperator.domain.model.AppInfo
import com.shizuku.aioperator.domain.repository.AppRepository
import com.shizuku.aioperator.domain.repository.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class AppRepositoryImpl(
    private val context: Context,
    private val shizukuRepository: com.shizuku.aioperator.data.shizuku.ShizukuRepositoryImpl
) : AppRepository {

    private val _allApps = MutableStateFlow<Result<List<AppInfo>>>(Result.Loading)
    private val _systemApps = MutableStateFlow<Result<List<AppInfo>>>(Result.Loading)
    private val _userApps = MutableStateFlow<Result<List<AppInfo>>>(Result.Loading)
    private val _disabledApps = MutableStateFlow<Result<List<AppInfo>>>(Result.Loading)

    private val cache = ConcurrentHashMap<String, AppInfo>()
    private var lastRefresh = 0L
    private val CACHE_DURATION = 30_000L // 30 seconds

    override suspend fun getAllApps(forceRefresh: Boolean = false): Result<List<AppInfo>> {
        return withContext(Dispatchers.IO) {
            if (!forceRefresh && System.currentTimeMillis() - lastRefresh < CACHE_DURATION && cache.isNotEmpty()) {
                return@withContext Result.Success(cache.values.toList())
            }
            try {
                val pm = context.packageManager
                val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS or
                    PackageManager.GET_SIGNATURES or
                    PackageManager.GET_META_DATA or
                    PackageManager.GET_SHARED_LIBRARY_FILES or
                    PackageManager.GET_DISABLED_COMPONENTS)

                val apps = packages.map { pkgInfo ->
                    parseAppInfo(pm, pkgInfo)
                }.toList()

                cache.clear()
                apps.forEach { cache[it.packageName] = it }
                lastRefresh = System.currentTimeMillis()

                _allApps.value = Result.Success(apps)
                _systemApps.value = Result.Success(apps.filter { it.isSystemApp })
                _userApps.value = Result.Success(apps.filter { !it.isSystemApp })
                _disabledApps.value = Result.Success(apps.filter { !it.isEnabled })

                Result.Success(apps)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun getSystemApps(forceRefresh: Boolean = false): Result<List<AppInfo>> {
        getAllApps(forceRefresh)
        return _systemApps.value
    }

    override suspend fun getUserApps(forceRefresh: Boolean = false): Result<List<AppInfo>> {
        getAllApps(forceRefresh)
        return _userApps.value
    }

    override suspend fun getDisabledApps(forceRefresh: Boolean = false): Result<List<AppInfo>> {
        getAllApps(forceRefresh)
        return _disabledApps.value
    }

    override suspend fun getAppByPackageName(packageName: String): Result<AppInfo> {
        return withContext(Dispatchers.IO) {
            try {
                cache[packageName]?.let { return@withContext Result.Success(it) }

                val pm = context.packageManager
                val pkgInfo = pm.getPackageInfo(packageName,
                    PackageManager.GET_PERMISSIONS or
                    PackageManager.GET_SIGNATURES or
                    PackageManager.GET_META_DATA or
                    PackageManager.GET_SHARED_LIBRARY_FILES or
                    PackageManager.GET_DISABLED_COMPONENTS)

                val appInfo = parseAppInfo(pm, pkgInfo)
                cache[packageName] = appInfo
                Result.Success(appInfo)
            } catch (e: PackageManager.NameNotFoundException) {
                Result.Error(e)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun searchApps(query: String): Result<List<AppInfo>> {
        return getAllApps().map { apps ->
            val lowerQuery = query.lowercase()
            apps.filter { app ->
                app.name.lowercase().contains(lowerQuery) ||
                app.packageName.lowercase().contains(lowerQuery)
            }
        }
    }

    override suspend fun getAppPermissions(packageName: String): Result<List<String>> {
        return withContext(Dispatchers.IO) {
            try {
                val pm = context.packageManager
                val pkgInfo = pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
                val permissions = pkgInfo.requestedPermissions?.toList() ?: emptyList()
                Result.Success(permissions)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun getAppComponents(packageName: String): Result<AppComponents> {
        return withContext(Dispatchers.IO) {
            try {
                val pm = context.packageManager
                val pkgInfo = pm.getPackageInfo(packageName,
                    PackageManager.GET_ACTIVITIES or
                    PackageManager.GET_SERVICES or
                    PackageManager.GET_RECEIVERS or
                    PackageManager.GET_PROVIDERS or
                    PackageManager.GET_DISABLED_COMPONENTS)

                val activities = pkgInfo.activities?.map { it.name } ?: emptyList()
                val services = pkgInfo.services?.map { it.name } ?: emptyList()
                val receivers = pkgInfo.receivers?.map { it.name } ?: emptyList()
                val providers = pkgInfo.providers?.map { it.name } ?: emptyList()

                Result.Success(AppComponents(activities, services, receivers, providers))
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun getAppSize(packageName: String): Result<Long> {
        return shizukuRepository.executeCommand("du -sh /data/data/$packageName 2>/dev/null | cut -f1")
            .map { output ->
                parseSize(output.trim())
            }
    }

    override fun observeAllApps() = _allApps.distinctUntilChanged()
    override fun observeSystemApps() = _systemApps.distinctUntilChanged()
    override fun observeUserApps() = _userApps.distinctUntilChanged()

    override suspend fun enableApp(packageName: String): Result<Boolean> {
        return shizukuRepository.executeCommand("pm enable $packageName")
            .map { it.isSuccessful }
    }

    override suspend fun disableApp(packageName: String): Result<Boolean> {
        return shizukuRepository.executeCommand("pm disable-user $packageName")
            .map { it.isSuccessful }
    }

    override suspend fun uninstallApp(packageName: String): Result<Boolean> {
        return shizukuRepository.executeCommand("pm uninstall $packageName")
            .map { it.isSuccessful }
    }

    override suspend fun clearAppData(packageName: String): Result<Boolean> {
        return shizukuRepository.executeCommand("pm clear $packageName")
            .map { it.isSuccessful }
    }

    override suspend fun clearAppCache(packageName: String): Result<Boolean> {
        return shizukuRepository.executeCommand("pm trim-caches 999999999 $packageName")
            .map { it.isSuccessful }
    }

    override suspend fun forceStopApp(packageName: String): Result<Boolean> {
        return shizukuRepository.executeCommand("am force-stop $packageName")
            .map { it.isSuccessful }
    }

    private fun parseAppInfo(pm: PackageManager, pkgInfo: PackageInfo): AppInfo {
        val appInfo = pkgInfo.applicationInfo
        val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
            (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

        val isEnabled = pm.getApplicationEnabledSetting(pkgInfo.packageName) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED &&
            pm.getApplicationEnabledSetting(pkgInfo.packageName) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER &&
            pm.getApplicationEnabledSetting(pkgInfo.packageName) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED

        val flags = appInfo.flags
        val signatures = pkgInfo.signatures?.map { it.toCharsString() } ?: emptyList()
        val installerPackageName = try { pm.getInstallerPackageName(pkgInfo.packageName) } catch (e: Exception) { null }

        val category = when {
            !isEnabled -> AppCategory.DISABLED
            isSystemApp && (appInfo.flags and ApplicationInfo.FLAG_INSTALLED) != 0 -> AppCategory.INSTALLER
            isSystemApp -> AppCategory.SYSTEM
            else -> AppCategory.USER
        }

        val components = AppComponents(
            activities = pkgInfo.activities?.map { it.name } ?: emptyList(),
            services = pkgInfo.services?.map { it.name } ?: emptyList(),
            receivers = pkgInfo.receivers?.map { it.name } ?: emptyList(),
            providers = pkgInfo.providers?.map { it.name } ?: emptyList()
        )

        return AppInfo(
            packageName = pkgInfo.packageName,
            name = pm.getApplicationLabel(appInfo).toString(),
            versionName = pkgInfo.versionName ?: "Unknown",
            versionCode = pkgInfo.longVersionCode,
            isSystemApp = isSystemApp,
            isEnabled = isEnabled,
            installTime = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) appInfo.firstInstallTime else 0,
            updateTime = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) appInfo.lastUpdateTime else 0,
            size = 0, // Will be fetched on demand
            uid = appInfo.uid,
            targetSdkVersion = appInfo.targetSdkVersion,
            minSdkVersion = appInfo.minSdkVersion,
            flags = flags,
            signatures = signatures,
            installerPackageName = installerPackageName,
            category = category,
            permissions = pkgInfo.requestedPermissions?.toList() ?: emptyList(),
            components = components
        )
    }

    private fun parseSize(sizeStr: String): Long {
        return try {
            val multiplier = when {
                sizeStr.uppercase().endsWith("K") -> 1024
                sizeStr.uppercase().endsWith("M") -> 1024 * 1024
                sizeStr.uppercase().endsWith("G") -> 1024 * 1024 * 1024
                else -> 1
            }
            val numberStr = if (multiplier > 1) sizeStr.substring(0, sizeStr.length - 1) else sizeStr
            (numberStr.toDouble() * multiplier).toLong()
        } catch (e: Exception) {
            0
        }
    }
}
