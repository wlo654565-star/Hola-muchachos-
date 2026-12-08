package com.shizuku.aioperator.domain.model

import android.os.Parcel
import android.os.Parcelable
import kotlinx.serialization.Serializable

@Serializable
data class AppInfo(
    val packageName: String,
    val name: String,
    val versionName: String,
    val versionCode: Long,
    val isSystemApp: Boolean,
    val isEnabled: Boolean,
    val isInstallerPackage: Boolean = false,
    val installTime: Long = 0,
    val updateTime: Long = 0,
    val size: Long = 0,
    val dataSize: Long = 0,
    val cacheSize: Long = 0,
    val permissions: List<String> = emptyList(),
    val components: AppComponents = AppComponents(),
    val uid: Int = -1,
    val targetSdkVersion: Int = 0,
    val minSdkVersion: Int = 0,
    val flags: Int = 0,
    val signatures: List<String> = emptyList(),
    val installerPackageName: String? = null,
    val category: AppCategory = AppCategory.OTHER
) : Parcelable {

    constructor(parcel: Parcel) : this(
        packageName = parcel.readString() ?: "",
        name = parcel.readString() ?: "",
        versionName = parcel.readString() ?: "",
        versionCode = parcel.readLong(),
        isSystemApp = parcel.readInt() != 0,
        isEnabled = parcel.readInt() != 0,
        isInstallerPackage = parcel.readInt() != 0,
        installTime = parcel.readLong(),
        updateTime = parcel.readLong(),
        size = parcel.readLong(),
        dataSize = parcel.readLong(),
        cacheSize = parcel.readLong(),
        permissions = parcel.createStringArrayList() ?: emptyList(),
        components = parcel.readParcelable(AppComponents::class.java.classLoader) ?: AppComponents(),
        uid = parcel.readInt(),
        targetSdkVersion = parcel.readInt(),
        minSdkVersion = parcel.readInt(),
        flags = parcel.readInt(),
        signatures = parcel.createStringArrayList() ?: emptyList(),
        installerPackageName = parcel.readString(),
        category = parcel.readParcelable(AppCategory::class.java.classLoader) ?: AppCategory.OTHER
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(packageName)
        parcel.writeString(name)
        parcel.writeString(versionName)
        parcel.writeLong(versionCode)
        parcel.writeInt(if (isSystemApp) 1 else 0)
        parcel.writeInt(if (isEnabled) 1 else 0)
        parcel.writeInt(if (isInstallerPackage) 1 else 0)
        parcel.writeLong(installTime)
        parcel.writeLong(updateTime)
        parcel.writeLong(size)
        parcel.writeLong(dataSize)
        parcel.writeLong(cacheSize)
        parcel.writeStringList(permissions)
        parcel.writeParcelable(components, flags)
        parcel.writeInt(uid)
        parcel.writeInt(targetSdkVersion)
        parcel.writeInt(minSdkVersion)
        parcel.writeInt(flags)
        parcel.writeStringList(signatures)
        parcel.writeString(installerPackageName)
        parcel.writeParcelable(category, flags)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<AppInfo> = object : Parcelable.Creator<AppInfo> {
            override fun createFromParcel(parcel: Parcel): AppInfo = AppInfo(parcel)
            override fun newArray(size: Int): Array<AppInfo?> = arrayOfNulls(size)
        }
    }

    val totalSize: Long get() = size + dataSize + cacheSize
    val formattedSize: String get() = formatSize(totalSize)
    val formattedVersion: String get() = "$versionName ($versionCode)"
}

enum class AppCategory {
    SYSTEM,
    USER,
    DISABLED,
    INSTALLER,
    OTHER
}

@Serializable
data class AppComponents(
    val activities: List<String> = emptyList(),
    val services: List<String> = emptyList(),
    val receivers: List<String> = emptyList(),
    val providers: List<String> = emptyList()
) : Parcelable {

    constructor(parcel: Parcel) : this(
        activities = parcel.createStringArrayList() ?: emptyList(),
        services = parcel.createStringArrayList() ?: emptyList(),
        receivers = parcel.createStringArrayList() ?: emptyList(),
        providers = parcel.createStringArrayList() ?: emptyList()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeStringList(activities)
        parcel.writeStringList(services)
        parcel.writeStringList(receivers)
        parcel.writeStringList(providers)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<AppComponents> = object : Parcelable.Creator<AppComponents> {
            override fun createFromParcel(parcel: Parcel): AppComponents = AppComponents(parcel)
            override fun newArray(size: Int): Array<AppComponents?> = arrayOfNulls(size)
        }
    }

    val totalCount: Int get() = activities.size + services.size + receivers.size + providers.size
}
