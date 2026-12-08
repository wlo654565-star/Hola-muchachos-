package com.shizuku.aioperator.data.ai

import android.content.Context
import com.shizuku.aioperator.domain.model.AIProvider
import com.shizuku.aioperator.domain.model.AIResponse
import com.shizuku.aioperator.domain.model.ChatMessage
import com.shizuku.aioperator.domain.model.IntentType
import com.shizuku.aioperator.domain.model.MessageMetadata
import com.shizuku.aioperator.domain.model.MessageRole
import com.shizuku.aioperator.domain.model.OperationDefinition
import com.shizuku.aioperator.domain.model.OperationParameter
import com.shizuku.aioperator.domain.model.ParameterType
import com.shizuku.aioperator.domain.model.ParameterValidation
import com.shizuku.aioperator.domain.model.ProviderCapability
import com.shizuku.aioperator.domain.model.ProviderType
import com.shizuku.aioperator.domain.model.RateLimit
import com.shizuku.aioperator.domain.model.RiskLevel
import com.shizuku.aioperator.domain.repository.AIRepository
import com.shizuku.aioperator.domain.repository.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class AIRepositoryImpl(
    private val context: Context,
    private val appRepository: com.shizuku.aioperator.data.app.AppRepositoryImpl,
    private val systemRepository: com.shizuku.aioperator.data.system.SystemRepositoryImpl,
    private val storageRepository: com.shizuku.aioperator.data.storage.StorageRepositoryImpl,
    private val commandRepository: com.shizuku.aioperator.data.command.CommandRepositoryImpl
) : AIRepository {

    private val _providers = MutableStateFlow<Result<List<AIProvider>>>(Result.Loading)
    private val providersMap = ConcurrentHashMap<String, AIProvider>()
    private val localProcessor = LocalIntentProcessor()

    init {
        initializeDefaultProviders()
    }

    private fun initializeDefaultProviders() {
        val localProvider = AIProvider(
            id = "local",
            name = "Local AI (Rule-based)",
            type = ProviderType.LOCAL,
            model = "shizuku-operator-v1",
            isEnabled = true,
            priority = 100,
            capabilities = listOf(
                ProviderCapability("App Analysis", "Analyze installed applications", listOf(
                    IntentType.ANALYZE_APPS, IntentType.SHOW_SYSTEM_APPS, IntentType.FIND_DISABLED_APPS
                )),
                ProviderCapability("Storage Analysis", "Analyze storage usage", listOf(
                    IntentType.ANALYZE_STORAGE, IntentType.FIND_LARGE_FILES
                )),
                ProviderCapability("System Monitoring", "Monitor system resources", listOf(
                    IntentType.CHECK_RAM, IntentType.SHOW_CPU_INFO, IntentType.EXAMINE_SERVICES
                )),
                ProviderCapability("Shizuku Management", "Check Shizuku status", listOf(
                    IntentType.CHECK_SHIZUKU_STATUS
                )),
                ProviderCapability("Full Diagnostics", "Generate complete system report", listOf(
                    IntentType.FULL_DIAGNOSTIC
                )),
                ProviderCapability("App Operations", "Enable/disable apps", listOf(
                    IntentType.ENABLE_APP, IntentType.DISABLE_APP
                )),
                ProviderCapability("System Commands", "Execute ADB commands", listOf(
                    IntentType.EXECUTE_ADB, IntentType.QUERY_APPOPS, IntentType.OPEN_SETTINGS
                )),
                ProviderCapability("Report Generation", "Generate reports", listOf(
                    IntentType.GENERATE_REPORT
                ))
            ),
            rateLimit = RateLimit(requestsPerMinute = 1000, tokensPerMinute = 1000000, concurrentRequests = 10)
        )

        providersMap["local"] = localProvider
        _providers.value = Result.Success(listOf(localProvider))
    }

    override suspend fun sendMessage(message: ChatMessage, context: AIContext): Result<AIResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val provider = getDefaultProvider().getOrNull() ?: providersMap["local"]
                            ?: return@withContext Result.Error(IllegalStateException("No AI provider available"))

                if (provider.type == ProviderType.LOCAL) {
                    val response = localProcessor.processMessage(message, context, this@AIRepositoryImpl)
                    Result.Success(response)
                } else {
                    // External provider implementation would go here
                    Result.Error(UnsupportedOperationException("External providers not implemented yet"))
                }
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun streamMessage(message: ChatMessage, context: AIContext, onChunk: (String) -> Unit): Result<AIResponse> {
        return sendMessage(message, context).map { response ->
            // Simulate streaming for local mode
            response.message.content.split(" ").forEach { word ->
                onChunk("$word ")
                Thread.sleep(50)
            }
            response
        }
    }

    override fun getAvailableProviders(): Result<List<AIProvider>> {
        return Result.Success(providersMap.values.toList())
    }

    override suspend fun addProvider(provider: AIProvider): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                providersMap[provider.id] = provider
                _providers.value = Result.Success(providersMap.values.toList())
                Result.Success(true)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun removeProvider(providerId: String): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                if (providerId == "local") {
                    return@withContext Result.Error(IllegalArgumentException("Cannot remove local provider"))
                }
                providersMap.remove(providerId)
                _providers.value = Result.Success(providersMap.values.toList())
                Result.Success(true)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun updateProvider(provider: AIProvider): Result<Boolean> {
        return addProvider(provider)
    }

    override suspend fun setDefaultProvider(providerId: String): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                if (!providersMap.containsKey(providerId)) {
                    return@withContext Result.Error(IllegalArgumentException("Provider not found"))
                }
                // Update priorities
                providersMap.values.forEach { p ->
                    providersMap[p.id] = p.copy(priority = if (p.id == providerId) 100 else p.priority)
                }
                _providers.value = Result.Success(providersMap.values.toList())
                Result.Success(true)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override fun getDefaultProvider(): Result<AIProvider> {
        return Result.Success(providersMap.values.maxByOrNull { it.priority } ?: providersMap["local"]!!)
    }

    override fun observeProviders() = _providers.asStateFlow()

    override suspend fun testProvider(provider: AIProvider): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                when (provider.type) {
                    ProviderType.LOCAL -> Result.Success(true)
                    else -> Result.Error(UnsupportedOperationException("External provider testing not implemented"))
                }
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun estimateTokens(messages: List<ChatMessage>): Result<Int> {
        return Result.Success(messages.sumOf { it.content.length / 4 }) // Rough estimate
    }

    // Available operations for the AI to use
    val availableOperations: List<OperationDefinition> = listOf(
        OperationDefinition(
            id = "analyze_apps",
            name = "Analyze Installed Apps",
            description = "List all installed applications with details",
            category = com.shizuku.aioperator.domain.repository.OperationCategory.ANALYSIS,
            parameters = listOf(
                OperationParameter("filter", ParameterType.STRING, "Filter: all, system, user, disabled", false, "all",
                    ParameterValidation(allowedValues = listOf("all", "system", "user", "disabled"))),
                OperationParameter("sortBy", ParameterType.STRING, "Sort by: name, size, date", false, "name",
                    ParameterValidation(allowedValues = listOf("name", "size", "date", "package")))
            ),
            requiredPermissions = listOf("android.permission.QUERY_ALL_PACKAGES"),
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false
        ),
        OperationDefinition(
            id = "analyze_storage",
            name = "Analyze Storage",
            description = "Analyze storage usage and find large files",
            category = com.shizuku.aioperator.domain.repository.OperationCategory.ANALYSIS,
            parameters = listOf(
                OperationParameter("path", ParameterType.FILE_PATH, "Path to analyze", false, "/storage/emulated/0"),
                OperationParameter("minSize", ParameterType.LONG, "Minimum file size in bytes", false, "104857600"),
                OperationParameter("maxDepth", ParameterType.INTEGER, "Maximum directory depth", false, "3")
            ),
            requiredPermissions = listOf("android.permission.READ_EXTERNAL_STORAGE"),
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false
        ),
        OperationDefinition(
            id = "check_ram",
            name = "Check RAM Usage",
            description = "Get current RAM usage statistics",
            category = com.shizuku.aioperator.domain.repository.OperationCategory.MONITORING,
            parameters = emptyList(),
            requiredPermissions = emptyList(),
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false
        ),
        OperationDefinition(
            id = "get_cpu_info",
            name = "Get CPU Information",
            description = "Get detailed CPU information",
            category = com.shizuku.aioperator.domain.repository.OperationCategory.MONITORING,
            parameters = emptyList(),
            requiredPermissions = emptyList(),
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false
        ),
        OperationDefinition(
            id = "check_shizuku",
            name = "Check Shizuku Status",
            description = "Check Shizuku installation and connection status",
            category = com.shizuku.aioperator.domain.repository.OperationCategory.DIAGNOSTIC,
            parameters = emptyList(),
            requiredPermissions = emptyList(),
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false
        ),
        OperationDefinition(
            id = "full_diagnostic",
            name = "Full System Diagnostic",
            description = "Generate complete system diagnostic report",
            category = com.shizuku.aioperator.domain.repository.OperationCategory.DIAGNOSTIC,
            parameters = listOf(
                OperationParameter("includeApps", ParameterType.BOOLEAN, "Include app analysis", false, "true"),
                OperationParameter("includeStorage", ParameterType.BOOLEAN, "Include storage analysis", false, "true"),
                OperationParameter("includeLogs", ParameterType.BOOLEAN, "Include system logs", false, "false")
            ),
            requiredPermissions = listOf("android.permission.DUMP", "android.permission.READ_EXTERNAL_STORAGE"),
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false
        ),
        OperationDefinition(
            id = "enable_app",
            name = "Enable Application",
            description = "Enable a disabled application",
            category = com.shizuku.aioperator.domain.repository.OperationCategory.MODIFICATION,
            parameters = listOf(
                OperationParameter("packageName", ParameterType.PACKAGE_NAME, "Package name of the app to enable", true)
            ),
            requiredPermissions = listOf("moe.shizuku.manager.permission.API_V23"),
            riskLevel = RiskLevel.MEDIUM,
            requiresConfirmation = true
        ),
        OperationDefinition(
            id = "disable_app",
            name = "Disable Application",
            description = "Disable an application (user-level)",
            category = com.shizuku.aioperator.domain.repository.OperationCategory.MODIFICATION,
            parameters = listOf(
                OperationParameter("packageName", ParameterType.PACKAGE_NAME, "Package name of the app to disable", true)
            ),
            requiredPermissions = listOf("moe.shizuku.manager.permission.API_V23"),
            riskLevel = RiskLevel.MEDIUM,
            requiresConfirmation = true
        ),
        OperationDefinition(
            id = "execute_adb",
            name = "Execute ADB Command",
            description = "Execute an ADB shell command via Shizuku",
            category = com.shizuku.aioperator.domain.repository.OperationCategory.ADMINISTRATION,
            parameters = listOf(
                OperationParameter("command", ParameterType.STRING, "ADB shell command to execute", true),
                OperationParameter("timeout", ParameterType.INTEGER, "Timeout in milliseconds", false, "30000")
            ),
            requiredPermissions = listOf("moe.shizuku.manager.permission.API_V23"),
            riskLevel = RiskLevel.HIGH,
            requiresConfirmation = true
        ),
        OperationDefinition(
            id = "query_appops",
            name = "Query AppOps",
            description = "Query AppOps permissions for an app",
            category = com.shizuku.aioperator.domain.repository.OperationCategory.QUERY,
            parameters = listOf(
                OperationParameter("packageName", ParameterType.PACKAGE_NAME, "Package name to query", true),
                OperationParameter("op", ParameterType.STRING, "AppOps operation (optional)", false)
            ),
            requiredPermissions = listOf("moe.shizuku.manager.permission.API_V23"),
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false
        ),
        OperationDefinition(
            id = "open_settings",
            name = "Open Android Settings",
            description = "Open a specific Android settings page",
            category = com.shizuku.aioperator.domain.repository.OperationCategory.ADMINISTRATION,
            parameters = listOf(
                OperationParameter("settingsAction", ParameterType.STRING, "Settings action to open", true,
                    ParameterValidation(allowedValues = listOf(
                        "android.settings.APPLICATION_SETTINGS",
                        "android.settings.STORAGE_SETTINGS",
                        "android.settings.BATTERY_USAGE",
                        "android.settings.MEMORY",
                        "android.settings.DEVELOPMENT_SETTINGS",
                        "android.settings.SECURITY_SETTINGS"
                    )))
            ),
            requiredPermissions = emptyList(),
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false
        )
    )
}

// Local rule-based intent processor
class LocalIntentProcessor {

    fun processMessage(
        message: ChatMessage,
        context: com.shizuku.aioperator.domain.repository.AIContext,
        repository: AIRepositoryImpl
    ): AIResponse {
        val intent = classifyIntent(message.content)
        val actions = mutableListOf<com.shizuku.aioperator.domain.model.ActionReference>()
        val response = StringBuilder()
        val suggestions = mutableListOf<String>()

        when (intent) {
            IntentType.ANALYZE_APPS -> {
                actions.add(createAction("analyze_apps", "Analyze all installed apps", mapOf("filter" to "all")))
                response.append("Analizaré todas las aplicaciones instaladas. ")
                suggestions.add("Mostrar solo apps del sistema")
                suggestions.add("Buscar apps deshabilitadas")
                suggestions.add("Ver apps por tamaño")
            }
            IntentType.SHOW_SYSTEM_APPS -> {
                actions.add(createAction("analyze_apps", "Show system apps", mapOf("filter" to "system")))
                response.append("Mostraré las aplicaciones del sistema. ")
                suggestions.add("Filtrar por habilitadas")
                suggestions.add("Ver componentes de cada app")
            }
            IntentType.FIND_DISABLED_APPS -> {
                actions.add(createAction("analyze_apps", "Find disabled apps", mapOf("filter" to "disabled")))
                response.append("Buscaré las aplicaciones deshabilitadas. ")
                suggestions.add("Habilitar apps seleccionadas")
                suggestions.add("Ver por qué fueron deshabilitadas")
            }
            IntentType.ANALYZE_STORAGE -> {
                actions.add(createAction("analyze_storage", "Analyze storage usage", mapOf()))
                response.append("Analizaré el almacenamiento del dispositivo. ")
                suggestions.add("Buscar archivos grandes")
                suggestions.add("Detectar duplicados")
                suggestions.add("Ver carpetas que más ocupan")
            }
            IntentType.FIND_LARGE_FILES -> {
                actions.add(createAction("analyze_storage", "Find large files", mapOf("minSize" to "104857600")))
                response.append("Buscaré archivos mayores a 100MB. ")
                suggestions.add("Buscar archivos > 500MB")
                suggestions.add("Ver por tipo de archivo")
            }
            IntentType.CHECK_RAM -> {
                actions.add(createAction("check_ram", "Check RAM usage", mapOf()))
                response.append("Consultaré el uso de memoria RAM. ")
                suggestions.add("Ver procesos que más RAM usan")
                suggestions.add("Ver swap")
            }
            IntentType.SHOW_CPU_INFO -> {
                actions.add(createAction("get_cpu_info", "Get CPU info", mapOf()))
                response.append("Obtendré información detallada del procesador. ")
                suggestions.add("Ver frecuencias actuales")
                suggestions.add("Ver temperatura CPU")
            }
            IntentType.EXAMINE_SERVICES -> {
                actions.add(createAction("get_system_services", "Get system services", mapOf()))
                response.append("Examinaré los servicios del sistema. ")
                suggestions.add("Ver servicios en ejecución")
                suggestions.add("Filtrar por paquete")
            }
            IntentType.CHECK_SHIZUKU_STATUS -> {
                actions.add(createAction("check_shizuku", "Check Shizuku status", mapOf()))
                response.append("Verificaré el estado de Shizuku. ")
                suggestions.add("Solicitar permisos Shizuku")
                suggestions.add("Reiniciar servicio Shizuku")
            }
            IntentType.FULL_DIAGNOSTIC -> {
                actions.add(createAction("full_diagnostic", "Full diagnostic", mapOf(
                    "includeApps" to "true",
                    "includeStorage" to "true"
                )))
                response.append("Generaré un diagnóstico completo del sistema. ")
                suggestions.add("Incluir logs del sistema")
                suggestions.add("Exportar reporte")
            }
            IntentType.ENABLE_APP -> {
                val packageName = extractPackageName(message.content)
                if (packageName != null) {
                    actions.add(createAction("enable_app", "Enable app: $packageName", mapOf("packageName" to packageName)))
                    response.append("Prepararé para habilitar la app $packageName. ")
                } else {
                    response.append("Necesito el nombre del paquete para habilitar la app. ")
                }
                suggestions.add("Ver apps deshabilitadas")
            }
            IntentType.DISABLE_APP -> {
                val packageName = extractPackageName(message.content)
                if (packageName != null) {
                    actions.add(createAction("disable_app", "Disable app: $packageName", mapOf("packageName" to packageName)))
                    response.append("Prepararé para deshabilitar la app $packageName. ")
                } else {
                    response.append("Necesito el nombre del paquete para deshabilitar la app. ")
                }
                suggestions.add("Ver apps de usuario")
            }
            IntentType.EXECUTE_ADB -> {
                val command = extractCommand(message.content)
                if (command != null) {
                    actions.add(createAction("execute_adb", "Execute: $command", mapOf("command" to command)))
                    response.append("Ejecutaré el comando ADB: $command. ")
                } else {
                    response.append("Necesito el comando ADB a ejecutar. ")
                }
                suggestions.add("Ver comandos disponibles")
            }
            IntentType.GENERATE_REPORT -> {
                actions.add(createAction("generate_report", "Generate system report", mapOf("type" to "general")))
                response.append("Generaré un informe del sistema. ")
                suggestions.add("Reporte de aplicaciones")
                suggestions.add("Reporte de almacenamiento")
                suggestions.add("Reporte de batería")
            }
            else -> {
                response.append("No entendí tu solicitud. Puedo ayudarte con: ")
                response.append("analizar apps, ver almacenamiento, consultar RAM, ")
                response.append("información CPU, estado Shizuku, diagnóstico completo, ")
                response.append("habilitar/deshabilitar apps, comandos ADB, generar reportes. ")
                suggestions.add("Analizar apps instaladas")
                suggestions.add("Ver estado del almacenamiento")
                suggestions.add("Consultar memoria RAM")
                suggestions.add("Diagnóstico completo")
            }
        }

        val assistantMessage = ChatMessage(
            role = MessageRole.ASSISTANT,
            content = response.toString(),
            metadata = MessageMetadata(
                intent = intent,
                actions = actions,
                confidence = if (intent != IntentType.UNKNOWN) 0.9f else 0.3f
            )
        )

        return AIResponse(
            message = assistantMessage,
            actions = actions,
            suggestions = suggestions
        )
    }

    private fun classifyIntent(text: String): IntentType {
        val lowerText = text.lowercase()

        return when {
            lowerText.matches(".*\\b(analiza|analizar|lista|listar|ver|muestra|mostrar).*apps?.*".toRegex()) ||
            lowerText.matches(".*\\b(aplicaciones|apps?)\\b.*".toRegex()) -> IntentType.ANALYZE_APPS

            lowerText.matches(".*\\b(sistema|system).*apps?.*".toRegex()) ||
            lowerText.matches(".*apps?.*\\b(sistema|system)\\b.*".toRegex()) -> IntentType.SHOW_SYSTEM_APPS

            lowerText.matches(".*\\b(deshabilitad|desactivad|disabled).*apps?.*".toRegex()) ||
            lowerText.matches(".*apps?.*\\b(deshabilitad|desactivad|disabled)\\b.*".toRegex()) -> IntentType.FIND_DISABLED_APPS

            lowerText.matches(".*\\b(almacenamiento|storage|espacio|disco).*\\b(analiza|analizar|ver|verificar|comprobar).*"
                .toRegex()) ||
            lowerText.matches(".*\\b(analiza|analizar).*\\b(almacenamiento|storage)\\b.*".toRegex()) -> IntentType.ANALYZE_STORAGE

            lowerText.matches(".*\\b(archivos?|files?).*\\b(grande|large|pesado|big).*"
                .toRegex()) ||
            lowerText.matches(".*\\b(busca|buscar|encuentra|encontrar).*\\b(archivos?|files?).*\\b(grande|large)\\b.*"
                .toRegex()) -> IntentType.FIND_LARGE_FILES

            lowerText.matches(".*\\b(ram|memoria|memory).*\\b(ver|verificar|comprobar|consultar|estado).*"
                .toRegex()) ||
            lowerText.matches(".*\\b(consulta|consultar).*\\b(ram|memoria|memory)\\b.*".toRegex()) -> IntentType.CHECK_RAM

            lowerText.matches(".*\\b(cpu|procesador|processor).*\\b(info|información|ver|verificar).*"
                .toRegex()) ||
            lowerText.matches(".*\\b(ver|verificar).*\\b(cpu|procesador|processor)\\b.*".toRegex()) -> IntentType.SHOW_CPU_INFO

            lowerText.matches(".*\\b(servicios?|services?).*\\b(examina|examinar|ver|verificar|lista).*"
                .toRegex()) ->
                IntentType.EXAMINE_SERVICES

            lowerText.matches(".*\\b(shizuku).*\\b(estado|status|verificar|comprobar|ver).*"
                .toRegex()) ||
            lowerText.matches(".*\\b(verificar|comprobar).*\\b(shizuku)\\b.*".toRegex()) ->
                IntentType.CHECK_SHIZUKU_STATUS

            lowerText.matches(".*\\b(diagnóstico|diagnostico|diagnostic|completo|full).*\\b(sistema|system).*"
                .toRegex()) ||
            lowerText.matches(".*\\b(diagnóstico|diagnostico|diagnostic).*\\b(completo|full).*"
                .toRegex()) -> IntentType.FULL_DIAGNOSTIC

            lowerText.matches(".*\\b(habilita|habilitar|enable|activa|activar).*\\b(app|aplicación).*"
                .toRegex()) -> IntentType.ENABLE_APP

            lowerText.matches(".*\\b(deshabilita|deshabilitar|disable|desactiva|desactivar).*\\b(app|aplicación).*"
                .toRegex()) -> IntentType.DISABLE_APP

            lowerText.matches(".*\\b(adb|comando|command|ejecuta|ejecutar|run).*"
                .toRegex()) -> IntentType.EXECUTE_ADB

            lowerText.matches(".*\\b(appops|permisos|permissions).*\\b(consulta|consultar|ver|verificar).*"
                .toRegex()) -> IntentType.QUERY_APPOPS

            lowerText.matches(".*\\b(ajustes|settings|configuración|configuracion).*\\b(abre|abrir|open).*"
                .toRegex()) -> IntentType.OPEN_SETTINGS

            lowerText.matches(".*\\b(reporte|report|informe|informe).*\\b(genera|generar|crea|crear).*"
                .toRegex()) -> IntentType.GENERATE_REPORT

            else -> IntentType.UNKNOWN
        }
    }

    private fun extractPackageName(text: String): String? {
        val patterns = listOf(
            "com\\.[a-zA-Z0-9_.]+",
            "org\\.[a-zA-Z0-9_.]+",
            "net\\.[a-zA-Z0-9_.]+",
            "io\\.[a-zA-Z0-9_.]+",
            "dev\\.[a-zA-Z0-9_.]+"
        )

        for (pattern in patterns) {
            val match = pattern.toRegex().find(text)
            if (match != null) return match.value
        }
        return null
    }

    private fun extractCommand(text: String): String? {
        val patterns = listOf(
            "(?:ejecuta|ejecutar|run|comando)\\s+(.+)".toRegex(),
            "`([^`]+)`".toRegex(),
            "\"([^\"]+)\"".toRegex()
        )

        for (pattern in patterns) {
            val match = pattern.find(text)
            if (match != null && match.groupValues.size > 1) {
                return match.groupValues[1].trim()
            }
        }
        return null
    }

    private fun createAction(
        operationId: String,
        description: String,
        parameters: Map<String, String>
    ): com.shizuku.aioperator.domain.model.ActionReference {
        val operation = repository.availableOperations.find { it.id == operationId }
        return com.shizuku.aioperator.domain.model.ActionReference(
            operationId = operationId,
            description = description,
            parameters = parameters,
            riskLevel = operation?.riskLevel ?: com.shizuku.aioperator.domain.model.RiskLevel.LOW,
            requiresConfirmation = operation?.requiresConfirmation ?: true
        )
    }
}
