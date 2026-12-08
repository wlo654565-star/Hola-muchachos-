package com.shizuku.aioperator.data.shizuku

import android.content.Context
import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import com.shizuku.aioperator.domain.model.ShizukuStatus
import com.shizuku.aioperator.domain.repository.Result
import com.shizuku.aioperator.domain.repository.ShizukuRepository
import com.shizuku.aioperator.domain.repository.CommandResult
import com.shizuku.aioperator.domain.repository.PermissionStatus
import com.shizuku.aioperator.domain.repository.PermissionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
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

class ShizukuRepositoryImpl(
    private val context: Context,
    private val coroutineScope: CoroutineScope
) : ShizukuRepository {

    private val _shizukuStatus = MutableStateFlow<Result<ShizukuStatus>>(Result.Loading)
    val shizukuStatus = _shizukuStatus.asStateFlow()

    private val _permissionStatus = MutableStateFlow<Result<PermissionStatus>>(Result.Loading)
    val permissionStatus = _permissionStatus.asStateFlow()

    private var binderListener: Shizuku.OnBinderReceivedListener? = null
    private var deadListener: Shizuku.OnBinderDeadListener? = null

    init {
        initializeShizuku()
    }

    private fun initializeShizuku() {
        binderListener = Shizuku.OnBinderReceivedListener {
            coroutineScope.launch {
                updateStatus()
                updatePermissionStatus()
            }
        }

        deadListener = Shizuku.OnBinderDeadListener {
            coroutineScope.launch {
                _shizukuStatus.value = Result.Success(ShizukuStatus.DISCONNECTED)
                _permissionStatus.value = Result.Success(PermissionStatus(
                    isGranted = false,
                    isRequested = false,
                    shouldShowRationale = false,
                    status = PermissionState.DENIED
                ))
            }
        }

        Shizuku.addBinderReceivedListener(binderListener!!)
        Shizuku.addBinderDeadListener(deadListener!!)

        coroutineScope.launch {
            updateStatus()
            updatePermissionStatus()
        }
    }

    override suspend fun isShizukuInstalled(): Result<Boolean> {
        return try {
            val packageManager = context.packageManager
            packageManager.getPackageInfo("moe.shizuku.manager", 0)
            Result.Success(true)
        } catch (e: PackageManager.NameNotFoundException) {
            Result.Success(false)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun isShizukuServiceRunning(): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                Result.Success(Shizuku.pingBinder())
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun checkPermission(): Result<PermissionStatus> {
        return withContext(Dispatchers.IO) {
            try {
                val permission = Shizuku.checkSelfPermission()
                val isGranted = permission == PackageManager.PERMISSION_GRANTED
                val status = when {
                    isGranted -> PermissionState.GRANTED
                    Shizuku.shouldShowRequestPermissionRationale() -> PermissionState.DENIED
                    else -> PermissionState.NOT_REQUESTED
                }
                Result.Success(PermissionStatus(
                    isGranted = isGranted,
                    isRequested = permission != PackageManager.PERMISSION_GRANTED,
                    shouldShowRationale = Shizuku.shouldShowRequestPermissionRationale(),
                    status = status
                ))
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun requestPermission(): Result<PermissionStatus> {
        return withContext(Dispatchers.IO) {
            try {
                Shizuku.requestPermission(PermissionState.GRANTED.ordinal)
                val permission = Shizuku.checkSelfPermission()
                val isGranted = permission == PackageManager.PERMISSION_GRANTED
                Result.Success(PermissionStatus(
                    isGranted = isGranted,
                    isRequested = true,
                    shouldShowRationale = Shizuku.shouldShowRequestPermissionRationale(),
                    status = if (isGranted) PermissionState.GRANTED else PermissionState.DENIED
                ))
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun connect(): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                if (!Shizuku.pingBinder()) {
                    Shizuku.start()
                }
                val connected = Shizuku.pingBinder()
                updateStatus()
                Result.Success(connected)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun disconnect(): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                Shizuku.stop()
                updateStatus()
                Result.Success(true)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override suspend fun executeCommand(command: String, timeout: Long = 30_000): Result<CommandResult> {
        return withContext(Dispatchers.IO) {
            val startTime = System.currentTimeMillis()
            try {
                if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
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

                // Read output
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

                // Read error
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

                // Wait for process with timeout
                val exitCode = try {
                    process.waitFor()
                } catch (e: Exception) {
                    process.destroy()
                    -1
                }

                val duration = System.currentTimeMillis() - startTime

                Result.Success(CommandResult(
                    exitCode = exitCode,
                    output = output.toString().trim(),
                    error = error.toString().trim(),
                    duration = duration,
                    isSuccessful = exitCode == 0
                ))
            } catch (e: Exception) {
                Result.Error(e, "Command execution failed: ${e.message}")
            }
        }
    }

    override suspend fun executeCommandAsync(command: String, callback: (CommandResult) -> Unit): Result<String> {
        val executionId = java.util.UUID.randomUUID().toString()
        coroutineScope.launch(Dispatchers.IO) {
            val result = executeCommand(command)
            callback(result.getOrElse(CommandResult(-1, "", "Execution failed", 0, false)))
        }
        return Result.Success(executionId)
    }

    override suspend fun ping(): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                Result.Success(Shizuku.pingBinder())
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    override fun observeShizukuStatus() = shizukuStatus

    override fun observePermissionStatus() = permissionStatus

    override suspend fun getShizukuVersion(): Result<String> {
        return executeCommand("shizuku --version").map { it.output.trim() }
    }

    override suspend fun getShizukuApiLevel(): Result<Int> {
        return executeCommand("shizuku --api-level").map { it.output.trim().toIntOrNull() ?: 0 }
    }

    private suspend fun updateStatus() {
        val installed = isShizukuInstalled().getOrElse(false)
        val running = isShizukuServiceRunning().getOrElse(false)
        val permission = checkPermission().getOrElse(PermissionStatus(false, false, false, PermissionState.DENIED))

        val status = when {
            !installed -> ShizukuStatus.DISCONNECTED
            !running -> ShizukuStatus.SERVICE_NOT_FOUND
            !permission.isGranted -> ShizukuStatus.PERMISSION_DENIED
            else -> ShizukuStatus.CONNECTED
        }

        _shizukuStatus.value = Result.Success(status)
        _permissionStatus.value = Result.Success(permission)
    }

    fun cleanup() {
        binderListener?.let { Shizuku.removeBinderReceivedListener(it) }
        deadListener?.let { Shizuku.removeBinderDeadListener(it) }
    }
}
