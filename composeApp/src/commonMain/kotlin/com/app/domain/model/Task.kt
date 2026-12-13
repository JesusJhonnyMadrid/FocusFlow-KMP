package com.app.domain.model

import kotlinx.datetime.Instant

enum class TaskStatus(val label: String) {
    TODO("Por hacer"),
    IN_PROGRESS("En progreso"),
    IN_REVIEW("En revisión"),
    DONE("Hecho"),
}

enum class GtdBucket(val label: String) {
    INBOX("Inbox"),
    NEXT_ACTION("Próxima acción"),
    PROJECT("Proyecto"),
    SOMEDAY("Algún día"),
}

enum class EisenhowerQuadrant(val title: String, val subtitle: String) {
    DO_NOW("Hacer ya", "Urgente e Importante"),
    SCHEDULE("Planificar", "Importante, no urgente"),
    DELEGATE("Delegar / Minimizar", "Urgente, no importante"),
    ELIMINATE("Eliminar", "Ni urgente ni importante"),
}

data class Subtask(
    val id: String,
    val taskId: String,
    val title: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
    val updatedAtUtc: Instant,
    val pendingSync: Boolean = true,
)

data class Task(
    val id: String,
    val projectId: String? = null,
    val title: String,
    val description: String = "",
    val status: TaskStatus = TaskStatus.TODO,
    val gtdBucket: GtdBucket = GtdBucket.INBOX,
    val isUrgent: Boolean = false,
    val isImportant: Boolean = false,
    val isMit: Boolean = false,
    val scheduledDateIso: String? = null,
    val dueDateIso: String? = null,
    val carryOverCount: Int = 0,
    val estimatedMinutes: Int? = null,
    val actualSeconds: Long = 0L,
    val subtasks: List<Subtask> = emptyList(),
    val createdAtUtc: Instant,
    val updatedAtUtc: Instant,
    val completedAtUtc: Instant? = null,
    val pendingSync: Boolean = true,
) {
    val quadrant: EisenhowerQuadrant
        get() = when {
            isUrgent && isImportant -> EisenhowerQuadrant.DO_NOW
            !isUrgent && isImportant -> EisenhowerQuadrant.SCHEDULE
            isUrgent && !isImportant -> EisenhowerQuadrant.DELEGATE
            else -> EisenhowerQuadrant.ELIMINATE
        }

    val isDone: Boolean
        get() = status == TaskStatus.DONE
}
