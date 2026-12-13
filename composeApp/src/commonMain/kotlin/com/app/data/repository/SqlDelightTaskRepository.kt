package com.app.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.app.data.local.FocusFlowDatabase
import com.app.data.local.Task_table
import com.app.data.local.toDomain
import com.app.data.local.toSqlLong
import com.app.domain.model.GtdBucket
import com.app.domain.model.Subtask
import com.app.domain.model.Task
import com.app.domain.model.TaskStatus
import com.app.domain.repository.TaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock

class SqlDelightTaskRepository(
    private val database: FocusFlowDatabase,
    private val clock: Clock = Clock.System,
) : TaskRepository {

    private val queries get() = database.focusFlowQueries

    private fun attachSubtasks(tasksFlow: Flow<List<Task_table>>): Flow<List<Task>> {
        val subtasksFlow = queries.selectAllSubtasks().asFlow().mapToList(Dispatchers.IO)
        return combine(tasksFlow, subtasksFlow) { taskRows, subtaskRows ->
            val byTask = subtaskRows.groupBy({ it.task_id }, { it.toDomain() })
            taskRows.map { row -> row.toDomain(byTask[row.id].orEmpty()) }
        }
    }

    override fun observeAllTasks(): Flow<List<Task>> =
        attachSubtasks(queries.selectAllTasks().asFlow().mapToList(Dispatchers.IO))

    override fun observeInboxTasks(): Flow<List<Task>> =
        attachSubtasks(queries.selectInboxTasks().asFlow().mapToList(Dispatchers.IO))

    override fun observeTasksByProject(projectId: String): Flow<List<Task>> =
        attachSubtasks(queries.selectTasksByProject(projectId).asFlow().mapToList(Dispatchers.IO))

    override fun observeMyDayTasks(todayIso: String): Flow<List<Task>> =
        attachSubtasks(queries.selectMyDayTasks(todayIso).asFlow().mapToList(Dispatchers.IO))

    override suspend fun getTaskById(id: String): Task? = withContext(Dispatchers.IO) {
        val row = queries.selectTaskById(id).executeAsOneOrNull() ?: return@withContext null
        val subtasks = queries.selectSubtasksByTask(id).executeAsList().map { it.toDomain() }
        row.toDomain(subtasks)
    }

    override suspend fun countActiveMits(todayIso: String): Int = withContext(Dispatchers.IO) {
        queries.countActiveMits(todayIso).executeAsOne().toInt()
    }

    override suspend fun upsertTask(task: Task) = withContext(Dispatchers.IO) {
        queries.upsertTask(
            id = task.id,
            project_id = task.projectId,
            title = task.title,
            description = task.description,
            status = task.status.name,
            gtd_bucket = task.gtdBucket.name,
            is_urgent = task.isUrgent.toSqlLong(),
            is_important = task.isImportant.toSqlLong(),
            is_mit = task.isMit.toSqlLong(),
            scheduled_date_iso = task.scheduledDateIso,
            due_date_iso = task.dueDateIso,
            carry_over_count = task.carryOverCount.toLong(),
            estimated_minutes = task.estimatedMinutes?.toLong(),
            actual_seconds = task.actualSeconds,
            created_at_utc = task.createdAtUtc.toEpochMilliseconds(),
            updated_at_utc = task.updatedAtUtc.toEpochMilliseconds(),
            completed_at_utc = task.completedAtUtc?.toEpochMilliseconds(),
            pending_sync = task.pendingSync.toSqlLong(),
        )
    }

    override suspend fun updateTaskStatus(taskId: String, status: TaskStatus) = withContext(Dispatchers.IO) {
        val nowMs = clock.now().toEpochMilliseconds()
        val completedAt = if (status == TaskStatus.DONE) nowMs else null
        queries.updateTaskStatus(
            status = status.name,
            completed_at_utc = completedAt,
            updated_at_utc = nowMs,
            id = taskId,
        )
    }

    override suspend fun updateGtdBucket(
        taskId: String,
        bucket: GtdBucket,
        projectId: String?,
    ) = withContext(Dispatchers.IO) {
        queries.updateGtdBucket(
            gtd_bucket = bucket.name,
            project_id = projectId,
            updated_at_utc = clock.now().toEpochMilliseconds(),
            id = taskId,
        )
    }

    override suspend fun addActualSeconds(taskId: String, additionalSeconds: Long) =
        withContext(Dispatchers.IO) {
            queries.addActualSeconds(
                actual_seconds = additionalSeconds,
                updated_at_utc = clock.now().toEpochMilliseconds(),
                id = taskId,
            )
        }

    override suspend fun deleteTask(taskId: String) = withContext(Dispatchers.IO) {
        queries.deleteTask(taskId)
    }

    override suspend fun upsertSubtask(subtask: Subtask) = withContext(Dispatchers.IO) {
        queries.upsertSubtask(
            id = subtask.id,
            task_id = subtask.taskId,
            title = subtask.title,
            is_completed = subtask.isCompleted.toSqlLong(),
            sort_order = subtask.sortOrder.toLong(),
            updated_at_utc = subtask.updatedAtUtc.toEpochMilliseconds(),
            pending_sync = subtask.pendingSync.toSqlLong(),
        )
    }

    override suspend fun toggleSubtask(subtaskId: String, isCompleted: Boolean) =
        withContext(Dispatchers.IO) {
            queries.toggleSubtask(
                is_completed = isCompleted.toSqlLong(),
                updated_at_utc = clock.now().toEpochMilliseconds(),
                id = subtaskId,
            )
        }

    override suspend fun deleteSubtask(subtaskId: String) = withContext(Dispatchers.IO) {
        queries.deleteSubtask(subtaskId)
    }
}
