package com.shizuku.aioperator.domain.repository

import com.shizuku.aioperator.domain.model.ShizukuStatus
import kotlinx.coroutines.flow.Flow

interface ShizukuRepository {
    suspend fun isShizukuInstalled(): Result<Boolean>
    suspend fun isShizukuServiceRunning(): Result<Boolean>
    suspend fun checkPermission(): Result<PermissionStatus>
    suspend fun requestPermission(): Result<PermissionStatus>
    suspend fun connect(): Result<Boolean>
    suspend fun disconnect(): Result<Boolean>
    suspend fun executeCommand(command: String, timeout: Long = 30_000): Result<CommandResult>
    suspend fun executeCommandAsync(command: String, callback: (CommandResult) -> Unit): Result<String>
    suspend fun ping(): Result<Boolean>
    fun observeShizukuStatus(): Flow<Result<ShizukuStatus>>
    fun observePermissionStatus(): Flow<Result<PermissionStatus>>
    suspend fun getShizukuVersion(): Result<String>
    suspend fun getShizukuApiLevel(): Result<Int>
}

data class PermissionStatus(
    val isGranted: Boolean,
    val isRequested: Boolean,
    val shouldShowRationale: Boolean,
    val status: PermissionState
) {
    val isDenied: Boolean get() = status == PermissionState.DENIED
    val isPermanentlyDenied: Boolean get() = status == PermissionState.PERMANENTLY_DENIED
}

enum class PermissionState {
    GRANTED,
    DENIED,
    PERMANENTLY_DENIED,
    NOT_REQUESTED
}

data class CommandResult(
    val exitCode: Int,
    val output: String,
    val error: String,
    val duration: Long,
    val isSuccessful: Boolean
) {
    val combinedOutput: String get() = if (error.isNotBlank()) "ERR: $error\nOUT: $output" else output
    val formattedDuration: String get() = when {
        duration < 1000 -> "${duration}ms"
        duration < 60_000 -> String.format("%.1fs", duration / 1000.0)
        else -> String.format("%dm %ds", duration / 60_000, (duration % 60_000) / 1000)
    }
}

sealed interface Result<out T> {
    data class Success<out T>(val data: T) : Result<T>
    data class Error(val exception: Throwable, val message: String? = null) : Result<Nothing>
    object Loading : Result<Nothing>
}

fun <T> Result.Success<T>.getOrNull(): T? = data
fun <T> Result.Error.getOrNull(): T? = null
fun <T> Result.Loading.getOrNull(): T? = null

fun <T> Result<T>.isSuccess(): Boolean = this is Result.Success
fun <T> Result<T>.isError(): Boolean = this is Result.Error
fun <T> Result<T>.isLoading(): Boolean = this is Result.Loading

fun <T> Result<T>.getOrElse(default: T): T = when (this) {
    is Result.Success -> data
    else -> default
}

fun <T> Result<T>.getOrThrow(): T = when (this) {
    is Result.Success -> data
    is Result.Error -> throw exception
    is Result.Loading -> throw IllegalStateException("Result is still loading")
}

fun <T> Result<T>.onSuccess(action: (T) -> Unit): Result<T> {
    if (this is Result.Success) action(data)
    return this
}

fun <T> Result<T>.onError(action: (Throwable) -> Unit): Result<T> {
    if (this is Result.Error) action(exception)
    return this
}

fun <T, R> Result<T>.map(transform: (T) -> R): Result<R> = when (this) {
    is Result.Success -> Result.Success(transform(data))
    is Result.Error -> Result.Error(exception, message)
    is Result.Loading -> Result.Loading
}

fun <T, R> Result<T>.flatMap(transform: (T) -> Result<R>): Result<R> = when (this) {
    is Result.Success -> transform(data)
    is Result.Error -> Result.Error(exception, message)
    is Result.Loading -> Result.Loading
}
