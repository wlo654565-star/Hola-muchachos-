package com.shizuku.aioperator.utils

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// Context Extensions
fun Context.getStringSafe(@androidx.annotation.StringRes id: Int): String = getString(id)

fun Context.startActivitySafely(intent: Intent) {
    try {
        startActivity(intent)
    } catch (e: Exception) {
        // Ignore ActivityNotFoundException etc.
    }
}

fun Context.openSettingsScreen(settingsAction: String) {
    val intent = Intent(settingsAction)
    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
    startActivitySafely(intent)
}

fun Activity.requestPermission(
    permission: String,
    requestCode: Int,
    onResult: (Boolean) -> Unit
) {
    // Implementation would use ActivityResultContracts
}

// String Extensions
fun String.formatSize(): String {
    return try {
        val bytes = this.toLongOrNull() ?: return "0 B"
        when {
            bytes >= 1_099_511_627_776L -> String.format("%.2f TB", bytes / 1_099_511_627_776.0)
            bytes >= 1_073_741_824L -> String.format("%.2f GB", bytes / 1_073_741_824.0)
            bytes >= 1_048_576L -> String.format("%.2f MB", bytes / 1_048_576.0)
            bytes >= 1_024L -> String.format("%.2f KB", bytes / 1024.0)
            else -> "$bytes B"
        }
    } catch (e: Exception) {
        "0 B"
    }
}

fun String.truncate(maxLength: Int): String {
    return if (length > maxLength) {
        substring(0, maxLength - 3) + "..."
    } else {
        this
    }
}

fun String.isPackageName(): Boolean {
    return matches("^[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+$".toRegex())
}

// Number Extensions
fun Long.toFileSize(): String = toString().formatSize()

fun Int.toFileSize(): String = toLong().toFileSize()

fun Float.toPercentString(decimals: Int = 1): String {
    return String.format("%.${decimals}f%%", this)
}

// Coroutine Extensions
fun CoroutineScope.launchIO(block: suspend CoroutineScope.() -> Unit) {
    launch(Dispatchers.IO) { block() }
}

fun CoroutineScope.launchMain(block: suspend CoroutineScope.() -> Unit) {
    launch(Dispatchers.Main) { block() }
}

// Result Extensions
inline fun <T> com.shizuku.aioperator.domain.repository.Result<T>.onSuccess(action: (T) -> Unit) {
    if (this is com.shizuku.aioperator.domain.repository.Result.Success) {
        action(data)
    }
}

inline fun <T> com.shizuku.aioperator.domain.repository.Result<T>.onError(action: (Throwable) -> Unit) {
    if (this is com.shizuku.aioperator.domain.repository.Result.Error) {
        action(exception)
    }
}

inline fun <T> com.shizuku.aioperator.domain.repository.Result<T>.getOrNull(): T? {
    return if (this is com.shizuku.aioperator.domain.repository.Result.Success) data else null
}

inline fun <T> com.shizuku.aioperator.domain.repository.Result<T>.getOrElse(default: T): T {
    return if (this is com.shizuku.aioperator.domain.repository.Result.Success) data else default
}

inline fun <T> com.shizuku.aioperator.domain.repository.Result<T>.getOrThrow(): T {
    return if (this is com.shizuku.aioperator.domain.repository.Result.Success) data else throw (this as com.shizuku.aioperator.domain.repository.Result.Error).exception
}

// Permission Check
fun Context.hasPermission(permission: String): Boolean {
    return ContextCompat.checkSelfPermission(this, permission) == android.content.pm.PackageManager.PERMISSION_GRANTED
}

fun Context.isAtLeast(version: Int): Boolean = Build.VERSION.SDK_INT >= version

// Intent Helpers
fun Intent.openAppSettings(packageName: String): Intent {
    return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.parse("package:$packageName")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
}

// Time Formatting
fun Long.formatRelativeTime(): String {
    val now = System.currentTimeMillis()
    val diff = now - this
    return when {
        diff < 60_000 -> "Hace ${diff / 1000}s"
        diff < 3_600_000 -> "Hace ${diff / 60_000}min"
        diff < 86_400_000 -> "Hace ${diff / 3_600_000}h"
        diff < 604_800_000 -> "Hace ${diff / 86_400_000}d"
        else -> android.text.format.DateFormat.format("dd/MM/yyyy", this).toString()
    }
}

fun Long.formatFullDate(): String {
    return android.text.format.DateFormat.format("dd/MM/yyyy HH:mm:ss", this).toString()
}
