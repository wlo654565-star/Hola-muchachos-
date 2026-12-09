package com.shizuku.aioperator.feature.systeminspector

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
import com.shizuku.aioperator.domain.repository.ProcessInfo
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.domain.repository.ServiceInfo
import com.shizuku.aioperator.ui.theme.Theme
import com.shizuku.aioperator.ui.theme.colorScheme
import com.shizuku.aioperator.ui.theme.typography
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.collectAsStateWithLifecycle

@Composable
fun SystemInspectorScreen(
    modifier: Modifier = Modifier,
    viewModel: SystemInspectorViewModel
) {
    val properties by viewModel.systemProperties.collectAsStateWithLifecycle()
    val processes by viewModel.runningProcesses.collectAsStateWithLifecycle()
    val services by viewModel.systemServices.collectAsStateWithLifecycle()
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
                        Icon(Icons.Default.BugReport, contentDescription = null, tint = colors.primary)
                    }
                    androidx.compose.foundation.layout.Column {
                        Text(text = stringResource(com.shizuku.aioperator.feature.systeminspector.R.string.system_inspector_title), fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurface)
                        Text(text = "Inspector del sistema y propiedades", fontSize = 12.sp, color = colors.onSurfaceVariant)
                    }
                }
                IconButton(onClick = { viewModel.loadAll() }, enabled = !isLoading) {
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
            // Properties
            item {
                properties.onSuccess { props ->
                    if (props.isNotEmpty()) {
                        PropertiesCard(properties = props)
                    }
                }.onError { error ->
                    ErrorCard(error = error)
                }
            }

            // Processes
            item {
                processes.onSuccess { processList ->
                    if (processList.isNotEmpty()) {
                        ProcessesCard(processes = processList)
                    }
                }.onError { error ->
                    ErrorCard(error = error)
                }
            }

            // Services
            item {
                services.onSuccess { serviceList ->
                    if (serviceList.isNotEmpty()) {
                        ServicesCard(services = serviceList)
                    }
                }.onError { error ->
                    ErrorCard(error = error)
                }
            }

            // Limitations
            item {
                LimitationsCard()
            }
        }
    }
}

@Composable
fun PropertiesCard(properties: Map<String, String>) {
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = stringResource(com.shizuku.aioperator.feature.systeminspector.R.string.system_inspector_properties), fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
                Text(text = "${properties.size} propiedades", fontSize = 12.sp, color = colors.onSurfaceVariant)
            }
            androidx.compose.foundation.layout.LazyColumn(
                modifier = Modifier.fillMaxWidth().height(300.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(properties.toList().sortedBy { it.first }.take(50)) { (key, value) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .background(colors.surface.copy(alpha = 0.3f))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = key, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface, maxLines = 1, overflow = androidx.compose.ui.text.TextOverflow.Ellipsis)
                            Text(text = value, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.TextOverflow.Ellipsis)
                        }
                }
            }
        }
    }
}

@Composable
fun ProcessesCard(processes: List<ProcessInfo>) {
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = stringResource(com.shizuku.aioperator.feature.systeminspector.R.string.system_inspector_processes), fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
                Text(text = "${processes.size} procesos", fontSize = 12.sp, color = colors.onSurfaceVariant)
            }
            androidx.compose.foundation.layout.LazyColumn(
                modifier = Modifier.fillMaxWidth().height(300.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(processes.take(30)) { process ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .background(colors.surface.copy(alpha = 0.3f))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            androidx.compose.foundation.layout.Column {
                                Text(text = process.name, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Text(text = "PID: ${process.pid}", fontSize = 11.sp, color = colors.onSurfaceVariant)
                                    Text(text = "UID: ${process.uid}", fontSize = 11.sp, color = colors.onSurfaceVariant)
                                    Text(text = "CPU: ${String.format("%.1f", process.cpuUsage)}%", fontSize = 11.sp, color = colors.onSurfaceVariant)
                                    Text(text = "RAM: ${process.formattedMemory}", fontSize = 11.sp, color = colors.onSurfaceVariant)
                                }
                            }
                        }
                }
            }
        }
    }
}

@Composable
fun ServicesCard(services: List<ServiceInfo>) {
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = stringResource(com.shizuku.aioperator.feature.systeminspector.R.string.system_inspector_services), fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
                Text(text = "${services.size} servicios", fontSize = 12.sp, color = colors.onSurfaceVariant)
            }
            androidx.compose.foundation.layout.LazyColumn(
                modifier = Modifier.fillMaxWidth().height(300.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(services.take(30)) { service ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .background(colors.surface.copy(alpha = 0.3f))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            androidx.compose.foundation.layout.Column {
                                Text(text = service.name, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
                                Text(text = service.fullName, fontSize = 11.sp, color = colors.onSurfaceVariant)
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (service.isRunning) {
                                    androidx.compose.material3.AssistChip(
                                        onClick = { /* No action */ },
                                        label = { Text("En ejecución", fontSize = 10.sp, color = colors.tertiary) },
                                        colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(containerColor = colors.tertiaryContainer),
                                        modifier = Modifier.height(20.dp)
                                    )
                                }
                                if (service.isForeground) {
                                    androidx.compose.material3.AssistChip(
                                        onClick = { /* No action */ },
                                        label = { Text("Foreground", fontSize = 10.sp, color = colors.primary) },
                                        colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(containerColor = colors.primaryContainer),
                                        modifier = Modifier.height(20.dp)
                                    )
                                }
                            }
                        }
                }
            }
        }
    }
}

@Composable
fun LimitationsCard() {
    val colors = colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = stringResource(com.shizuku.aioperator.feature.systeminspector.R.string.system_inspector_limitations), fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LimitationItem(
                    title = "Acceso a archivos del sistema",
                    description = "Limitado por Scoped Storage (Android 10+). Requiere MANAGE_EXTERNAL_STORAGE para acceso total."
                )
                LimitationItem(
                    title = "Comandos ADB via Shizuku",
                    description = "Ejecución como shell user, no root. Algunos comandos requieren permisos especiales."
                )
                LimitationItem(
                    title = "Gestión de apps del sistema",
                    description = "Solo deshabilitación a nivel usuario (pm disable-user). No desinstalación de apps del sistema."
                )
                LimitationItem(
                    title = "Información de procesos",
                    description = "Visibilidad limitada a procesos propios y algunos del sistema. Sin acceso a /proc/<pid> ajenos."
                )
                LimitationItem(
                    title = "Modificación de settings globales",
                    description = "Requiere permiso WRITE_SECURE_SETTINGS (no concedible a apps de terceros)."
                )
                LimitationItem(
                    title = "Acceso a logs del sistema",
                    description = "Requiere permiso READ_LOGS (solo apps del sistema). Uso de logcat limitado."
                )
                LimitationItem(
                    title = "Hardware y sensores",
                    description = "Acceso solo a sensores expuestos por SensorManager. Info de CPU/temperatura puede ser limitada."
                )
            }
        }
    }
}

@Composable
fun LimitationItem(title: String, description: String) {
    val colors = colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .background(colors.surface.copy(alpha = 0.3f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        androidx.compose.material3.Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = null,
            tint = colors.warning,
            modifier = Modifier.size(20.dp).padding(top = 4.dp)
        )
        androidx.compose.foundation.layout.Column {
            Text(text = title, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            Text(text = description, fontSize = 11.sp, color = colors.onSurfaceVariant)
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
