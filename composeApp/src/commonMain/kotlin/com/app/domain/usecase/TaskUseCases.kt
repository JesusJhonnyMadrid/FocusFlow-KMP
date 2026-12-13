package com.app.domain.usecase

import com.app.domain.model.Subtask
import com.app.domain.model.Task
import com.app.domain.model.TaskStatus
import com.app.domain.repository.IdGenerator
import com.app.domain.repository.TaskRepository
import kotlinx.datetime.Clock

class ToggleMitUseCase(
    private val taskRepository: TaskRepository,
    private val clock: Clock = Clock.System,
) {
    companion object {
        const val MAX_DAILY_MITS = 3
    }

    suspend operator fun invoke(taskId: String, todayIso: String): Result<Task> {
        val task = taskRepository.getTaskById(taskId)
            ?: return Result.failure(NoSuchElementException("Tarea no encontrada"))

        if (!task.isMit) {
            val activeMits = taskRepository.countActiveMits(todayIso)
            if (activeMits >= MAX_DAILY_MITS) {
                return Result.failure(
                    IllegalStateException("Máximo $MAX_DAILY_MITS MITs diarias permitidas"),
                )
            }
        }

        val updated = task.copy(
            isMit = !task.isMit,
            scheduledDateIso = if (!task.isMit) todayIso else task.scheduledDateIso,
            updatedAtUtc = clock.now(),
            pendingSync = true,
        )
        taskRepository.upsertTask(updated)
        return Result.success(updated)
    }
}

class UpdateTaskStatusUseCase(
    private val taskRepository: TaskRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(taskId: String, newStatus: TaskStatus): Result<Task> {
        val task = taskRepository.getTaskById(taskId)
            ?: return Result.failure(NoSuchElementException("Tarea no encontrada"))

        val now = clock.now()
        val updated = task.copy(
            status = newStatus,
            completedAtUtc = if (newStatus == TaskStatus.DONE) now else null,
            updatedAtUtc = now,
            pendingSync = true,
        )
        taskRepository.upsertTask(updated)
        return Result.success(updated)
    }
}

class UpdateEisenhowerFlagsUseCase(
    private val taskRepository: TaskRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(
        taskId: String,
        isUrgent: Boolean,
        isImportant: Boolean,
    ): Result<Task> {
        val task = taskRepository.getTaskById(taskId)
            ?: return Result.failure(NoSuchElementException("Tarea no encontrada"))

        val updated = task.copy(
            isUrgent = isUrgent,
            isImportant = isImportant,
            updatedAtUtc = clock.now(),
            pendingSync = true,
        )
        taskRepository.upsertTask(updated)
        return Result.success(updated)
    }
}

class PostponeTaskToTomorrowUseCase(
    private val taskRepository: TaskRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(taskId: String, tomorrowIso: String): Result<Task> {
        val task = taskRepository.getTaskById(taskId)
            ?: return Result.failure(NoSuchElementException("Tarea no encontrada"))

        val updated = task.copy(
            scheduledDateIso = tomorrowIso,
            isMit = false,
            carryOverCount = task.carryOverCount + 1,
            updatedAtUtc = clock.now(),
            pendingSync = true,
        )
        taskRepository.upsertTask(updated)
        return Result.success(updated)
    }
}

class AddSubtaskUseCase(
    private val taskRepository: TaskRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(taskId: String, title: String): Result<Subtask> {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("La subtarea no puede estar vacía"))
        }
        val subtask = Subtask(
            id = idGenerator.nextId(),
            taskId = taskId,
            title = cleanTitle,
            updatedAtUtc = clock.now(),
            pendingSync = true,
        )
        taskRepository.upsertSubtask(subtask)
        return Result.success(subtask)
    }
}
