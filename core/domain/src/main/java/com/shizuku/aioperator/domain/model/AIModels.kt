package com.shizuku.aioperator.domain.model

import android.os.Parcel
import android.os.Parcelable
import kotlinx.serialization.Serializable

@Serializable
data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val role: MessageRole,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val metadata: MessageMetadata = MessageMetadata(),
    val isStreaming: Boolean = false
) : Parcelable {

    constructor(parcel: Parcel) : this(
        id = parcel.readString() ?: "",
        role = parcel.readParcelable(MessageRole::class.java.classLoader) ?: MessageRole.USER,
        content = parcel.readString() ?: "",
        timestamp = parcel.readLong(),
        metadata = parcel.readParcelable(MessageMetadata::class.java.classLoader) ?: MessageMetadata(),
        isStreaming = parcel.readInt() != 0
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(id)
        parcel.writeParcelable(role, flags)
        parcel.writeString(content)
        parcel.writeLong(timestamp)
        parcel.writeParcelable(metadata, flags)
        parcel.writeInt(if (isStreaming) 1 else 0)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<ChatMessage> = object : Parcelable.Creator<ChatMessage> {
            override fun createFromParcel(parcel: Parcel): ChatMessage = ChatMessage(parcel)
            override fun newArray(size: Int): Array<ChatMessage?> = arrayOfNulls(size)
        }
    }
}

enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM,
    TOOL
}

@Serializable
data class MessageMetadata(
    val intent: IntentType = IntentType.UNKNOWN,
    val entities: Map<String, String> = emptyMap(),
    val actions: List<ActionReference> = emptyList(),
    val confidence: Float = 1.0f,
    val processingTime: Long = 0,
    val modelUsed: String = "",
    val tokensUsed: Int = 0
) : Parcelable {

    constructor(parcel: Parcel) : this(
        intent = parcel.readParcelable(IntentType::class.java.classLoader) ?: IntentType.UNKNOWN,
        entities = parcel.readHashMap(String::class.java, String::class.java.classLoader) ?: emptyMap(),
        actions = parcel.createTypedArrayList(ActionReference.CREATOR) ?: emptyList(),
        confidence = parcel.readFloat(),
        processingTime = parcel.readLong(),
        modelUsed = parcel.readString() ?: "",
        tokensUsed = parcel.readInt()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeParcelable(intent, flags)
        parcel.writeMap(entities)
        parcel.writeTypedList(actions)
        parcel.writeFloat(confidence)
        parcel.writeLong(processingTime)
        parcel.writeString(modelUsed)
        parcel.writeInt(tokensUsed)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<MessageMetadata> = object : Parcelable.Creator<MessageMetadata> {
            override fun createFromParcel(parcel: Parcel): MessageMetadata = MessageMetadata(parcel)
            override fun newArray(size: Int): Array<MessageMetadata?> = arrayOfNulls(size)
        }
    }
}

enum class IntentType {
    ANALYZE_APPS,
    SHOW_SYSTEM_APPS,
    FIND_DISABLED_APPS,
    ANALYZE_STORAGE,
    FIND_LARGE_FILES,
    CHECK_RAM,
    EXAMINE_SERVICES,
    SHOW_CPU_INFO,
    CHECK_SHIZUKU_STATUS,
    FULL_DIAGNOSTIC,
    ENABLE_APP,
    DISABLE_APP,
    QUERY_APPOPS,
    OPEN_SETTINGS,
    EXECUTE_ADB,
    GENERATE_REPORT,
    UNKNOWN
}

@Serializable
data class ActionReference(
    val operationId: String,
    val description: String,
    val parameters: Map<String, String>,
    val riskLevel: RiskLevel,
    val requiresConfirmation: Boolean = true,
    val status: ActionStatus = ActionStatus.PENDING
) : Parcelable {

    constructor(parcel: Parcel) : this(
        operationId = parcel.readString() ?: "",
        description = parcel.readString() ?: "",
        parameters = parcel.readHashMap(String::class.java, String::class.java.classLoader) ?: emptyMap(),
        riskLevel = parcel.readParcelable(RiskLevel::class.java.classLoader) ?: RiskLevel.LOW,
        requiresConfirmation = parcel.readInt() != 0,
        status = parcel.readParcelable(ActionStatus::class.java.classLoader) ?: ActionStatus.PENDING
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(operationId)
        parcel.writeString(description)
        parcel.writeMap(parameters)
        parcel.writeParcelable(riskLevel, flags)
        parcel.writeInt(if (requiresConfirmation) 1 else 0)
        parcel.writeParcelable(status, flags)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<ActionReference> = object : Parcelable.Creator<ActionReference> {
            override fun createFromParcel(parcel: Parcel): ActionReference = ActionReference(parcel)
            override fun newArray(size: Int): Array<ActionReference?> = arrayOfNulls(size)
        }
    }
}

enum class RiskLevel {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}

enum class ActionStatus {
    PENDING,
    CONFIRMED,
    EXECUTING,
    SUCCESS,
    FAILED,
    CANCELLED
}

@Serializable
data class AIProvider(
    val id: String,
    val name: String,
    val type: ProviderType,
    val endpoint: String = "",
    val apiKey: String = "",
    val model: String = "",
    val isEnabled: Boolean = true,
    val priority: Int = 0,
    val capabilities: List<ProviderCapability> = emptyList(),
    val rateLimit: RateLimit = RateLimit()
) : Parcelable {

    constructor(parcel: Parcel) : this(
        id = parcel.readString() ?: "",
        name = parcel.readString() ?: "",
        type = parcel.readParcelable(ProviderType::class.java.classLoader) ?: ProviderType.LOCAL,
        endpoint = parcel.readString() ?: "",
        apiKey = parcel.readString() ?: "",
        model = parcel.readString() ?: "",
        isEnabled = parcel.readInt() != 0,
        priority = parcel.readInt(),
        capabilities = parcel.createTypedArrayList(ProviderCapability.CREATOR) ?: emptyList(),
        rateLimit = parcel.readParcelable(RateLimit::class.java.classLoader) ?: RateLimit()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(id)
        parcel.writeString(name)
        parcel.writeParcelable(type, flags)
        parcel.writeString(endpoint)
        parcel.writeString(apiKey)
        parcel.writeString(model)
        parcel.writeInt(if (isEnabled) 1 else 0)
        parcel.writeInt(priority)
        parcel.writeTypedList(capabilities)
        parcel.writeParcelable(rateLimit, flags)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<AIProvider> = object : Parcelable.Creator<AIProvider> {
            override fun createFromParcel(parcel: Parcel): AIProvider = AIProvider(parcel)
            override fun newArray(size: Int): Array<AIProvider?> = arrayOfNulls(size)
        }
    }
}

enum class ProviderType {
    LOCAL,
    OPENAI,
    ANTHROPIC,
    GOOGLE,
    MISTRAL,
    TOGETHER,
    OLLAMA,
    CUSTOM
}

@Serializable
data class ProviderCapability(
    val name: String,
    val description: String,
    val supportedIntents: List<IntentType>
) : Parcelable {

    constructor(parcel: Parcel) : this(
        name = parcel.readString() ?: "",
        description = parcel.readString() ?: "",
        supportedIntents = parcel.createTypedArrayList(IntentType::class.java.classLoader) ?: emptyList()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(name)
        parcel.writeString(description)
        parcel.writeTypedList(supportedIntents)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<ProviderCapability> = object : Parcelable.Creator<ProviderCapability> {
            override fun createFromParcel(parcel: Parcel): ProviderCapability = ProviderCapability(parcel)
            override fun newArray(size: Int): Array<ProviderCapability?> = arrayOfNulls(size)
        }
    }
}

@Serializable
data class RateLimit(
    val requestsPerMinute: Int = 60,
    val tokensPerMinute: Int = 100000,
    val concurrentRequests: Int = 5
) : Parcelable {

    constructor(parcel: Parcel) : this(
        requestsPerMinute = parcel.readInt(),
        tokensPerMinute = parcel.readInt(),
        concurrentRequests = parcel.readInt()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeInt(requestsPerMinute)
        parcel.writeInt(tokensPerMinute)
        parcel.writeInt(concurrentRequests)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<RateLimit> = object : Parcelable.Creator<RateLimit> {
            override fun createFromParcel(parcel: Parcel): RateLimit = RateLimit(parcel)
            override fun newArray(size: Int): Array<RateLimit?> = arrayOfNulls(size)
        }
    }
}

@Serializable
data class AIResponse(
    val message: ChatMessage,
    val actions: List<ActionReference> = emptyList(),
    val suggestions: List<String> = emptyList(),
    val error: String? = null
) : Parcelable {

    constructor(parcel: Parcel) : this(
        message = parcel.readParcelable(ChatMessage::class.java.classLoader) ?: ChatMessage(MessageRole.ASSISTANT, ""),
        actions = parcel.createTypedArrayList(ActionReference.CREATOR) ?: emptyList(),
        suggestions = parcel.createStringArrayList() ?: emptyList(),
        error = parcel.readString()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeParcelable(message, flags)
        parcel.writeTypedList(actions)
        parcel.writeStringList(suggestions)
        parcel.writeString(error)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<AIResponse> = object : Parcelable.Creator<AIResponse> {
            override fun createFromParcel(parcel: Parcel): AIResponse = AIResponse(parcel)
            override fun newArray(size: Int): Array<AIResponse?> = arrayOfNulls(size)
        }
    }
}
