package com.app.data.backup

import com.app.data.local.FocusFlowDatabase
import com.app.domain.repository.BackupExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class BackupSnapshot(
    val exportedAtUtc: String,
    val areasCount: Int,
    val projectsCount: Int,
    val tasks: List<TaskBackupRow>,
    val sessions: List<SessionBackupRow>,
)

@Serializable
private data class TaskBackupRow(
    val id: String,
    val title: String,
    val status: String,
    val bucket: String,
    val isUrgent: Boolean,
    val isImportant: Boolean,
    val isMit: Boolean,
    val estimatedMinutes: Int?,
    val actualSeconds: Long,
)

@Serializable
private data class SessionBackupRow(
    val id: String,
    val taskId: String,
    val mode: String,
    val status: String,
    val startedAtUtc: Long,
    val durationSeconds: Long,
)

class LocalBackupExporter(
    private val database: FocusFlowDatabase,
) : BackupExporter {

    private val json = Json { prettyPrint = true }

    override suspend fun exportJson(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val q = database.focusFlowQueries
            val areas = q.selectAllAreas().executeAsList()
            val projects = q.selectAllProjects().executeAsList()
            val tasks = q.selectAllTasks().executeAsList().map {
                TaskBackupRow(
                    id = it.id,
                    title = it.title,
                    status = it.status,
                    bucket = it.gtd_bucket,
                    isUrgent = it.is_urgent != 0L,
                    isImportant = it.is_important != 0L,
                    isMit = it.is_mit != 0L,
                    estimatedMinutes = it.estimated_minutes?.toInt(),
                    actualSeconds = it.actual_seconds,
                )
            }
            val sessions = q.selectRecentSessions(5000).executeAsList().map {
                SessionBackupRow(
                    id = it.id,
                    taskId = it.task_id,
                    mode = it.mode,
                    status = it.status,
                    startedAtUtc = it.started_at_utc,
                    durationSeconds = it.duration_seconds,
                )
            }
            val snapshot = BackupSnapshot(
                exportedAtUtc = Clock.System.now().toString(),
                areasCount = areas.size,
                projectsCount = projects.size,
                tasks = tasks,
                sessions = sessions,
            )
            json.encodeToString(snapshot)
        }
    }

    override suspend fun exportCsv(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val tasks = database.focusFlowQueries.selectAllTasks().executeAsList()
            buildString {
                appendLine("id,title,status,bucket,urgent,important,mit,estimated_min,actual_sec")
                tasks.forEach { t ->
                    val safeTitle = t.title.replace("\"", "\"\"")
                    appendLine(
                        "\"${t.id}\",\"$safeTitle\",${t.status},${t.gtd_bucket}," +
                            "${t.is_urgent != 0L},${t.is_important != 0L},${t.is_mit != 0L}," +
                            "${t.estimated_minutes ?: ""},${t.actual_seconds}",
                    )
                }
            }
        }
    }
}
