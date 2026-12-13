package com.app.data.local

import com.app.domain.model.Area
import com.app.domain.model.GtdBucket
import com.app.domain.model.Milestone
import com.app.domain.model.Project
import com.app.domain.model.SessionStatus
import com.app.domain.model.Subtask
import com.app.domain.model.Task
import com.app.domain.model.TaskStatus
import com.app.domain.model.TimeSession
import com.app.domain.model.TimerMode
import kotlinx.datetime.Instant

internal fun Area_table.toDomain(): Area = Area(
    id = id,
    name = name,
    colorHex = color_hex,
    sortOrder = sort_order.toInt(),
    createdAtUtc = Instant.fromEpochMilliseconds(created_at_utc),
    updatedAtUtc = Instant.fromEpochMilliseconds(updated_at_utc),
    pendingSync = pending_sync != 0L,
)

internal fun Project_table.toDomain(): Project = Project(
    id = id,
    areaId = area_id,
    name = name,
    description = description,
    colorHex = color_hex,
    isArchived = is_archived != 0L,
    createdAtUtc = Instant.fromEpochMilliseconds(created_at_utc),
    updatedAtUtc = Instant.fromEpochMilliseconds(updated_at_utc),
    pendingSync = pending_sync != 0L,
)

internal fun Milestone_table.toDomain(): Milestone = Milestone(
    id = id,
    projectId = project_id,
    title = title,
    targetDateIso = target_date_iso,
    isCompleted = is_completed != 0L,
    updatedAtUtc = Instant.fromEpochMilliseconds(updated_at_utc),
    pendingSync = pending_sync != 0L,
)

internal fun Subtask_table.toDomain(): Subtask = Subtask(
    id = id,
    taskId = task_id,
    title = title,
    isCompleted = is_completed != 0L,
    sortOrder = sort_order.toInt(),
    updatedAtUtc = Instant.fromEpochMilliseconds(updated_at_utc),
    pendingSync = pending_sync != 0L,
)

internal fun Task_table.toDomain(subtasks: List<Subtask> = emptyList()): Task = Task(
    id = id,
    projectId = project_id,
    title = title,
    description = description,
    status = runCatching { TaskStatus.valueOf(status) }.getOrDefault(TaskStatus.TODO),
    gtdBucket = runCatching { GtdBucket.valueOf(gtd_bucket) }.getOrDefault(GtdBucket.INBOX),
    isUrgent = is_urgent != 0L,
    isImportant = is_important != 0L,
    isMit = is_mit != 0L,
    scheduledDateIso = scheduled_date_iso,
    dueDateIso = due_date_iso,
    carryOverCount = carry_over_count.toInt(),
    estimatedMinutes = estimated_minutes?.toInt(),
    actualSeconds = actual_seconds,
    subtasks = subtasks,
    createdAtUtc = Instant.fromEpochMilliseconds(created_at_utc),
    updatedAtUtc = Instant.fromEpochMilliseconds(updated_at_utc),
    completedAtUtc = completed_at_utc?.let { Instant.fromEpochMilliseconds(it) },
    pendingSync = pending_sync != 0L,
)

internal fun Time_session_table.toDomain(): TimeSession = TimeSession(
    id = id,
    taskId = task_id,
    mode = runCatching { TimerMode.valueOf(mode) }.getOrDefault(TimerMode.DEEP_WORK),
    status = runCatching { SessionStatus.valueOf(status) }.getOrDefault(SessionStatus.COMPLETED),
    startedAtUtc = Instant.fromEpochMilliseconds(started_at_utc),
    endedAtUtc = ended_at_utc?.let { Instant.fromEpochMilliseconds(it) },
    durationSeconds = duration_seconds,
    updatedAtUtc = Instant.fromEpochMilliseconds(updated_at_utc),
    pendingSync = pending_sync != 0L,
)

internal fun Boolean.toSqlLong(): Long = if (this) 1L else 0L
