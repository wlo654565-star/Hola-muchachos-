package com.shizuku.aioperator.feature.systemmonitor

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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shizuku.aioperator.domain.model.SystemInfo
import com.shizuku.aioperator.domain.repository.BatteryInfo
import com.shizuku.aioperator.domain.repository.CpuInfo
import com.shizuku.aioperator.domain.repository.RamInfo
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.domain.repository.SensorInfo
import com.shizuku.aioperator.ui.theme.Theme
import com.shizuku.aioperator.ui.theme.colorScheme
import com.shizuku.aioperator.ui.theme.typography
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.collectAsStateWithLifecycle

@Composable
fun SystemMonitorScreen(
    modifier: Modifier = Modifier,
    viewModel: SystemMonitorViewModel
) {
    val systemInfo by viewModel.systemInfo.collectAsStateWithLifecycle()
    val ramInfo by viewModel.ramInfo.collectAsStateWithLifecycle()
    val cpuInfo by viewModel.cpuInfo.collectAsStateWithLifecycle()
    val batteryInfo by viewModel.batteryInfo.collectAsStateWithLifecycle()
    val sensors by viewModel.sensors.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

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
                Text(text = stringResource(com.shizuku.aioperator.feature.systemmonitor.R.string.system_monitor_title), fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurface)
                IconButton(onClick = { viewModel.refreshAll() }, enabled = !isRefreshing) {
                    Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = colors.primary)
                }
            }
        }

        // Content
        LazyColumn(
            modifier = Modifier.fillMaxSize().weight(1f).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
        ) {
            // RAM Card
            item {
                ramInfo.onSuccess { ram ->
                    StatCard(
                        title = stringResource(com.shizuku.aioperator.feature.systemmonitor.R.string.system_monitor_ram_total),
                        value = ram.formattedTotalRam,
                        subtitle = "Disponible: ${ram.formattedAvailableRam} (${String.format("%.1f", ram.usagePercent)}% usado)",
                        icon = { Icon(Icons.Default.Memory, contentDescription = null, tint = colors.secondary) },
                        color = colors.secondaryContainer,
                        progress = ram.usagePercent / 100f
                    )
                }
            }

            // CPU Card
            item {
                cpuInfo.onSuccess { cpu ->
                    StatCard(
                        title = stringResource(com.shizuku.aioperator.feature.systemmonitor.R.string.system_monitor_cpu_info),
                        value = "${cpu.cores} núcleos • ${cpu.governor}",
                        subtitle = "Freq: ${cpu.formattedMaxFreq} max • Uso: ${String.format("%.1f", cpu.cpuUsagePercent)}% • Temp: ${String.format("%.1f", cpu.temperature)}°C",
                        icon = { Icon(Icons.Default.DeveloperBoard, contentDescription = null, tint = colors.tertiary) },
                        color = colors.tertiaryContainer,
                        progress = cpu.cpuUsagePercent / 100f
                    )
                }
            }

            // Battery Card
            item {
                batteryInfo.onSuccess { battery ->
                    StatCard(
                        title = stringResource(com.shizuku.aioperator.feature.systemmonitor.R.string.system_monitor_battery_level),
                        value = "${battery.level}%",
                        subtitle = "${battery.status.name} • ${battery.health.name} • ${battery.formattedTemperature} • ${battery.formattedVoltage}",
                        icon = { Icon(Icons.Default.BatteryFull, contentDescription = null, tint = colors.primary) },
                        color = colors.primaryContainer,
                        progress = battery.level / 100f
                    )
                }
            }

            // Storage Card
            item {
                systemInfo.onSuccess { info ->
                    StatCard(
                        title = stringResource(com.shizuku.aioperator.feature.systemmonitor.R.string.system_monitor_storage_total),
                        value = info.formattedTotalStorage,
                        subtitle = "Libre: ${info.formattedFreeStorage} (${String.format("%.1f", info.storageUsagePercent)}% usado)",
                        icon = { Icon(Icons.Default.Storage, contentDescription = null, tint = colors.secondary) },
                        color = colors.secondaryContainer,
                        progress = info.storageUsagePercent / 100f
                    )
                }
            }

            // Device Info
            item {
                systemInfo.onSuccess { info ->
                    InfoCard(
                        title = stringResource(com.shizuku.aioperator.feature.systemmonitor.R.string.system_monitor_device_info),
                        icon = { Icon(Icons.Default.Info, contentDescription = null, tint = colors.primary) },
                        items = listOf(
                            "Modelo" to "${info.deviceBrand} ${info.deviceModel}",
                            "Android" to "${info.androidVersion} (API ${info.androidSdkVersion})",
                            "Kernel" to info.kernelVersion,
                            "CPU" to "${info.cpuArchitecture} • ${info.cpuCores} núcleos",
                            "Gobernador" to info.cpuGovernor,
                            "Uptime" to formatUptime(info.uptimeMillis),
                            "Zona horaria" to info.timezone,
                            "Idioma" to info.locale
                        )
                    )
                }
            }

            // Sensors
            item {
                sensors.onSuccess { sensorList ->
                    if (sensorList.isNotEmpty()) {
                        SensorCard(sensors = sensorList)
                    }
                }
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
    color: Color,
    progress: Float = 0f
) {
    val colors = colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.3f))
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(48.dp).background(color).clip(RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    icon()
                }
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(text = value, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurface)
                    Text(text = subtitle, fontSize = 12.sp, color = colors.onSurfaceVariant)
                }
            }
            Text(text = title, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            if (progress > 0) {
                androidx.compose.material3.LinearProgressIndicator(
                    progress = progress.coerceIn(0f, 1f),
                    color = colors.onSurface.copy(alpha = 0.8f),
                    trackColor = colors.onSurface.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth().height(4.dp)
                )
            }
        }
    }
}

@Composable
fun InfoCard(
    title: String,
    icon: @Composable () -> Unit,
    items: List<Pair<String, String>>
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(40.dp).background(colors.primaryContainer).clip(RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    icon()
                }
                Text(text = title, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            }
            androidx.compose.foundation.layout.LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(items) { (label, value) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .background(colors.surface.copy(alpha = 0.5f))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = label, fontSize = 14.sp, color = colors.onSurfaceVariant)
                            Text(text = value, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface, maxLines = 2, overflow = androidx.compose.ui.text.TextOverflow.Ellipsis)
                        }
                }
            }
        }
    }
}

@Composable
fun SensorCard(sensors: List<SensorInfo>) {
    val colors = colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(40.dp).background(colors.secondaryContainer).clip(RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Sensors, contentDescription = null, tint = colors.secondary)
                }
                Text(text = "Sensores (${sensors.size})", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            }
            androidx.compose.foundation.layout.LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(sensors.take(20)) { sensor ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .background(colors.surface.copy(alpha = 0.5f))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            androidx.compose.foundation.layout.Column {
                                Text(text = sensor.name, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
                                Text(text = "Tipo: ${sensor.typeName} • Vendor: ${sensor.vendor}", fontSize = 11.sp, color = colors.onSurfaceVariant)
                            }
                            if (sensor.currentValue != 0f) {
                                Text(text = String.format("%.2f", sensor.currentValue), fontSize = 12.sp, color = colors.primary, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                            }
                        }
                }
            }
        }
    }
}

private fun formatUptime(millis: Long): String {
    val days = millis / (1000 * 60 * 60 * 24)
    val hours = (millis % (1000 * 60 * 60 * 24)) / (1000 * 60 * 60)
    val minutes = (millis % (1000 * 60 * 60)) / (1000 * 60)
    return if (days > 0) "${days}d ${hours}h ${minutes}m" else "${hours}h ${minutes}m"
}
