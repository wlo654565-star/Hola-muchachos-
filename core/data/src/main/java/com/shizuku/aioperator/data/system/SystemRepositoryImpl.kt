package com.shizuku.aioperator.data.system

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.hardware.Sensor
import android.hardware.SensorManager
import com.shizuku.aioperator.domain.model.BatteryHealth
import com.shizuku.aioperator.domain.model.BatteryStatus
import com.shizuku.aioperator.domain.model.ChargingType
import com.shizuku.aioperator.domain.model.SensorInfo
import com.shizuku.aioperator.domain.model.ShizukuStatus
import com.shizuku.aioperator.domain.model.SystemInfo
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.domain.repository.SystemRepository
import com.shizuku.aioperator.domain.repository.BatteryInfo
import com.shizuku.aioperator.domain.repository.CpuInfo
import com.shizuku.aioperator.domain.repository.RamInfo
import com.shizuku.aioperator.domain.repository.StorageSummary
import com.shizuku.aioperator.domain.repository.ProcessInfo
import com.shizuku.aioperator.domain.repository.ServiceInfo
import com.shizuku.aioperator.data.shizuku.ShizukuRepositoryImpl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.lang.management.ManagementFactory
import java.util.concurrent.TimeUnit

class SystemRepositoryImpl(
    private val context: Context,
    private val shizukuRepository: ShizukuRepositoryImpl
) : SystemRepository {

    private val _systemInfo = MutableStateFlow<Result<SystemInfo>>(Result.Loading)
    private val _ramInfo = MutableStateFlow<Result<RamInfo>>(Result.Loading)
    private val _batteryInfo = MutableStateFlow<Result<BatteryInfo>>(Result.Loading)

    override suspend fun getSystemInfo(forceRefresh: Boolean = false): Result<SystemInfo> {
        return withContext(Dispatchers.IO) {
            try {
                val batteryInfo = getBatteryInfoInternal()
                val ramInfo = getRamInfoInternal()
                val cpuInfo = getCpuInfoInternal()
                val storageInfo = getStorageInfoInternal()
                val sensors = getSensorsInternal()
                val shizukuStatus = shizukuRepository.observeShizukuStatus().value?.getOrNull() ?: ShizukuStatus.DISCONNECTED

                val systemInfo = SystemInfo(
                    deviceModel = Build.MODEL,
                    deviceBrand = Build.BRAND,
                    deviceManufacturer = Build.MANUFACTURER,
                    androidVersion = Build.VERSION.RELEASE,
                    androidSdkVersion = Build.VERSION.SDK_INT,
                    securityPatch = Build.VERSION.SECURITY_PATCH,
                    buildNumber = Build.DISPLAY,
                    kernelVersion = readKernelVersion(),
                    cpuArchitecture = System.getProperty("os.arch"),
                    cpuCores = Runtime.getRuntime().availableProcessors(),
                    cpuMaxFreq = cpuInfo.maxFrequency,
                    cpuMinFreq = cpuInfo.minFrequency,
                    cpuCurrentFreq = cpuInfo.currentFrequencies.firstOrNull() ?: 0,
                    cpuGovernor = cpuInfo.governor,
                    totalRam = ramInfo.totalRam,
                    availableRam = ramInfo.availableRam,
                    usedRam = ramInfo.usedRam,
                    totalStorage = storageInfo.totalSpace,
                    freeStorage = storageInfo.freeSpace,
                    usedStorage = storageInfo.usedSpace,
                    batteryLevel = batteryInfo.level,
                    batteryStatus = batteryInfo.status,
                    batteryHealth = batteryInfo.health,
                    batteryTechnology = batteryInfo.technology,
                    batteryTemperature = batteryInfo.temperature,
                    batteryVoltage = batteryInfo.voltage,
                    batteryCapacity = batteryInfo.capacity,
                    isCharging = batteryInfo.isCharging,
                    chargingType = batteryInfo.chargingType,
                    screenResolution = "${getScreenWidth()}x${getScreenHeight()}",
                    screenDensity = context.resources.displayMetrics.densityDpi,
                    screenRefreshRate = getScreenRefreshRate(),
                    sensors = sensors,
                    uptimeMillis = android.os.SystemClock.uptimeMillis(),
                    bootTime = System.currentTimeMillis() - android.os.SystemClock.uptimeMillis(),
                    timezone = java.util.TimeZone.getDefault().id,
                    locale = java.util.Locale.getDefault().toString(),
                    shizukuStatus = shizukuStatus
                )

                _systemInfo.value = Result.Success(systemInfo)
                Result.Success(systemInfo)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun getRamInfo(): Result<RamInfo> {
        return withContext(Dispatchers.IO) {
            try {
                val ramInfo = getRamInfoInternal()
                _ramInfo.value = Result.Success(ramInfo)
                Result.Success(ramInfo)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun getCpuInfo(): Result<CpuInfo> {
        return withContext(Dispatchers.IO) {
            try {
                Result.Success(getCpuInfoInternal())
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun getStorageInfo(): Result<StorageSummary> {
        return withContext(Dispatchers.IO) {
            try {
                Result.Success(getStorageInfoInternal())
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun getBatteryInfo(): Result<BatteryInfo> {
        return withContext(Dispatchers.IO) {
            try {
                val batteryInfo = getBatteryInfoInternal()
                _batteryInfo.value = Result.Success(batteryInfo)
                Result.Success(batteryInfo)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun getSensorInfo(): Result<List<SensorInfo>> {
        return withContext(Dispatchers.IO) {
            try {
                Result.Success(getSensorsInternal())
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun getDeviceProperties(): Result<Map<String, String>> {
        return withContext(Dispatchers.IO) {
            try {
                val properties = mutableMapOf<String, String>()
                val propFile = File("/system/build.prop")
                if (propFile.exists()) {
                    BufferedReader(FileReader(propFile)).use { reader ->
                        reader.forEachLine { line ->
                            val parts = line.split("=", limit = 2)
                            if (parts.size == 2) {
                                properties[parts[0].trim()] = parts[1].trim()
                            }
                        }
                    }
                }
                Result.Success(properties)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun getRunningProcesses(): Result<List<ProcessInfo>> {
        return shizukuRepository.executeCommand("ps -A -o pid,uid,comm,pcpu,rss,stat,nice,etime,args")
            .map { result ->
                if (!result.isSuccessful) return@map emptyList()

                result.output.lines().drop(1).map { line ->
                    val parts = line.trim().split("\\s+".toRegex()).toList()
                    if (parts.size >= 8) {
                        ProcessInfo(
                            pid = parts[0].toIntOrNull() ?: 0,
                            uid = parts[1].toIntOrNull() ?: 0,
                            name = parts[2],
                            packageName = null,
                            cpuUsage = parts[3].toFloatOrNull() ?: 0f,
                            memoryUsage = (parts[4].toLongOrNull() ?: 0) * 1024, // RSS in KB
                            threads = 0,
                            state = parts[5],
                            priority = 0,
                            nice = parts[6].toIntOrNull() ?: 0,
                            startTime = System.currentTimeMillis() - parseElapsedTime(parts[7])
                        )
                    } else {
                        ProcessInfo(
                            pid = parts[0].toIntOrNull() ?: 0,
                            uid = 0,
                            name = parts.getOrNull(1) ?: "",
                            packageName = null,
                            cpuUsage = 0f,
                            memoryUsage = 0,
                            threads = 0,
                            state = "",
                            priority = 0,
                            nice = 0,
                            startTime = 0
                        )
                    }
                }.toList()
            }
    }

    override suspend fun getSystemServices(): Result<List<ServiceInfo>> {
        return shizukuRepository.executeCommand("service list")
            .map { result ->
                if (!result.isSuccessful) return@map emptyList()

                result.output.lines().map { line ->
                    val parts = line.split(":".toRegex(), limit = 2)
                    if (parts.size == 2) {
                        ServiceInfo(
                            name = parts[0].trim(),
                            packageName = "",
                            className = parts[1].trim(),
                            isRunning = true,
                            isForeground = false,
                            pid = 0,
                            uid = 0,
                            permissions = emptyList()
                        )
                    } else {
                        ServiceInfo(
                            name = line,
                            packageName = "",
                            className = "",
                            isRunning = false,
                            isForeground = false,
                            pid = 0,
                            uid = 0,
                            permissions = emptyList()
                        )
                    }
                }.toList()
            }
    }

    override fun observeSystemInfo() = _systemInfo.asStateFlow()
    override fun observeRamInfo() = _ramInfo.asStateFlow()
    override fun observeBatteryInfo() = _batteryInfo.asStateFlow()

    private fun getRamInfoInternal(): RamInfo {
        val memInfo = File("/proc/meminfo")
        var totalRam = 0L
        var freeRam = 0L
        var availableRam = 0L
        var cachedRam = 0L
        var buffersRam = 0L
        var activeRam = 0L
        var inactiveRam = 0L
        var swapTotal = 0L
        var swapFree = 0L

        if (memInfo.exists()) {
            BufferedReader(FileReader(memInfo)).use { reader ->
                reader.forEachLine { line ->
                    val parts = line.split("\\s+".toRegex()).filter { it.isNotBlank() }.toList()
                    if (parts.size >= 2) {
                        val value = parts[1].toLongOrNull() ?: 0
                        when (parts[0]) {
                            "MemTotal:" -> totalRam = value * 1024
                            "MemFree:" -> freeRam = value * 1024
                            "MemAvailable:" -> availableRam = value * 1024
                            "Cached:" -> cachedRam = value * 1024
                            "Buffers:" -> buffersRam = value * 1024
                            "Active:" -> activeRam = value * 1024
                            "Inactive:" -> inactiveRam = value * 1024
                            "SwapTotal:" -> swapTotal = value * 1024
                            "SwapFree:" -> swapFree = value * 1024
                        }
                    }
                }
            }
        }

        val usedRam = totalRam - freeRam - buffersRam - cachedRam
        val swapUsed = swapTotal - swapFree

        return RamInfo(
            totalRam = totalRam,
            availableRam = availableRam,
            usedRam = usedRam,
            freeRam = freeRam,
            cachedRam = cachedRam,
            buffersRam = buffersRam,
            activeRam = activeRam,
            inactiveRam = inactiveRam,
            swapTotal = swapTotal,
            swapFree = swapFree,
            swapUsed = swapUsed
        )
    }

    private fun getCpuInfoInternal(): CpuInfo {
        val cpuInfoFile = File("/proc/cpuinfo")
        var architecture = System.getProperty("os.arch")
        var cores = Runtime.getRuntime().availableProcessors()
        var maxFreq = 0L
        var minFreq = Long.MAX_VALUE
        var governor = ""
        val currentFreqs = mutableListOf<Long>()

        // Read CPU frequencies
        for (i in 0 until cores) {
            val freqFile = File("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq")
            if (freqFile.exists()) {
                val freq = freqFile.readText().trim().toLongOrNull() ?: 0
                currentFreqs.add(freq * 1000) // Convert kHz to Hz
                maxFreq = maxOf(maxFreq, freq * 1000)
                minFreq = minOf(minFreq, freq * 1000)
            }
        }

        // Read governor
        val governorFile = File("/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor")
        if (governorFile.exists()) {
            governor = governorFile.readText().trim()
        }

        // Read max/min frequencies from cpuinfo
        if (cpuInfoFile.exists()) {
            BufferedReader(FileReader(cpuInfoFile)).use { reader ->
                reader.forEachLine { line ->
                    if (line.startsWith("cpu MHz")) {
                        val freq = line.split(":".toRegex())[1].trim().toDoubleOrNull() ?: 0.0
                        val freqHz = (freq * 1_000_000).toLong()
                        maxFreq = maxOf(maxFreq, freqHz)
                    }
                }
            }
        }

        if (minFreq == Long.MAX_VALUE) minFreq = 0

        // Get load average
        val loadAvgFile = File("/proc/loadavg")
        val loadAverage = if (loadAvgFile.exists()) {
            loadAvgFile.readText().trim().split("\\s+".toRegex()).take(3).map { it.toFloatOrNull() ?: 0f }
        } else {
            listOf(0f, 0f, 0f)
        }

        // Get CPU usage
        val cpuUsage = getCpuUsage()

        // Get temperature
        val temperature = getCpuTemperature()

        return CpuInfo(
            architecture = architecture,
            cores = cores,
            maxFrequency = maxFreq,
            minFrequency = minFreq,
            currentFrequencies = currentFreqs,
            governor = governor,
            loadAverage = loadAverage,
            cpuUsagePercent = cpuUsage,
            temperature = temperature
        )
    }

    private fun getStorageInfoInternal(): StorageSummary {
        val internalStorage = Environment.getDataDirectory()
        val internalStat = StatFs(internalStorage.path)
        val internalTotal = internalStat.totalBytes
        val internalFree = internalStat.freeBytes

        var externalTotal = 0L
        var externalFree = 0L

        val externalStorage = Environment.getExternalStorageDirectory()
        if (externalStorage.exists()) {
            val externalStat = StatFs(externalStorage.path)
            externalTotal = externalStat.totalBytes
            externalFree = externalStat.freeBytes
        }

        val totalSpace = internalTotal + externalTotal
        val freeSpace = internalFree + externalFree
        val usableSpace = freeSpace

        return StorageSummary(
            totalSpace = totalSpace,
            freeSpace = freeSpace,
            usableSpace = usableSpace,
            internalTotalSpace = internalTotal,
            internalFreeSpace = internalFree,
            externalTotalSpace = externalTotal,
            externalFreeSpace = externalFree
        )
    }

    private fun getBatteryInfoInternal(): BatteryInfo {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))

        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val percentage = (level * 100 / scale)

        val status = when (intent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)) {
            BatteryManager.BATTERY_STATUS_CHARGING -> BatteryStatus.CHARGING
            BatteryManager.BATTERY_STATUS_DISCHARGING -> BatteryStatus.DISCHARGING
            BatteryManager.BATTERY_STATUS_FULL -> BatteryStatus.FULL
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> BatteryStatus.NOT_CHARGING
            else -> BatteryStatus.UNKNOWN
        }

        val health = when (intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealth.GOOD
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealth.OVERHEAT
            BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealth.DEAD
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealth.OVER_VOLTAGE
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> BatteryHealth.UNSPECIFIED_FAILURE
            BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealth.COLD
            else -> BatteryHealth.UNKNOWN
        }

        val technology = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: ""
        val temperature = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0).toFloat() / 10
        val voltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val capacity = getBatteryCapacity()
        val isCharging = status == BatteryStatus.CHARGING || status == BatteryStatus.FULL

        val plugType = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val chargingType = when (plugType) {
            BatteryManager.BATTERY_PLUGGED_AC -> ChargingType.AC
            BatteryManager.BATTERY_PLUGGED_USB -> ChargingType.USB
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> ChargingType.WIRELESS
            else -> ChargingType.NONE
        }

        return BatteryInfo(
            level = percentage,
            status = status,
            health = health,
            technology = technology,
            temperature = temperature,
            voltage = voltage,
            capacity = capacity,
            isCharging = isCharging,
            chargingType = chargingType,
            plugType = plugType
        )
    }

    private fun getSensorsInternal(): List<SensorInfo> {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        return sensorManager.getSensorList(Sensor.TYPE_ALL).map { sensor ->
            SensorInfo(
                name = sensor.name,
                type = sensor.type,
                vendor = sensor.vendor,
                version = sensor.version,
                maxRange = sensor.maximumRange,
                resolution = sensor.resolution,
                power = sensor.power,
                minDelay = sensor.minDelay
            )
        }
    }

    private fun readKernelVersion(): String {
        return try {
            File("/proc/version").readText().trim().split("\\s+".toRegex()).take(3).joinToString(" ")
        } catch (e: Exception) {
            "Unknown"
        }
    }

    private fun getScreenWidth(): Int = context.resources.displayMetrics.widthPixels
    private fun getScreenHeight(): Int = context.resources.displayMetrics.heightPixels

    private fun getScreenRefreshRate(): Float {
        return try {
            val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as android.hardware.display.DisplayManager
            val display = displayManager.getDisplay(android.view.Display.DEFAULT_DISPLAY)
            display?.refreshRate ?: 60f
        } catch (e: Exception) {
            60f
        }
    }

    private fun getCpuUsage(): Float {
        return try {
            val cpuStat1 = readCpuStat()
            Thread.sleep(100)
            val cpuStat2 = readCpuStat()

            val idle1 = cpuStat1[3]?.toLongOrNull() ?: 0
            val idle2 = cpuStat2[3]?.toLongOrNull() ?: 0
            val total1 = cpuStat1.sumOf { it.toLongOrNull() ?: 0 }
            val total2 = cpuStat2.sumOf { it.toLongOrNull() ?: 0 }

            val totalDiff = total2 - total1
            val idleDiff = idle2 - idle1

            if (totalDiff > 0) {
                ((totalDiff - idleDiff).toFloat() / totalDiff * 100)
            } else {
                0f
            }
        } catch (e: Exception) {
            0f
        }
    }

    private fun readCpuStat(): List<String> {
        return try {
            File("/proc/stat").readText().lines().first { it.startsWith("cpu ") }
                .split("\\s+".toRegex()).drop(1)
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun getCpuTemperature(): Float {
        return try {
            val thermalFiles = File("/sys/class/thermal").listFiles() ?: emptyArray()
            var maxTemp = 0f
            for (file in thermalFiles) {
                val tempFile = File(file, "temp")
                if (tempFile.exists()) {
                    val temp = tempFile.readText().trim().toLongOrNull() ?: 0
                    maxTemp = maxOf(maxTemp, temp / 1000f)
                }
            }
            maxTemp
        } catch (e: Exception) {
            0f
        }
    }

    private fun getBatteryCapacity(): Int {
        return try {
            val capacityFile = File("/sys/class/power_supply/battery/capacity")
            if (capacityFile.exists()) {
                capacityFile.readText().trim().toIntOrNull() ?: 0
            } else {
                0
            }
        } catch (e: Exception) {
            0
        }
    }

    private fun parseElapsedTime(etime: String): Long {
        return try {
            val parts = etime.split("[-:]")
            var days = 0L
            var hours = 0L
            var minutes = 0L
            var seconds = 0L

            when (parts.size) {
                4 -> {
                    days = parts[0].toLong()
                    hours = parts[1].toLong()
                    minutes = parts[2].toLong()
                    seconds = parts[3].toLong()
                }
                3 -> {
                    hours = parts[0].toLong()
                    minutes = parts[1].toLong()
                    seconds = parts[2].toLong()
                }
                2 -> {
                    minutes = parts[0].toLong()
                    seconds = parts[1].toLong()
                }
            }

            ((days * 24 + hours) * 60 + minutes) * 60 + seconds
        } catch (e: Exception) {
            0
        }
    }
}
