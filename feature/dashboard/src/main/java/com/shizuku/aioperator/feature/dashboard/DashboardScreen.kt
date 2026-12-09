package com.shizuku.aioperator.feature.dashboard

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.shizuku.aioperator.domain.model.ShizukuStatus
import com.shizuku.aioperator.domain.model.SystemInfo
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.ui.theme.Theme
import com.shizuku.aioperator.ui.theme.colorScheme
import com.shizuku.aioperator.ui.theme.typography
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.runtime.collectAsStateWithLifecycle

@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel
) {
    val systemInfo by viewModel.systemInfo.collectAsStateWithLifecycle()
    val shizukuStatus by viewModel.shizukuStatus.collectAsStateWithLifecycle()
    val appCounts by viewModel.appCounts.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    val colors = colorScheme

    androidx.compose.foundation.layout.Box(
        modifier = modifier.fillMaxSize()
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(com.shizuku.aioperator.feature.dashboard.R.string.dashboard_title),
                    fontSize = 24.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = colors.onBackground
                )
                IconButton(onClick = { viewModel.loadData(true) }) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(com.shizuku.aioperator.feature.dashboard.R.string.refresh),
                        tint = colors.primary
                    )
                }
            }

            // Shizuku Status Card
            StatusCard(
                title = stringResource(com.shizuku.aioperator.feature.dashboard.R.string.dashboard_shizuku_status),
                status = shizukuStatus,
                icon = { Icon(Icons.Default.Security, contentDescription = null, tint = colors.primary) },
                onActionClick = { /* Navigate to Shizuku Manager */ }
            )

            // System Status Grid
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                // Quick Stats Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            title = stringResource(com.shizuku.aioperator.feature.dashboard.R.string.dashboard_ram_available),
                            value = systemInfo.getOrNull()?.formattedAvailableRam ?: "--",
                            subtitle = "${systemInfo.getOrNull()?.ramUsagePercent?.let { String.format("%.1f%% usado", it) } ?: "--"}",
                            icon = { Icon(Icons.Default.Memory, contentDescription = null, tint = colors.secondary) },
                            color = colors.secondaryContainer
                        )
                        StatCard(
                            title = stringResource(com.shizuku.aioperator.feature.dashboard.R.string.dashboard_storage),
                            value = systemInfo.getOrNull()?.formattedFreeStorage ?: "--",
                            subtitle = "${systemInfo.getOrNull()?.storageUsagePercent?.let { String.format("%.1f%% usado", it) } ?: "--"} libre",
                            icon = { Icon(Icons.Default.Storage, contentDescription = null, tint = colors.tertiary) },
                            color = colors.tertiaryContainer
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            title = stringResource(com.shizuku.aioperator.feature.dashboard.R.string.dashboard_battery),
                            value = "${systemInfo.getOrNull()?.batteryLevel ?: 0}%",
                            subtitle = systemInfo.getOrNull()?.batteryStatus?.name ?: "--",
                            icon = { Icon(Icons.Default.BatteryFull, contentDescription = null, tint = colors.primary) },
                            color = colors.primaryContainer
                        )
                        StatCard(
                            title = "Apps",
                            value = "${appCounts.total}",
                            subtitle = "Sistema: ${appCounts.system} | Usuario: ${appCounts.user}",
                            icon = { Icon(Icons.Default.Apps, contentDescription = null, tint = colors.secondary) },
                            color = colors.secondaryContainer
                        )
                    }
                }

                // Device Info Card
                item {
                    DeviceInfoCard(systemInfo = systemInfo.getOrNull())
                }

                // Quick Actions
                item {
                    QuickActionsCard()
                }
            }
        }
    }
}

@Composable
fun StatusCard(
    title: String,
    status: Result<ShizukuStatus>,
    icon: @Composable () -> Unit,
    onActionClick: () -> Unit
) {
    val colors = colorScheme
    val currentStatus = status.getOrNull() ?: ShizukuStatus.DISCONNECTED

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = colors.surfaceContainer
        )
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(text = title, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(8.dp)
                            .background(getStatusColor(currentStatus, colors))
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = getStatusText(currentStatus),
                        fontSize = 14.sp,
                        color = getStatusColor(currentStatus, colors)
                    )
                }
            }
            androidx.compose.material3.TextButton(onClick = onActionClick) {
                Text(text = "Gestionar", color = colors.primary)
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    color: Color
) {
    val colors = colorScheme
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .height(100.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.3f))
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(40.dp).background(color).clip(RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    icon()
                }
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(text = value, fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurface)
                    Text(text = subtitle, fontSize = 12.sp, color = colors.onSurfaceVariant)
                }
            }
            Text(text = title, fontSize = 12.sp, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
fun DeviceInfoCard(systemInfo: SystemInfo?) {
    val colors = colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Información del Dispositivo", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            androidx.compose.foundation.layout.Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoRow("Modelo", "${systemInfo?.deviceBrand ?: "--"} ${systemInfo?.deviceModel ?: "--"}")
                InfoRow("Android", "${systemInfo?.androidVersion ?: "--"} (API ${systemInfo?.androidSdkVersion ?: 0})")
                InfoRow("Kernel", systemInfo?.kernelVersion ?: "--")
                InfoRow("CPU", "${systemInfo?.cpuArchitecture ?: "--"} • ${systemInfo?.cpuCores ?: 0} núcleos")
                InfoRow("Uptime", formatUptime(systemInfo?.uptimeMillis ?: 0))
                InfoRow("Shizuku", getStatusText(systemInfo?.shizukuStatus ?: ShizukuStatus.DISCONNECTED))
            }
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    val colors = colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 14.sp, color = colors.onSurfaceVariant)
        Text(text = value, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
    }
}

@Composable
fun QuickActionsCard() {
    val colors = colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Accesos Rápidos", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            androidx.compose.foundation.layout.LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(listOf(
                    QuickAction("Apps", Icons.Default.Apps, "Analizar aplicaciones"),
                    QuickAction("RAM", Icons.Default.Memory, "Ver memoria"),
                    QuickAction("Almacenamiento", Icons.Default.Storage, "Analizar almacenamiento"),
                    QuickAction("Batería", Icons.Default.BatteryFull, "Estado batería"),
                    QuickAction("Shizuku", Icons.Default.Security, "Gestionar Shizuku"),
                    QuickAction("Diagnóstico", Icons.Default.BugReport, "Diagnóstico completo")
                )) { action ->
                    QuickActionButton(action)
                }
            }
        }
    }
}

@Composable
fun QuickActionButton(action: QuickAction) {
    val colors = colorScheme
    androidx.compose.material3.OutlinedButton(
        onClick = { /* Navigate to feature */ },
        modifier = Modifier.width(100.dp),
        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
            containerColor = colors.surface,
            contentColor = colors.onSurface
        )
    ) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(colors.primaryContainer).clip(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = action.icon, contentDescription = null, tint = colors.primary)
            }
            Text(text = action.title, fontSize = 11.sp, maxLines = 1, overflow = androidx.compose.ui.text.TextOverflow.Ellipsis, color = colors.onSurface)
        }
    }
}

data class QuickAction(
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val description: String
)

private fun getStatusColor(status: ShizukuStatus, colors: androidx.compose.material3.ColorScheme): Color {
    return when (status) {
        ShizukuStatus.CONNECTED -> colors.tertiary // Green-ish
        ShizukuStatus.CONNECTING -> colors.primary
        ShizukuStatus.PERMISSION_DENIED -> colors.error
        ShizukuStatus.SERVICE_NOT_FOUND -> colors.warning
        ShizukuStatus.ERROR -> colors.error
        else -> colors.onSurfaceVariant
    }
}

private fun getStatusText(status: ShizukuStatus): String {
    return when (status) {
        ShizukuStatus.CONNECTED -> "Conectado"
        ShizukuStatus.CONNECTING -> "Conectando..."
        ShizukuStatus.DISCONNECTED -> "Desconectado"
        ShizukuStatus.PERMISSION_DENIED -> "Permiso denegado"
        ShizukuStatus.SERVICE_NOT_FOUND -> "Servicio no encontrado"
        ShizukuStatus.ERROR -> "Error"
    }
}

private fun formatUptime(millis: Long): String {
    val days = millis / (1000 * 60 * 60 * 24)
    val hours = (millis % (1000 * 60 * 60 * 24)) / (1000 * 60 * 60)
    val minutes = (millis % (1000 * 60 * 60)) / (1000 * 60)
    return if (days > 0) "${days}d ${hours}h ${minutes}m" else "${hours}h ${minutes}m"
}
