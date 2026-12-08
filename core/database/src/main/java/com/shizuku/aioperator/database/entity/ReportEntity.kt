package com.shizuku.aioperator.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.shizuku.aioperator.database.converters.Converters
import com.shizuku.aioperator.domain.model.ExportFormat
import com.shizuku.aioperator.domain.model.Report
import com.shizuku.aioperator.domain.model.ReportMetadata
import com.shizuku.aioperator.domain.model.ReportSection
import com.shizuku.aioperator.domain.model.ReportType
import com.shizuku.aioperator.domain.model.SectionType
import kotlinx.serialization.Serializable

@Entity(
    tableName = "reports",
    indices = [Index("type"), Index("generatedAt")]
)
@Serializable
data class ReportEntity(
    @PrimaryKey
    val id: String,
    val type: ReportType,
    val title: String,
    val summary: String,
    val content: String,
    @TypeConverters(Converters::class)
    val metadata: ReportMetadata,
    @TypeConverters(Converters::class)
    val sections: List<ReportSection>,
    val generatedAt: Long,
    val filePath: String?
) {
    companion object {
        fun fromReport(report: Report): ReportEntity {
            return ReportEntity(
                id = report.id,
                type = report.type,
                title = report.title,
                summary = report.summary,
                content = report.content,
                metadata = report.metadata,
                sections = report.sections,
                generatedAt = report.generatedAt,
                filePath = report.filePath
            )
        }

        fun toReport(entity: ReportEntity): Report {
            return Report(
                id = entity.id,
                type = entity.type,
                title = entity.title,
                summary = entity.summary,
                content = entity.content,
                metadata = entity.metadata,
                sections = entity.sections,
                generatedAt = entity.generatedAt,
                filePath = entity.filePath
            )
        }
    }
}
