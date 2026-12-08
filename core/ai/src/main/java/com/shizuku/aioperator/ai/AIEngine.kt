package com.shizuku.aioperator.ai

import com.shizuku.aioperator.domain.model.ChatMessage
import com.shizuku.aioperator.domain.model.AIResponse
import com.shizuku.aioperator.domain.model.AIProvider
import com.shizuku.aioperator.domain.repository.AIContext
import com.shizuku.aioperator.domain.repository.Result
import kotlinx.coroutines.flow.Flow

interface AIEngine {
    suspend fun processMessage(message: ChatMessage, context: AIContext): Result<AIResponse>
    suspend fun streamMessage(message: ChatMessage, context: AIContext, onChunk: (String) -> Unit): Result<AIResponse>
    fun getProvider(): AIProvider
    fun getCapabilities(): List<String>
}
