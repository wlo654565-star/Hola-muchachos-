package com.shizuku.aioperator.feature.aioperator

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shizuku.aioperator.domain.model.ChatMessage
import com.shizuku.aioperator.domain.model.MessageRole
import com.shizuku.aioperator.ui.theme.Theme
import com.shizuku.aioperator.ui.theme.colorScheme
import com.shizuku.aioperator.ui.theme.typography
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.collectAsStateWithLifecycle

@Composable
fun AIOperatorScreen(
    modifier: Modifier = Modifier,
    viewModel: AIOperatorViewModel
) {
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }

    val colors = colorScheme

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .background(colors.surfaceContainer)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).background(colors.primaryContainer).clip(RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.SmartToy, contentDescription = null, tint = colors.primary)
                    }
                    androidx.compose.foundation.layout.Column {
                        Text(text = stringResource(com.shizuku.aioperator.feature.aioperator.R.string.ai_operator_title), fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurface)
                        Text(text = stringResource(com.shizuku.aioperator.feature.aioperator.R.string.ai_operator_no_connection), fontSize = 12.sp, color = colors.onSurfaceVariant)
                    }
                }
                IconButton(onClick = { viewModel.clearHistory() }) {
                    Icon(Icons.Default.Delete, contentDescription = "Limpiar historial", tint = colors.onSurfaceVariant)
                }
            }
        }

        // Messages
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            reverseLayout = true,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
        ) {
            items(messages.reversed()) { message ->
                MessageBubble(message = message)
            }

            if (isProcessing) {
                item {
                    MessageBubble(
                        message = ChatMessage(
                            role = MessageRole.ASSISTANT,
                            content = "Pensando...",
                            isStreaming = true
                        )
                    )
                }
            }
        }

        // Input
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .background(colors.surfaceContainer)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(stringResource(com.shizuku.aioperator.feature.aioperator.R.string.ai_operator_hint), color = colors.onSurfaceVariant) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = androidx.compose.ui.text.input.KeyboardActions(
                        onDone = { sendMessage() }
                    ),
                    colors = TextFieldDefaults.textFieldColors(
                        containerColor = colors.surface,
                        focusedContainerColor = colors.surface,
                        cursorColor = colors.primary
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
                androidx.compose.material3.IconButton(
                    onClick = { sendMessage() },
                    enabled = inputText.isNotBlank() && !isProcessing,
                    colors = androidx.compose.material3.IconButtonDefaults.iconButtonColors(
                        containerColor = colors.primaryContainer
                    )
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Enviar", tint = colors.primary)
                }
            }
        }
    }

    fun sendMessage() {
        val text = inputText.trim()
        if (text.isNotBlank() && !isProcessing) {
            viewModel.sendMessage(text)
            inputText = ""
        }
    }
}

@Composable
fun MessageBubble(message: ChatMessage) {
    val colors = colorScheme
    val isUser = message.role == MessageRole.USER

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            Box(
                modifier = Modifier.size(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SmartToy,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Card(
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .padding(vertical = 4.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) colors.primaryContainer else colors.surfaceContainer
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = message.content,
                    fontSize = 14.sp,
                    color = if (isUser) colors.onPrimaryContainer else colors.onSurface,
                    style = if (message.isStreaming) typography.bodyMedium.copy(fontStyle = androidx.compose.ui.text.style.FontStyle.Italic) else null
                )

                if (message.metadata.actions.isNotEmpty()) {
                    androidx.compose.foundation.layout.LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        items(message.metadata.actions) { action ->
                            ActionChip(action = action)
                        }
                    }
                }

                if (message.metadata.suggestions.isNotEmpty()) {
                    androidx.compose.foundation.layout.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        items(message.metadata.suggestions) { suggestion ->
                            SuggestionChip(text = suggestion)
                        }
                    }
                }
            }
        }

        if (isUser) {
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier.size(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun ActionChip(action: com.shizuku.aioperator.domain.model.ActionReference) {
    val colors = colorScheme
    val riskColor = when (action.riskLevel) {
        com.shizuku.aioperator.domain.model.RiskLevel.LOW -> colors.tertiary
        com.shizuku.aioperator.domain.model.RiskLevel.MEDIUM -> colors.warning
        com.shizuku.aioperator.domain.model.RiskLevel.HIGH -> Color(0xFFFF5722)
        com.shizuku.aioperator.domain.model.RiskLevel.CRITICAL -> colors.error
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = riskColor.copy(alpha = 0.2f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.foundation.layout.Column {
                Text(text = action.description, fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
                if (action.parameters.isNotEmpty()) {
                    Text(text = action.parameters.entries.joinToString(", ") { "${it.key}=${it.value}" }, fontSize = 10.sp, color = colors.onSurfaceVariant)
                }
            }
            Box(
                modifier = Modifier
                    .padding(4.dp)
                    .background(riskColor)
                    .clip(RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(text = action.riskLevel.name, fontSize = 10.sp, color = Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
        }
    }
}

@Composable
fun SuggestionChip(text: String) {
    val colors = colorScheme
    androidx.compose.material3.FilterChip(
        selected = false,
        onClick = { /* Handle suggestion click */ },
        label = { Text(text, fontSize = 12.sp, color = colors.onSurface) },
        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
            containerColor = colors.surfaceContainer,
            selectedContainerColor = colors.primaryContainer
        )
    )
}
