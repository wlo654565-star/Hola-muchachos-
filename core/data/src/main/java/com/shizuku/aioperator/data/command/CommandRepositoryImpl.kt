package com.shizuku.aioperator.data.command

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.shizuku.aioperator.domain.model.ActionStatus
import com.shizuku.aioperator.domain.model.OperationDefinition
import com.shizuku.aioperator.domain.model.OperationExecution
import com.shizuku.aioperator.domain.model.OperationResult
import com.shizuku.aioperator.domain.model.RiskLevel
import com.shizuku.aioperator.domain.model.ValidationResult
import com.shizuku.aioperator.domain.repository.CommandRepository
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.data.shizuku.ShizukuRepositoryImpl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.lang.reflect.Type
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class CommandRepositoryImpl(
    private val context: Context,
    private val shizukuRepository: ShizukuRepositoryImpl
) : CommandRepository {

    private val _whitelistedOperations = MutableStateFlow<Result<List<OperationDefinition>>>(Result.Loading)
    private val _executionHistory = MutableStateFlow<Result<List<OperationExecution>>>(Result.Loading)

    private val whitelist = ConcurrentHashMap<String, OperationDefinition>()
    private val executionHistory = mutableListOf<OperationExecution>()
    private val executionCounter = AtomicLong(0)
    private val prefs: SharedPreferences
    private val gson = Gson()
    private val historyType: Type = object : TypeToken<List<OperationExecution>>() {}.type

    init {
        prefs = context.getSharedPreferences("command_center", Context.MODE_PRIVATE)
        loadWhitelist()
        loadHistory()
        initializeDefaultWhitelist()
    }

    private fun initializeDefaultWhitelist() {
        if (whitelist.isEmpty()) {
            val defaultOps = listOf(
                OperationDefinition(
                    id = "analyze_apps",
                    name = "Analyze Installed Apps",
                    description = "List all installed applications with details",
                    category = com.shizuku.aioperator.domain.repository.OperationCategory.ANALYSIS,
                    parameters = listOf(
                        com.shizuku.aioperator.domain.repository.OperationParameter(
                            "filter", com.shizuku.aioperator.domain.repository.ParameterType.STRING,
                            "Filter: all, system, user, disabled", false, "all",
                            com.shizuku.aioperator.domain.repository.ParameterValidation(allowedValues = listOf("all", "system", "user", "disabled"))
                        ),
                        com.shizuku.aioperator.domain.repository.OperationParameter(
                            "sortBy", com.shizuku.aioperator.domain.repository.ParameterType.STRING,
                            "Sort by: name, size, date", false, "name",
                            com.shizuku.aioperator.domain.repository.ParameterValidation(allowedValues = listOf("name", "size", "date", "package"))
                        )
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
                        com.shizuku.aioperator.domain.repository.OperationParameter(
                            "path", com.shizuku.aioperator.domain.repository.ParameterType.FILE_PATH,
                            "Path to analyze", false, "/storage/emulated/0"
                        ),
                        com.shizuku.aioperator.domain.repository.OperationParameter(
                            "minSize", com.shizuku.aioperator.domain.repository.ParameterType.LONG,
                            "Minimum file size in bytes", false, "104857600"
                        ),
                        com.shizuku.aioperator.domain.repository.OperationParameter(
                            "maxDepth", com.shizuku.aioperator.domain.repository.ParameterType.INTEGER,
                            "Maximum directory depth", false, "3"
                        )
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
                        com.shizuku.aioperator.domain.repository.OperationParameter(
                            "includeApps", com.shizuku.aioperator.domain.repository.ParameterType.BOOLEAN,
                            "Include app analysis", false, "true"
                        ),
                        com.shizuku.aioperator.domain.repository.OperationParameter(
                            "includeStorage", com.shizuku.aioperator.domain.repository.ParameterType.BOOLEAN,
                            "Include storage analysis", false, "true"
                        ),
                        com.shizuku.aioperator.domain.repository.OperationParameter(
                            "includeLogs", com.shizuku.aioperator.domain.repository.ParameterType.BOOLEAN,
                            "Include system logs", false, "false"
                        )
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
                        com.shizuku.aioperator.domain.repository.OperationParameter(
                            "packageName", com.shizuku.aioperator.domain.repository.ParameterType.PACKAGE_NAME,
                            "Package name of the app to enable", true
                        )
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
                        com.shizuku.aioperator.domain.repository.OperationParameter(
                            "packageName", com.shizuku.aioperator.domain.repository.ParameterType.PACKAGE_NAME,
                            "Package name of the app to disable", true
                        )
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
                        com.shizuku.aioperator.domain.repository.OperationParameter(
                            "command", com.shizuku.aioperator.domain.repository.ParameterType.STRING,
                            "ADB shell command to execute", true
                        ),
                        com.shizuku.aioperator.domain.repository.OperationParameter(
                            "timeout", com.shizuku.aioperator.domain.repository.ParameterType.INTEGER,
                            "Timeout in milliseconds", false, "30000"
                        )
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
                        com.shizuku.aioperator.domain.repository.OperationParameter(
                            "packageName", com.shizuku.aioperator.domain.repository.ParameterType.PACKAGE_NAME,
                            "Package name to query", true
                        ),
                        com.shizuku.aioperator.domain.repository.OperationParameter(
                            "op", com.shizuku.aioperator.domain.repository.ParameterType.STRING,
                            "AppOps operation (optional)", false
                        )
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
                        com.shizuku.aioperator.domain.repository.OperationParameter(
                            "settingsAction", com.shizuku.aioperator.domain.repository.ParameterType.STRING,
                            "Settings action to open", true,
                            com.shizuku.aioperator.domain.repository.ParameterValidation(allowedValues = listOf(
                                "android.settings.APPLICATION_SETTINGS",
                                "android.settings.STORAGE_SETTINGS",
                                "android.settings.BATTERY_USAGE",
                                "android.settings.MEMORY",
                                "android.settings.DEVELOPMENT_SETTINGS",
                                "android.settings.SECURITY_SETTINGS"
                            ))
                        )
                    ),
                    requiredPermissions = emptyList(),
                    riskLevel = RiskLevel.LOW,
                    requiresConfirmation = false
                ),
                OperationDefinition(
                    id = "get_system_services",
                    name = "Get System Services",
                    description = "List all system services",
                    category = com.shizuku.aioperator.domain.repository.OperationCategory.QUERY,
                    parameters = emptyList(),
                    requiredPermissions = emptyList(),
                    riskLevel = RiskLevel.LOW,
                    requiresConfirmation = false
                )
            )

            defaultOps.forEach { whitelist[it.id] = it }
            saveWhitelist()
            _whitelistedOperations.value = Result.Success(whitelist.values.toList())
        }
    }

    private fun loadWhitelist() {
        val json = prefs.getString("whitelist", null)
        if (json != null) {
            try {
                val list = gson.fromJson(json, Array<OperationDefinition>::class.java).toList()
                list.forEach { whitelist[it.id] = it }
            } catch (e: Exception) {
                // Ignore, will use defaults
            }
        }
    }

    private fun saveWhitelist() {
        val json = gson.toJson(whitelist.values.toList())
        prefs.edit().putString("whitelist", json).apply()
    }

    private fun loadHistory() {
        val json = prefs.getString("history", null)
        if (json != null) {
            try {
                val list = gson.fromJson(json, historyType)
                if (list != null) {
                    executionHistory.addAll(list)
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
        _executionHistory.value = Result.Success(executionHistory.toList())
    }

    private fun saveHistory() {
        val json = gson.toJson(executionHistory.take(500))
        prefs.edit().putString("history", json).apply()
    }

    override suspend fun getWhitelistedOperations(): Result<List<OperationDefinition>> {
        return withContext(Dispatchers.IO) {
            Result.Success(whitelist.values.toList().sortedBy { it.name })
        }
    }

    override suspend fun executeOperation(
        operationId: String,
        parameters: Map<String, String>,
        confirmationToken: String? = null
    ): Result<OperationResult> {
        return withContext(Dispatchers.IO) {
            val operation = whitelist[operationId]
                ?: return@withContext Result.Error(IllegalArgumentException("Operation not found: $operationId"))

            val validation = validateOperationInternal(operation, parameters)
            if (!validation.isValid) {
                return@withContext Result.Error(IllegalArgumentException("Validation failed: ${validation.errors.joinToString(", ")}"))
            }

            if (operation.requiresConfirmation && (confirmationToken == null || confirmationToken != "confirmed")) {
                return@withContext Result.Error(IllegalStateException("Operation requires confirmation"))
            }

            val executionId = java.util.UUID.randomUUID().toString()
            val startedAt = System.currentTimeMillis()

            val execution = OperationExecution(
                executionId = executionId,
                operationId = operationId,
                operationName = operation.name,
                parameters = parameters,
                status = ActionStatus.EXECUTING,
                output = "",
                error = null,
                riskLevel = operation.riskLevel,
                startedAt = startedAt,
                completedAt = 0,
                duration = 0
            )

            executionHistory.add(0, execution)
            if (executionHistory.size > 500) executionHistory.removeLast()
            saveHistory()
            _executionHistory.value = Result.Success(executionHistory.toList())

            try {
                val result = executeOperationInternal(operation, parameters)
                val completedAt = System.currentTimeMillis()
                val duration = completedAt - startedAt

                val finalExecution = execution.copy(
                    status = if (result.isSuccessful) ActionStatus.SUCCESS else ActionStatus.FAILED,
                    output = result.output,
                    error = result.error,
                    completedAt = completedAt,
                    duration = duration
                )

                executionHistory[0] = finalExecution
                saveHistory()
                _executionHistory.value = Result.Success(executionHistory.toList())

                Result.Success(OperationResult(
                    executionId = executionId,
                    operationId = operationId,
                    status = finalExecution.status,
                    output = result.output,
                    error = result.error,
                    startedAt = startedAt,
                    completedAt = completedAt,
                    duration = duration,
                    riskLevel = operation.riskLevel,
                    parameters = parameters
                ))
            } catch (e: Exception) {
                val completedAt = System.currentTimeMillis()
                val duration = completedAt - startedAt

                val finalExecution = execution.copy(
                    status = ActionStatus.FAILED,
                    output = "",
                    error = e.message,
                    completedAt = completedAt,
                    duration = duration
                )

                executionHistory[0] = finalExecution
                saveHistory()
                _executionHistory.value = Result.Success(executionHistory.toList())

                Result.Success(OperationResult(
                    executionId = executionId,
                    operationId = operationId,
                    status = ActionStatus.FAILED,
                    output = "",
                    error = e.message,
                    startedAt = startedAt,
                    completedAt = completedAt,
                    duration = duration,
                    riskLevel = operation.riskLevel,
                    parameters = parameters
                ))
            }
        }
    }

    private fun executeOperationInternal(
        operation: OperationDefinition,
        parameters: Map<String, String>
    ): com.shizuku.aioperator.domain.repository.CommandResult {
        return when (operation.id) {
            "analyze_apps" -> {
                // This would delegate to AppRepository
                shizukuRepository.executeCommand("pm list packages -f")
            }
            "analyze_storage" -> {
                val path = parameters["path"] ?: "/storage/emulated/0"
                val minSize = parameters["minSize"]?.toLongOrNull() ?: 100_000_000
                shizukuRepository.executeCommand("find '$path' -type f -size +${minSize}c -exec ls -lh {} \\; 2>/dev/null | head -50")
            }
            "check_ram" -> {
                shizukuRepository.executeCommand("cat /proc/meminfo")
            }
            "get_cpu_info" -> {
                shizukuRepository.executeCommand("cat /proc/cpuinfo")
            }
            "check_shizuku" -> {
                shizukuRepository.executeCommand("shizuku --version && shizuku --api-level")
            }
            "full_diagnostic" -> {
                val output = StringBuilder()
                output.append("=== SYSTEM DIAGNOSTIC ===\n")
                output.append("Date: ${java.text.SimpleDateFormat().format(java.util.Date())}\n\n")

                output.append("--- DEVICE INFO ---\n")
                output.append(shizukuRepository.executeCommand("getprop ro.product.model && getprop ro.build.version.release && getprop ro.build.id").output)

                output.append("\n--- MEMORY ---\n")
                output.append(shizukuRepository.executeCommand("cat /proc/meminfo").output)

                output.append("\n--- CPU ---\n")
                output.append(shizukuRepository.executeCommand("cat /proc/cpuinfo | head -20").output)

                output.append("\n--- STORAGE ---\n")
                output.append(shizukuRepository.executeCommand("df -h").output)

                output.append("\n--- BATTERY ---\n")
                output.append(shizukuRepository.executeCommand("dumpsys battery").output)

                output.append("\n--- PACKAGES ---\n")
                output.append(shizukuRepository.executeCommand("pm list packages | wc -l").output)

                com.shizuku.aioperator.domain.repository.CommandResult(
                    exitCode = 0,
                    output = output.toString(),
                    error = "",
                    duration = 0,
                    isSuccessful = true
                )
            }
            "enable_app" -> {
                val packageName = parameters["packageName"] ?: return com.shizuku.aioperator.domain.repository.CommandResult(-1, "", "Package name required", 0, false)
                shizukuRepository.executeCommand("pm enable $packageName")
            }
            "disable_app" -> {
                val packageName = parameters["packageName"] ?: return com.shizuku.aioperator.domain.repository.CommandResult(-1, "", "Package name required", 0, false)
                shizukuRepository.executeCommand("pm disable-user $packageName")
            }
            "execute_adb" -> {
                val command = parameters["command"] ?: return com.shizuku.aioperator.domain.repository.CommandResult(-1, "", "Command required", 0, false)
                val timeout = parameters["timeout"]?.toLongOrNull() ?: 30_000
                shizukuRepository.executeCommand(command, timeout)
            }
            "query_appops" -> {
                val packageName = parameters["packageName"] ?: return com.shizuku.aioperator.domain.repository.CommandResult(-1, "", "Package name required", 0, false)
                val op = parameters["op"] ?: ""
                if (op.isNotBlank()) {
                    shizukuRepository.executeCommand("cmd appops get $packageName $op")
                } else {
                    shizukuRepository.executeCommand("cmd appops get $packageName")
                }
            }
            "open_settings" -> {
                val action = parameters["settingsAction"] ?: return com.shizuku.aioperator.domain.repository.CommandResult(-1, "", "Settings action required", 0, false)
                shizukuRepository.executeCommand("am start -a $action")
            }
            "get_system_services" -> {
                shizukuRepository.executeCommand("service list")
            }
            else -> com.shizuku.aioperator.domain.repository.CommandResult(-1, "", "Unknown operation", 0, false)
        }
    }

    private fun validateOperationInternal(
        operation: OperationDefinition,
        parameters: Map<String, String>
    ): ValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val missingPermissions = mutableListOf<String>()

        for (param in operation.parameters) {
            val value = parameters[param.name]
            if (param.isRequired && (value == null || value.isBlank())) {
                errors.add("Required parameter missing: ${param.name}")
            }
            if (value != null) {
                param.validation?.let { validation ->
                    when (param.type) {
                        com.shizuku.aioperator.domain.repository.ParameterType.INTEGER -> {
                            value.toIntOrNull()?.let { intVal ->
                                validation.minValue?.toIntOrNull()?.let { if (intVal < it) errors.add("${param.name} must be >= $it") }
                                validation.maxValue?.toIntOrNull()?.let { if (intVal > it) errors.add("${param.name} must be <= $it") }
                            } ?: errors.add("${param.name} must be an integer")
                        }
                        com.shizuku.aioperator.domain.repository.ParameterType.LONG -> {
                            value.toLongOrNull()?.let { longVal ->
                                validation.minValue?.toLongOrNull()?.let { if (longVal < it) errors.add("${param.name} must be >= $it") }
                                validation.maxValue?.toLongOrNull()?.let { if (longVal > it) errors.add("${param.name} must be <= $it") }
                            } ?: errors.add("${param.name} must be a long")
                        }
                        com.shizuku.aioperator.domain.repository.ParameterType.STRING -> {
                            if (value.length < validation.minLength) errors.add("${param.name} too short (min ${validation.minLength})")
                            if (value.length > validation.maxLength) errors.add("${param.name} too long (max ${validation.maxLength})")
                            validation.pattern?.let { pattern ->
                                if (!value.matches(pattern.toRegex())) errors.add("${param.name} doesn't match pattern")
                            }
                            validation.allowedValues?.let { allowed ->
                                if (value !in allowed) errors.add("${param.name} must be one of: ${allowed.joinToString(", ")}")
                            }
                        }
                    }
                }
            }
        }

        for (perm in operation.requiredPermissions) {
            // Check if permission is available via Shizuku
            if (perm == "moe.shizuku.manager.permission.API_V23") {
                val shizukuStatus = shizukuRepository.observeShizukuStatus().value?.getOrNull()
                if (shizukuStatus != com.shizuku.aioperator.domain.model.ShizukuStatus.CONNECTED) {
                    missingPermissions.add(perm)
                }
            }
        }

        return ValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings,
            missingPermissions = missingPermissions,
            estimatedRisk = operation.riskLevel,
            requiresConfirmation = operation.requiresConfirmation
        )
    }

    override suspend fun validateOperation(operationId: String, parameters: Map<String, String>): Result<ValidationResult> {
        return withContext(Dispatchers.IO) {
            val operation = whitelist[operationId]
                ?: return@withContext Result.Error(IllegalArgumentException("Operation not found: $operationId"))
            Result.Success(validateOperationInternal(operation, parameters))
        }
    }

    override suspend fun getOperationHistory(limit: Int = 100): Result<List<OperationExecution>> {
        return withContext(Dispatchers.IO) {
            Result.Success(executionHistory.take(limit))
        }
    }

    override suspend fun addToWhitelist(operation: OperationDefinition): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            whitelist[operation.id] = operation
            saveWhitelist()
            _whitelistedOperations.value = Result.Success(whitelist.values.toList())
            Result.Success(true)
        }
    }

    override suspend fun removeFromWhitelist(operationId: String): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            if (whitelist.remove(operationId) != null) {
                saveWhitelist()
                _whitelistedOperations.value = Result.Success(whitelist.values.toList())
                Result.Success(true)
            } else {
                Result.Error(IllegalArgumentException("Operation not found: $operationId"))
            }
        }
    }

    override suspend fun updateWhitelistOperation(operation: OperationDefinition): Result<Boolean> {
        return addToWhitelist(operation)
    }

    override suspend fun getExecutionLog(executionId: String): Result<OperationExecution> {
        return withContext(Dispatchers.IO) {
            executionHistory.find { it.executionId == executionId }
                ?.let { Result.Success(it) }
                ?: Result.Error(IllegalArgumentException("Execution not found: $executionId"))
        }
    }

    override fun observeWhitelistedOperations() = _whitelistedOperations.asStateFlow()
    override fun observeExecutionHistory() = _executionHistory.asStateFlow()

    override suspend fun cancelOperation(executionId: String): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            executionHistory.find { it.executionId == executionId }?.let { execution ->
                if (execution.status == ActionStatus.EXECUTING || execution.status == ActionStatus.PENDING) {
                    val updated = execution.copy(status = ActionStatus.CANCELLED)
                    val index = executionHistory.indexOf(execution)
                    if (index >= 0) {
                        executionHistory[index] = updated
                        saveHistory()
                        _executionHistory.value = Result.Success(executionHistory.toList())
                    }
                    Result.Success(true)
                } else {
                    Result.Error(IllegalStateException("Operation not cancellable"))
                }
            } ?: Result.Error(IllegalArgumentException("Execution not found: $executionId"))
        }
    }

    override suspend fun retryOperation(executionId: String): Result<OperationResult> {
        return withContext(Dispatchers.IO) {
            executionHistory.find { it.executionId == executionId }?.let { execution ->
                executeOperation(execution.operationId, execution.parameters)
            } ?: Result.Error(IllegalArgumentException("Execution not found: $executionId"))
        }
    }
}
