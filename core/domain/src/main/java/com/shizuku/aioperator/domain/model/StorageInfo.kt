package com.shizuku.aioperator.domain.model

import android.os.Parcel
import android.os.Parcelable
import kotlinx.serialization.Serializable

@Serializable
data class StorageInfo(
    val path: String,
    val name: String,
    val totalSpace: Long,
    val freeSpace: Long,
    val usableSpace: Long,
    val isRemovable: Boolean = false,
    val isPrimary: Boolean = false,
    val fileSystem: String = "",
    val mountPoint: String = "",
    val files: List<FileInfo> = emptyList(),
    val folders: List<FolderInfo> = emptyList(),
    val largeFiles: List<FileInfo> = emptyList(),
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val extensionStats: Map<String, ExtensionStat> = emptyMap(),
    val scanTime: Long = System.currentTimeMillis(),
    val scanDuration: Long = 0
) : Parcelable {

    constructor(parcel: Parcel) : this(
        path = parcel.readString() ?: "",
        name = parcel.readString() ?: "",
        totalSpace = parcel.readLong(),
        freeSpace = parcel.readLong(),
        usableSpace = parcel.readLong(),
        isRemovable = parcel.readInt() != 0,
        isPrimary = parcel.readInt() != 0,
        fileSystem = parcel.readString() ?: "",
        mountPoint = parcel.readString() ?: "",
        files = parcel.createTypedArrayList(FileInfo.CREATOR) ?: emptyList(),
        folders = parcel.createTypedArrayList(FolderInfo.CREATOR) ?: emptyList(),
        largeFiles = parcel.createTypedArrayList(FileInfo.CREATOR) ?: emptyList(),
        duplicateGroups = parcel.createTypedArrayList(DuplicateGroup.CREATOR) ?: emptyList(),
        extensionStats = parcel.readHashMap(String::class.java, ExtensionStat::class.java.classLoader) ?: emptyMap(),
        scanTime = parcel.readLong(),
        scanDuration = parcel.readLong()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(path)
        parcel.writeString(name)
        parcel.writeLong(totalSpace)
        parcel.writeLong(freeSpace)
        parcel.writeLong(usableSpace)
        parcel.writeInt(if (isRemovable) 1 else 0)
        parcel.writeInt(if (isPrimary) 1 else 0)
        parcel.writeString(fileSystem)
        parcel.writeString(mountPoint)
        parcel.writeTypedList(files)
        parcel.writeTypedList(folders)
        parcel.writeTypedList(largeFiles)
        parcel.writeTypedList(duplicateGroups)
        parcel.writeMap(extensionStats)
        parcel.writeLong(scanTime)
        parcel.writeLong(scanDuration)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<StorageInfo> = object : Parcelable.Creator<StorageInfo> {
            override fun createFromParcel(parcel: Parcel): StorageInfo = StorageInfo(parcel)
            override fun newArray(size: Int): Array<StorageInfo?> = arrayOfNulls(size)
        }
    }

    val usedSpace: Long get() = totalSpace - freeSpace
    val usagePercent: Float get() = if (totalSpace > 0) (usedSpace.toFloat() / totalSpace * 100) else 0f
    val formattedTotalSpace: String get() = formatSize(totalSpace)
    val formattedFreeSpace: String get() = formatSize(freeSpace)
    val formattedUsedSpace: String get() = formatSize(usedSpace)
}

@Serializable
data class FileInfo(
    val path: String,
    val name: String,
    val size: Long,
    val lastModified: Long,
    val isDirectory: Boolean,
    val extension: String = "",
    val mimeType: String = "",
    val hash: String = "",
    val permissions: String = "",
    val owner: String = "",
    val group: String = "",
    val isHidden: Boolean = false,
    val isReadable: Boolean = true,
    val isWritable: Boolean = true,
    val isExecutable: Boolean = false
) : Parcelable, Comparable<FileInfo> {

    constructor(parcel: Parcel) : this(
        path = parcel.readString() ?: "",
        name = parcel.readString() ?: "",
        size = parcel.readLong(),
        lastModified = parcel.readLong(),
        isDirectory = parcel.readInt() != 0,
        extension = parcel.readString() ?: "",
        mimeType = parcel.readString() ?: "",
        hash = parcel.readString() ?: "",
        permissions = parcel.readString() ?: "",
        owner = parcel.readString() ?: "",
        group = parcel.readString() ?: "",
        isHidden = parcel.readInt() != 0,
        isReadable = parcel.readInt() != 0,
        isWritable = parcel.readInt() != 0,
        isExecutable = parcel.readInt() != 0
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(path)
        parcel.writeString(name)
        parcel.writeLong(size)
        parcel.writeLong(lastModified)
        parcel.writeInt(if (isDirectory) 1 else 0)
        parcel.writeString(extension)
        parcel.writeString(mimeType)
        parcel.writeString(hash)
        parcel.writeString(permissions)
        parcel.writeString(owner)
        parcel.writeString(group)
        parcel.writeInt(if (isHidden) 1 else 0)
        parcel.writeInt(if (isReadable) 1 else 0)
        parcel.writeInt(if (isWritable) 1 else 0)
        parcel.writeInt(if (isExecutable) 1 else 0)
    }

    override fun describeContents(): Int = 0

    override fun compareTo(other: FileInfo): Int = other.size.compareTo(this.size)

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<FileInfo> = object : Parcelable.Creator<FileInfo> {
            override fun createFromParcel(parcel: Parcel): FileInfo = FileInfo(parcel)
            override fun newArray(size: Int): Array<FileInfo?> = arrayOfNulls(size)
        }
    }

    val formattedSize: String get() = formatSize(size)
    val formattedDate: String get() = android.text.format.DateFormat.format("yyyy-MM-dd HH:mm", lastModified).toString()
}

@Serializable
data class FolderInfo(
    val path: String,
    val name: String,
    val totalSize: Long,
    val fileCount: Int,
    val folderCount: Int,
    val lastModified: Long,
    val largestFile: FileInfo? = null,
    val subFolders: List<FolderInfo> = emptyList()
) : Parcelable, Comparable<FolderInfo> {

    constructor(parcel: Parcel) : this(
        path = parcel.readString() ?: "",
        name = parcel.readString() ?: "",
        totalSize = parcel.readLong(),
        fileCount = parcel.readInt(),
        folderCount = parcel.readInt(),
        lastModified = parcel.readLong(),
        largestFile = parcel.readParcelable(FileInfo::class.java.classLoader),
        subFolders = parcel.createTypedArrayList(FolderInfo.CREATOR) ?: emptyList()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(path)
        parcel.writeString(name)
        parcel.writeLong(totalSize)
        parcel.writeInt(fileCount)
        parcel.writeInt(folderCount)
        parcel.writeLong(lastModified)
        parcel.writeParcelable(largestFile, flags)
        parcel.writeTypedList(subFolders)
    }

    override fun describeContents(): Int = 0

    override fun compareTo(other: FolderInfo): Int = other.totalSize.compareTo(this.totalSize)

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<FolderInfo> = object : Parcelable.Creator<FolderInfo> {
            override fun createFromParcel(parcel: Parcel): FolderInfo = FolderInfo(parcel)
            override fun newArray(size: Int): Array<FolderInfo?> = arrayOfNulls(size)
        }
    }

    val formattedSize: String get() = formatSize(totalSize)
}

@Serializable
data class DuplicateGroup(
    val hash: String,
    val files: List<FileInfo>,
    val totalWastedSpace: Long
) : Parcelable {

    constructor(parcel: Parcel) : this(
        hash = parcel.readString() ?: "",
        files = parcel.createTypedArrayList(FileInfo.CREATOR) ?: emptyList(),
        totalWastedSpace = parcel.readLong()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(hash)
        parcel.writeTypedList(files)
        parcel.writeLong(totalWastedSpace)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<DuplicateGroup> = object : Parcelable.Creator<DuplicateGroup> {
            override fun createFromParcel(parcel: Parcel): DuplicateGroup = DuplicateGroup(parcel)
            override fun newArray(size: Int): Array<DuplicateGroup?> = arrayOfNulls(size)
        }
    }

    val formattedWastedSpace: String get() = formatSize(totalWastedSpace)
}

@Serializable
data class ExtensionStat(
    val extension: String,
    val count: Int,
    val totalSize: Long,
    val percentage: Float
) : Parcelable {

    constructor(parcel: Parcel) : this(
        extension = parcel.readString() ?: "",
        count = parcel.readInt(),
        totalSize = parcel.readLong(),
        percentage = parcel.readFloat()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(extension)
        parcel.writeInt(count)
        parcel.writeLong(totalSize)
        parcel.writeFloat(percentage)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<ExtensionStat> = object : Parcelable.Creator<ExtensionStat> {
            override fun createFromParcel(parcel: Parcel): ExtensionStat = ExtensionStat(parcel)
            override fun newArray(size: Int): Array<ExtensionStat?> = arrayOfNulls(size)
        }
    }

    val formattedTotalSize: String get() = formatSize(totalSize)
}

fun formatSize(bytes: Long): String {
    return when {
        bytes >= 1_099_511_627_776L -> String.format("%.2f TB", bytes / 1_099_511_627_776.0)
        bytes >= 1_073_741_824L -> String.format("%.2f GB", bytes / 1_073_741_824.0)
        bytes >= 1_048_576L -> String.format("%.2f MB", bytes / 1_048_576.0)
        bytes >= 1_024L -> String.format("%.2f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
}
