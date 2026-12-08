package com.shizuku.aioperator.domain.model

import android.os.Parcel
import android.os.Parcelable
import kotlinx.serialization.Serializable

@Serializable
data class SystemInfo(
    val deviceModel: String = "",
    val deviceBrand: String = "",
    val deviceManufacturer: String = "",
    val androidVersion: String = "",
    val androidSdkVersion: Int = 0,
    val securityPatch: String = "",
    val buildNumber: String = "",
    val kernelVersion: String = "",
    val cpuArchitecture: String = "",
    val cpuCores: Int = 0,
    val cpuMaxFreq: Long = 0,
    val cpuMinFreq: Long = 0,
    val cpuCurrentFreq: Long = 0,
    val cpuGovernor: String = "",
    val totalRam: Long = 0,
    val availableRam: Long = 0,
    val usedRam: Long = 0,
    val totalStorage: Long = 0,
    val freeStorage: Long = 0,
    val usedStorage: Long = 0,
    val batteryLevel: Int = 0,
    val batteryStatus: BatteryStatus = BatteryStatus.UNKNOWN,
    val batteryHealth: BatteryHealth = BatteryHealth.UNKNOWN,
    val batteryTechnology: String = "",
    val batteryTemperature: Float = 0f,
    val batteryVoltage: Int = 0,
    val batteryCapacity: Int = 0,
    val isCharging: Boolean = false,
    val chargingType: ChargingType = ChargingType.NONE,
    val screenResolution: String = "",
    val screenDensity: Int = 0,
    val screenRefreshRate: Float = 0f,
    val sensors: List<SensorInfo> = emptyList(),
    val uptimeMillis: Long = 0,
    val bootTime: Long = 0,
    val timezone: String = "",
    val locale: String = "",
    val shizukuStatus: ShizukuStatus = ShizukuStatus.DISCONNECTED
) : Parcelable {

    constructor(parcel: Parcel) : this(
        deviceModel = parcel.readString() ?: "",
        deviceBrand = parcel.readString() ?: "",
        deviceManufacturer = parcel.readString() ?: "",
        androidVersion = parcel.readString() ?: "",
        androidSdkVersion = parcel.readInt(),
        securityPatch = parcel.readString() ?: "",
        buildNumber = parcel.readString() ?: "",
        kernelVersion = parcel.readString() ?: "",
        cpuArchitecture = parcel.readString() ?: "",
        cpuCores = parcel.readInt(),
        cpuMaxFreq = parcel.readLong(),
        cpuMinFreq = parcel.readLong(),
        cpuCurrentFreq = parcel.readLong(),
        cpuGovernor = parcel.readString() ?: "",
        totalRam = parcel.readLong(),
        availableRam = parcel.readLong(),
        usedRam = parcel.readLong(),
        totalStorage = parcel.readLong(),
        freeStorage = parcel.readLong(),
        usedStorage = parcel.readLong(),
        batteryLevel = parcel.readInt(),
        batteryStatus = parcel.readParcelable(BatteryStatus::class.java.classLoader) ?: BatteryStatus.UNKNOWN,
        batteryHealth = parcel.readParcelable(BatteryHealth::class.java.classLoader) ?: BatteryHealth.UNKNOWN,
        batteryTechnology = parcel.readString() ?: "",
        batteryTemperature = parcel.readFloat(),
        batteryVoltage = parcel.readInt(),
        batteryCapacity = parcel.readInt(),
        isCharging = parcel.readInt() != 0,
        chargingType = parcel.readParcelable(ChargingType::class.java.classLoader) ?: ChargingType.NONE,
        screenResolution = parcel.readString() ?: "",
        screenDensity = parcel.readInt(),
        screenRefreshRate = parcel.readFloat(),
        sensors = parcel.createTypedArrayList(SensorInfo.CREATOR) ?: emptyList(),
        uptimeMillis = parcel.readLong(),
        bootTime = parcel.readLong(),
        timezone = parcel.readString() ?: "",
        locale = parcel.readString() ?: "",
        shizukuStatus = parcel.readParcelable(ShizukuStatus::class.java.classLoader) ?: ShizukuStatus.DISCONNECTED
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(deviceModel)
        parcel.writeString(deviceBrand)
        parcel.writeString(deviceManufacturer)
        parcel.writeString(androidVersion)
        parcel.writeInt(androidSdkVersion)
        parcel.writeString(securityPatch)
        parcel.writeString(buildNumber)
        parcel.writeString(kernelVersion)
        parcel.writeString(cpuArchitecture)
        parcel.writeInt(cpuCores)
        parcel.writeLong(cpuMaxFreq)
        parcel.writeLong(cpuMinFreq)
        parcel.writeLong(cpuCurrentFreq)
        parcel.writeString(cpuGovernor)
        parcel.writeLong(totalRam)
        parcel.writeLong(availableRam)
        parcel.writeLong(usedRam)
        parcel.writeLong(totalStorage)
        parcel.writeLong(freeStorage)
        parcel.writeLong(usedStorage)
        parcel.writeInt(batteryLevel)
        parcel.writeParcelable(batteryStatus, flags)
        parcel.writeParcelable(batteryHealth, flags)
        parcel.writeString(batteryTechnology)
        parcel.writeFloat(batteryTemperature)
        parcel.writeInt(batteryVoltage)
        parcel.writeInt(batteryCapacity)
        parcel.writeInt(if (isCharging) 1 else 0)
        parcel.writeParcelable(chargingType, flags)
        parcel.writeString(screenResolution)
        parcel.writeInt(screenDensity)
        parcel.writeFloat(screenRefreshRate)
        parcel.writeTypedList(sensors)
        parcel.writeLong(uptimeMillis)
        parcel.writeLong(bootTime)
        parcel.writeString(timezone)
        parcel.writeString(locale)
        parcel.writeParcelable(shizukuStatus, flags)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<SystemInfo> = object : Parcelable.Creator<SystemInfo> {
            override fun createFromParcel(parcel: Parcel): SystemInfo = SystemInfo(parcel)
            override fun newArray(size: Int): Array<SystemInfo?> = arrayOfNulls(size)
        }
    }

    val ramUsagePercent: Float get() = if (totalRam > 0) (usedRam.toFloat() / totalRam * 100) else 0f
    val storageUsagePercent: Float get() = if (totalStorage > 0) (usedStorage.toFloat() / totalStorage * 100) else 0f
    val formattedTotalRam: String get() = formatSize(totalRam)
    val formattedAvailableRam: String get() = formatSize(availableRam)
    val formattedTotalStorage: String get() = formatSize(totalStorage)
    val formattedFreeStorage: String get() = formatSize(freeStorage)
}

enum class BatteryStatus {
    UNKNOWN,
    CHARGING,
    DISCHARGING,
    NOT_CHARGING,
    FULL
}

enum class BatteryHealth {
    UNKNOWN,
    GOOD,
    OVERHEAT,
    DEAD,
    OVER_VOLTAGE,
    UNSPECIFIED_FAILURE,
    COLD
}

enum class ChargingType {
    NONE,
    USB,
    AC,
    WIRELESS,
    OTHER
}

@Serializable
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
    val timestamp: Long = 0
) : Parcelable {

    constructor(parcel: Parcel) : this(
        name = parcel.readString() ?: "",
        type = parcel.readInt(),
        vendor = parcel.readString() ?: "",
        version = parcel.readInt(),
        maxRange = parcel.readFloat(),
        resolution = parcel.readFloat(),
        power = parcel.readFloat(),
        minDelay = parcel.readInt(),
        currentValue = parcel.readFloat(),
        timestamp = parcel.readLong()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(name)
        parcel.writeInt(type)
        parcel.writeString(vendor)
        parcel.writeInt(version)
        parcel.writeFloat(maxRange)
        parcel.writeFloat(resolution)
        parcel.writeFloat(power)
        parcel.writeInt(minDelay)
        parcel.writeFloat(currentValue)
        parcel.writeLong(timestamp)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<SensorInfo> = object : Parcelable.Creator<SensorInfo> {
            override fun createFromParcel(parcel: Parcel): SensorInfo = SensorInfo(parcel)
            override fun newArray(size: Int): Array<SensorInfo?> = arrayOfNulls(size)
        }
    }
}

enum class ShizukuStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    PERMISSION_DENIED,
    SERVICE_NOT_FOUND,
    ERROR
}
