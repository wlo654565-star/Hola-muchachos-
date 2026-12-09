package com.shizuku.aioperator.domain.repository

import android.os.Parcel
import android.os.Parcelable

import com.shizuku.aioperator.domain.model.AIProvider
import com.shizuku.aioperator.domain.model.AIResponse
import com.shizuku.aioperator.domain.model.ChatMessage
import kotlinx.coroutines.flow.Flow

interface AIRepository {
    suspend fun sendMessage(message: ChatMessage, context: AIContext): Result<AIResponse>
    suspend fun streamMessage(message: ChatMessage, context: AIContext, onChunk: (String) -> Unit): Result<AIResponse>
    fun getAvailableProviders(): Result<List<AIProvider>>
    suspend fun addProvider(provider: AIProvider): Result<Boolean>
    suspend fun removeProvider(providerId: String): Result<Boolean>
    suspend fun updateProvider(provider: AIProvider): Result<Boolean>
    suspend fun setDefaultProvider(providerId: String): Result<Boolean>
    fun getDefaultProvider(): Result<AIProvider>
    fun observeProviders(): Flow<Result<List<AIProvider>>>
    suspend fun testProvider(provider: AIProvider): Result<Boolean>
    suspend fun estimateTokens(messages: List<ChatMessage>): Result<Int>
}

data class AIContext(
    val systemInfo: com.shizuku.aioperator.domain.model.SystemInfo? = null,
    val installedApps: List<com.shizuku.aioperator.domain.model.AppInfo> = emptyList(),
    val recentMessages: List<ChatMessage> = emptyList(),
    val availableOperations: List<OperationDefinition> = emptyList(),
    val userPreferences: UserPreferences = UserPreferences(),
    val language: String = "es"
)

data class UserPreferences(
    val useLocalMode: Boolean = true,
    val autoExecuteLowRisk: Boolean = false,
    val confirmAllActions: Boolean = true,
    val preferredProvider: String = "local",
    val responseLength: ResponseLength = ResponseLength.MEDIUM,
    val includeTechnicalDetails: Boolean = true
)

enum class ResponseLength {
    SHORT,
    MEDIUM,
    LONG,
    DETAILED
}

@kotlinx.serialization.Serializable
data class OperationDefinition(
    val id: String,
    val name: String,
    val description: String,
    val category: OperationCategory,
    val parameters: List<OperationParameter>,
    val requiredPermissions: List<String>,
    val riskLevel: com.shizuku.aioperator.domain.model.RiskLevel,
    val requiresConfirmation: Boolean,
    val isEnabled: Boolean = true,
    val estimatedDuration: Long = 0,
    val tags: List<String> = emptyList()
) : Parcelable {

    constructor(parcel: Parcel) : this(
        id = parcel.readString() ?: "",
        name = parcel.readString() ?: "",
        description = parcel.readString() ?: "",
        category = parcel.readParcelable(OperationCategory::class.java.classLoader) ?: OperationCategory.QUERY,
        parameters = parcel.createTypedArrayList(OperationParameter.CREATOR) ?: emptyList(),
        requiredPermissions = parcel.createStringArrayList() ?: emptyList(),
        riskLevel = parcel.readParcelable(com.shizuku.aioperator.domain.model.RiskLevel::class.java.classLoader) ?: com.shizuku.aioperator.domain.model.RiskLevel.LOW,
        requiresConfirmation = parcel.readInt() != 0,
        isEnabled = parcel.readInt() != 0,
        estimatedDuration = parcel.readLong(),
        tags = parcel.createStringArrayList() ?: emptyList()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(id)
        parcel.writeString(name)
        parcel.writeString(description)
        parcel.writeParcelable(category, flags)
        parcel.writeTypedList(parameters)
        parcel.writeStringList(requiredPermissions)
        parcel.writeParcelable(riskLevel, flags)
        parcel.writeInt(if (requiresConfirmation) 1 else 0)
        parcel.writeInt(if (isEnabled) 1 else 0)
        parcel.writeLong(estimatedDuration)
        parcel.writeStringList(tags)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<OperationDefinition> = object : Parcelable.Creator<OperationDefinition> {
            override fun createFromParcel(parcel: Parcel): OperationDefinition = OperationDefinition(parcel)
            override fun newArray(size: Int): Array<OperationDefinition?> = arrayOfNulls(size)
        }
    }
}

enum class OperationCategory {
    QUERY,
    ANALYSIS,
    MODIFICATION,
    ADMINISTRATION,
    DIAGNOSTIC,
    CLEANUP,
    MONITORING
}

@kotlinx.serialization.Serializable
data class OperationParameter(
    val name: String,
    val type: ParameterType,
    val description: String,
    val isRequired: Boolean,
    val defaultValue: String? = null,
    val validation: ParameterValidation? = null,
    val options: List<String> = emptyList()
) : Parcelable {

    constructor(parcel: Parcel) : this(
        name = parcel.readString() ?: "",
        type = parcel.readParcelable(ParameterType::class.java.classLoader) ?: ParameterType.STRING,
        description = parcel.readString() ?: "",
        isRequired = parcel.readInt() != 0,
        defaultValue = parcel.readString(),
        validation = parcel.readParcelable(ParameterValidation::class.java.classLoader),
        options = parcel.createStringArrayList() ?: emptyList()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(name)
        parcel.writeParcelable(type, flags)
        parcel.writeString(description)
        parcel.writeInt(if (isRequired) 1 else 0)
        parcel.writeString(defaultValue)
        parcel.writeParcelable(validation, flags)
        parcel.writeStringList(options)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<OperationParameter> = object : Parcelable.Creator<OperationParameter> {
            override fun createFromParcel(parcel: Parcel): OperationParameter = OperationParameter(parcel)
            override fun newArray(size: Int): Array<OperationParameter?> = arrayOfNulls(size)
        }
    }
}

enum class ParameterType {
    STRING,
    INTEGER,
    LONG,
    FLOAT,
    BOOLEAN,
    LIST,
    FILE_PATH,
    PACKAGE_NAME,
    PERMISSION
}

@kotlinx.serialization.Serializable
data class ParameterValidation(
    val minValue: String? = null,
    val maxValue: String? = null,
    val pattern: String? = null,
    val minLength: Int = 0,
    val maxLength: Int = 0,
    val allowedValues: List<String> = emptyList()
) : Parcelable {

    constructor(parcel: Parcel) : this(
        minValue = parcel.readString(),
        maxValue = parcel.readString(),
        pattern = parcel.readString(),
        minLength = parcel.readInt(),
        maxLength = parcel.readInt(),
        allowedValues = parcel.createStringArrayList() ?: emptyList()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(minValue)
        parcel.writeString(maxValue)
        parcel.writeString(pattern)
        parcel.writeInt(minLength)
        parcel.writeInt(maxLength)
        parcel.writeStringList(allowedValues)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<ParameterValidation> = object : Parcelable.Creator<ParameterValidation> {
            override fun createFromParcel(parcel: Parcel): ParameterValidation = ParameterValidation(parcel)
            override fun newArray(size: Int): Array<ParameterValidation?> = arrayOfNulls(size)
        }
    }
}
