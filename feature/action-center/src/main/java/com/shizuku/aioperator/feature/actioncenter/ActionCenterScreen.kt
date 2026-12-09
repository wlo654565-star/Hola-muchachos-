package com.shizuku.aioperator.feature.actioncenter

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
import com.shizuku.aioperator.domain.model.AppInfo
import com.shizuku.aioperator.domain.model.RiskLevel
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.ui.theme.Theme
import com.shizuku.aioperator.ui.theme.colorScheme
import com.shizuku.aioperator.ui.theme.typography
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.collectAsStateWithLifecycle

@Composable
fun ActionCenterScreen(
    modifier: Modifier = Modifier,
    viewModel: ActionCenterViewModel
) {
    val appsResult by viewModel.apps.collectAsStateWithLifecycle()
    val selectedApp by viewModel.selectedApp.collectAsStateWithLifecycle()
    val isExecuting by viewModel.isExecuting.collectAsStateWithLifecycle()
    val lastResult by viewModel.lastResult.collectAsStateWithLifecycle()

    var showConfirmDialog by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<ConfirmAction?>(null) }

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
                        Icon(Icons.Default.PlayCircle, contentDescription = null, tint = colors.primary)
                    }
                    androidx.compose.foundation.layout.Column {
                        Text(text = stringResource(com.shizuku.aioperator.feature.actioncenter.R.string.action_center_title), fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurface)
                        Text(text = stringResource(com.shizuku.aioperator.feature.actioncenter.R.string.action_center_warning), fontSize = 12.sp, color = colors.warning)
                    }
                }
            }
        }

        // Result message
        if (lastResult.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (lastResult.startsWith("Error")) colors.errorContainer else colors.tertiaryContainer
                    )
                ) {
                    Text(
                        text = lastResult,
                        modifier = Modifier.padding(16.dp),
                        fontSize = 14.sp,
                        color = if (lastResult.startsWith("Error")) colors.onErrorContainer else colors.onTertiaryContainer
                    )
                }
            }
        }

        // App list
        Box(
            modifier = Modifier.fillMaxSize().weight(1f).padding(16.dp),
            contentAlignment = Alignment.TopStart
        ) {
            appsResult.onSuccess { apps ->
                val disabledApps = apps.filter { !it.isEnabled }
                val enabledUserApps = apps.filter { !it.isSystemApp && it.isEnabled }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) {
                    // Disabled apps section
                    if (disabledApps.isNotEmpty()) {
                        item {
                            SectionHeader(title = "Apps Deshabilitadas (${disabledApps.size})", color = colors.error)
                        }
                        items(disabledApps) { app ->
                                ActionAppItem(
                                    app = app,
                                    isSelected = selectedApp?.packageName == app.packageName,
                                    onClick = { viewModel.selectApp(app) },
                                    primaryAction = ActionButton(
                                        label = "Habilitar",
                                        icon = Icons.Default.PlayCircle,
                                        riskLevel = RiskLevel.MEDIUM,
                                        onClick = {
                                            pendingAction = ConfirmAction(
                                                title = "Habilitar ${app.name}",
                                                message = "¿Estás seguro de querer habilitar ${app.packageName}?",
                                                riskLevel = RiskLevel.MEDIUM,
                                                onConfirm = { viewModel.enableApp(app.packageName, true) }
                                            )
                                            showConfirmDialog = true
                                        }
                                    ),
                                    secondaryAction = null
                                )
                        }
                    }

                    // Enabled user apps section
                    if (enabledUserApps.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                        item {
                            SectionHeader(title = "Apps de Usuario (${enabledUserApps.size})", color = colors.primary)
                        }
                        items(enabledUserApps) { app ->
                                ActionAppItem(
                                    app = app,
                                    isSelected = selectedApp?.packageName == app.packageName,
                                    onClick = { viewModel.selectApp(app) },
                                    primaryAction = ActionButton(
                                        label = "Deshabilitar",
                                        icon = Icons.Default.Stop,
                                        riskLevel = RiskLevel.MEDIUM,
                                        onClick = {
                                            pendingAction = ConfirmAction(
                                                title = "Deshabilitar ${app.name}",
                                                message = "¿Estás seguro de querer deshabilitar ${app.packageName}? La app dejará de funcionar hasta que se habilite de nuevo.",
                                                riskLevel = RiskLevel.MEDIUM,
                                                onConfirm = { viewModel.disableApp(app.packageName, true) }
                                            )
                                            showConfirmDialog = true
                                        }
                                    ),
                                    secondaryAction = ActionButton(
                                        label = "Forzar Detención",
                                        icon = Icons.Default.Block,
                                        riskLevel = RiskLevel.LOW,
                                        onClick = { viewModel.forceStopApp(app.packageName) }
                                    )
                                )
                        }
                    }
                }
            }.onError { error ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Error: ${error.message}", fontSize = 16.sp, color = colors.error)
                }
            }
        }
    }

    // Confirmation Dialog
    if (showConfirmDialog) {
        pendingAction?.let { action ->
            AlertDialog(
                onDismissRequest = { showConfirmDialog = false; pendingAction = null },
                confirmButton = {
                    TextButton(onClick = { action.onConfirm(); showConfirmDialog = false; pendingAction = null }) {
                        Text("Confirmar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showConfirmDialog = false; pendingAction = null }) {
                        Text("Cancelar")
                    }
                },
                title = { Text(action.title, fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
                text = { Text(action.message) }
            )
        }
    }
}

@Composable
fun SectionHeader(title: String, color: Color) {
    val colors = colorScheme
    Text(
        text = title,
        fontSize = 16.sp,
        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
        color = color,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    )
}

@Composable
fun ActionAppItem(
    app: AppInfo,
    isSelected: Boolean,
    onClick: () -> Unit,
    primaryAction: ActionButton,
    secondaryAction: ActionButton?
) {
    val colors = colorScheme
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) colors.primaryContainer.copy(alpha = 0.3f) else colors.surfaceContainer),
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) colors.primaryContainer.copy(alpha = 0.3f) else colors.surfaceContainer,
            pressedContainerColor = colors.surfaceVariant.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(48.dp).background(if (app.isSystemApp) colors.secondaryContainer else colors.primaryContainer).clip(RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (app.isSystemApp) Icons.Default.Settings else Icons.Default.Apps,
                        contentDescription = null,
                        tint = if (app.isSystemApp) colors.secondary else colors.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = app.name, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface, maxLines = 1, overflow = androidx.compose.ui.text.TextOverflow.Ellipsis)
                        if (!app.isEnabled) {
                            androidx.compose.material3.AssistChip(
                                onClick = { /* No action */ },
                                label = { Text("Deshabilitada", fontSize = 10.sp, color = colors.error) },
                                colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(containerColor = colors.errorContainer),
                                modifier = Modifier.height(20.dp)
                            )
                        } else if (app.isSystemApp) {
                            androidx.compose.material3.AssistChip(
                                onClick = { /* No action */ },
                                label = { Text("Sistema", fontSize = 10.sp, color = colors.secondary) },
                                colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(containerColor = colors.secondaryContainer),
                                modifier = Modifier.height(20.dp)
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(text = app.packageName, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.TextOverflow.Ellipsis)
                        Text(text = "v${app.versionName}", fontSize = 11.sp, color = colors.onSurfaceVariant)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionButtonView(button = primaryAction)
                secondaryAction?.let { ActionButtonView(button = it) }
            }
        }
    }
}

@Composable
fun ActionButtonView(button: ActionButton) {
    val colors = colorScheme
    val riskColor = when (button.riskLevel) {
        RiskLevel.LOW -> colors.tertiary
        RiskLevel.MEDIUM -> colors.warning
        RiskLevel.HIGH -> Color(0xFFFF5722)
        RiskLevel.CRITICAL -> colors.error
    }

    androidx.compose.material3.OutlinedButton(
        onClick = button.onClick,
        modifier = Modifier.weight(1f),
        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
            containerColor = colors.surface,
            contentColor = riskColor
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(button.icon, contentDescription = null, tint = riskColor, modifier = Modifier.size(16.dp))
            Text(text = button.label, fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = riskColor)
        }
    }
}

data class ActionButton(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val riskLevel: RiskLevel,
    val onClick: () -> Unit
)

data class ConfirmAction(
    val title: String,
    val message: String,
    val riskLevel: RiskLevel,
    val onConfirm: () -> Unit
)
