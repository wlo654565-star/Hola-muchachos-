package com.shizuku.aioperator.feature.apanalyzer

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
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.shizuku.aioperator.domain.model.AppCategory
import com.shizuku.aioperator.domain.model.AppInfo
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.ui.theme.Theme
import com.shizuku.aioperator.ui.theme.colorScheme
import com.shizuku.aioperator.ui.theme.typography
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

@Composable
fun AppAnalyzerScreen(
    modifier: Modifier = Modifier,
    viewModel: AppAnalyzerViewModel
) {
    val appsResult by viewModel.apps.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val filteredApps = remember { viewModel.getFilteredApps() }

    val colors = colorScheme
    var localSearchQuery by remember { mutableStateOf(searchQuery) }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // Header with search
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .background(colors.surfaceContainer)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(com.shizuku.aioperator.feature.apanalyzer.R.string.app_analyzer_title), fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurface)
                }

                // Search field
                TextField(
                    value = localSearchQuery,
                    onValueChange = { newText ->
                        localSearchQuery = newText
                        viewModel.setSearchQuery(newText)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(com.shizuku.aioperator.feature.apanalyzer.R.string.app_analyzer_search), color = colors.onSurfaceVariant) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.onSurfaceVariant) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    colors = TextFieldDefaults.textFieldColors(
                        containerColor = colors.surface,
                        focusedContainerColor = colors.surface
                    ),
                    shape = RoundedCornerShape(12.dp)
                )

                // Filter chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(label = stringResource(com.shizuku.aioperator.feature.apanalyzer.R.string.app_analyzer_all_apps), selected = filter == AppCategory.OTHER, onClick = { viewModel.setFilter(AppCategory.OTHER) })
                    FilterChip(label = stringResource(com.shizuku.aioperator.feature.apanalyzer.R.string.app_analyzer_system_apps), selected = filter == AppCategory.SYSTEM, onClick = { viewModel.setFilter(AppCategory.SYSTEM) })
                    FilterChip(label = stringResource(com.shizuku.aioperator.feature.apanalyzer.R.string.app_analyzer_user_apps), selected = filter == AppCategory.USER, onClick = { viewModel.setFilter(AppCategory.USER) })
                    FilterChip(label = stringResource(com.shizuku.aioperator.feature.apanalyzer.R.string.app_analyzer_disabled_apps), selected = filter == AppCategory.DISABLED, onClick = { viewModel.setFilter(AppCategory.DISABLED) })
                }
            }
        }

        // App list
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .background(colors.background)
        ) {
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.CircularProgressIndicator(color = colors.primary)
                }
            } else {
                appsResult.onSuccess { _ ->
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        items(filteredApps) { app ->
                            AppListItem(app = app, onClick = { viewModel.selectApp(app) })
                        }
                    }
                }.onError { error ->
                    Box(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.Error, contentDescription = null, tint = colors.error, modifier = Modifier.size(48.dp))
                            Text(text = "Error cargando apps", fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
                            Text(text = error.message ?: "Error desconocido", fontSize = 14.sp, color = colors.onSurfaceVariant)
                            androidx.compose.material3.Button(onClick = { viewModel.loadApps(true) }) {
                                Text("Reintentar")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppListItem(app: AppInfo, onClick: () -> Unit) {
    val colors = colorScheme

    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = colors.surfaceContainer,
            pressedContainerColor = colors.surfaceVariant.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // App icon placeholder
            Box(
                modifier = Modifier.size(48.dp).background(colors.primaryContainer).clip(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (app.isSystemApp) Icons.Default.Settings else Icons.Default.Apps,
                    contentDescription = null,
                    tint = colors.primary,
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
                            onClick = { /* Handle enable */ },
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
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = app.packageName, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.TextOverflow.Ellipsis)
                    Text(text = "v${app.versionName} (${app.versionCode})", fontSize = 11.sp, color = colors.onSurfaceVariant)
                    if (app.totalSize > 0) {
                        Text(text = app.formattedSize, fontSize = 11.sp, color = colors.onSurfaceVariant)
                    }
                }
            }

            IconButton(onClick = onClick) {
                Icon(Icons.Default.Info, contentDescription = "Detalles", tint = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = colorScheme
    androidx.compose.material3.FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 12.sp) },
        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
            containerColor = if (selected) colors.primaryContainer else colors.surfaceContainer,
            selectedContainerColor = colors.primaryContainer
        ),
        modifier = Modifier.height(32.dp)
    )
}
