package com.shizuku.aioperator.data.report

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.shizuku.aioperator.domain.model.CleanupReport
import com.shizuku.aioperator.domain.model.ExportFormat
import com.shizuku.aioperator.domain.model.Report
import com.shizuku.aioperator.domain.model.ReportMetadata
import com.shizuku.aioperator.domain.model.ReportSection
import com.shizuku.aioperator.domain.model.ReportType
import com.shizuku.aioperator.domain.model.SectionType
import com.shizuku.aioperator.domain.repository.ReportRepository
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.data.app.AppRepositoryImpl
import com.shizuku.aioperator.data.system.SystemRepositoryImpl
import com.shizuku.aioperator.data.storage.StorageRepositoryImpl
import com.shizuku.aioperator.data.command.CommandRepositoryImpl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileWriter
import java.lang.reflect.Type
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class ReportRepositoryImpl(
    private val context: Context,
    private val appRepository: AppRepositoryImpl,
    private val systemRepository: SystemRepositoryImpl,
    private val storageRepository: StorageRepositoryImpl,
    private val commandRepository: CommandRepositoryImpl
) : ReportRepository {

    private val _reports = MutableStateFlow<Result<List<Report>>>(Result.Loading)
    private val reportsMap = ConcurrentHashMap<String, Report>()
    private val prefs: SharedPreferences
    private val gson = Gson()
    private val reportsType: Type = object : TypeToken<List<Report>>() {}.type

    init {
        prefs = context.getSharedPreferences("reports", Context.MODE_PRIVATE)
        loadReports()
    }

    private fun loadReports() {
        val json = prefs.getString("reports_list", null)
        if (json != null) {
            try {
                val list = gson.fromJson(json, reportsType)
                if (list != null) {
                    list.forEach { reportsMap[it.id] = it }
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
        _reports.value = Result.Success(reportsMap.values.toList().sortedByDescending { it.generatedAt })
    }

    private fun saveReports() {
        val json = gson.toJson(reportsMap.values.toList())
        prefs.edit().putString("reports_list", json).apply()
    }

    override suspend fun generateReport(type: ReportType, parameters: Map<String, String> = emptyMap()): Result<Report> {
        return withContext(Dispatchers.IO) {
            try {
                val startTime = System.currentTimeMillis()
                val sections = mutableListOf<ReportSection>()
                var content = StringBuilder()
                var summary = ""

                when (type) {
                    ReportType.GENERAL -> {
                        val systemInfo = systemRepository.getSystemInfo(true).getOrNull()
                        summary = "Informe general del sistema generado el ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(java.util.Date())}"

                        if (systemInfo != null) {
                            content.append("=== INFORME GENERAL DEL SISTEMA ===\n\n")
                            content.append("Dispositivo: ${systemInfo.deviceBrand} ${systemInfo.deviceModel}\n")
                            content.append("Android: ${systemInfo.androidVersion} (API ${systemInfo.androidSdkVersion})\n")
                            content.append("Parche de seguridad: ${systemInfo.securityPatch}\n")
                            content.append("Build: ${systemInfo.buildNumber}\n")
                            content.append("Kernel: ${systemInfo.kernelVersion}\n\n")

                            content.append("--- MEMORIA RAM ---\n")
                            content.append("Total: ${systemInfo.formattedTotalRam}\n")
                            content.append("Disponible: ${systemInfo.formattedAvailableRam}\n")
                            content.append("Uso: ${String.format("%.1f", systemInfo.ramUsagePercent)}%\n\n")

                            content.append("--- ALMACENAMIENTO ---\n")
                            content.append("Total: ${systemInfo.formattedTotalStorage}\n")
                            content.append("Libre: ${systemInfo.formattedFreeStorage}\n")
                            content.append("Uso: ${String.format("%.1f", systemInfo.storageUsagePercent)}%\n\n")

                            content.append("--- BATERÍA ---\n")
                            content.append("Nivel: ${systemInfo.batteryLevel}%\n")
                            content.append("Estado: ${systemInfo.batteryStatus}\n")
                            content.append("Salud: ${systemInfo.batteryHealth}\n")
                            content.append("Temperatura: ${String.format("%.1f", systemInfo.batteryTemperature / 10)}°C\n")
                            content.append("Cargando: ${if (systemInfo.isCharging) "Sí" else "No"}\n\n")

                            content.append("--- CPU ---\n")
                            content.append("Arquitectura: ${systemInfo.cpuArchitecture}\n")
                            content.append("Núcleos: ${systemInfo.cpuCores}\n")
                            content.append("Frecuencia máx: ${String.format("%.2f", systemInfo.cpuMaxFreq / 1_000_000_000.0)} GHz\n")
                            content.append("Gobernador: ${systemInfo.cpuGovernor}\n\n")

                            content.append("--- SHIZUKU ---\n")
                            content.append("Estado: ${systemInfo.shizukuStatus}\n")

                            sections.add(ReportSection("Información del Dispositivo", content.toString(), SectionType.TEXT, order = 1))
                        }
                    }
                    ReportType.APPS -> {
                        val appsResult = appRepository.getAllApps(true)
                        val apps = appsResult.getOrNull() ?: emptyList()
                        summary = "Informe de ${apps.size} aplicaciones instaladas"

                        content.append("=== INFORME DE APLICACIONES ===\n\n")
                        content.append("Total: ${apps.size}\n")
                        content.append("Sistema: ${apps.count { it.isSystemApp }}\n")
                        content.append("Usuario: ${apps.count { !it.isSystemApp }}\n")
                        content.append("Deshabilitadas: ${apps.count { !it.isEnabled }}\n\n")

                        val systemApps = apps.filter { it.isSystemApp }.sortedBy { it.name }
                        val userApps = apps.filter { !it.isSystemApp }.sortedBy { it.name }

                        content.append("--- APPS DEL SISTEMA (${systemApps.size}) ---\n")
                        for (app in systemApps.take(50)) {
                            content.append("${app.name} (${app.packageName}) v${app.versionName} - ${if (app.isEnabled) "Habilitada" else "Deshabilitada"}\n")
                        }

                        content.append("\n--- APPS DE USUARIO (${userApps.size}) ---\n")
                        for (app in userApps.take(50)) {
                            content.append("${app.name} (${app.packageName}) v${app.versionName} - ${if (app.isEnabled) "Habilitada" else "Deshabilitada"}\n")
                        }

                        sections.add(ReportSection("Aplicaciones del Sistema", systemApps.joinToString("\n") { "${it.name} (${it.packageName})" }, SectionType.LIST, order = 1))
                        sections.add(ReportSection("Aplicaciones de Usuario", userApps.joinToString("\n") { "${it.name} (${it.packageName})" }, SectionType.LIST, order = 2))
                    }
                    ReportType.STORAGE -> {
                        val storageResult = storageRepository.getStorageVolumes()
                        val volumes = storageResult.getOrNull() ?: emptyList()
                        summary = "Informe de almacenamiento con ${volumes.size} volúmenes"

                        content.append("=== INFORME DE ALMACENAMIENTO ===\n\n")
                        for (volume in volumes) {
                            content.append("--- ${volume.name} (${volume.path}) ---\n")
                            content.append("Total: ${volume.formattedTotalSpace}\n")
                            content.append("Libre: ${volume.formattedFreeSpace}\n")
                            content.append("Usado: ${volume.formattedUsedSpace} (${String.format("%.1f", volume.usagePercent)}%)\n")
                            content.append("Primario: ${if (volume.isPrimary) "Sí" else "No"}\n")
                            content.append("Extraíble: ${if (volume.isRemovable) "Sí" else "No"}\n\n")
                        }

                        // Analyze primary storage
                        val primaryVolume = volumes.find { it.isPrimary } ?: volumes.firstOrNull()
                        if (primaryVolume != null) {
                            val analysis = storageRepository.analyzeStorage(primaryVolume.path, 2).getOrNull()
                            if (analysis != null) {
                                content.append("--- ANÁLISIS DETALLADO (${primaryVolume.name}) ---\n")
                                content.append("Archivos escaneados: ${analysis.files.size}\n")
                                content.append("Carpetas: ${analysis.folders.size}\n")
                                content.append("Archivos grandes (>100MB): ${analysis.largeFiles.size}\n")
                                content.append("Grupos duplicados: ${analysis.duplicateGroups.size}\n\n")

                                if (analysis.largeFiles.isNotEmpty()) {
                                    content.append("--- TOP 10 ARCHIVOS MÁS GRANDES ---\n")
                                    for (file in analysis.largeFiles.take(10)) {
                                        content.append("${file.formattedSize} - ${file.path}\n")
                                    }
                                    content.append("\n")
                                }

                                if (analysis.duplicateGroups.isNotEmpty()) {
                                    content.append("--- ARCHIVOS DUPLICADOS ---\n")
                                    for (group in analysis.duplicateGroups.take(10)) {
                                        content.append("Hash: ${group.hash.substring(0, 16)}... - ${group.files.size} archivos - ${group.formattedWastedSpace} desperdiciados\n")
                                    }
                                    content.append("\n")
                                }

                                if (analysis.extensionStats.isNotEmpty()) {
                                    content.append("--- POR EXTENSIÓN ---\n")
                                    for (stat in analysis.extensionStats.values.sortedByDescending { it.totalSize }.take(20)) {
                                        content.append("${stat.extension}: ${stat.count} archivos - ${stat.formattedTotalSize} (${String.format("%.1f", stat.percentage)}%)\n")
                                    }
                                }
                            }
                        }

                        sections.add(ReportSection("Volúmenes de Almacenamiento", content.toString(), SectionType.TEXT, order = 1))
                    }
                    ReportType.RAM -> {
                        val ramInfo = systemRepository.getRamInfo().getOrNull()
                        summary = "Informe de memoria RAM"

                        if (ramInfo != null) {
                            content.append("=== INFORME DE MEMORIA RAM ===\n\n")
                            content.append("Total: ${ramInfo.formattedTotalRam}\n")
                            content.append("Disponible: ${ramInfo.formattedAvailableRam}\n")
                            content.append("Usada: ${ramInfo.formattedUsedRam}\n")
                            content.append("Libre: ${formatSize(ramInfo.freeRam)}\n")
                            content.append("Cache: ${formatSize(ramInfo.cachedRam)}\n")
                            content.append("Buffers: ${formatSize(ramInfo.buffersRam)}\n")
                            content.append("Activa: ${formatSize(ramInfo.activeRam)}\n")
                            content.append("Inactiva: ${formatSize(ramInfo.inactiveRam)}\n")
                            content.append("Swap Total: ${formatSize(ramInfo.swapTotal)}\n")
                            content.append("Swap Libre: ${formatSize(ramInfo.swapFree)}\n")
                            content.append("Swap Usado: ${formatSize(ramInfo.swapUsed)}\n")
                            content.append("Uso: ${String.format("%.1f", ramInfo.usagePercent)}%\n")

                            sections.add(ReportSection("Memoria RAM", content.toString(), SectionType.TEXT, order = 1))
                        }
                    }
                    ReportType.BATTERY -> {
                        val batteryInfo = systemRepository.getBatteryInfo().getOrNull()
                        summary = "Informe de batería"

                        if (batteryInfo != null) {
                            content.append("=== INFORME DE BATERÍA ===\n\n")
                            content.append("Nivel: ${batteryInfo.level}%\n")
                            content.append("Estado: ${batteryInfo.status}\n")
                            content.append("Salud: ${batteryInfo.health}\n")
                            content.append("Tecnología: ${batteryInfo.technology}\n")
                            content.append("Temperatura: ${batteryInfo.formattedTemperature}\n")
                            content.append("Voltaje: ${batteryInfo.formattedVoltage}\n")
                            content.append("Capacidad: ${batteryInfo.capacity} mAh\n")
                            content.append("Cargando: ${if (batteryInfo.isCharging) "Sí" else "No"}\n")
                            content.append("Tipo de carga: ${batteryInfo.chargingType}\n")
                            content.append("Tipo de conector: ${batteryInfo.plugType}\n")

                            sections.add(ReportSection("Batería", content.toString(), SectionType.TEXT, order = 1))
                        }
                    }
                    ReportType.DIAGNOSTIC -> {
                        val cmdResult = commandRepository.executeOperation("full_diagnostic", parameters)
                        val diagnostic = cmdResult.getOrNull()
                        summary = "Diagnóstico completo del sistema"

                        if (diagnostic != null && diagnostic.isSuccessful) {
                            content.append(diagnostic.output)
                        } else {
                            content.append("Error generando diagnóstico: ${diagnostic?.error ?: "Desconocido"}")
                        }

                        sections.add(ReportSection("Diagnóstico Completo", content.toString(), SectionType.TEXT, order = 1))
                    }
                    ReportType.CHANGES -> {
                        val history = commandRepository.getOperationHistory(100).getOrNull() ?: emptyList()
                        val changes = history.filter { it.status == com.shizuku.aioperator.domain.model.ActionStatus.SUCCESS && it.riskLevel != com.shizuku.aioperator.domain.model.RiskLevel.LOW }
                        summary = "Informe de ${changes.size} cambios realizados"

                        content.append("=== INFORME DE CAMBIOS REALIZADOS ===\n\n")
                        for (change in changes) {
                            content.append("${SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(java.util.Date(change.startedAt))}\n")
                            content.append("Operación: ${change.operationName}\n")
                            content.append("Parámetros: ${change.parameters}\n")
                            content.append("Riesgo: ${change.riskLevel}\n")
                            content.append("Salida: ${change.output.take(200)}...\n\n")
                        }

                        sections.add(ReportSection("Cambios Realizados", content.toString(), SectionType.TEXT, order = 1))
                    }
                    ReportType.ERRORS -> {
                        val history = commandRepository.getOperationHistory(200).getOrNull() ?: emptyList()
                        val errors = history.filter { it.status == com.shizuku.aioperator.domain.model.ActionStatus.FAILED }
                        summary = "Informe de ${errors.size} errores encontrados"

                        content.append("=== INFORME DE ERRORES ===\n\n")
                        for (error in errors) {
                            content.append("${SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(java.util.Date(error.startedAt))}\n")
                            content.append("Operación: ${error.operationName}\n")
                            content.append("Parámetros: ${error.parameters}\n")
                            content.append("Error: ${error.error}\n\n")
                        }

                        sections.add(ReportSection("Errores", content.toString(), SectionType.TEXT, order = 1))
                    }
                    ReportType.CUSTOM -> {
                        summary = "Informe personalizado"
                        content.append("Informe personalizado generado el ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(java.util.Date())}\n")
                        content.append("Parámetros: $parameters\n")
                        sections.add(ReportSection("Informe Personalizado", content.toString(), SectionType.TEXT, order = 1))
                    }
                }

                val generationDuration = System.currentTimeMillis() - startTime

                val report = Report(
                    type = type,
                    title = type.name.replace("_", " "),
                    summary = summary,
                    content = content.toString(),
                    metadata = ReportMetadata(
                        deviceModel = android.os.Build.MODEL,
                        androidVersion = android.os.Build.VERSION.RELEASE,
                        appVersion = "1.0.0",
                        shizukuVersion = "unknown",
                        generationDuration = generationDuration,
                        dataSources = getDataSources(type)
                    ),
                    sections = sections
                )

                reportsMap[report.id] = report
                saveReports()
                _reports.value = Result.Success(reportsMap.values.toList().sortedByDescending { it.generatedAt })

                Result.Success(report)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    private fun getDataSources(type: ReportType): List<String> {
        return when (type) {
            ReportType.GENERAL, ReportType.DIAGNOSTIC -> listOf("System", "Shizuku", "Battery", "Storage", "CPU")
            ReportType.APPS -> listOf("PackageManager", "Shizuku")
            ReportType.STORAGE -> listOf("StorageManager", "Shizuku", "FileSystem")
            ReportType.RAM -> listOf("ProcFS", "Shizuku")
            ReportType.BATTERY -> listOf("BatteryManager", "Shizuku")
            ReportType.CHANGES, ReportType.ERRORS -> listOf("CommandCenter")
            else -> listOf("System")
        }
    }

    private fun formatSize(bytes: Long): String {
        return when {
            bytes >= 1_099_511_627_776L -> String.format("%.2f TB", bytes / 1_099_511_627_776.0)
            bytes >= 1_073_741_824L -> String.format("%.2f GB", bytes / 1_073_741_824.0)
            bytes >= 1_048_576L -> String.format("%.2f MB", bytes / 1_048_576.0)
            bytes >= 1_024L -> String.format("%.2f KB", bytes / 1024.0)
            else -> "$bytes B"
        }
    }

    override suspend fun saveReport(report: Report): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                reportsMap[report.id] = report
                saveReports()
                _reports.value = Result.Success(reportsMap.values.toList().sortedByDescending { it.generatedAt })
                Result.Success(true)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun getReport(reportId: String): Result<Report> {
        return withContext(Dispatchers.IO) {
            reportsMap[reportId]?.let { Result.Success(it) }
                ?: Result.Error(IllegalArgumentException("Report not found: $reportId"))
        }
    }

    override suspend fun getAllReports(limit: Int = 50): Result<List<Report>> {
        return withContext(Dispatchers.IO) {
            Result.Success(reportsMap.values.toList().sortedByDescending { it.generatedAt }.take(limit))
        }
    }

    override suspend fun deleteReport(reportId: String): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            if (reportsMap.remove(reportId) != null) {
                saveReports()
                _reports.value = Result.Success(reportsMap.values.toList().sortedByDescending { it.generatedAt })
                Result.Success(true)
            } else {
                Result.Error(IllegalArgumentException("Report not found: $reportId"))
            }
        }
    }

    override suspend fun exportReport(report: Report, format: ExportFormat): Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                val fileName = "shizuku_report_${report.id}.${format.name.lowercase()}"
                val file = File(context.getExternalFilesDir(null), fileName)

                val exportContent = when (format) {
                    ExportFormat.TXT -> report.content
                    ExportFormat.JSON -> gson.toJson(report)
                    ExportFormat.HTML -> generateHtmlReport(report)
                    ExportFormat.MARKDOWN -> generateMarkdownReport(report)
                    ExportFormat.CSV -> generateCsvReport(report)
                    ExportFormat.PDF -> return@withContext Result.Error(UnsupportedOperationException("PDF export not implemented"))
                }

                FileWriter(file).use { it.write(exportContent) }

                val updatedReport = report.copy(filePath = file.absolutePath)
                reportsMap[report.id] = updatedReport
                saveReports()

                Result.Success(file.absolutePath)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    private fun generateHtmlReport(report: Report): String {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <title>${report.title}</title>
                <meta charset="UTF-8">
                <style>
                    body { font-family: monospace; background: #0d0d0d; color: #e0e0e0; padding: 20px; }
                    h1 { color: #007aff; border-bottom: 1px solid #333; padding-bottom: 10px; }
                    h2 { color: #4dd0e1; margin-top: 30px; }
                    pre { background: #1a1a1a; padding: 15px; border-radius: 8px; overflow-x: auto; }
                    .meta { color: #8c8c8c; font-size: 0.9em; margin-bottom: 20px; }
                    .section { margin: 20px 0; }
                </style>
            </head>
            <body>
                <h1>${report.title}</h1>
                <div class="meta">
                    Generado: ${SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(java.util.Date(report.generatedAt))}<br>
                    Dispositivo: ${report.metadata.deviceModel}<br>
                    Android: ${report.metadata.androidVersion}<br>
                    Duración: ${report.metadata.generationDuration}ms
                </div>
                <div class="section">
                    <h2>Resumen</h2>
                    <p>${report.summary}</p>
                </div>
                <div class="section">
                    <h2>Contenido</h2>
                    <pre>${report.content.replace("<", "&lt;").replace(">", "&gt;")}</pre>
                </div>
            </body>
            </html>
        """.trimIndent()
    }

    private fun generateMarkdownReport(report: Report): String {
        return """
            # ${report.title}

            **Generado:** ${SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(java.util.Date(report.generatedAt))}
            **Dispositivo:** ${report.metadata.deviceModel}
            **Android:** ${report.metadata.androidVersion}
            **Duración:** ${report.metadata.generationDuration}ms

            ## Resumen
            ${report.summary}

            ## Contenido
            \`\`\`
            ${report.content}
            \`\`\`
        """.trimIndent()
    }

    private fun generateCsvReport(report: Report): String {
        return "Field,Value\n" +
            "Title,${report.title}\n" +
            "Type,${report.type}\n" +
            "Generated,${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(java.util.Date(report.generatedAt))}\n" +
            "Device,${report.metadata.deviceModel}\n" +
            "Android,${report.metadata.androidVersion}\n" +
            "Summary,${report.summary.replace("\n", " ")}\n" +
            "Content,${report.content.replace("\n", " ").replace(",", ";")}\n"
    }

    override suspend fun shareReport(report: Report): Result<Boolean> {
        return exportReport(report, ExportFormat.HTML).map { filePath ->
            // In a real implementation, this would use FileProvider and Intent.ACTION_SEND
            true
        }
    }

    override fun observeReports() = _reports.asStateFlow()
}
