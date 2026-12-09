package com.shizuku.aioperator

import android.os.Bundle
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.shizuku.aioperator.core.di.AppContainer
import com.shizuku.aioperator.core.di.getContainer
import com.shizuku.aioperator.feature.actioncenter.ActionCenterScreen
import com.shizuku.aioperator.feature.actioncenter.ActionCenterViewModel
import com.shizuku.aioperator.feature.aioperator.AIOperatorScreen
import com.shizuku.aioperator.feature.aioperator.AIOperatorViewModel
import com.shizuku.aioperator.feature.apanalyzer.AppAnalyzerScreen
import com.shizuku.aioperator.feature.apanalyzer.AppAnalyzerViewModel
import com.shizuku.aioperator.feature.commandcenter.CommandCenterScreen
import com.shizuku.aioperator.feature.commandcenter.CommandCenterViewModel
import com.shizuku.aioperator.feature.dashboard.DashboardScreen
import com.shizuku.aioperator.feature.dashboard.DashboardViewModel
import com.shizuku.aioperator.feature.history.HistoryScreen
import com.shizuku.aioperator.feature.history.HistoryViewModel
import com.shizuku.aioperator.feature.reportgenerator.ReportGeneratorScreen
import com.shizuku.aioperator.feature.reportgenerator.ReportGeneratorViewModel
import com.shizuku.aioperator.feature.settings.SettingsScreen
import com.shizuku.aioperator.feature.settings.SettingsViewModel
import com.shizuku.aioperator.feature.shizukumanager.ShizukuManagerScreen
import com.shizuku.aioperator.feature.shizukumanager.ShizukuManagerViewModel
import com.shizuku.aioperator.feature.storageanalyzer.StorageAnalyzerScreen
import com.shizuku.aioperator.feature.storageanalyzer.StorageAnalyzerViewModel
import com.shizuku.aioperator.feature.systeminspector.SystemInspectorScreen
import com.shizuku.aioperator.feature.systeminspector.SystemInspectorViewModel
import com.shizuku.aioperator.feature.systemmonitor.SystemMonitorScreen
import com.shizuku.aioperator.feature.systemmonitor.SystemMonitorViewModel
import com.shizuku.aioperator.ui.theme.Theme

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {

    private val container: AppContainer by lazy { getContainer() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val navController = rememberNavController()

            Theme {
                Scaffold(
                    bottomBar = { MainBottomBar(navController) }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Dashboard.route
                    ) {
                        composable(Screen.Dashboard.route) {
                            val screenViewModel: DashboardViewModel =
                                viewModel(factory = container.dashboardViewModelFactory)
                            DashboardScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = screenViewModel
                            )
                        }
                        composable(Screen.AIOperator.route) {
                            val screenViewModel: AIOperatorViewModel =
                                viewModel(factory = container.aiOperatorViewModelFactory)
                            AIOperatorScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = screenViewModel
                            )
                        }
                        composable(Screen.AppAnalyzer.route) {
                            val screenViewModel: AppAnalyzerViewModel =
                                viewModel(factory = container.appAnalyzerViewModelFactory)
                            AppAnalyzerScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = screenViewModel
                            )
                        }
                        composable(Screen.SystemMonitor.route) {
                            val screenViewModel: SystemMonitorViewModel =
                                viewModel(factory = container.systemMonitorViewModelFactory)
                            SystemMonitorScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = screenViewModel
                            )
                        }
                        composable(Screen.StorageAnalyzer.route) {
                            val screenViewModel: StorageAnalyzerViewModel =
                                viewModel(factory = container.storageAnalyzerViewModelFactory)
                            StorageAnalyzerScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = screenViewModel
                            )
                        }
                        composable(Screen.ShizukuManager.route) {
                            val screenViewModel: ShizukuManagerViewModel =
                                viewModel(factory = container.shizukuManagerViewModelFactory)
                            ShizukuManagerScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = screenViewModel
                            )
                        }
                        composable(Screen.ActionCenter.route) {
                            val screenViewModel: ActionCenterViewModel =
                                viewModel(factory = container.actionCenterViewModelFactory)
                            ActionCenterScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = screenViewModel
                            )
                        }
                        composable(Screen.CommandCenter.route) {
                            val screenViewModel: CommandCenterViewModel =
                                viewModel(factory = container.commandCenterViewModelFactory)
                            CommandCenterScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = screenViewModel
                            )
                        }
                        composable(Screen.History.route) {
                            val screenViewModel: HistoryViewModel =
                                viewModel(factory = container.historyViewModelFactory)
                            HistoryScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = screenViewModel
                            )
                        }
                        composable(Screen.Settings.route) {
                            val screenViewModel: SettingsViewModel =
                                viewModel(factory = container.settingsViewModelFactory)
                            SettingsScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = screenViewModel
                            )
                        }
                        composable(Screen.ReportGenerator.route) {
                            val screenViewModel: ReportGeneratorViewModel =
                                viewModel(factory = container.reportGeneratorViewModelFactory)
                            ReportGeneratorScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = screenViewModel
                            )
                        }
                        composable(Screen.SystemInspector.route) {
                            val screenViewModel: SystemInspectorViewModel =
                                viewModel(factory = container.systemInspectorViewModelFactory)
                            SystemInspectorScreen(
                                modifier = Modifier.padding(innerPadding),
                                viewModel = screenViewModel
                            )
                        }
                    }
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun enableEdgeToEdge() {
        window.statusBarColor = Color.Transparent.toArgb()
        window.navigationBarColor = Color.Transparent.toArgb()
        window.decorView.systemUiVisibility = 0
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            window.insetsController?.apply {
                systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }
}

@Composable
private fun MainBottomBar(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    NavigationBar {
        Screen.values().forEach { screen ->
            NavigationBarItem(
                selected = currentRoute == screen.route,
                onClick = {
                    navController.navigate(screen.route) {
                        popUpTo(Screen.Dashboard.route) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { screen.icon() },
                label = { Text(text = screen.label, fontSize = 10.sp) },
                alwaysShowLabel = true
            )
        }
    }
}

private enum class Screen(
    val route: String,
    val label: String,
    val icon: @Composable () -> Unit
) {
    Dashboard("dashboard", "Inicio", { Icon(Icons.Default.Dashboard, contentDescription = null) }),
    AIOperator("ai_operator", "IA", { Icon(Icons.Default.SmartToy, contentDescription = null) }),
    AppAnalyzer("app_analyzer", "Apps", { Icon(Icons.Default.Apps, contentDescription = null) }),
    SystemMonitor("system_monitor", "Sistema", { Icon(Icons.Default.Memory, contentDescription = null) }),
    StorageAnalyzer("storage_analyzer", "Almacenamiento", { Icon(Icons.Default.Storage, contentDescription = null) }),
    ShizukuManager("shizuku_manager", "Shizuku", { Icon(Icons.Default.Security, contentDescription = null) }),
    ActionCenter("action_center", "Acciones", { Icon(Icons.Default.PlayCircle, contentDescription = null) }),
    CommandCenter("command_center", "Comandos", { Icon(Icons.Default.Terminal, contentDescription = null) }),
    History("history", "Historial", { Icon(Icons.Default.History, contentDescription = null) }),
    Settings("settings", "Ajustes", { Icon(Icons.Default.Settings, contentDescription = null) }),
    ReportGenerator("report_generator", "Informes", { Icon(Icons.Default.Description, contentDescription = null) }),
    SystemInspector("system_inspector", "Inspector", { Icon(Icons.Default.BugReport, contentDescription = null) })
}
