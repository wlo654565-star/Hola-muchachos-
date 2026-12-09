package com.shizuku.aioperator.domain.repository

import android.os.Parcel
import android.os.Parcelable
import com.shizuku.aioperator.domain.model.readEnumOrDefault
import com.shizuku.aioperator.domain.model.readMapOrEmpty
import com.shizuku.aioperator.domain.model.writeEnum

import com.shizuku.aioperator.domain.model.Report
import kotlinx.coroutines.flow.Flow

interface ReportRepository {
    suspend fun generateReport(type: ReportType, parameters: Map<String, String> = emptyMap()): Result<Report>
    suspend fun saveReport(report: Report): Result<Boolean>
    suspend fun getReport(reportId: String): Result<Report>
    suspend fun getAllReports(limit: Int = 50): Result<List<Report>>
    suspend fun deleteReport(reportId: String): Result<Boolean>
    suspend fun exportReport(report: Report, format: ExportFormat): Result<String>
    suspend fun shareReport(report: Report): Result<Boolean>
    fun observeReports(): Flow<Result<List<Report>>>
}

@kotlinx.serialization.Serializable
data class Report(
    val id: String = java.util.UUID.randomUUID().toString(),
    val type: ReportType,
    val title: String,
    val summary: String,
    val content: String,
    val metadata: ReportMetadata,
    val sections: List<ReportSection> = emptyList(),
    val generatedAt: Long = System.currentTimeMillis(),
    val filePath: String? = null
) : Parcelable {

    constructor(parcel: Parcel) : this(
        id = parcel.readString() ?: "",
        type = parcel.readEnumOrDefault(ReportType.GENERAL),
        title = parcel.readString() ?: "",
        summary = parcel.readString() ?: "",
        content = parcel.readString() ?: "",
        metadata = parcel.readParcelable(ReportMetadata::class.java.classLoader) ?: ReportMetadata(),
        sections = parcel.createTypedArrayList(ReportSection.CREATOR) ?: emptyList(),
        generatedAt = parcel.readLong(),
        filePath = parcel.readString()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(id)
        parcel.writeEnum(type)
        parcel.writeString(title)
        parcel.writeString(summary)
        parcel.writeString(content)
        parcel.writeParcelable(metadata, flags)
        parcel.writeTypedList(sections)
        parcel.writeLong(generatedAt)
        parcel.writeString(filePath)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<Report> = object : Parcelable.Creator<Report> {
            override fun createFromParcel(parcel: Parcel): Report = Report(parcel)
            override fun newArray(size: Int): Array<Report?> = arrayOfNulls(size)
        }
    }
}

enum class ReportType {
    GENERAL,
    APPS,
    STORAGE,
    RAM,
    BATTERY,
    DIAGNOSTIC,
    CHANGES,
    ERRORS,
    CUSTOM
}

@kotlinx.serialization.Serializable
data class ReportMetadata(
    val deviceModel: String = "",
    val androidVersion: String = "",
    val appVersion: String = "",
    val shizukuVersion: String = "",
    val generationDuration: Long = 0,
    val dataSources: List<String> = emptyList(),
    val tags: List<String> = emptyList()
) : Parcelable {

    constructor(parcel: Parcel) : this(
        deviceModel = parcel.readString() ?: "",
        androidVersion = parcel.readString() ?: "",
        appVersion = parcel.readString() ?: "",
        shizukuVersion = parcel.readString() ?: "",
        generationDuration = parcel.readLong(),
        dataSources = parcel.createStringArrayList() ?: emptyList(),
        tags = parcel.createStringArrayList() ?: emptyList()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(deviceModel)
        parcel.writeString(androidVersion)
        parcel.writeString(appVersion)
        parcel.writeString(shizukuVersion)
        parcel.writeLong(generationDuration)
        parcel.writeStringList(dataSources)
        parcel.writeStringList(tags)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<ReportMetadata> = object : Parcelable.Creator<ReportMetadata> {
            override fun createFromParcel(parcel: Parcel): ReportMetadata = ReportMetadata(parcel)
            override fun newArray(size: Int): Array<ReportMetadata?> = arrayOfNulls(size)
        }
    }
}

@kotlinx.serialization.Serializable
data class ReportSection(
    val title: String,
    val content: String,
    val type: SectionType = SectionType.TEXT,
    val data: Map<String, String> = emptyMap(),
    val order: Int = 0
) : Parcelable {

    constructor(parcel: Parcel) : this(
        title = parcel.readString() ?: "",
        content = parcel.readString() ?: "",
        type = parcel.readEnumOrDefault(SectionType.TEXT),
        data = parcel.readMapOrEmpty(String::class.java.classLoader),
        order = parcel.readInt()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(title)
        parcel.writeString(content)
        parcel.writeParcelable(type, flags)
        parcel.writeMap(data)
        parcel.writeInt(order)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<ReportSection> = object : Parcelable.Creator<ReportSection> {
            override fun createFromParcel(parcel: Parcel): ReportSection = ReportSection(parcel)
            override fun newArray(size: Int): Array<ReportSection?> = arrayOfNulls(size)
        }
    }
}

enum class SectionType {
    TEXT,
    TABLE,
    LIST,
    CHART,
    JSON,
    CODE
}

enum class ExportFormat {
    TXT,
    JSON,
    HTML,
    PDF,
    MARKDOWN,
    CSV
}
