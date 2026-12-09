package com.shizuku.aioperator.feature.commandcenter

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shizuku.aioperator.domain.model.OperationDefinition
import com.shizuku.aioperator.domain.model.OperationExecution
import com.shizuku.aioperator.domain.model.RiskLevel
import com.shizuku.aioperator.domain.repository.ActionStatus
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.ui.theme.Theme
import com.shizuku.aioperator.ui.theme.colorScheme
import com.shizuku.aioperator.ui.theme.typography
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Description
import androidx.compose.runtime.collectAsStateWithLifecycle

@Composable
fun CommandCenterScreen(
    modifier: Modifier = Modifier,
    viewModel: CommandCenterViewModel
) {
    val operationsResult by viewModel.operations.collectAsStateWithLifecycle()
    val historyResult by viewModel.history.collectAsStateWithLifecycle()
    val isExecuting by viewModel.isExecuting.collectAsStateWithLifecycle()
    val selectedOperation by viewModel.selectedOperation.collectAsStateWithLifecycle()

    var showExecuteDialog by remember { mutableStateOf(false) }
    var pendingParameters by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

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
                        Icon(Icons.Default.Terminal, contentDescription = null, tint = colors.primary)
                    }
                    androidx.compose.foundation.layout.Column {
                        Text(text = stringResource(com.shizuku.aioperator.feature.commandcenter.R.string.command_center_title), fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurface)
                        Text(text = "Lista blanca de operaciones autorizadas", fontSize = 12.sp, color = colors.onSurfaceVariant)
                    }
                }
                IconButton(onClick = { viewModel.loadOperations(); viewModel.loadHistory() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = colors.primary)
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
                TabButton(title = "Operaciones", selected = true, onClick = { /* Already selected */ })
                TabButton(title = "Historial", selected = false, onClick = { /* Switch to history */ })
            }
        }

        // Content
        Box(
            modifier = Modifier.fillMaxSize().weight(1f).padding(16.dp)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                // Operations
                item {
                    operationsResult.onSuccess { ops ->
                        if (ops.isNotEmpty()) {
                            OperationsCard(operations = ops, onExecute = { op, params ->
                                pendingParameters = params
                                showExecuteDialog = true
                            })
                        }
                    }.onError { error ->
                        ErrorCard(error = error)
                    }
                }

                // History
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
                item {
                    historyResult.onSuccess { executions ->
                        if (executions.isNotEmpty()) {
                            HistoryCard(executions = executions, onRetry = { id -> viewModel.retryExecution(id) })
                        } else {
                            EmptyCard(message = "Sin historial de ejecuciones")
                        }
                    }.onError { error ->
                        ErrorCard(error = error)
                    }
                }
            }
        }
    }

    // Execute Dialog
    if (showExecuteDialog) {
        selectedOperation?.let { operation ->
            AlertDialog(
                onDismissRequest = { showExecuteDialog = false },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.executeOperation(operation.id, pendingParameters, true)
                        showExecuteDialog = false
                    }) {
                        Text("Ejecutar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showExecuteDialog = false }) {
                        Text("Cancelar")
                    }
                },
                title = { Text("Ejecutar: ${operation.name}", fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(operation.description, fontSize = 14.sp)
                        Text("Nivel de riesgo: ${operation.riskLevel.name}", fontSize = 12.sp, color = getRiskColor(operation.riskLevel))
                        operation.parameters.forEach { param ->
                            ParameterInput(param = param, parameters = pendingParameters)
                        }
                    }
                }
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
fun OperationsCard(
    operations: List<OperationDefinition>,
    onExecute: (OperationDefinition, Map<String, String>) -> Unit
) {
    val colors = colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Operaciones Disponibles (${operations.size})", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            androidx.compose.foundation.layout.LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(operations) { operation ->
                        OperationRow(operation = operation, onExecute = onExecute)
                }
            }
        }
    }
}

@Composable
fun OperationRow(
    operation: OperationDefinition,
    onExecute: (OperationDefinition, Map<String, String>) -> Unit
) {
    val colors = colorScheme
    val riskColor = getRiskColor(operation.riskLevel)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = riskColor.copy(alpha = 0.1f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.foundation.layout.Column {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = operation.name, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
                    Box(
                        modifier = Modifier
                            .padding(4.dp)
                            .background(riskColor)
                            .clip(RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(text = operation.riskLevel.name, fontSize = 10.sp, color = Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    }
                }
                Text(text = operation.description, fontSize = 12.sp, color = colors.onSurfaceVariant)
                if (operation.parameters.isNotEmpty()) {
                    Text(text = "Parámetros: ${operation.parameters.map { it.name }.joinToString(", ")}", fontSize = 11.sp, color = colors.onSurfaceVariant)
                }
            }
            androidx.compose.material3.TextButton(
                onClick = { onExecute(operation, getDefaultParameters(operation)) },
                colors = androidx.compose.material3.ButtonDefaults.textButtonColors(contentColor = colors.primary)
            ) {
                Text("Ejecutar")
            }
        }
    }
}

@Composable
fun ParameterInput(
    param: com.shizuku.aioperator.domain.repository.OperationParameter,
    parameters: Map<String, String>
) {
    val colors = colorScheme
    var value by remember { mutableStateOf(parameters[param.name] ?: param.defaultValue ?: "") }

    androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = "${param.name} (${param.type.name})${if (param.isRequired) " *" else ""}", fontSize = 12.sp, color = colors.onSurfaceVariant)
        TextField(
            value = value,
            onValueChange = { newValue -> value = newValue },
            placeholder = { Text(param.defaultValue ?: "", color = colors.onSurfaceVariant) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            colors = TextFieldDefaults.textFieldColors(
                containerColor = colors.surface,
                focusedContainerColor = colors.surface
            ),
            shape = RoundedCornerShape(8.dp)
        )
        if (param.validation?.allowedValues?.isNotEmpty() == true) {
            Text(text = "Valores: ${param.validation?.allowedValues?.joinToString(", ")}", fontSize = 10.sp, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
fun HistoryCard(
    executions: List<OperationExecution>,
    onRetry: (String) -> Unit
) {
    val colors = colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Historial de Ejecuciones (${executions.size})", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            androidx.compose.foundation.layout.LazyColumn(
                modifier = Modifier.fillMaxWidth().height(300.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(executions.take(20)) { execution ->
                        ExecutionRow(execution = execution, onRetry = onRetry)
                }
            }
        }
    }
}

@Composable
fun ExecutionRow(
    execution: OperationExecution,
    onRetry: (String) -> Unit
) {
    val colors = colorScheme
    val statusColor = when (execution.status) {
        ActionStatus.SUCCESS -> colors.tertiary
        ActionStatus.FAILED -> colors.error
        ActionStatus.EXECUTING -> colors.primary
        ActionStatus.CANCELLED -> colors.warning
        else -> colors.onSurfaceVariant
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.1f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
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
                Text(text = execution.formattedDate, fontSize = 11.sp, color = colors.onSurfaceVariant)
                Text(text = "Duración: ${execution.formattedDuration} • Riesgo: ${execution.riskLevel.name}", fontSize = 10.sp, color = colors.onSurfaceVariant)
            }
            if (execution.status == ActionStatus.FAILED) {
                androidx.compose.material3.TextButton(
                    onClick = { onRetry(execution.executionId) }
                ) {
                    Text("Reintentar")
                }
            }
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

@Composable
fun ErrorCard(error: Throwable) {
    val colors = colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.errorContainer)
    ) {
        Text(
            text = "Error: ${error.message}",
            modifier = Modifier.padding(16.dp),
            fontSize = 14.sp,
            color = colors.onErrorContainer
        )
    }
}

private fun getDefaultParameters(operation: OperationDefinition): Map<String, String> {
    return operation.parameters.associate { it.name to (it.defaultValue ?: "") }
}

private fun getRiskColor(riskLevel: RiskLevel): Color {
    return when (riskLevel) {
        RiskLevel.LOW -> androidx.compose.material3.ColorScheme.tertiary
        RiskLevel.MEDIUM -> androidx.compose.material3.ColorScheme.warning
        RiskLevel.HIGH -> Color(0xFFFF5722)
        RiskLevel.CRITICAL -> androidx.compose.material3.ColorScheme.error
    }
}
