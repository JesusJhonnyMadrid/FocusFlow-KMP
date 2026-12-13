package com.app.domain.repository

import com.app.domain.model.GtdBucket
import com.app.domain.model.Subtask
import com.app.domain.model.Task
import com.app.domain.model.TaskStatus
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    fun observeAllTasks(): Flow<List<Task>>
    fun observeInboxTasks(): Flow<List<Task>>
    fun observeTasksByProject(projectId: String): Flow<List<Task>>
    fun observeMyDayTasks(todayIso: String): Flow<List<Task>>
    suspend fun getTaskById(id: String): Task?
    suspend fun countActiveMits(todayIso: String): Int
    suspend fun upsertTask(task: Task)
    suspend fun updateTaskStatus(taskId: String, status: TaskStatus)
    suspend fun updateGtdBucket(taskId: String, bucket: GtdBucket, projectId: String?)
    suspend fun addActualSeconds(taskId: String, additionalSeconds: Long)
    suspend fun deleteTask(taskId: String)
    suspend fun upsertSubtask(subtask: Subtask)
    suspend fun toggleSubtask(subtaskId: String, isCompleted: Boolean)
    suspend fun deleteSubtask(subtaskId: String)
}
