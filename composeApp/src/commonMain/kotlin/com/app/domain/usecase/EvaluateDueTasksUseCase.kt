package com.app.domain.usecase

import com.app.domain.model.DueUrgency
import com.app.domain.model.Task
import com.app.domain.model.TaskDueAlert
import kotlinx.datetime.LocalDate

/**
 * Pure domain evaluator that classifies non-completed tasks as:
 * - OVERDUE (dueDate < today)
 * - DUE_TODAY (dueDate == today)
 * - DUE_SOON (dueDate == tomorrow)
 */
class EvaluateDueTasksUseCase {

    operator fun invoke(tasks: List<Task>, todayIso: String): List<TaskDueAlert> {
        val today = runCatching { LocalDate.parse(todayIso) }.getOrNull() ?: return emptyList()

        return tasks
            .asSequence()
            .filter { !it.isDone }
            .mapNotNull { task -> evaluateSingle(task, today) }
            .sortedWith(compareBy<TaskDueAlert> { it.urgency.ordinal }.thenBy { it.daysDelta })
            .toList()
    }

    private fun evaluateSingle(task: Task, today: LocalDate): TaskDueAlert? {
        val targetDateIso = task.dueDateIso ?: task.scheduledDateIso ?: return null
        val targetDate = runCatching { LocalDate.parse(targetDateIso) }.getOrNull() ?: return null
        val delta = targetDate.toEpochDays() - today.toEpochDays()

        val urgency = when {
            delta < 0 -> DueUrgency.OVERDUE
            delta == 0 -> DueUrgency.DUE_TODAY
            delta == 1 -> DueUrgency.DUE_SOON
            else -> return null
        }

        return TaskDueAlert(
            taskId = task.id,
            taskTitle = task.title,
            dueDateIso = targetDateIso,
            urgency = urgency,
            daysDelta = delta,
        )
    }
}
