package com.shizuku.aioperator.feature.shizukumanager

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.shizuku.aioperator.domain.model.ShizukuStatus
import com.shizuku.aioperator.domain.repository.PermissionStatus
import com.shizuku.aioperator.domain.repository.PermissionState
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.ui.theme.Theme
import com.shizuku.aioperator.ui.theme.colorScheme
import com.shizuku.aioperator.ui.theme.typography
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filedescription
import androidx.compose.runtime.collectAsStateWithLifecycle

@Composable
fun ShizukuManagerScreen(
    modifier: Modifier = Modifier,
    viewModel: ShizukuManagerViewModel
) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    val permission by viewModel.permission.collectAsStateWithLifecycle()
    val connectionLog by viewModel.connectionLog.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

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
                        Icon(Icons.Default.Security, contentDescription = null, tint = colors.primary)
                    }
                    androidx.compose.foundation.layout.Column {
                        Text(text = stringResource(com.shizuku.aioperator.R.string.shizuku_manager_title), fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurface)
                        Text(text = "Gestión de conexión Shizuku", fontSize = 12.sp, color = colors.onSurfaceVariant)
                    }
                }
            }
        }

        // Status Cards
        LazyColumn(
            modifier = Modifier.fillMaxSize().weight(1f).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
        ) {
            // Status Overview
            item {
                StatusOverviewCard(status = status, permission = permission)
            }

            // Actions
            item {
                ActionsCard(
                    viewModel = viewModel,
                    status = status,
                    permission = permission,
                    isLoading = isLoading
                )
            }

            // Connection Log
            item {
                ConnectionLogCard(logs = connectionLog, onClear = { viewModel.clearLog() })
            }
        }
    }
}

@Composable
fun StatusOverviewCard(
    status: Result<ShizukuStatus>,
    permission: Result<PermissionStatus>
) {
    val colors = colorScheme
    val currentStatus = status.getOrNull() ?: ShizukuStatus.DISCONNECTED
    val currentPermission = permission.getOrNull()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Estado de Shizuku", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(60.dp).background(getStatusColor(currentStatus, colors).copy(alpha = 0.2f)).clip(RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = getStatusIcon(currentStatus),
                        contentDescription = null,
                        tint = getStatusColor(currentStatus, colors),
                        modifier = Modifier.size(32.dp)
                    )
                }
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(text = getStatusText(currentStatus), fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = getStatusColor(currentStatus, colors))
                    Text(text = getStatusDescription(currentStatus), fontSize = 13.sp, color = colors.onSurfaceVariant)
                }
            }

            // Permission details
            currentPermission?.let { perm ->
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Permiso API_V23", fontSize = 14.sp, color = colors.onSurfaceVariant)
                        Text(
                            text = if (perm.isGranted) "Concedido" else "Denegado",
                            fontSize = 14.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                            color = if (perm.isGranted) colors.tertiary else colors.error
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Solicitado", fontSize = 13.sp, color = colors.onSurfaceVariant)
                        Text(text = if (perm.isRequested) "Sí" else "No", fontSize = 13.sp, color = colors.onSurface)
                    }
                    if (perm.shouldShowRationale) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Rationale disponible", fontSize = 13.sp, color = colors.warning)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActionsCard(
    viewModel: ShizukuManagerViewModel,
    status: Result<ShizukuStatus>,
    permission: Result<PermissionStatus>,
    isLoading: Boolean
) {
    val colors = colorScheme
    val currentStatus = status.getOrNull() ?: ShizukuStatus.DISCONNECTED
    val currentPermission = permission.getOrNull()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Acciones", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)

            androidx.compose.foundation.layout.LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(listOf(
                    ActionItem(
                        title = "Solicitar Permiso",
                        description = "Pedir permiso API_V23 a Shizuku",
                        icon = Icons.Default.CheckCircle,
                        enabled = !currentPermission?.isGranted == true && !isLoading,
                        onClick = { viewModel.requestPermission() }
                    ),
                    ActionItem(
                        title = "Conectar",
                        description = "Iniciar conexión con servicio Shizuku",
                        icon = Icons.Default.PlayArrow,
                        enabled = currentPermission?.isGranted == true && currentStatus != ShizukuStatus.CONNECTED && !isLoading,
                        onClick = { viewModel.connect() }
                    ),
                    ActionItem(
                        title = "Desconectar",
                        description = "Detener conexión Shizuku",
                        icon = Icons.Default.Stop,
                        enabled = currentStatus == ShizukuStatus.CONNECTED && !isLoading,
                        onClick = { viewModel.disconnect() }
                    ),
                    ActionItem(
                        title = "Abrir App Shizuku",
                        description = "Abrir la aplicación Shizuku Manager",
                        icon = Icons.Default.Info,
                        enabled = !isLoading,
                        onClick = { viewModel.openShizukuApp() }
                    ),
                    ActionItem(
                        title = "Comando de Prueba",
                        description = "Ejecutar 'shizuku --version'",
                        icon = Icons.Default.Description,
                        enabled = currentStatus == ShizukuStatus.CONNECTED && !isLoading,
                        onClick = { viewModel.executeTestCommand() }
                    )
                )) { action ->
                    item {
                        ActionRow(action = action)
                    }
                }
            }
        }
    }
}

@Composable
fun ActionRow(action: ActionItem) {
    val colors = colorScheme
    androidx.compose.material3.TextButton(
        onClick = action.onClick,
        enabled = action.enabled,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(if (action.enabled) colors.primaryContainer else colors.surfaceVariant).clip(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(action.icon, contentDescription = null, tint = if (action.enabled) colors.primary else colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
            androidx.compose.foundation.layout.Column {
                Text(text = action.title, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = if (action.enabled) colors.onSurface else colors.onSurfaceVariant)
                Text(text = action.description, fontSize = 11.sp, color = colors.onSurfaceVariant)
            }
        }
    }
}

data class ActionItem(
    val title: String,
    val description: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val enabled: Boolean,
    val onClick: () -> Unit
)

@Composable
fun ConnectionLogCard(logs: List<String>, onClear: () -> Unit) {
    val colors = colorScheme
    Card(
        modifier = Modifier.fillMaxWidth().height(300.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Registro de Conexión (${logs.size})", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
                if (logs.isNotEmpty()) {
                    TextButton(onClick = onClear) {
                        Text("Limpiar")
                    }
                }
            }
            if (logs.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Sin registros", fontSize = 14.sp, color = colors.onSurfaceVariant)
                }
            } else {
                androidx.compose.foundation.layout.LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    reverseLayout = true
                ) {
                    items(logs.reversed()) { log ->
                        item {
                            Text(
                                text = log,
                                fontSize = 11.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                                    .background(colors.surface.copy(alpha = 0.5f))
                                    .padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun getStatusColor(status: ShizukuStatus, colors: androidx.compose.material3.ColorScheme): Color {
    return when (status) {
        ShizukuStatus.CONNECTED -> colors.tertiary
        ShizukuStatus.CONNECTING -> colors.primary
        ShizukuStatus.PERMISSION_DENIED -> colors.error
        ShizukuStatus.SERVICE_NOT_FOUND -> colors.warning
        ShizukuStatus.ERROR -> colors.error
        else -> colors.onSurfaceVariant
    }
}

private fun getStatusIcon(status: ShizukuStatus): androidx.compose.ui.graphics.vector.ImageVector {
    return when (status) {
        ShizukuStatus.CONNECTED -> Icons.Default.CheckCircle
        ShizukuStatus.CONNECTING -> Icons.Default.Refresh
        ShizukuStatus.PERMISSION_DENIED -> Icons.Default.Error
        ShizukuStatus.SERVICE_NOT_FOUND -> Icons.Default.Warning
        ShizukuStatus.ERROR -> Icons.Default.Error
        else -> Icons.Default.Info
    }
}

private fun getStatusText(status: ShizukuStatus): String {
    return when (status) {
        ShizukuStatus.CONNECTED -> "Conectado"
        ShizukuStatus.CONNECTING -> "Conectando..."
        ShizukuStatus.DISCONNECTED -> "Desconectado"
        ShizukuStatus.PERMISSION_DENIED -> "Permiso Denegado"
        ShizukuStatus.SERVICE_NOT_FOUND -> "Servicio No Encontrado"
        ShizukuStatus.ERROR -> "Error"
    }
}

private fun getStatusDescription(status: ShizukuStatus): String {
    return when (status) {
        ShizukuStatus.CONNECTED -> "Shizuku está conectado y listo para usar"
        ShizukuStatus.CONNECTING -> "Intentando conectar con el servicio Shizuku"
        ShizukuStatus.DISCONNECTED -> "Shizuku no está conectado"
        ShizukuStatus.PERMISSION_DENIED -> "Se requiere conceder permiso API_V23"
        ShizukuStatus.SERVICE_NOT_FOUND -> "El servicio Shizuku no está en ejecución"
        ShizukuStatus.ERROR -> "Error en la conexión Shizuku"
    }
}
