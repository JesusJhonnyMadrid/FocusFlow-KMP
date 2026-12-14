package com.app.ui.state

import com.app.data.local.DatabaseSeeder
import com.app.data.sync.SupabaseConfig
import com.app.data.sync.SupabaseSyncGateway
import com.app.domain.model.TaskStatus
import com.app.domain.model.ThemeMode
import com.app.domain.repository.AppearanceRepository
import com.app.domain.repository.AreaRepository
import com.app.domain.repository.BackupExporter
import com.app.domain.repository.MetricsRepository
import com.app.domain.repository.NotificationDispatcher
import com.app.domain.repository.ProjectRepository
import com.app.domain.repository.TaskRepository
import com.app.domain.repository.TimeSessionRepository
import com.app.domain.repository.UpdateChecker
import com.app.domain.usecase.CaptureInboxTaskUseCase
import com.app.domain.usecase.ClarifyTaskUseCase
import com.app.domain.usecase.CreateAreaUseCase
import com.app.domain.usecase.CreateMilestoneUseCase
import com.app.domain.usecase.CreateProjectUseCase
import com.app.domain.usecase.EvaluateDueTasksUseCase
import com.app.domain.usecase.PostponeTaskToTomorrowUseCase
import com.app.domain.usecase.StartTimerUseCase
import com.app.domain.usecase.StopTimerUseCase
import com.app.domain.usecase.ToggleMitUseCase
import com.app.domain.usecase.UpdateEisenhowerFlagsUseCase
import com.app.domain.usecase.UpdateTaskStatusUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.days

class MainAppViewModel(
    private val areaRepository: AreaRepository,
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository,
    private val timeSessionRepository: TimeSessionRepository,
    private val metricsRepository: MetricsRepository,
    private val appearanceRepository: AppearanceRepository,
    private val notificationDispatcher: NotificationDispatcher,
    private val syncGateway: SupabaseSyncGateway,
    private val backupExporter: BackupExporter,
    private val updateChecker: UpdateChecker,
    private val databaseSeeder: DatabaseSeeder,
    private val captureInboxTask: CaptureInboxTaskUseCase,
    private val clarifyTask: ClarifyTaskUseCase,
    private val toggleMit: ToggleMitUseCase,
    private val updateTaskStatus: UpdateTaskStatusUseCase,
    private val updateEisenhower: UpdateEisenhowerFlagsUseCase,
    private val postponeTask: PostponeTaskToTomorrowUseCase,
    private val createArea: CreateAreaUseCase,
    private val createProject: CreateProjectUseCase,
    private val createMilestone: CreateMilestoneUseCase,
    private val evaluateDueTasks: EvaluateDueTasksUseCase,
    private val startTimer: StartTimerUseCase,
    private val stopTimer: StopTimerUseCase,
    private val clock: Clock = Clock.System,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _uiState = MutableStateFlow(MainUiState(selectedCalendarDateIso = todayIso()))
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var milestonesJob: Job? = null
    private var notifiedAlertKeys: Set<String> = emptySet()

    init {
        scope.launch { databaseSeeder.seedIfEmpty() }
        observeLocalData()
    }

    private fun todayIso(): String =
        clock.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()

    private fun tomorrowIso(): String =
        clock.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.plus(DatePeriod(days = 1)).toString()

    private fun observeLocalData() {
        val today = todayIso()
        val weekStart = clock.now() - 7.days

        scope.launch {
            appearanceRepository.observeAppearance().collect { appearance ->
                _uiState.update { it.copy(appearance = appearance) }
            }
        }
        scope.launch {
            areaRepository.observeAreas().collect { areas ->
                _uiState.update { it.copy(areas = areas) }
            }
        }
        scope.launch {
            projectRepository.observeProjects().collect { projects ->
                val selected = _uiState.value.selectedProjectId ?: projects.firstOrNull()?.id
                _uiState.update { it.copy(projects = projects, selectedProjectId = selected) }
                observeMilestonesFor(selected)
            }
        }
        scope.launch {
            taskRepository.observeAllTasks().collect { tasks ->
                val alerts = evaluateDueTasks(tasks, todayIso())
                _uiState.update { it.copy(allTasks = tasks, dueAlerts = alerts) }

                val newAlerts = alerts.filter { alert ->
                    val key = "${alert.taskId}:${alert.urgency.name}:${alert.dueDateIso}"
                    key !in notifiedAlertKeys
                }
                if (newAlerts.isNotEmpty()) {
                    notifiedAlertKeys = notifiedAlertKeys + newAlerts.map {
                        "${it.taskId}:${it.urgency.name}:${it.dueDateIso}"
                    }
                    notificationDispatcher.notifyDueAlerts(newAlerts)
                }
            }
        }
        scope.launch {
            taskRepository.observeInboxTasks().collect { inbox ->
                _uiState.update { it.copy(inboxTasks = inbox) }
            }
        }
        scope.launch {
            taskRepository.observeMyDayTasks(today).collect { myDay ->
                _uiState.update { it.copy(myDayTasks = myDay) }
            }
        }
        scope.launch {
            timeSessionRepository.observeActiveTimer().collect { timer ->
                _uiState.update { it.copy(activeTimer = timer) }
            }
        }
        scope.launch {
            timeSessionRepository.observeRecentSessions(30).collect { sessions ->
                _uiState.update { it.copy(recentSessions = sessions) }
            }
        }
        scope.launch {
            metricsRepository.observeDashboardMetrics(today, weekStart).collect { metrics ->
                _uiState.update { it.copy(dashboardMetrics = metrics) }
            }
        }
        scope.launch {
            syncGateway.syncState.collect { sync ->
                _uiState.update { it.copy(syncState = sync) }
            }
        }
    }

    private fun observeMilestonesFor(projectId: String?) {
        milestonesJob?.cancel()
        if (projectId == null) {
            _uiState.update { it.copy(milestones = emptyList()) }
            return
        }
        milestonesJob = scope.launch {
            projectRepository.observeMilestones(projectId).collect { list ->
                _uiState.update { it.copy(milestones = list) }
            }
        }
    }

    fun onEvent(event: MainUiEvent) {
        when (event) {
            is MainUiEvent.Navigate -> _uiState.update { it.copy(currentDestination = event.destination) }
            is MainUiEvent.SetQuickCaptureOpen -> _uiState.update { it.copy(isQuickCaptureOpen = event.open) }
            is MainUiEvent.SelectProject -> {
                _uiState.update { it.copy(selectedProjectId = event.projectId) }
                observeMilestonesFor(event.projectId)
            }
            is MainUiEvent.SetProjectViewMode -> _uiState.update { it.copy(projectViewMode = event.mode) }
            is MainUiEvent.SelectCalendarDate -> _uiState.update { it.copy(selectedCalendarDateIso = event.dateIso) }
            is MainUiEvent.SelectTimerMode -> _uiState.update { it.copy(selectedTimerMode = event.mode) }
            is MainUiEvent.ClearFeedback -> _uiState.update { it.copy(feedbackMessage = null) }
            is MainUiEvent.ClearExportPreview -> _uiState.update { it.copy(exportedPreview = null) }
            else -> handleAsyncEvent(event)
        }
    }

    private fun handleAsyncEvent(event: MainUiEvent) {
        scope.launch {
            when (event) {
                is MainUiEvent.SetThemeMode -> appearanceRepository.updateThemeMode(event.mode)
                is MainUiEvent.SetAccentTheme -> appearanceRepository.updateAccentTheme(event.accent)
                is MainUiEvent.ToggleDayNight -> {
                    val next = if (_uiState.value.appearance.themeMode == ThemeMode.LIGHT) ThemeMode.DARK else ThemeMode.LIGHT
                    appearanceRepository.updateThemeMode(next)
                }
                is MainUiEvent.CaptureTask -> captureInboxTask(
                    title = event.title,
                    estimatedMinutes = event.estimatedMinutes,
                    isUrgent = event.isUrgent,
                    isImportant = event.isImportant,
                    projectId = event.projectId,
                    scheduledDateIso = event.scheduledDateIso ?: if (event.scheduleForToday) todayIso() else null,
                    dueDateIso = event.dueDateIso,
                ).onFailure { showFeedback(it.message) }

                is MainUiEvent.ClarifyTask -> clarifyTask(
                    taskId = event.taskId,
                    targetBucket = event.bucket,
                    projectId = event.projectId,
                ).onFailure { showFeedback(it.message) }

                is MainUiEvent.UpdateTaskStatus -> updateTaskStatus(event.taskId, event.status)
                is MainUiEvent.ToggleTaskDone -> {
                    val next = if (event.task.isDone) TaskStatus.TODO else TaskStatus.DONE
                    updateTaskStatus(event.task.id, next)
                }
                is MainUiEvent.ToggleMit -> toggleMit(event.taskId, todayIso())
                    .onFailure { showFeedback(it.message) }
                is MainUiEvent.PostponeToTomorrow -> postponeTask(event.taskId, tomorrowIso())
                    .onSuccess { showFeedback("Tarea pospuesta a mañana") }
                is MainUiEvent.ScheduleTaskForDate -> {
                    val existing = taskRepository.getTaskById(event.taskId)
                    if (existing != null) {
                        taskRepository.upsertTask(
                            existing.copy(scheduledDateIso = event.dateIso, updatedAtUtc = clock.now(), pendingSync = true),
                        )
                        showFeedback("Tarea agendada para ${event.dateIso}")
                    }
                }
                is MainUiEvent.UpdateEisenhower -> updateEisenhower(event.taskId, event.isUrgent, event.isImportant)
                is MainUiEvent.DeleteTask -> taskRepository.deleteTask(event.taskId)
                is MainUiEvent.CreateArea -> createArea(event.name, event.colorHex).onFailure { showFeedback(it.message) }
                is MainUiEvent.CreateProject -> createProject(event.areaId, event.name, colorHex = event.colorHex)
                    .onSuccess { proj ->
                        _uiState.update { it.copy(selectedProjectId = proj.id) }
                        observeMilestonesFor(proj.id)
                    }
                    .onFailure { showFeedback(it.message) }
                is MainUiEvent.CreateMilestone -> createMilestone(event.projectId, event.title)
                    .onFailure { showFeedback(it.message) }
                is MainUiEvent.ToggleMilestone -> projectRepository.toggleMilestone(event.milestoneId, event.isCompleted)
                is MainUiEvent.StartTimer -> {
                    val mode = event.mode ?: _uiState.value.selectedTimerMode
                    startTimer(event.taskId, mode).onFailure { showFeedback(it.message) }
                }
                is MainUiEvent.StopTimer -> stopTimer()
                is MainUiEvent.ConfigureSupabase -> {
                    syncGateway.updateConfig(SupabaseConfig(event.url, event.anonKey))
                    showFeedback("Configuración de Supabase actualizada")
                }
                is MainUiEvent.SyncNow -> syncGateway.syncPendingChanges()
                    .onSuccess { count -> showFeedback("Sincronización completada ($count registros)") }
                    .onFailure { showFeedback(it.message) }
                is MainUiEvent.ExportJson -> backupExporter.exportJson()
                    .onSuccess { data -> _uiState.update { it.copy(exportedPreview = data) } }
                    .onFailure { showFeedback(it.message) }
                is MainUiEvent.ExportCsv -> backupExporter.exportCsv()
                    .onSuccess { data -> _uiState.update { it.copy(exportedPreview = data) } }
                    .onFailure { showFeedback(it.message) }
                is MainUiEvent.CheckUpdates -> updateChecker.checkLatestRelease(_uiState.value.appVersion)
                    .onSuccess { info ->
                        _uiState.update { it.copy(updateInfo = info) }
                        val msg = if (info.isUpdateAvailable) {
                            "Nueva versión disponible: ${info.latestVersion}"
                        } else {
                            "Estás al día (${info.latestVersion})"
                        }
                        showFeedback(msg)
                    }
                    .onFailure { err ->
                        showFeedback("Error al consultar GitHub: ${err.message ?: err::class.simpleName}")
                    }
                is MainUiEvent.SendTestNotification -> {
                    notificationDispatcher.sendTestNotification()
                    showFeedback("Notificación de prueba enviada")
                }
                is MainUiEvent.CheckDueAlertsNow -> {
                    val alerts = evaluateDueTasks(_uiState.value.allTasks, todayIso())
                    _uiState.update { it.copy(dueAlerts = alerts) }
                    if (alerts.isEmpty()) {
                        showFeedback("No tienes tareas vencidas ni por vencer")
                    } else {
                        notificationDispatcher.notifyDueAlerts(alerts)
                        showFeedback("Se enviaron ${alerts.size} alerta(s) de vencimiento")
                    }
                }
                else -> Unit
            }
        }
    }

    private fun showFeedback(message: String?) {
        if (message != null) {
            _uiState.update { it.copy(feedbackMessage = message) }
        }
    }
}
