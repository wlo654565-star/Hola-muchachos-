package com.shizuku.aioperator.feature.settings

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.shizuku.aioperator.security.SecurityManager
import com.shizuku.aioperator.domain.model.RiskLevel
import com.shizuku.aioperator.ui.theme.Theme
import com.shizuku.aioperator.ui.theme.colorScheme
import com.shizuku.aioperator.ui.theme.typography
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filedescription
import androidx.compose.material.icons.filedownload
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filedescription
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.collectAsStateWithLifecycle

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel
) {
    val theme by viewModel.theme.collectAsStateWithLifecycle()
    val useLocalMode by viewModel.useLocalMode.collectAsStateWithLifecycle()
    val autoConnect by viewModel.autoConnect.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val securityPrefs by viewModel.securityPrefs.collectAsStateWithLifecycle()
    val encryptionStatus by viewModel.encryptionStatus.collectAsStateWithLifecycle()

    var showClearDialog by remember { mutableStateOf(false) }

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
                        Icon(Icons.Default.Settings, contentDescription = null, tint = colors.primary)
                    }
                    androidx.compose.foundation.layout.Column {
                        Text(text = stringResource(com.shizuku.aioperator.feature.settings.R.string.settings_title), fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurface)
                        Text(text = stringResource(com.shizuku.aioperator.feature.settings.R.string.settings_version, "1.0.0"), fontSize = 12.sp, color = colors.onSurfaceVariant)
                    }
                }
            }
        }

        // Settings List
        LazyColumn(
            modifier = Modifier.fillMaxSize().weight(1f).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
        ) {
            // Appearance
            item {
                SectionCard(
                    title = stringResource(com.shizuku.aioperator.feature.settings.R.string.settings_appearance),
                    icon = { Icon(Icons.Default.Palette, contentDescription = null, tint = colors.primary) }
                ) {
                    SettingRow(
                        title = stringResource(com.shizuku.aioperator.feature.settings.R.string.settings_theme),
                        subtitle = "Seleccionar tema de la app",
                        trailing = {
                            ThemeSelector(currentTheme = theme, onThemeChange = { viewModel.setTheme(it) })
                        }
                    )
                }
            }

            // AI Provider
            item {
                SectionCard(
                    title = stringResource(com.shizuku.aioperator.feature.settings.R.string.settings_ai_provider),
                    icon = { Icon(Icons.Default.SmartToy, contentDescription = null, tint = colors.secondary) }
                ) {
                    SettingRow(
                        title = stringResource(com.shizuku.aioperator.feature.settings.R.string.settings_local_mode),
                        subtitle = "Usar IA local basada en reglas (sin Internet)",
                        trailing = {
                            Switch(
                                checked = useLocalMode,
                                onCheckedChange = { viewModel.setUseLocalMode(it) },
                                colors = androidx.compose.material3.SwitchDefaults.colors(
                                    checkedThumbColor = colors.primary,
                                    checkedTrackColor = colors.primaryContainer
                                )
                            )
                        }
                    )
                }
            }

            // Shizuku
            item {
                SectionCard(
                    title = "Shizuku",
                    icon = { Icon(Icons.Default.Security, contentDescription = null, tint = colors.tertiary) }
                ) {
                    SettingRow(
                        title = stringResource(com.shizuku.aioperator.feature.settings.R.string.settings_auto_connect),
                        subtitle = "Conectar automáticamente al iniciar la app",
                        trailing = {
                            Switch(
                                checked = autoConnect,
                                onCheckedChange = { viewModel.setAutoConnect(it) }
                            )
                        }
                    )
                }
            }

            // Notifications
            item {
                SectionCard(
                    title = stringResource(com.shizuku.aioperator.feature.settings.R.string.settings_notifications),
                    icon = { Icon(Icons.Default.Description, contentDescription = null, tint = colors.warning) }
                ) {
                    SettingRow(
                        title = "Notificaciones",
                        subtitle = "Recibir notificaciones de operaciones completadas",
                        trailing = {
                            Switch(
                                checked = notifications,
                                onCheckedChange = { viewModel.setNotifications(it) }
                            )
                        }
                    )
                }
            }

            // Security
            item {
                SectionCard(
                    title = "Seguridad",
                    icon = { Icon(Icons.Default.Info, contentDescription = null, tint = colors.error) }
                ) {
                    SettingRow(
                        title = "Cifrado de datos",
                        subtitle = "Estado: ${if (encryptionStatus.isEncrypted) "Activo (${encryptionStatus.algorithm})" else "Inactivo"}",
                        trailing = {
                            Text(text = if (encryptionStatus.isEncrypted) "Protegido" else "Sin cifrar", fontSize = 12.sp, color = if (encryptionStatus.isEncrypted) colors.tertiary else colors.warning)
                        }
                    )
                    SettingRow(
                        title = "Operaciones de bajo riesgo",
                        subtitle = "Permitir sin confirmación",
                        trailing = {
                            Switch(
                                checked = securityPrefs.allowLowRiskOperations,
                                onCheckedChange = { viewModel.updateSecurityPreferences(securityPrefs.copy(allowLowRiskOperations = it)) }
                            )
                        }
                    )
                    SettingRow(
                        title = "Operaciones de riesgo medio",
                        subtitle = "Requieren confirmación",
                        trailing = {
                            Switch(
                                checked = securityPrefs.allowMediumRiskOperations,
                                onCheckedChange = { viewModel.updateSecurityPreferences(securityPrefs.copy(allowMediumRiskOperations = it)) }
                            )
                        }
                    )
                    SettingRow(
                        title = "Operaciones de alto riesgo",
                        subtitle = "Requieren confirmación y biometría",
                        trailing = {
                            Switch(
                                checked = securityPrefs.allowHighRiskOperations,
                                onCheckedChange = { viewModel.updateSecurityPreferences(securityPrefs.copy(allowHighRiskOperations = it)) }
                            )
                        }
                    )
                    SettingRow(
                        title = "Operaciones críticas",
                        subtitle = "Bloqueadas por defecto",
                        trailing = {
                            Switch(
                                checked = securityPrefs.allowCriticalOperations,
                                onCheckedChange = { viewModel.updateSecurityPreferences(securityPrefs.copy(allowCriticalOperations = it)) }
                            )
                        }
                    )
                }
            }

            // Data
            item {
                SectionCard(
                    title = stringResource(com.shizuku.aioperator.feature.settings.R.string.settings_data_storage),
                    icon = { Icon(Icons.Default.Description, contentDescription = null, tint = colors.secondary) }
                ) {
                    SettingRow(
                        title = stringResource(com.shizuku.aioperator.feature.settings.R.string.settings_clear_data),
                        subtitle = "Eliminar todos los datos de la app (historial, configuración, informes)",
                        trailing = {
                            androidx.compose.material3.TextButton(
                                onClick = { showClearDialog = true },
                                colors = androidx.compose.material3.ButtonDefaults.textButtonColors(contentColor = colors.error)
                            ) {
                                Text("Limpiar Todo")
                            }
                        }
                    )
                }
            }

            // About
            item {
                SectionCard(
                    title = stringResource(com.shizuku.aioperator.feature.settings.R.string.settings_about),
                    icon = { Icon(Icons.Default.Info, contentDescription = null, tint = colors.onSurfaceVariant) }
                ) {
                    SettingRow(
                        title = "Shizuku AI Operator",
                        subtitle = "Versión 1.0.0\nAsistente inteligente para administración del sistema via Shizuku",
                        trailing = {}
                    )
                    SettingRow(
                        title = "Dispositivo",
                        subtitle = "Motorola Moto G60S\nAndroid 12 (API 31)",
                        trailing = {}
                    )
                    SettingRow(
                        title = "Licencia",
                        subtitle = "Código abierto - Solo para uso educativo y personal",
                        trailing = {}
                    )
                }
            }
        }
    }

    // Clear Dialog
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            confirmButton = {
                TextButton(onClick = { viewModel.clearAllData(); showClearDialog = false }) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancelar")
                }
            },
            title = { Text("Limpiar Todos los Datos", fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
            text = { Text("Esta acción eliminará todo el historial, configuraciones, informes y datos almacenados. No se puede deshacer.") }
        )
    }
}

@Composable
fun SectionCard(
    title: String,
    icon: @Composable () -> Unit,
    content: @Composable () -> Unit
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
            content()
        }
    }
}

@Composable
fun SettingRow(
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit
) {
    val colors = colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .background(colors.surface.copy(alpha = 0.3f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.foundation.layout.Column {
            Text(text = title, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            Text(text = subtitle, fontSize = 12.sp, color = colors.onSurfaceVariant)
        }
        trailing()
    }
}

@Composable
fun ThemeSelector(currentTheme: ThemeMode, onThemeChange: (ThemeMode) -> Unit) {
    val colors = colorScheme
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ThemeOption(label = "Claro", mode = ThemeMode.LIGHT, selected = currentTheme == ThemeMode.LIGHT, onClick = { onThemeChange(ThemeMode.LIGHT) })
        ThemeOption(label = "Oscuro", mode = ThemeMode.DARK, selected = currentTheme == ThemeMode.DARK, onClick = { onThemeChange(ThemeMode.DARK) })
        ThemeOption(label = "Sistema", mode = ThemeMode.SYSTEM, selected = currentTheme == ThemeMode.SYSTEM, onClick = { onThemeChange(ThemeMode.SYSTEM) })
    }
}

@Composable
fun ThemeOption(label: String, mode: ThemeMode, selected: Boolean, onClick: () -> Unit) {
    val colors = colorScheme
    androidx.compose.material3.FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 12.sp, color = if (selected) colors.onPrimaryContainer else colors.onSurface) },
        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
            containerColor = if (selected) colors.primaryContainer else colors.surfaceContainer,
            selectedContainerColor = colors.primaryContainer
        )
    )
}
