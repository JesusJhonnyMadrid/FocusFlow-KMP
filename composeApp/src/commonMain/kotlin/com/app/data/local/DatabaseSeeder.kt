package com.app.data.local

import com.app.domain.model.Area
import com.app.domain.model.GtdBucket
import com.app.domain.model.Project
import com.app.domain.model.SessionStatus
import com.app.domain.model.Task
import com.app.domain.model.TaskStatus
import com.app.domain.model.TimeSession
import com.app.domain.model.TimerMode
import com.app.domain.repository.AreaRepository
import com.app.domain.repository.ProjectRepository
import com.app.domain.repository.TaskRepository
import com.app.domain.repository.TimeSessionRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * Seeds starter Areas, Projects, Tasks and sample focus sessions on first launch
 * so the user immediately sees Kanban, Eisenhower, My Day, and Dashboard working.
 */
class DatabaseSeeder(
    private val areaRepository: AreaRepository,
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository,
    private val timeSessionRepository: TimeSessionRepository,
    private val clock: Clock = Clock.System,
) {
    suspend fun seedIfEmpty() {
        if (areaRepository.observeAreas().first().isNotEmpty()) return

        val now = clock.now()
        val todayIso = now.toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()

        val areaWork = Area("area-work", "Trabajo & Ingeniería", 0xFF3B82F6, 0, now, now, false)
        val areaGrowth = Area("area-growth", "Aprendizaje", 0xFF10B981, 1, now, now, false)
        val areaPersonal = Area("area-personal", "Personal", 0xFFF59E0B, 2, now, now, false)
        listOf(areaWork, areaGrowth, areaPersonal).forEach { areaRepository.upsertArea(it) }

        val projApp = Project("proj-app", areaWork.id, "FocusFlow KMP", "App multiplataforma", 0xFF3B82F6, false, now, now, false)
        val projStudy = Project("proj-study", areaGrowth.id, "Arquitectura & Kotlin", "Estudio semanal", 0xFF10B981, false, now, now, false)
        listOf(projApp, projStudy).forEach { projectRepository.upsertProject(it) }

        val starterTasks = listOf(
            Task(
                id = "task-1",
                projectId = projApp.id,
                title = "Diseñar flujo de sincronización offline-first",
                status = TaskStatus.IN_PROGRESS,
                gtdBucket = GtdBucket.PROJECT,
                isUrgent = false,
                isImportant = true,
                isMit = true,
                scheduledDateIso = todayIso,
                estimatedMinutes = 60,
                actualSeconds = 2700,
                createdAtUtc = now - 3.hours,
                updatedAtUtc = now,
                pendingSync = false,
            ),
            Task(
                id = "task-2",
                projectId = projApp.id,
                title = "Validar consumo de RAM en escritorio (< 200 MB)",
                status = TaskStatus.TODO,
                gtdBucket = GtdBucket.NEXT_ACTION,
                isUrgent = true,
                isImportant = true,
                isMit = true,
                scheduledDateIso = todayIso,
                estimatedMinutes = 30,
                actualSeconds = 1500,
                createdAtUtc = now - 2.hours,
                updatedAtUtc = now,
                pendingSync = false,
            ),
            Task(
                id = "task-3",
                projectId = projStudy.id,
                title = "Practicar Canvas nativo en Compose Multiplatform",
                status = TaskStatus.IN_REVIEW,
                gtdBucket = GtdBucket.PROJECT,
                isUrgent = false,
                isImportant = true,
                scheduledDateIso = todayIso,
                estimatedMinutes = 45,
                actualSeconds = 3000,
                createdAtUtc = now - 1.hours,
                updatedAtUtc = now,
                pendingSync = false,
            ),
            Task(
                id = "task-4",
                projectId = null,
                title = "Revisar facturas y suscripciones del mes",
                status = TaskStatus.TODO,
                gtdBucket = GtdBucket.INBOX,
                isUrgent = true,
                isImportant = false,
                estimatedMinutes = 15,
                createdAtUtc = now,
                updatedAtUtc = now,
                pendingSync = false,
            ),
        )
        starterTasks.forEach { taskRepository.upsertTask(it) }

        val sampleSessions = listOf(
            TimeSession(
                id = "sess-seed-1",
                taskId = "task-1",
                mode = TimerMode.DEEP_WORK,
                status = SessionStatus.COMPLETED,
                startedAtUtc = now - 3.hours,
                endedAtUtc = now - 3.hours + 45.minutes,
                durationSeconds = 2700,
                updatedAtUtc = now,
                pendingSync = false,
            ),
            TimeSession(
                id = "sess-seed-2",
                taskId = "task-2",
                mode = TimerMode.POMODORO_25_5,
                status = SessionStatus.COMPLETED,
                startedAtUtc = now - 2.hours,
                endedAtUtc = now - 2.hours + 25.minutes,
                durationSeconds = 1500,
                updatedAtUtc = now,
                pendingSync = false,
            ),
            TimeSession(
                id = "sess-seed-3",
                taskId = "task-3",
                mode = TimerMode.POMODORO_50_10,
                status = SessionStatus.COMPLETED,
                startedAtUtc = now - 1.hours,
                endedAtUtc = now - 10.minutes,
                durationSeconds = 3000,
                updatedAtUtc = now,
                pendingSync = false,
            ),
        )
        sampleSessions.forEach { timeSessionRepository.upsertSession(it) }
    }
}
