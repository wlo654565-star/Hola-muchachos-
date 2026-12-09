package com.shizuku.aioperator.feature.history

import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shizuku.aioperator.domain.model.ChatMessage
import com.shizuku.aioperator.domain.model.OperationExecution
import com.shizuku.aioperator.domain.model.Report
import com.shizuku.aioperator.domain.model.MessageRole
import com.shizuku.aioperator.domain.repository.ActionStatus
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.ui.theme.Theme
import com.shizuku.aioperator.ui.theme.colorScheme
import com.shizuku.aioperator.ui.theme.typography
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.runtime.collectAsStateWithLifecycle

@Composable
fun HistoryScreen(
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel
) {
    val chatHistory by viewModel.chatHistory.collectAsStateWithLifecycle()
    val operationHistory by viewModel.operationHistory.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()

    var showClearDialog by remember { mutableStateOf(false) }
    var clearType by remember { mutableStateOf<ClearType?>(null) }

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
                        Icon(Icons.Default.History, contentDescription = null, tint = colors.primary)
                    }
                    androidx.compose.foundation.layout.Column {
                        Text(text = stringResource(com.shizuku.aioperator.feature.history.R.string.history_title), fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurface)
                        Text(text = "Conversaciones, operaciones e informes", fontSize = 12.sp, color = colors.onSurfaceVariant)
                    }
                }
                androidx.compose.material3.TextButton(onClick = {
                    clearType = ClearType.ALL
                    showClearDialog = true
                }) {
                    Text("Limpiar Todo")
                }
            }
        }

        // Tabs
        Box(
            modifier = Modifier.fillMaxWidth().background(colors.surfaceContainer)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                TabButton(title = stringResource(com.shizuku.aioperator.feature.history.R.string.history_conversations), selected = true, onClick = {})
                TabButton(title = stringResource(com.shizuku.aioperator.feature.history.R.string.history_operations), selected = false, onClick = {})
                TabButton(title = stringResource(com.shizuku.aioperator.feature.history.R.string.history_reports), selected = false, onClick = {})
            }
        }

        // Content
        Box(
            modifier = Modifier.fillMaxSize().weight(1f).padding(16.dp)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                // Conversations
                item {
                    chatHistory.onSuccess { messages ->
                        if (messages.isNotEmpty()) {
                            ConversationsCard(messages = messages)
                        } else {
                            EmptyCard(message = "Sin conversaciones")
                        }
                    }
                }

                // Operations
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
                item {
                    operationHistory.onSuccess { executions ->
                        if (executions.isNotEmpty()) {
                            OperationsHistoryCard(executions = executions)
                        } else {
                            EmptyCard(message = "Sin operaciones")
                        }
                    }
                }

                // Reports
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
                item {
                    reports.onSuccess { reportList ->
                        if (reportList.isNotEmpty()) {
                            ReportsCard(reports = reportList)
                        } else {
                            EmptyCard(message = "Sin informes")
                        }
                    }
                }
            }
        }
    }

    // Clear Dialog
    if (showClearDialog) {
        clearType?.let { type ->
            AlertDialog(
                onDismissRequest = { showClearDialog = false; clearType = null },
                confirmButton = {
                    TextButton(onClick = {
                        when (type) {
                            ClearType.CHAT -> viewModel.clearChatHistory()
                            ClearType.OPERATIONS -> viewModel.clearOperationHistory()
                            ClearType.REPORTS -> viewModel.clearReports()
                            ClearType.ALL -> { viewModel.clearChatHistory(); viewModel.clearOperationHistory(); viewModel.clearReports() }
                        }
                        showClearDialog = false
                        clearType = null
                    }) {
                        Text("Confirmar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearDialog = false; clearType = null }) {
                        Text("Cancelar")
                    }
                },
                title = { Text("Limpiar Historial", fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
                text = { Text("¿Estás seguro de querer limpiar ${getClearTypeText(type)}? Esta acción no se puede deshacer.") }
            )
        }
    }
}

@Composable
fun TabButton(title: String, selected: Boolean, onClick: () -> Unit) {
    val colors = colorScheme
    androidx.compose.material3.TextButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(vertical = 12.dp)
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal,
            color = if (selected) colors.primary else colors.onSurfaceVariant
        )
    }
}

@Composable
fun ConversationsCard(messages: List<ChatMessage>) {
    val colors = colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Conversaciones (${messages.size})", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            androidx.compose.foundation.layout.LazyColumn(
                modifier = Modifier.fillMaxWidth().height(200.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(messages.take(10)) { message ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .background(colors.surface.copy(alpha = 0.5f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(24.dp).background(if (message.role == MessageRole.USER) colors.primaryContainer else colors.secondaryContainer).clip(RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = if (message.role == MessageRole.USER) "U" else "A", fontSize = 10.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = if (message.role == MessageRole.USER) colors.primary else colors.secondary)
                                }
                                androidx.compose.foundation.layout.Column {
                                    Text(text = message.content.take(60), fontSize = 13.sp, color = colors.onSurface)
                                    Text(text = formatTime(message.timestamp), fontSize = 10.sp, color = colors.onSurfaceVariant)
                                }
                            }
                        }
                }
            }
        }
    }
}

@Composable
fun OperationsHistoryCard(executions: List<OperationExecution>) {
    val colors = colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Operaciones (${executions.size})", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            androidx.compose.foundation.layout.LazyColumn(
                modifier = Modifier.fillMaxWidth().height(200.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(executions.take(10)) { execution ->
                        ExecutionHistoryRow(execution = execution)
                }
            }
        }
    }
}

@Composable
fun ExecutionHistoryRow(execution: OperationExecution) {
    val colors = colorScheme
    val statusColor = when (execution.status) {
        ActionStatus.SUCCESS -> colors.tertiary
        ActionStatus.FAILED -> colors.error
        else -> colors.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .background(colors.surface.copy(alpha = 0.5f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        androidx.compose.foundation.layout.Column {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = execution.operationName, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
                Box(
                    modifier = Modifier
                        .padding(4.dp)
                        .background(statusColor)
                        .clip(RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(text = execution.status.name, fontSize = 10.sp, color = Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                }
            }
            Text(text = "${execution.formattedDate} • ${execution.formattedDuration}", fontSize = 10.sp, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
fun ReportsCard(reports: List<Report>) {
    val colors = colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Informes (${reports.size})", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            androidx.compose.foundation.layout.LazyColumn(
                modifier = Modifier.fillMaxWidth().height(200.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(reports.take(10)) { report ->
                        ReportRow(report = report)
                }
            }
        }
    }
}

@Composable
fun ReportRow(report: Report) {
    val colors = colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .background(colors.surface.copy(alpha = 0.5f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        androidx.compose.foundation.layout.Column {
            Text(text = report.title, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            Text(text = report.summary, fontSize = 11.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.TextOverflow.Ellipsis)
            Text(text = formatTime(report.generatedAt), fontSize = 10.sp, color = colors.onSurfaceVariant)
        }
        androidx.compose.material3.TextButton(onClick = { /* View report */ }) {
            Text("Ver")
        }
    }
}

@Composable
fun EmptyCard(message: String) {
    val colors = colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = message, fontSize = 14.sp, color = colors.onSurfaceVariant)
        }
    }
}

enum class ClearType {
    CHAT, OPERATIONS, REPORTS, ALL
}

private fun getClearTypeText(type: ClearType): String {
    return when (type) {
        ClearType.CHAT -> "las conversaciones"
        ClearType.OPERATIONS -> "el historial de operaciones"
        ClearType.REPORTS -> "los informes"
        ClearType.ALL -> "todo el historial"
    }
}

private fun formatTime(timestamp: Long): String {
    return android.text.format.DateFormat.format("dd/MM/yyyy HH:mm", timestamp).toString()
}
