package com.shizuku.aioperator.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shizuku.aioperator.core.security.SecurityManager
import com.shizuku.aioperator.domain.model.RiskLevel
import com.shizuku.aioperator.domain.repository.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers

class SettingsViewModel(
    private val securityManager: SecurityManager
) : ViewModel() {

    private val _theme = MutableStateFlow<ThemeMode>(ThemeMode.SYSTEM)
    val theme = _theme.asStateFlow()

    private val _useLocalMode = MutableStateFlow(true)
    val useLocalMode = _useLocalMode.asStateFlow()

    private val _autoConnect = MutableStateFlow(true)
    val autoConnect = _autoConnect.asStateFlow()

    private val _notifications = MutableStateFlow(true)
    val notifications = _notifications.asStateFlow()

    private val _securityPrefs = MutableStateFlow<SecurityManager.SecurityPreferences>(
        securityManager.getSecurityPreferences()
    )
    val securityPrefs = _securityPrefs.asStateFlow()

    private val _encryptionStatus = MutableStateFlow<SecurityManager.EncryptionStatus>(
        securityManager.getEncryptionStatus()
    )
    val encryptionStatus = _encryptionStatus.asStateFlow()

    init {
        loadSettings()
    }

    private fun loadSettings() {
        // Load from DataStore/SharedPreferences
    }

    fun setTheme(mode: ThemeMode) {
        _theme.value = mode
        // Save to DataStore
    }

    fun setUseLocalMode(enabled: Boolean) {
        _useLocalMode.value = enabled
        // Save to DataStore
    }

    fun setAutoConnect(enabled: Boolean) {
        _autoConnect.value = enabled
        // Save to DataStore
    }

    fun setNotifications(enabled: Boolean) {
        _notifications.value = enabled
        // Save to DataStore
    }

    fun updateSecurityPreferences(prefs: SecurityManager.SecurityPreferences) {
        _securityPrefs.value = prefs
        securityManager.saveSecurityPreferences(prefs)
    }

    fun clearAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            // Clear database, prefs, etc.
        }
    }
}

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}
