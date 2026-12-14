package com.app.domain.usecase

import com.app.domain.model.GtdBucket
import com.app.domain.model.Task
import com.app.domain.model.TaskStatus
import com.app.domain.repository.IdGenerator
import com.app.domain.repository.TaskRepository
import kotlinx.datetime.Clock

class CaptureInboxTaskUseCase(
    private val taskRepository: TaskRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(
        title: String,
        estimatedMinutes: Int? = null,
        isUrgent: Boolean = false,
        isImportant: Boolean = false,
        projectId: String? = null,
        scheduledDateIso: String? = null,
        dueDateIso: String? = null,
    ): Result<Task> {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("El título de la tarea no puede estar vacío"))
        }

        val now = clock.now()
        val bucket = if (projectId != null) GtdBucket.PROJECT else GtdBucket.INBOX
        val task = Task(
            id = idGenerator.nextId(),
            projectId = projectId,
            title = cleanTitle,
            status = TaskStatus.TODO,
            gtdBucket = bucket,
            isUrgent = isUrgent,
            isImportant = isImportant,
            scheduledDateIso = scheduledDateIso,
            dueDateIso = dueDateIso,
            estimatedMinutes = estimatedMinutes?.takeIf { it > 0 },
            createdAtUtc = now,
            updatedAtUtc = now,
            pendingSync = true,
        )
        taskRepository.upsertTask(task)
        return Result.success(task)
    }
}

class ClarifyTaskUseCase(
    private val taskRepository: TaskRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(
        taskId: String,
        targetBucket: GtdBucket,
        projectId: String? = null,
        isUrgent: Boolean? = null,
        isImportant: Boolean? = null,
        scheduledDateIso: String? = null,
        estimatedMinutes: Int? = null,
    ): Result<Task> {
        val existing = taskRepository.getTaskById(taskId)
            ?: return Result.failure(NoSuchElementException("Tarea no encontrada: $taskId"))

        val updated = existing.copy(
            gtdBucket = targetBucket,
            projectId = projectId ?: existing.projectId,
            isUrgent = isUrgent ?: existing.isUrgent,
            isImportant = isImportant ?: existing.isImportant,
            scheduledDateIso = scheduledDateIso ?: existing.scheduledDateIso,
            estimatedMinutes = estimatedMinutes ?: existing.estimatedMinutes,
            updatedAtUtc = clock.now(),
            pendingSync = true,
        )
        taskRepository.upsertTask(updated)
        return Result.success(updated)
    }
}
