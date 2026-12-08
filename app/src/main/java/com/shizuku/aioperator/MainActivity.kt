package com.shizuku.aioperator

import android.os.Bundle
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.shizuku.aioperator.core.di.AppContainer
import com.shizuku.aioperator.core.di.getContainer
import com.shizuku.aioperator.feature.dashboard.DashboardScreen
import com.shizuku.aioperator.feature.aioperator.AIOperatorScreen
import com.shizuku.aioperator.feature.apanalyzer.AppAnalyzerScreen
import com.shizuku.aioperator.feature.systemmonitor.SystemMonitorScreen
import com.shizuku.aioperator.feature.storageanalyzer.StorageAnalyzerScreen
import com.shizuku.aioperator.feature.shizukumanager.ShizukuManagerScreen
import com.shizuku.aioperator.feature.actioncenter.ActionCenterScreen
import com.shizuku.aioperator.feature.commandcenter.CommandCenterScreen
import com.shizuku.aioperator.feature.history.HistoryScreen
import com.shizuku.aioperator.feature.settings.SettingsScreen
import com.shizuku.aioperator.feature.reportgenerator.ReportGeneratorScreen
import com.shizuku.aioperator.feature.systeminspector.SystemInspectorScreen
import com.shizuku.aioperator.ui.theme.Theme

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {

    private val container: AppContainer by lazy { getContainer(this) }
    private val viewModel: MainViewModel by viewModel { container.mainViewModelFactory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Theme {
                Scaffold(
                    bottomBar = { MainBottomBar(viewModel) }
                ) { innerPadding ->
                    NavHost(rememberNavController(), startDestination = Screen.Dashboard.route) {
                        composable(Screen.Dashboard.route) {
                            DashboardScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = container.dashboardViewModelFactory.create()
                            )
                        }
                        composable(Screen.AIOperator.route) {
                            AIOperatorScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = container.aiOperatorViewModelFactory.create()
                            )
                        }
                        composable(Screen.AppAnalyzer.route) {
                            AppAnalyzerScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = container.appAnalyzerViewModelFactory.create()
                            )
                        }
                        composable(Screen.SystemMonitor.route) {
                            SystemMonitorScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = container.systemMonitorViewModelFactory.create()
                            )
                        }
                        composable(Screen.StorageAnalyzer.route) {
                            StorageAnalyzerScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = container.storageAnalyzerViewModelFactory.create()
                            )
                        }
                        composable(Screen.ShizukuManager.route) {
                            ShizukuManagerScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = container.shizukuManagerViewModelFactory.create()
                            )
                        }
                        composable(Screen.ActionCenter.route) {
                            ActionCenterScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = container.actionCenterViewModelFactory.create()
                            )
                        }
                        composable(Screen.CommandCenter.route) {
                            CommandCenterScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = container.commandCenterViewModelFactory.create()
                            )
                        }
                        composable(Screen.History.route) {
                            HistoryScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = container.historyViewModelFactory.create()
                            )
                        }
                        composable(Screen.Settings.route) {
                            SettingsScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = container.settingsViewModelFactory.create()
                            )
                        }
                        composable(Screen.ReportGenerator.route) {
                            ReportGeneratorScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = container.reportGeneratorViewModelFactory.create()
                            )
                        }
                        composable(Screen.SystemInspector.route) {
                            SystemInspectorScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = container.systemInspectorViewModelFactory.create()
                            )
                        }
                    }
                }
            }
        }
    }

    private fun enableEdgeToEdge() {
        window.setStatusBarColor(Color.Transparent.toArgb())
        window.setNavigationBarColor(Color.Transparent.toArgb())
        window.decorView.systemUiVisibility = 0
        window.insetsController?.apply {
            systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
    }
}

@Composable
fun MainBottomBar(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val currentScreen by remember { mutableStateOf(Screen.Dashboard) }

    NavigationBar {
        Screen.values().forEach { screen ->
            NavigationBarItem(
                selected = currentScreen == screen,
                onClick = {
                    navController.navigate(screen.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { screen.icon },
                label = { Text(screen.label, fontSize = 10.sp) },
                alwaysShowLabel = true
            )
        }
    }
}

enum class Screen(val route: String, val label: String, val icon: @Composable () -> Unit) {
    Dashboard("dashboard", "Dashboard") { DashboardIcon() },
    AIOperator("ai_operator", "AI Operator") { AIOperatorIcon() },
    AppAnalyzer("app_analyzer", "App Analyzer") { AppAnalyzerIcon() },
    SystemMonitor("system_monitor", "System Monitor") { SystemMonitorIcon() },
    StorageAnalyzer("storage_analyzer", "Storage") { StorageIcon() },
    ShizukuManager("shizuku_manager", "Shizuku") { ShizukuIcon() },
    ActionCenter("action_center", "Actions") { ActionIcon() },
    CommandCenter("command_center", "Commands") { CommandIcon() },
    History("history", "History") { HistoryIcon() },
    Settings("settings", "Settings") { SettingsIcon() },
    ReportGenerator("report_generator", "Reports") { ReportIcon() },
    SystemInspector("system_inspector", "Inspector") { InspectorIcon() };

    @Composable
    fun DashboardIcon() { Icon(Icons.Default.Dashboard, contentDescription = null) }
    @Composable
    fun AIOperatorIcon() { Icon(Icons.Default.SmartToy, contentDescription = null) }
    @Composable
    fun AppAnalyzerIcon() { Icon(Icons.Default.Apps, contentDescription = null) }
    @Composable
    fun SystemMonitorIcon() { Icon(Icons.Default.Memory, contentDescription = null) }
    @Composable
    fun StorageIcon() { Icon(Icons.Default.Storage, contentDescription = null) }
    @Composable
    fun ShizukuIcon() { Icon(Icons.Default.Security, contentDescription = null) }
    @Composable
    fun ActionIcon() { Icon(Icons.Default.PlayCircle, contentDescription = null) }
    @Composable
    fun CommandIcon() { Icon(Icons.Default.Terminal, contentDescription = null) }
    @Composable
    fun HistoryIcon() { Icon(Icons.Default.History, contentDescription = null) }
    @Composable
    fun SettingsIcon() { Icon(Icons.Default.Settings, contentDescription = null) }
    @Composable
    fun ReportIcon() { Icon(Icons.Default.Description, contentDescription = null) }
    @Composable
    fun InspectorIcon() { Icon(Icons.Default.BugReport, contentDescription = null) }
}

import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.BugReport
