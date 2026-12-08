package com.shizuku.aioperator.feature.apanalyzer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shizuku.aioperator.domain.model.AppCategory
import com.shizuku.aioperator.domain.model.AppInfo
import com.shizuku.aioperator.domain.repository.AppRepository
import com.shizuku.aioperator.domain.repository.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers

class AppAnalyzerViewModel(
    private val appRepository: AppRepository
) : ViewModel() {

    private val _apps = MutableStateFlow<Result<List<AppInfo>>>(Result.Loading)
    val apps = _apps.asStateFlow()

    private val _filter = MutableStateFlow<AppCategory>(AppCategory.OTHER)
    val filter = _filter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _selectedApp = MutableStateFlow<AppInfo?>(null)
    val selectedApp = _selectedApp.asStateFlow()

    init {
        loadApps()
    }

    fun loadApps(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = appRepository.getAllApps(forceRefresh)
            _apps.value = result
            _isLoading.value = false
        }
    }

    fun setFilter(category: AppCategory) {
        _filter.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectApp(app: AppInfo) {
        _selectedApp.value = app
    }

    fun clearSelection() {
        _selectedApp.value = null
    }

    fun getFilteredApps(): List<AppInfo> {
        val allApps = _apps.value.getOrNull() ?: emptyList()
        val currentFilter = _filter.value
        val query = _searchQuery.value.lowercase()

        return allApps.filter { app ->
            val matchesFilter = when (currentFilter) {
                AppCategory.SYSTEM -> app.isSystemApp
                AppCategory.USER -> !app.isSystemApp
                AppCategory.DISABLED -> !app.isEnabled
                AppCategory.INSTALLER -> app.isInstallerPackage
                else -> true
            }
            val matchesSearch = query.isBlank() ||
                app.name.lowercase().contains(query) ||
                app.packageName.lowercase().contains(query)
            matchesFilter && matchesSearch
        }.sortedBy { it.name }
    }
}
