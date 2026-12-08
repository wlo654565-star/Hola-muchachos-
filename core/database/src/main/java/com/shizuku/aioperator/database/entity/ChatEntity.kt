package com.shizuku.aioperator.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.shizuku.aioperator.database.converters.Converters
import com.shizuku.aioperator.domain.model.ChatMessage
import com.shizuku.aioperator.domain.model.MessageMetadata
import com.shizuku.aioperator.domain.model.MessageRole
import kotlinx.serialization.Serializable

@Entity(tableName = "chat_messages")
@Serializable
data class ChatEntity(
    @PrimaryKey
    val id: String,
    val role: MessageRole,
    val content: String,
    val timestamp: Long,
    @TypeConverters(Converters::class)
    val metadata: MessageMetadata,
    val isStreaming: Boolean = false,
    val sessionId: String = "default"
) {
    companion object {
        fun fromMessage(message: ChatMessage, sessionId: String = "default"): ChatEntity {
            return ChatEntity(
                id = message.id,
                role = message.role,
                content = message.content,
                timestamp = message.timestamp,
                metadata = message.metadata,
                isStreaming = message.isStreaming,
                sessionId = sessionId
            )
        }

        fun toMessage(entity: ChatEntity): ChatMessage {
            return ChatMessage(
                id = entity.id,
                role = entity.role,
                content = entity.content,
                timestamp = entity.timestamp,
                metadata = entity.metadata,
                isStreaming = entity.isStreaming
            )
        }
    }
}
