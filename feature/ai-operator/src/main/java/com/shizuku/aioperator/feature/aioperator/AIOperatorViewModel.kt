package com.shizuku.aioperator.feature.aioperator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shizuku.aioperator.domain.model.ChatMessage
import com.shizuku.aioperator.domain.model.AIResponse
import com.shizuku.aioperator.domain.model.MessageRole
import com.shizuku.aioperator.domain.repository.AIRepository
import com.shizuku.aioperator.domain.repository.AIContext
import com.shizuku.aioperator.domain.repository.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers

class AIOperatorViewModel(
    private val aiRepository: AIRepository
) : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages = _messages.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing = _isProcessing.asStateFlow()

    private val _currentProvider = MutableStateFlow<String>("local")
    val currentProvider = _currentProvider.asStateFlow()

    init {
        // Add welcome message
        _messages.value = listOf(ChatMessage(
            role = MessageRole.ASSISTANT,
            content = "¡Hola! Soy tu asistente Shizuku AI Operator. Puedo ayudarte a administrar y analizar tu Motorola Moto G60S.\n\n" +
                "Ejemplos de lo que puedo hacer:\n" +
                "• Analizar las aplicaciones instaladas\n" +
                "• Mostrar aplicaciones del sistema\n" +
                "• Buscar aplicaciones deshabilitadas\n" +
                "• Analizar el almacenamiento\n" +
                "• Encontrar archivos grandes\n" +
                "• Consultar la memoria RAM\n" +
                "• Examinar los servicios disponibles\n" +
                "• Mostrar información del procesador\n" +
                "• Comprobar el estado de Shizuku\n" +
                "• Generar un diagnóstico completo\n\n" +
                "¿En qué te ayudo hoy?"
        ))
    }

    fun sendMessage(text: String) {
        if (text.trim().isEmpty()) return

        val userMessage = ChatMessage(
            role = MessageRole.USER,
            content = text.trim()
        )

        _messages.value = _messages.value + userMessage
        _isProcessing.value = true

        viewModelScope.launch(Dispatchers.IO) {
            val context = AIContext(
                language = "es"
            )

            val result = aiRepository.sendMessage(userMessage, context)

            result.onSuccess { response ->
                _messages.value = _messages.value + response.message
                if (response.actions.isNotEmpty()) {
                    // Actions will be handled by the UI
                }
            }.onError { error ->
                val errorMessage = ChatMessage(
                    role = MessageRole.ASSISTANT,
                    content = "Error: ${error.message ?: "Error desconocido"}"
                )
                _messages.value = _messages.value + errorMessage
            }

            _isProcessing.value = false
        }
    }

    fun clearHistory() {
        _messages.value = listOf(ChatMessage(
            role = MessageRole.ASSISTANT,
            content = "Historial limpiado. ¿En qué te ayudo?"
        ))
    }

    fun executeAction(actionId: String, parameters: Map<String, String>, confirmed: Boolean) {
        // This would delegate to CommandRepository
        // Implementation depends on navigation to CommandCenter
    }
}
