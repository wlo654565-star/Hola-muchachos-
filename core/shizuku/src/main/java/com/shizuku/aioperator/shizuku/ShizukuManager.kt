package com.shizuku.aioperator.shizuku

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.ParcelFileDescriptor
import com.shizuku.aioperator.domain.model.ShizukuStatus
import com.shizuku.aioperator.domain.repository.CommandResult
import com.shizuku.aioperator.domain.repository.PermissionStatus
import com.shizuku.aioperator.domain.repository.PermissionState
import com.shizuku.aioperator.domain.repository.Result
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.server.IShizukuService
import moe.shizuku.server.IRemoteProcess
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.FileDescriptor
import java.io.FileInputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.TimeUnit

class ShizukuManager(
    private val context: Context,
    private val coroutineScope: CoroutineScope
) {

    private val _status = MutableStateFlow<Result<ShizukuStatus>>(Result.Loading)
    val status = _status.asStateFlow()

    private val _permission = MutableStateFlow<Result<PermissionStatus>>(Result.Loading)
    val permission = _permission.asStateFlow()

    private val _connectionLog = MutableStateFlow<List<String>>(emptyList())
    val connectionLog = _connectionLog.asStateFlow()

    private var binderListener: Shizuku.OnBinderReceivedListener? = null
    private var deadListener: Shizuku.OnBinderDeadListener? = null

    init {
        initialize()
    }

    private fun initialize() {
        binderListener = Shizuku.OnBinderReceivedListener {
            coroutineScope.launch {
                log("Binder received")
                updateStatus()
                updatePermission()
            }
        }

        deadListener = Shizuku.OnBinderDeadListener {
            coroutineScope.launch {
                log("Binder died")
                _status.value = Result.Success(ShizukuStatus.DISCONNECTED)
                updatePermission()
            }
        }

        Shizuku.addBinderReceivedListener(binderListener!!)
        Shizuku.addBinderDeadListener(deadListener!!)

        coroutineScope.launch {
            updateStatus()
            updatePermission()
        }
    }

    suspend fun updateStatus() {
        val installed = isShizukuInstalled().getOrElse(false)
        val running = isShizukuServiceRunning().getOrElse(false)
        val perm = checkPermissionInternal()

        val newStatus = when {
            !installed -> ShizukuStatus.DISCONNECTED
            !running -> ShizukuStatus.SERVICE_NOT_FOUND
            !perm.isGranted -> ShizukuStatus.PERMISSION_DENIED
            else -> ShizukuStatus.CONNECTED
        }

        _status.value = Result.Success(newStatus)
    }

    suspend fun updatePermission() {
        val perm = checkPermissionInternal()
        _permission.value = Result.Success(perm)
    }

    private suspend fun checkPermissionInternal(): PermissionStatus {
        return withContext(Dispatchers.IO) {
            try {
                val permission = Shizuku.checkSelfPermission()
                val isGranted = permission == PackageManager.PERMISSION_GRANTED
                val status = when {
                    isGranted -> PermissionState.GRANTED
                    Shizuku.shouldShowRequestPermissionRationale() -> PermissionState.DENIED
                    else -> PermissionState.NOT_REQUESTED
                }
                PermissionStatus(
                    isGranted = isGranted,
                    isRequested = permission != PackageManager.PERMISSION_GRANTED,
                    shouldShowRationale = Shizuku.shouldShowRequestPermissionRationale(),
                    status = status
                )
            } catch (e: Exception) {
                PermissionStatus(false, false, false, PermissionState.DENIED)
            }
        }
    }

    fun isShizukuInstalled(): Result<Boolean> {
        return try {
            val pm = context.packageManager
            pm.getPackageInfo("moe.shizuku.manager", 0)
            Result.Success(true)
        } catch (e: PackageManager.NameNotFoundException) {
            Result.Success(false)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    fun isShizukuServiceRunning(): Result<Boolean> {
        return try {
            Result.Success(Shizuku.pingBinder())
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    suspend fun requestPermission(): Result<PermissionStatus> {
        return withContext(Dispatchers.IO) {
            log("Requesting Shizuku permission")
            try {
                Shizuku.requestPermission(PermissionState.GRANTED.ordinal)
                val permission = Shizuku.checkSelfPermission()
                val isGranted = permission == PackageManager.PERMISSION_GRANTED
                val status = when {
                    isGranted -> PermissionState.GRANTED
                    Shizuku.shouldShowRequestPermissionRationale() -> PermissionState.DENIED
                    else -> PermissionState.NOT_REQUESTED
                }
                val result = PermissionStatus(
                    isGranted = isGranted,
                    isRequested = true,
                    shouldShowRationale = Shizuku.shouldShowRequestPermissionRationale(),
                    status = status
                )
                log("Permission request result: ${result.status}")
                _permission.value = Result.Success(result)
                Result.Success(result)
            } catch (e: Exception) {
                log("Permission request error: ${e.message}")
                Result.Error(e)
            }
        }
    }

    suspend fun connect(): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            log("Connecting to Shizuku")
            try {
                if (!Shizuku.pingBinder()) {
                    Shizuku.start()
                }
                val connected = Shizuku.pingBinder()
                updateStatus()
                log("Connection result: $connected")
                Result.Success(connected)
            } catch (e: Exception) {
                log("Connection error: ${e.message}")
                Result.Error(e)
            }
        }
    }

    suspend fun disconnect(): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            log("Disconnecting from Shizuku")
            try {
                Shizuku.stop()
                updateStatus()
                Result.Success(true)
            } catch (e: Exception) {
                log("Disconnect error: ${e.message}")
                Result.Error(e)
            }
        }
    }

    suspend fun executeCommand(command: String, timeout: Long = 30_000): Result<CommandResult> {
        return withContext(Dispatchers.IO) {
            val startTime = System.currentTimeMillis()
            log("Executing: $command")

            try {
                if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                    log("Shizuku not available or permission denied")
                    return@withContext Result.Error(IllegalStateException("Shizuku not available or permission denied"))
                }

                val binder = Shizuku.getBinder() ?: return@withContext Result.Error(IllegalStateException("Binder is null"))
                val service = IShizukuService.Stub.asInterface(binder)
                val cmd = arrayOf("sh", "-c", command)
                val process = service.newProcess(cmd, null, "/data/local/tmp") ?: return@withContext Result.Error(IllegalStateException("Failed to create process"))

                val outPfd = ParcelFileDescriptor.fromSocket(process.getOutputSocket())
                val errPfd = ParcelFileDescriptor.fromSocket(process.getErrorSocket())

                val output = StringBuilder()
                val error = StringBuilder()

                Thread {
                    try {
                        val fis = FileInputStream(outPfd.fileDescriptor)
                        val br = BufferedReader(InputStreamReader(fis))
                        var line: String?
                        while (br.readLine().also { line = it } != null) {
                            output.append(line).append("\n")
                        }
                        br.close()
                    } catch (e: Exception) {
                        // Ignore
                    }
                }.start()

                Thread {
                    try {
                        val fis = FileInputStream(errPfd.fileDescriptor)
                        val br = BufferedReader(InputStreamReader(fis))
                        var line: String?
                        while (br.readLine().also { line = it } != null) {
                            error.append(line).append("\n")
                        }
                        br.close()
                    } catch (e: Exception) {
                        // Ignore
                    }
                }.start()

                val exitCode = try {
                    process.waitFor()
                } catch (e: Exception) {
                    process.destroy()
                    -1
                }

                val duration = System.currentTimeMillis() - startTime

                val result = CommandResult(
                    exitCode = exitCode,
                    output = output.toString().trim(),
                    error = error.toString().trim(),
                    duration = duration,
                    isSuccessful = exitCode == 0
                )

                log("Command completed: exitCode=$exitCode, duration=${duration}ms")
                Result.Success(result)
            } catch (e: Exception) {
                log("Command execution error: ${e.message}")
                Result.Error(e, "Command execution failed: ${e.message}")
            }
        }
    }

    suspend fun ping(): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                Result.Success(Shizuku.pingBinder())
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    suspend fun getShizukuVersion(): Result<String> {
        return executeCommand("shizuku --version").map { it.output.trim() }
    }

    suspend fun getShizukuApiLevel(): Result<Int> {
        return executeCommand("shizuku --api-level").map { it.output.trim().toIntOrNull() ?: 0 }
    }

    fun openShizukuApp() {
        try {
            val intent = context.packageManager.getLaunchIntentForPackage("moe.shizuku.manager")
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }
        } catch (e: Exception) {
            // Ignore
        }
    }

    fun openShizukuSettings() {
        try {
            val intent = Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            // Ignore
        }
    }

    private fun log(message: String) {
        val timestamp = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
        val logEntry = "[$timestamp] $message"
        _connectionLog.value = (_connectionLog.value + logEntry).takeLast(100)
    }

    fun clearLog() {
        _connectionLog.value = emptyList()
    }

    fun cleanup() {
        binderListener?.let { Shizuku.removeBinderReceivedListener(it) }
        deadListener?.let { Shizuku.removeBinderDeadListener(it) }
    }
}
