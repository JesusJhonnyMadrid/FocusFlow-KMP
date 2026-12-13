package com.app.domain.usecase

import com.app.domain.model.SessionStatus
import com.app.domain.model.TaskStatus
import com.app.domain.model.TimeSession
import com.app.domain.model.TimerMode
import com.app.domain.repository.IdGenerator
import com.app.domain.repository.SyncGateway
import com.app.domain.repository.TaskRepository
import com.app.domain.repository.TimeSessionRepository
import kotlinx.datetime.Clock

/**
 * Starts a timer session using the 2-message sync protocol:
 * 1) Persists RUNNING session with startedAtUtc locally in SQLite.
 * 2) Pushes a single start event to SyncGateway (other devices compute elapsed locally).
 */
class StartTimerUseCase(
    private val timeSessionRepository: TimeSessionRepository,
    private val taskRepository: TaskRepository,
    private val syncGateway: SyncGateway,
    private val stopTimerUseCase: StopTimerUseCase,
    private val idGenerator: IdGenerator,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(
        taskId: String,
        mode: TimerMode = TimerMode.DEEP_WORK,
    ): Result<TimeSession> {
        val task = taskRepository.getTaskById(taskId)
            ?: return Result.failure(NoSuchElementException("Tarea no encontrada"))

        // Auto-stop any currently running session so only one timer runs at a time
        if (timeSessionRepository.getRunningSession() != null) {
            stopTimerUseCase()
        }

        val now = clock.now()
        val session = TimeSession(
            id = idGenerator.nextId(),
            taskId = taskId,
            mode = mode,
            status = SessionStatus.RUNNING,
            startedAtUtc = now,
            updatedAtUtc = now,
            pendingSync = true,
        )
        timeSessionRepository.upsertSession(session)

        if (task.status == TaskStatus.TODO) {
            taskRepository.updateTaskStatus(taskId, TaskStatus.IN_PROGRESS)
        }

        syncGateway.pushTimerStart(session)
        return Result.success(session)
    }
}

/**
 * Stops the active timer session using Instant arithmetic (never in-memory ticks).
 * Persists endedAtUtc + durationSeconds in SQLite and pushes 1 stop event to SyncGateway.
 */
class StopTimerUseCase(
    private val timeSessionRepository: TimeSessionRepository,
    private val taskRepository: TaskRepository,
    private val syncGateway: SyncGateway,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(): Result<TimeSession?> {
        val running = timeSessionRepository.getRunningSession() ?: return Result.success(null)

        val now = clock.now()
        val durationSeconds = running.elapsedSecondsAt(now)
        val completed = running.copy(
            status = SessionStatus.COMPLETED,
            endedAtUtc = now,
            durationSeconds = durationSeconds,
            updatedAtUtc = now,
            pendingSync = true,
        )

        timeSessionRepository.upsertSession(completed)
        if (durationSeconds > 0L) {
            taskRepository.addActualSeconds(running.taskId, durationSeconds)
        }
        syncGateway.pushTimerStop(completed)
        return Result.success(completed)
    }
}
