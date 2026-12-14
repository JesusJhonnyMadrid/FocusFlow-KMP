package com.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.domain.model.ThemeMode
import com.app.ui.components.ActiveTimerBar
import com.app.ui.components.QuickCaptureDialog
import com.app.ui.navigation.AppDestination
import com.app.ui.screens.DashboardContent
import com.app.ui.screens.InboxContent
import com.app.ui.screens.MatrixContent
import com.app.ui.screens.MyDayContent
import com.app.ui.screens.ProjectsKanbanContent
import com.app.ui.screens.SettingsContent
import com.app.ui.screens.TimerContent
import com.app.ui.state.MainAppViewModel
import com.app.ui.state.MainUiEvent
import com.app.ui.state.MainUiState
import com.app.ui.theme.FocusFlowTheme
import org.koin.compose.koinInject

@Composable
fun FocusFlowApp(
    isWindowVisible: Boolean = true,
    viewModel: MainAppViewModel = koinInject(),
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.onEvent(MainUiEvent.ClearFeedback)
    }

    FocusFlowTheme(appearance = state.appearance) {
        FocusFlowShell(
            state = state,
            isWindowVisible = isWindowVisible,
            snackbarHostState = snackbarHostState,
            onEvent = viewModel::onEvent,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FocusFlowShell(
    state: MainUiState,
    isWindowVisible: Boolean,
    snackbarHostState: SnackbarHostState,
    onEvent: (MainUiEvent) -> Unit,
) {
    val isLight = state.appearance.themeMode == ThemeMode.LIGHT
    val dayNightIcon = if (isLight) Icons.Outlined.DarkMode else Icons.Outlined.LightMode
    val dayNightLabel = if (isLight) "Modo Noche" else "Modo Día"

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 760.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (!useRail) {
                    TopAppBar(
                        title = {
                            Text(
                                text = "Tasks and Projects · ${state.currentDestination.label}",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        actions = {
                            IconButton(onClick = { onEvent(MainUiEvent.ToggleDayNight) }) {
                                Icon(imageVector = dayNightIcon, contentDescription = dayNightLabel)
                            }
                            IconButton(onClick = { onEvent(MainUiEvent.Navigate(AppDestination.MATRIX)) }) {
                                Icon(
                                    imageVector = AppDestination.MATRIX.icon,
                                    contentDescription = AppDestination.MATRIX.label,
                                )
                            }
                            IconButton(onClick = { onEvent(MainUiEvent.Navigate(AppDestination.SETTINGS)) }) {
                                Icon(
                                    imageVector = AppDestination.SETTINGS.icon,
                                    contentDescription = AppDestination.SETTINGS.label,
                                )
                            }
                        },
                    )
                }
            },
            floatingActionButton = {
                FloatingActionButton(onClick = { onEvent(MainUiEvent.SetQuickCaptureOpen(true)) }) {
                    Icon(Icons.Default.Add, contentDescription = "Captura rápida")
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        val mobileTabs = listOf(
                            AppDestination.MY_DAY,
                            AppDestination.INBOX,
                            AppDestination.PROJECTS,
                            AppDestination.TIMER,
                            AppDestination.DASHBOARD,
                        )
                        mobileTabs.forEach { dest ->
                            NavigationBarItem(
                                selected = state.currentDestination == dest,
                                onClick = { onEvent(MainUiEvent.Navigate(dest)) },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail {
                        AppDestination.entries.forEach { dest ->
                            NavigationRailItem(
                                selected = state.currentDestination == dest,
                                onClick = { onEvent(MainUiEvent.Navigate(dest)) },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = { onEvent(MainUiEvent.ToggleDayNight) },
                            modifier = Modifier.padding(bottom = 12.dp),
                        ) {
                            Icon(imageVector = dayNightIcon, contentDescription = dayNightLabel)
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    ActiveTimerBar(
                        timerState = state.activeTimer,
                        isWindowVisible = isWindowVisible,
                        onStopClick = { onEvent(MainUiEvent.StopTimer) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        DestinationHost(state, isWindowVisible, onEvent)
                    }
                }
            }
        }
    }

    if (state.isQuickCaptureOpen) {
        QuickCaptureDialog(
            onDismiss = { onEvent(MainUiEvent.SetQuickCaptureOpen(false)) },
            onCapture = { title, estimate, urgent, important, dueDateIso ->
                onEvent(
                    MainUiEvent.CaptureTask(
                        title = title,
                        estimatedMinutes = estimate,
                        isUrgent = urgent,
                        isImportant = important,
                        dueDateIso = dueDateIso,
                    ),
                )
            },
        )
    }
}

@Composable
private fun DestinationHost(
    state: MainUiState,
    isWindowVisible: Boolean,
    onEvent: (MainUiEvent) -> Unit,
) {
    when (state.currentDestination) {
        AppDestination.MY_DAY -> MyDayContent(state.myDayTasks, state.dueAlerts, state.activeTimer, onEvent)
        AppDestination.INBOX -> InboxContent(state.inboxTasks, state.projects, state.activeTimer, onEvent)
        AppDestination.PROJECTS -> ProjectsKanbanContent(
            areas = state.areas,
            projects = state.projects,
            selectedProjectId = state.selectedProjectId,
            viewMode = state.projectViewMode,
            selectedCalendarDateIso = state.selectedCalendarDateIso,
            milestones = state.milestones,
            allTasks = state.allTasks,
            activeTimer = state.activeTimer,
            onEvent = onEvent,
        )
        AppDestination.MATRIX -> MatrixContent(state.allTasks, state.activeTimer, onEvent)
        AppDestination.TIMER -> TimerContent(
            activeTimer = state.activeTimer,
            selectedMode = state.selectedTimerMode,
            allTasks = state.allTasks,
            recentSessions = state.recentSessions,
            isWindowVisible = isWindowVisible,
            onEvent = onEvent,
        )
        AppDestination.DASHBOARD -> DashboardContent(state.dashboardMetrics)
        AppDestination.SETTINGS -> SettingsContent(
            appVersion = state.appVersion,
            appearance = state.appearance,
            dueAlertsCount = state.dueAlerts.size,
            syncState = state.syncState,
            updateInfo = state.updateInfo,
            exportedPreview = state.exportedPreview,
            onEvent = onEvent,
        )
    }
}
