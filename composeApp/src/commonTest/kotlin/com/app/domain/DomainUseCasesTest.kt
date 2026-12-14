package com.app.domain

import com.app.domain.model.ActiveTimerState
import com.app.domain.model.DueUrgency
import com.app.domain.model.EisenhowerBalance
import com.app.domain.model.EisenhowerQuadrant
import com.app.domain.model.GtdBucket
import com.app.domain.model.SessionStatus
import com.app.domain.model.Subtask
import com.app.domain.model.SyncState
import com.app.domain.model.Task
import com.app.domain.model.TaskStatus
import com.app.domain.model.TimeSession
import com.app.domain.model.TimerMode
import com.app.domain.repository.IdGenerator
import com.app.domain.repository.SyncGateway
import com.app.domain.repository.TaskRepository
import com.app.domain.repository.TimeSessionRepository
import com.app.domain.usecase.CaptureInboxTaskUseCase
import com.app.domain.usecase.EvaluateDueTasksUseCase
import com.app.domain.usecase.PostponeTaskToTomorrowUseCase
import com.app.domain.usecase.StartTimerUseCase
import com.app.domain.usecase.StopTimerUseCase
import com.app.domain.usecase.ToggleMitUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class DomainUseCasesTest {

    private class FakeClock(var current: Instant) : Clock {
        override fun now(): Instant = current
    }

    private class FakeTaskRepository : TaskRepository {
        val tasks = MutableStateFlow<Map<String, Task>>(emptyMap())

        override fun observeAllTasks(): Flow<List<Task>> = tasks.map { it.values.toList() }
        override fun observeInboxTasks(): Flow<List<Task>> =
            tasks.map { it.values.filter { t -> t.gtdBucket == GtdBucket.INBOX } }
        override fun observeTasksByProject(projectId: String): Flow<List<Task>> =
            tasks.map { it.values.filter { t -> t.projectId == projectId } }
        override fun observeMyDayTasks(todayIso: String): Flow<List<Task>> =
            tasks.map { it.values.filter { t -> t.scheduledDateIso == todayIso || t.isMit } }
        override suspend fun getTaskById(id: String): Task? = tasks.value[id]
        override suspend fun countActiveMits(todayIso: String): Int =
            tasks.value.values.count { it.isMit && !it.isDone && it.scheduledDateIso == todayIso }
        override suspend fun upsertTask(task: Task) {
            tasks.value = tasks.value + (task.id to task)
        }
        override suspend fun updateTaskStatus(taskId: String, status: TaskStatus) {
            val task = tasks.value[taskId] ?: return
            upsertTask(task.copy(status = status))
        }
        override suspend fun updateGtdBucket(taskId: String, bucket: GtdBucket, projectId: String?) {
            val task = tasks.value[taskId] ?: return
            upsertTask(task.copy(gtdBucket = bucket, projectId = projectId))
        }
        override suspend fun addActualSeconds(taskId: String, additionalSeconds: Long) {
            val task = tasks.value[taskId] ?: return
            upsertTask(task.copy(actualSeconds = task.actualSeconds + additionalSeconds))
        }
        override suspend fun deleteTask(taskId: String) {
            tasks.value = tasks.value - taskId
        }
        override suspend fun upsertSubtask(subtask: Subtask) = Unit
        override suspend fun toggleSubtask(subtaskId: String, isCompleted: Boolean) = Unit
        override suspend fun deleteSubtask(subtaskId: String) = Unit
    }

    private class FakeTimeSessionRepository : TimeSessionRepository {
        val sessions = mutableMapOf<String, TimeSession>()
        override fun observeActiveTimer(): Flow<ActiveTimerState> = MutableStateFlow(ActiveTimerState.Idle)
        override fun observeRecentSessions(limit: Int): Flow<List<TimeSession>> =
            MutableStateFlow(sessions.values.toList())
        override suspend fun getRunningSession(): TimeSession? =
            sessions.values.firstOrNull { it.status == SessionStatus.RUNNING }
        override suspend fun upsertSession(session: TimeSession) {
            sessions[session.id] = session
        }
    }

    private class FakeSyncGateway : SyncGateway {
        var startEvents = 0
        var stopEvents = 0
        override val syncState: StateFlow<SyncState> = MutableStateFlow(SyncState.Idle)
        override suspend fun pushTimerStart(session: TimeSession) { startEvents++ }
        override suspend fun pushTimerStop(session: TimeSession) { stopEvents++ }
        override suspend fun syncPendingChanges(): Result<Int> = Result.success(0)
        override fun startRealtimeSubscription() = Unit
        override fun stopRealtimeSubscription() = Unit
    }

    @Test
    fun captureInboxRejectsBlankTitle() = runTest {
        val repo = FakeTaskRepository()
        val useCase = CaptureInboxTaskUseCase(repo, IdGenerator { "t-1" })
        val result = useCase("   ")
        assertTrue(result.isFailure)
    }

    @Test
    fun toggleMitEnforcesMaximumThreeMits() = runTest {
        val repo = FakeTaskRepository()
        val clock = FakeClock(Instant.parse("2026-06-01T09:00:00Z"))
        var counter = 0
        val capture = CaptureInboxTaskUseCase(repo, IdGenerator { "t-${++counter}" }, clock)
        val toggleMit = ToggleMitUseCase(repo, clock)
        val today = "2026-06-01"

        val t1 = capture("MIT 1").getOrThrow()
        val t2 = capture("MIT 2").getOrThrow()
        val t3 = capture("MIT 3").getOrThrow()
        val t4 = capture("MIT 4").getOrThrow()

        assertTrue(toggleMit(t1.id, today).isSuccess)
        assertTrue(toggleMit(t2.id, today).isSuccess)
        assertTrue(toggleMit(t3.id, today).isSuccess)

        val fourthResult = toggleMit(t4.id, today)
        assertTrue(fourthResult.isFailure)

        // Unpinning one allows pinning the fourth
        assertTrue(toggleMit(t1.id, today).isSuccess)
        assertTrue(toggleMit(t4.id, today).isSuccess)
    }

    @Test
    fun timerUsesInstantArithmeticAndTwoMessageSyncProtocol() = runTest {
        val taskRepo = FakeTaskRepository()
        val sessionRepo = FakeTimeSessionRepository()
        val syncGateway = FakeSyncGateway()
        val clock = FakeClock(Instant.parse("2026-06-01T10:00:00Z"))

        val capture = CaptureInboxTaskUseCase(taskRepo, IdGenerator { "task-1" }, clock)
        val task = capture("Escribir arquitectura", estimatedMinutes = 30).getOrThrow()

        val stopTimer = StopTimerUseCase(sessionRepo, taskRepo, syncGateway, clock)
        val startTimer = StartTimerUseCase(
            timeSessionRepository = sessionRepo,
            taskRepository = taskRepo,
            syncGateway = syncGateway,
            stopTimerUseCase = stopTimer,
            idGenerator = IdGenerator { "sess-1" },
            clock = clock,
        )

        val started = startTimer(task.id, TimerMode.POMODORO_25_5).getOrThrow()
        assertEquals(SessionStatus.RUNNING, started.status)
        assertEquals(1, syncGateway.startEvents)
        assertEquals(0, syncGateway.stopEvents)
        assertEquals(TaskStatus.IN_PROGRESS, taskRepo.getTaskById(task.id)?.status)

        // Advance clock by 25 minutes without any delay()
        clock.current = clock.current + 25.minutes

        val completed = stopTimer().getOrThrow()
        assertNotNull(completed)
        assertEquals(SessionStatus.COMPLETED, completed.status)
        assertEquals(1500L, completed.durationSeconds)
        assertEquals(1, syncGateway.stopEvents)
        assertEquals(1500L, taskRepo.getTaskById(task.id)?.actualSeconds)
    }

    @Test
    fun postponeTaskIncrementsCarryOverAndClearsMit() = runTest {
        val repo = FakeTaskRepository()
        val clock = FakeClock(Instant.parse("2026-06-01T18:00:00Z"))
        val capture = CaptureInboxTaskUseCase(repo, IdGenerator { "t-1" }, clock)
        val toggleMit = ToggleMitUseCase(repo, clock)
        val postpone = PostponeTaskToTomorrowUseCase(repo, clock)

        val task = capture("Revisar PR").getOrThrow()
        toggleMit(task.id, "2026-06-01").getOrThrow()

        val postponed = postpone(task.id, "2026-06-02").getOrThrow()
        assertEquals("2026-06-02", postponed.scheduledDateIso)
        assertEquals(1, postponed.carryOverCount)
        assertFalse(postponed.isMit)
    }

    @Test
    fun eisenhowerQuadrantAndStrategicRatioWorkCorrectly() {
        val now = Instant.parse("2026-06-01T08:00:00Z")
        val strategicTask = Task(
            id = "1",
            title = "Diseñar roadmap",
            isUrgent = false,
            isImportant = true,
            createdAtUtc = now,
            updatedAtUtc = now,
        )
        assertEquals(EisenhowerQuadrant.SCHEDULE, strategicTask.quadrant)

        val balance = EisenhowerBalance(
            doNowMinutes = 30,
            scheduleMinutes = 60,
            delegateMinutes = 10,
            eliminateMinutes = 0,
        )
        assertEquals(60.0, balance.strategicRatioPercent)
    }

    @Test
    fun evaluateDueTasksDetectsOverdueDueTodayAndDueSoon() {
        val now = Instant.parse("2026-06-10T09:00:00Z")
        val tasks = listOf(
            Task(id = "1", title = "Atrasada", dueDateIso = "2026-06-08", createdAtUtc = now, updatedAtUtc = now),
            Task(id = "2", title = "Hoy", dueDateIso = "2026-06-10", createdAtUtc = now, updatedAtUtc = now),
            Task(id = "3", title = "Mañana", dueDateIso = "2026-06-11", createdAtUtc = now, updatedAtUtc = now),
            Task(id = "4", title = "Lejana", dueDateIso = "2026-06-20", createdAtUtc = now, updatedAtUtc = now),
            Task(id = "5", title = "Hecha", status = TaskStatus.DONE, dueDateIso = "2026-06-01", createdAtUtc = now, updatedAtUtc = now),
        )

        val alerts = EvaluateDueTasksUseCase()(tasks, todayIso = "2026-06-10")
        assertEquals(3, alerts.size)
        assertEquals(DueUrgency.OVERDUE, alerts[0].urgency)
        assertEquals(-2, alerts[0].daysDelta)
        assertEquals(DueUrgency.DUE_TODAY, alerts[1].urgency)
        assertEquals(DueUrgency.DUE_SOON, alerts[2].urgency)
    }
}
