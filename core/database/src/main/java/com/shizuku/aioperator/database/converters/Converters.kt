package com.shizuku.aioperator.database.converters

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.shizuku.aioperator.domain.model.ActionStatus
import com.shizuku.aioperator.domain.model.MessageMetadata
import com.shizuku.aioperator.domain.model.MessageRole
import com.shizuku.aioperator.domain.model.OperationDefinition
import com.shizuku.aioperator.domain.model.OperationParameter
import com.shizuku.aioperator.domain.model.ParameterType
import com.shizuku.aioperator.domain.model.ParameterValidation
import com.shizuku.aioperator.domain.model.ProviderCapability
import com.shizuku.aioperator.domain.model.ProviderType
import com.shizuku.aioperator.domain.model.RateLimit
import com.shizuku.aioperator.domain.model.RiskLevel
import com.shizuku.aioperator.domain.model.SectionType
import com.shizuku.aioperator.domain.model.AIProvider
import com.shizuku.aioperator.domain.model.IntentType
import com.shizuku.aioperator.domain.model.ReportMetadata
import com.shizuku.aioperator.domain.model.ReportSection
import com.shizuku.aioperator.domain.model.ReportType
import java.lang.reflect.Type

class Converters {
    private val gson = Gson()

    @TypeConverter
    fun fromMessageRole(value: String?): MessageRole? {
        return value?.let { MessageRole.valueOf(it) }
    }

    @TypeConverter
    fun toMessageRole(role: MessageRole?): String? {
        return role?.name
    }

    @TypeConverter
    fun fromIntentType(value: String?): IntentType? {
        return value?.let { IntentType.valueOf(it) }
    }

    @TypeConverter
    fun toIntentType(type: IntentType?): String? {
        return type?.name
    }

    @TypeConverter
    fun fromActionStatus(value: String?): ActionStatus? {
        return value?.let { ActionStatus.valueOf(it) }
    }

    @TypeConverter
    fun toActionStatus(status: ActionStatus?): String? {
        return status?.name
    }

    @TypeConverter
    fun fromRiskLevel(value: String?): RiskLevel? {
        return value?.let { RiskLevel.valueOf(it) }
    }

    @TypeConverter
    fun toRiskLevel(level: RiskLevel?): String? {
        return level?.name
    }

    @TypeConverter
    fun fromProviderType(value: String?): ProviderType? {
        return value?.let { ProviderType.valueOf(it) }
    }

    @TypeConverter
    fun toProviderType(type: ProviderType?): String? {
        return type?.name
    }

    @TypeConverter
    fun fromParameterType(value: String?): ParameterType? {
        return value?.let { ParameterType.valueOf(it) }
    }

    @TypeConverter
    fun toParameterType(type: ParameterType?): String? {
        return type?.name
    }

    @TypeConverter
    fun fromSectionType(value: String?): SectionType? {
        return value?.let { SectionType.valueOf(it) }
    }

    @TypeConverter
    fun toSectionType(type: SectionType?): String? {
        return type?.name
    }

    @TypeConverter
    fun fromReportType(value: String?): ReportType? {
        return value?.let { ReportType.valueOf(it) }
    }

    @TypeConverter
    fun toReportType(type: ReportType?): String? {
        return type?.name
    }

    @TypeConverter
    fun fromMessageMetadata(value: String?): MessageMetadata? {
        return value?.let { gson.fromJson(it, MessageMetadata::class.java) }
    }

    @TypeConverter
    fun toMessageMetadata(metadata: MessageMetadata?): String? {
        return metadata?.let { gson.toJson(it) }
    }

    @TypeConverter
    fun fromReportMetadata(value: String?): ReportMetadata? {
        return value?.let { gson.fromJson(it, ReportMetadata::class.java) }
    }

    @TypeConverter
    fun toReportMetadata(metadata: ReportMetadata?): String? {
        return metadata?.let { gson.toJson(it) }
    }

    @TypeConverter
    fun fromReportSections(value: String?): List<ReportSection>? {
        return value?.let {
            val type = object : TypeToken<List<ReportSection>>() {}.type
            gson.fromJson(it, type)
        }
    }

    @TypeConverter
    fun toReportSections(sections: List<ReportSection>?): String? {
        return sections?.let { gson.toJson(it) }
    }

    @TypeConverter
    fun fromStringMap(value: String?): Map<String, String>? {
        return value?.let {
            val type = object : TypeToken<Map<String, String>>() {}.type
            gson.fromJson(it, type)
        }
    }

    @TypeConverter
    fun toStringMap(map: Map<String, String>?): String? {
        return map?.let { gson.toJson(it) }
    }

    @TypeConverter
    fun fromOperationDefinitions(value: String?): List<OperationDefinition>? {
        return value?.let {
            val type = object : TypeToken<List<OperationDefinition>>() {}.type
            gson.fromJson(it, type)
        }
    }

    @TypeConverter
    fun toOperationDefinitions(ops: List<OperationDefinition>?): String? {
        return ops?.let { gson.toJson(it) }
    }

    @TypeConverter
    fun fromOperationParameters(value: String?): List<OperationParameter>? {
        return value?.let {
            val type = object : TypeToken<List<OperationParameter>>() {}.type
            gson.fromJson(it, type)
        }
    }

    @TypeConverter
    fun toOperationParameters(params: List<OperationParameter>?): String? {
        return params?.let { gson.toJson(it) }
    }

    @TypeConverter
    fun fromParameterValidation(value: String?): ParameterValidation? {
        return value?.let { gson.fromJson(it, ParameterValidation::class.java) }
    }

    @TypeConverter
    fun toParameterValidation(validation: ParameterValidation?): String? {
        return validation?.let { gson.toJson(it) }
    }

    @TypeConverter
    fun fromProviderCapabilities(value: String?): List<ProviderCapability>? {
        return value?.let {
            val type = object : TypeToken<List<ProviderCapability>>() {}.type
            gson.fromJson(it, type)
        }
    }

    @TypeConverter
    fun toProviderCapabilities(caps: List<ProviderCapability>?): String? {
        return caps?.let { gson.toJson(it) }
    }

    @TypeConverter
    fun fromRateLimit(value: String?): RateLimit? {
        return value?.let { gson.fromJson(it, RateLimit::class.java) }
    }

    @TypeConverter
    fun toRateLimit(rateLimit: RateLimit?): String? {
        return rateLimit?.let { gson.toJson(it) }
    }

    @TypeConverter
    fun fromAIProvider(value: String?): AIProvider? {
        return value?.let { gson.fromJson(it, AIProvider::class.java) }
    }

    @TypeConverter
    fun toAIProvider(provider: AIProvider?): String? {
        return provider?.let { gson.toJson(it) }
    }

    @TypeConverter
    fun fromStringList(value: String?): List<String>? {
        return value?.let {
            val type = object : TypeToken<List<String>>() {}.type
            gson.fromJson(it, type)
        }
    }

    @TypeConverter
    fun toStringList(list: List<String>?): String? {
        return list?.let { gson.toJson(it) }
    }
}
