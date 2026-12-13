package com.app.ui.state

import com.app.domain.model.ActiveTimerState
import com.app.domain.model.Area
import com.app.domain.model.CalibrationMetrics
import com.app.domain.model.CarryOverMetrics
import com.app.domain.model.DashboardMetrics
import com.app.domain.model.EisenhowerBalance
import com.app.domain.model.GtdBucket
import com.app.domain.model.Project
import com.app.domain.model.SyncState
import com.app.domain.model.Task
import com.app.domain.model.TaskStatus
import com.app.domain.model.TimeSession
import com.app.domain.model.TimerMode
import com.app.domain.model.UpdateInfo
import com.app.ui.navigation.AppDestination

enum class ProjectViewMode { KANBAN, LIST }

data class MainUiState(
    val currentDestination: AppDestination = AppDestination.MY_DAY,
    val areas: List<Area> = emptyList(),
    val projects: List<Project> = emptyList(),
    val selectedProjectId: String? = null,
    val projectViewMode: ProjectViewMode = ProjectViewMode.KANBAN,
    val allTasks: List<Task> = emptyList(),
    val inboxTasks: List<Task> = emptyList(),
    val myDayTasks: List<Task> = emptyList(),
    val activeTimer: ActiveTimerState = ActiveTimerState.Idle,
    val selectedTimerMode: TimerMode = TimerMode.DEEP_WORK,
    val recentSessions: List<TimeSession> = emptyList(),
    val dashboardMetrics: DashboardMetrics = emptyDashboardMetrics(),
    val syncState: SyncState = SyncState.OfflineLocalOnly,
    val updateInfo: UpdateInfo? = null,
    val exportedPreview: String? = null,
    val feedbackMessage: String? = null,
    val isQuickCaptureOpen: Boolean = false,
)

sealed interface MainUiEvent {
    data class Navigate(val destination: AppDestination) : MainUiEvent
    data class SetQuickCaptureOpen(val open: Boolean) : MainUiEvent
    data class CaptureTask(
        val title: String,
        val estimatedMinutes: Int? = null,
        val isUrgent: Boolean = false,
        val isImportant: Boolean = false,
        val projectId: String? = null,
        val scheduleForToday: Boolean = false,
    ) : MainUiEvent
    data class ClarifyTask(
        val taskId: String,
        val bucket: GtdBucket,
        val projectId: String? = null,
    ) : MainUiEvent
    data class UpdateTaskStatus(val taskId: String, val status: TaskStatus) : MainUiEvent
    data class ToggleTaskDone(val task: Task) : MainUiEvent
    data class ToggleMit(val taskId: String) : MainUiEvent
    data class PostponeToTomorrow(val taskId: String) : MainUiEvent
    data class UpdateEisenhower(val taskId: String, val isUrgent: Boolean, val isImportant: Boolean) : MainUiEvent
    data class DeleteTask(val taskId: String) : MainUiEvent
    data class SelectProject(val projectId: String?) : MainUiEvent
    data class SetProjectViewMode(val mode: ProjectViewMode) : MainUiEvent
    data class CreateArea(val name: String, val colorHex: Long) : MainUiEvent
    data class CreateProject(val areaId: String, val name: String, val colorHex: Long) : MainUiEvent
    data class SelectTimerMode(val mode: TimerMode) : MainUiEvent
    data class StartTimer(val taskId: String, val mode: TimerMode? = null) : MainUiEvent
    data object StopTimer : MainUiEvent
    data class ConfigureSupabase(val url: String, val anonKey: String) : MainUiEvent
    data object SyncNow : MainUiEvent
    data object ExportJson : MainUiEvent
    data object ExportCsv : MainUiEvent
    data object CheckUpdates : MainUiEvent
    data object ClearFeedback : MainUiEvent
    data object ClearExportPreview : MainUiEvent
}

private fun emptyDashboardMetrics() = DashboardMetrics(
    calibration = CalibrationMetrics(0L, 0L, 0.0),
    focusByArea = emptyList(),
    eisenhowerBalance = EisenhowerBalance(0L, 0L, 0L, 0L),
    peakHours = emptyList(),
    carryOver = CarryOverMetrics(0, 0, 0.0),
    totalFocusMinutesToday = 0L,
    totalFocusMinutesWeek = 0L,
)
