package com.shizuku.aioperator.feature.storageanalyzer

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
import com.shizuku.aioperator.domain.model.StorageInfo
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.ui.theme.Theme
import com.shizuku.aioperator.ui.theme.colorScheme
import com.shizuku.aioperator.ui.theme.typography
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filedescription
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filedownload
import androidx.compose.runtime.collectAsStateWithLifecycle

@Composable
fun StorageAnalyzerScreen(
    modifier: Modifier = Modifier,
    viewModel: StorageAnalyzerViewModel
) {
    val volumes by viewModel.volumes.collectAsStateWithLifecycle()
    val currentAnalysis by viewModel.currentAnalysis.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()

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
                Text(text = stringResource(com.shizuku.aioperator.R.string.storage_analyzer_title), fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurface)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.TextButton(onClick = { viewModel.scanDownloads() }, enabled = !isScanning) {
                        Text(stringResource(com.shizuku.aioperator.R.string.storage_analyzer_downloads))
                    }
                    IconButton(onClick = { viewModel.loadVolumes() }, enabled = !isScanning) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = colors.primary)
                    }
                }
            }
        }

        // Content
        LazyColumn(
            modifier = Modifier.fillMaxSize().weight(1f).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
        ) {
            // Volumes
            item {
                volumes.onSuccess { volumeList ->
                    if (volumeList.isNotEmpty()) {
                        VolumesCard(volumes = volumeList, onVolumeClick = { path ->
                            viewModel.analyzeStorage(path)
                        })
                    }
                }
            }

            // Analysis results
            item {
                currentAnalysis?.onSuccess { storageInfo ->
                    AnalysisCard(storageInfo = storageInfo)
                }
            }

            // Large files
            item {
                currentAnalysis?.onSuccess { storageInfo ->
                    if (storageInfo.largeFiles.isNotEmpty()) {
                        LargeFilesCard(files = storageInfo.largeFiles)
                    }
                }
            }

            // Duplicates
            item {
                currentAnalysis?.onSuccess { storageInfo ->
                    if (storageInfo.duplicateGroups.isNotEmpty()) {
                        DuplicatesCard(groups = storageInfo.duplicateGroups)
                    }
                }
            }

            // Top folders
            item {
                currentAnalysis?.onSuccess { storageInfo ->
                    if (storageInfo.folders.isNotEmpty()) {
                        TopFoldersCard(folders = storageInfo.folders)
                    }
                }
            }

            // Extensions
            item {
                currentAnalysis?.onSuccess { storageInfo ->
                    if (storageInfo.extensionStats.isNotEmpty()) {
                        ExtensionsCard(stats = storageInfo.extensionStats)
                    }
                }
            }
        }
    }
}

@Composable
fun VolumesCard(volumes: List<StorageInfo>, onVolumeClick: (String) -> Unit) {
    val colors = colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Volúmenes de Almacenamiento", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            androidx.compose.foundation.layout.LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(volumes) { volume ->
                    item {
                        androidx.compose.material3.TextButton(
                            onClick = { onVolumeClick(volume.path) },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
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
                                        Icon(Icons.Default.Storage, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                                    }
                                    androidx.compose.foundation.layout.Column {
                                        Text(text = volume.name, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
                                        Text(text = volume.path, fontSize = 11.sp, color = colors.onSurfaceVariant)
                                    }
                                }
                                androidx.compose.foundation.layout.Column(
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(text = "${volume.formattedFreeSpace} libre de ${volume.formattedTotalSpace}", fontSize = 13.sp, color = colors.onSurface)
                                    androidx.compose.material3.LinearProgressIndicator(
                                        progress = volume.usagePercent / 100f,
                                        modifier = Modifier.fillMaxWidth().height(4.dp).padding(top = 4.dp),
                                        color = if (volume.usagePercent > 90) colors.error else colors.primary,
                                        trackColor = colors.onSurfaceVariant.copy(alpha = 0.2f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnalysisCard(storageInfo: StorageInfo) {
    val colors = colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Análisis: ${storageInfo.name}", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            androidx.compose.foundation.layout.LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(listOf(
                    "Archivos" to storageInfo.files.size.toString(),
                    "Carpetas" to storageInfo.folders.size.toString(),
                    "Archivos grandes (>100MB)" to storageInfo.largeFiles.size.toString(),
                    "Grupos duplicados" to storageInfo.duplicateGroups.size.toString(),
                    "Escaneado en" to "${storageInfo.scanDuration}ms"
                )) { (label, value) ->
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .background(colors.surface.copy(alpha = 0.5f))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = label, fontSize = 14.sp, color = colors.onSurfaceVariant)
                            Text(text = value, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LargeFilesCard(files: List<com.shizuku.aioperator.domain.model.FileInfo>) {
    val colors = colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Archivos Grandes (${files.size})", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            androidx.compose.foundation.layout.LazyColumn(
                modifier = Modifier.fillMaxWidth().height(300.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(files.take(20)) { file ->
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .background(colors.surface.copy(alpha = 0.5f))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            androidx.compose.foundation.layout.Column {
                                Text(text = file.name, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface, maxLines = 1, overflow = androidx.compose.ui.text.TextOverflow.Ellipsis)
                                Text(text = file.path, fontSize = 11.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.TextOverflow.Ellipsis)
                            }
                            Text(text = file.formattedSize, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DuplicatesCard(groups: List<com.shizuku.aioperator.domain.model.DuplicateGroup>) {
    val colors = colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Duplicados (${groups.size} grupos)", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            androidx.compose.foundation.layout.LazyColumn(
                modifier = Modifier.fillMaxWidth().height(300.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(groups.take(10)) { group ->
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .background(colors.surface.copy(alpha = 0.5f))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            androidx.compose.foundation.layout.Column {
                                Text(text = "${group.files.size} archivos • Hash: ${group.hash.substring(0, 16)}...", fontSize = 13.sp, color = colors.onSurface)
                                Text(text = "Espacio desperdiciado: ${group.formattedWastedSpace}", fontSize = 11.sp, color = colors.warning)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TopFoldersCard(folders: List<com.shizuku.aioperator.domain.model.FolderInfo>) {
    val colors = colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Carpetas Principales", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            androidx.compose.foundation.layout.LazyColumn(
                modifier = Modifier.fillMaxWidth().height(300.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(folders.take(20)) { folder ->
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .background(colors.surface.copy(alpha = 0.5f))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            androidx.compose.foundation.layout.Column {
                                Text(text = folder.name, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
                                Text(text = "${folder.fileCount} archivos • ${folder.folderCount} carpetas", fontSize = 11.sp, color = colors.onSurfaceVariant)
                            }
                            Text(text = folder.formattedSize, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExtensionsCard(stats: Map<String, com.shizuku.aioperator.domain.model.ExtensionStat>) {
    val colors = colorScheme
    val sortedStats = stats.values.toList().sortedByDescending { it.totalSize }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Por Extensión", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
            androidx.compose.foundation.layout.LazyColumn(
                modifier = Modifier.fillMaxWidth().height(300.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(sortedStats.take(20)) { stat ->
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .background(colors.surface.copy(alpha = 0.5f))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            androidx.compose.foundation.layout.Column {
                                Text(text = ".${stat.extension}", fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = colors.onSurface)
                                Text(text = "${stat.count} archivos • ${stat.formattedTotalSize}", fontSize = 11.sp, color = colors.onSurfaceVariant)
                            }
                            Text(text = "${String.format("%.1f", stat.percentage)}%", fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.primary)
                        }
                    }
                }
            }
        }
    }
}
