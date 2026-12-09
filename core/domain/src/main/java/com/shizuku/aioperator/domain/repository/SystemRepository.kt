package com.shizuku.aioperator.domain.repository

import com.shizuku.aioperator.domain.model.SystemInfo
import com.shizuku.aioperator.domain.model.BatteryStatus
import com.shizuku.aioperator.domain.model.BatteryHealth
import com.shizuku.aioperator.domain.model.ChargingType
import kotlinx.coroutines.flow.Flow

interface SystemRepository {
    suspend fun getSystemInfo(forceRefresh: Boolean = false): Result<SystemInfo>
    suspend fun getRamInfo(): Result<RamInfo>
    suspend fun getCpuInfo(): Result<CpuInfo>
    suspend fun getStorageInfo(): Result<StorageSummary>
    suspend fun getBatteryInfo(): Result<BatteryInfo>
    suspend fun getSensorInfo(): Result<List<SensorInfo>>
    suspend fun getDeviceProperties(): Result<Map<String, String>>
    suspend fun getRunningProcesses(): Result<List<ProcessInfo>>
    suspend fun getSystemServices(): Result<List<ServiceInfo>>
    fun observeSystemInfo(): Flow<Result<SystemInfo>>
    fun observeRamInfo(): Flow<Result<RamInfo>>
    fun observeBatteryInfo(): Flow<Result<BatteryInfo>>
}

data class RamInfo(
    val totalRam: Long,
    val availableRam: Long,
    val usedRam: Long,
    val freeRam: Long,
    val cachedRam: Long,
    val buffersRam: Long,
    val activeRam: Long,
    val inactiveRam: Long,
    val swapTotal: Long,
    val swapFree: Long,
    val swapUsed: Long,
    val timestamp: Long = System.currentTimeMillis()
) {
    val usagePercent: Float get() = if (totalRam > 0) (usedRam.toFloat() / totalRam * 100) else 0f
    val formattedTotalRam: String get() = formatSize(totalRam)
    val formattedAvailableRam: String get() = formatSize(availableRam)
    val formattedUsedRam: String get() = formatSize(usedRam)
}

data class CpuInfo(
    val architecture: String,
    val cores: Int,
    val maxFrequency: Long,
    val minFrequency: Long,
    val currentFrequencies: List<Long>,
    val governor: String,
    val loadAverage: List<Float>,
    val cpuUsagePercent: Float,
    val temperature: Float,
    val timestamp: Long = System.currentTimeMillis()
) {
    val formattedMaxFreq: String get() = String.format("%.2f GHz", maxFrequency / 1_000_000_000.0)
    val formattedMinFreq: String get() = String.format("%.2f GHz", minFrequency / 1_000_000_000.0)
}

data class StorageSummary(
    val totalSpace: Long,
    val freeSpace: Long,
    val usableSpace: Long,
    val internalTotalSpace: Long,
    val internalFreeSpace: Long,
    val externalTotalSpace: Long,
    val externalFreeSpace: Long,
    val timestamp: Long = System.currentTimeMillis()
) {
    val usedSpace: Long get() = totalSpace - freeSpace
    val usagePercent: Float get() = if (totalSpace > 0) (usedSpace.toFloat() / totalSpace * 100) else 0f
    val formattedTotalSpace: String get() = formatSize(totalSpace)
    val formattedFreeSpace: String get() = formatSize(freeSpace)
    val formattedUsedSpace: String get() = formatSize(usedSpace)
}

data class BatteryInfo(
    val level: Int,
    val status: BatteryStatus,
    val health: BatteryHealth,
    val technology: String,
    val temperature: Float,
    val voltage: Int,
    val capacity: Int,
    val isCharging: Boolean,
    val chargingType: ChargingType,
    val plugType: Int,
    val timestamp: Long = System.currentTimeMillis()
) {
    val formattedTemperature: String get() = String.format("%.1f°C", temperature / 10.0)
    val formattedVoltage: String get() = String.format("%.2fV", voltage / 1000.0)
}

data class SensorInfo(
    val name: String,
    val type: Int,
    val vendor: String,
    val version: Int,
    val maxRange: Float,
    val resolution: Float,
    val power: Float,
    val minDelay: Int,
    val currentValue: Float = 0f,
    val timestamp: Long = System.currentTimeMillis()
) {
    val typeName: String get() = when (type) {
        1 -> "Accelerometer"
        2 -> "Magnetic Field"
        3 -> "Orientation"
        4 -> "Gyroscope"
        5 -> "Light"
        6 -> "Pressure"
        7 -> "Temperature"
        8 -> "Proximity"
        9 -> "Gravity"
        10 -> "Linear Acceleration"
        11 -> "Rotation Vector"
        12 -> "Relative Humidity"
        13 -> "Ambient Temperature"
        14 -> "Uncalibrated Magnetic Field"
        15 -> "Game Rotation Vector"
        16 -> "Uncalibrated Gyroscope"
        17 -> "Significant Motion"
        18 -> "Step Detector"
        19 -> "Step Counter"
        20 -> "Geomagnetic Rotation Vector"
        21 -> "Heart Rate"
        22 -> "Tilt Detector"
        23 -> "Wake Gesture"
        24 -> "Glance Gesture"
        25 -> "Pick Up Gesture"
        26 -> "Wrist Tilt Gesture"
        27 -> "Device Orientation"
        28 -> "Pose 6DOF"
        29 -> "Stationary Detect"
        30 -> "Motion Detect"
        31 -> "Heart Beat"
        32 -> "Dynamic Sensor Meta"
        33 -> "Additional Info"
        34 -> "Low Latency Offbody Detect"
        35 -> "Accelerometer Uncalibrated"
        36 -> "Hinge Angle"
        else -> "Unknown ($type)"
    }
}

data class ProcessInfo(
    val pid: Int,
    val uid: Int,
    val name: String,
    val packageName: String?,
    val cpuUsage: Float,
    val memoryUsage: Long,
    val threads: Int,
    val state: String,
    val priority: Int,
    val nice: Int,
    val startTime: Long,
    val timestamp: Long = System.currentTimeMillis()
) {
    val formattedMemory: String get() = formatSize(memoryUsage)
}

data class ServiceInfo(
    val name: String,
    val packageName: String,
    val className: String,
    val isRunning: Boolean,
    val isForeground: Boolean,
    val pid: Int,
    val uid: Int,
    val permissions: List<String>
) {
    val fullName: String get() = "$packageName/$className"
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
