package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.SmartFlirtViewModel
import com.example.ui.components.AgeConfirmationDialog
import com.example.ui.components.ObsidianBackdrop
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.PermissionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SmartFlirtTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VividPurple

object NavRoutes {
    const val ASSISTANT = "assistant"
    const val HISTORY = "history"
    const val PERMISSIONS = "permissions"
    const val SETTINGS = "settings"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val navTabs = listOf(
    NavTab(NavRoutes.ASSISTANT, "Assistant", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavTab(NavRoutes.HISTORY, "History", Icons.Filled.History, Icons.Outlined.History),
    NavTab(NavRoutes.PERMISSIONS, "Permissions", Icons.Filled.Security, Icons.Outlined.Security),
    NavTab(NavRoutes.SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ObsidianBlack.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(DeepPlum.toArgb()),
        )
        setContent {
            SmartFlirtTheme {
                SmartFlirtApp()
            }
        }
    }
}

@Composable
fun SmartFlirtApp(
    viewModel: SmartFlirtViewModel = viewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val history by viewModel.historyList.collectAsStateWithLifecycle()
    val isFloatingRunning by viewModel.isFloatingRunning.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: NavRoutes.ASSISTANT

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissionStatus()
    }

    if (uiState.showAgeDialog) {
        AgeConfirmationDialog(
            onConfirm = { viewModel.onConfirmAdultAge() },
            onDismiss = { viewModel.onDismissAgeDialog() },
        )
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        ObsidianBackdrop {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = DeepPlum.copy(alpha = 0.96f),
                            contentColor = TextPrimary,
                        ) {
                            navTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ElectricViolet,
                                        selectedTextColor = TextPrimary,
                                        indicatorColor = VividPurple.copy(alpha = 0.35f),
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted,
                                    ),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = DeepPlum.copy(alpha = 0.92f),
                            contentColor = TextPrimary,
                        ) {
                            navTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ElectricViolet,
                                        selectedTextColor = TextPrimary,
                                        indicatorColor = VividPurple.copy(alpha = 0.35f),
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted,
                                    ),
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        NavHost(
                            navController = navController,
                            startDestination = NavRoutes.ASSISTANT,
                        ) {
                            composable(NavRoutes.ASSISTANT) {
                                AssistantScreen(
                                    uiState = uiState,
                                    isFloatingRunning = isFloatingRunning,
                                    onConversationTextChange = viewModel::onConversationTextChange,
                                    onContextTextChange = viewModel::onContextTextChange,
                                    onClear = viewModel::onClear,
                                    onPasteAndGenerate = { viewModel.onPasteAndGenerate(context) },
                                    onCopyReply = { viewModel.onCopyReply(context) },
                                    onRegenerate = viewModel::onRegenerate,
                                    onSelectLanguage = viewModel::onSelectLanguage,
                                    onSelectMode = viewModel::onSelectMode,
                                    onSelectSituation = viewModel::onSelectSituation,
                                    onToggleFloating = { viewModel.onToggleFloatingService(context) },
                                    onBubbleAlphaChange = viewModel::onBubbleAlphaChange,
                                    onOpenPermissionsTab = { navigateToTab(NavRoutes.PERMISSIONS) },
                                    onOpenSettingsTab = { navigateToTab(NavRoutes.SETTINGS) },
                                    onDismissBanner = viewModel::dismissBanner,
                                )
                            }
                            composable(NavRoutes.HISTORY) {
                                HistoryScreen(
                                    history = history,
                                    onCopyReply = { reply -> viewModel.onCopyReply(context, reply) },
                                    onDeleteItem = viewModel::onDeleteHistoryItem,
                                    onClearAll = viewModel::onClearAllHistory,
                                )
                            }
                            composable(NavRoutes.PERMISSIONS) {
                                PermissionsScreen(
                                    uiState = uiState,
                                    onRefreshPermissions = viewModel::refreshPermissionStatus,
                                )
                            }
                            composable(NavRoutes.SETTINGS) {
                                SettingsScreen(
                                    uiState = uiState,
                                    onSetConnectionMode = viewModel::onSetConnectionMode,
                                    onSaveAgnesApiKey = viewModel::onSaveAgnesApiKey,
                                    onClearAgnesApiKey = viewModel::onClearAgnesApiKey,
                                    onBubbleAlphaChange = viewModel::onBubbleAlphaChange,
                                    onResetBubblePosition = viewModel::onResetBubblePosition,
                                    onSaveBackendConfig = viewModel::onSaveBackendConfig,
                                    onVerifyModelAvailability = viewModel::onVerifyModelAvailability,
                                    onResetAdultConfirmation = viewModel::onResetAdultConfirmation,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
