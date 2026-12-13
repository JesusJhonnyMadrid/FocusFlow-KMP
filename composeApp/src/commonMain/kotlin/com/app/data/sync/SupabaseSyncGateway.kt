package com.app.data.sync

import com.app.data.local.FocusFlowDatabase
import com.app.domain.model.SyncState
import com.app.domain.model.TimeSession
import com.app.domain.repository.SyncGateway
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

data class SupabaseConfig(
    val url: String = "",
    val anonKey: String = "",
) {
    val isConfigured: Boolean
        get() = url.isNotBlank() && anonKey.isNotBlank()
}

@Serializable
private data class TimerSyncPayload(
    val id: String,
    @SerialName("task_id") val taskId: String,
    val mode: String,
    val status: String,
    @SerialName("started_at_utc") val startedAtUtc: Long,
    @SerialName("ended_at_utc") val endedAtUtc: Long? = null,
    @SerialName("duration_seconds") val durationSeconds: Long = 0L,
    @SerialName("updated_at_utc") val updatedAtUtc: Long,
)

@Serializable
private data class TaskSyncPayload(
    val id: String,
    @SerialName("project_id") val projectId: String? = null,
    val title: String,
    val status: String,
    @SerialName("gtd_bucket") val gtdBucket: String,
    @SerialName("is_urgent") val isUrgent: Boolean,
    @SerialName("is_important") val isImportant: Boolean,
    @SerialName("is_mit") val isMit: Boolean,
    @SerialName("scheduled_date_iso") val scheduledDateIso: String? = null,
    @SerialName("estimated_minutes") val estimatedMinutes: Int? = null,
    @SerialName("actual_seconds") val actualSeconds: Long,
    @SerialName("updated_at_utc") val updatedAtUtc: Long,
)

/**
 * Local-First Supabase sync adapter implementing the 2-message timer protocol
 * and Last-Write-Wins offline queue flushing.
 */
class SupabaseSyncGateway(
    private val database: FocusFlowDatabase,
    initialConfig: SupabaseConfig = SupabaseConfig(),
) : SyncGateway {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var config: SupabaseConfig = initialConfig
    private var client: SupabaseClient? = buildClient(initialConfig)
    private var realtimeJob: Job? = null

    private val _syncState = MutableStateFlow<SyncState>(
        if (initialConfig.isConfigured) SyncState.Idle else SyncState.OfflineLocalOnly,
    )
    override val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    fun updateConfig(newConfig: SupabaseConfig) {
        stopRealtimeSubscription()
        config = newConfig
        client = buildClient(newConfig)
        _syncState.value = if (newConfig.isConfigured) SyncState.Idle else SyncState.OfflineLocalOnly
        if (newConfig.isConfigured) {
            startRealtimeSubscription()
        }
    }

    fun currentConfig(): SupabaseConfig = config

    private fun buildClient(cfg: SupabaseConfig): SupabaseClient? {
        if (!cfg.isConfigured) return null
        return runCatching {
            createSupabaseClient(supabaseUrl = cfg.url.trim(), supabaseKey = cfg.anonKey.trim()) {
                install(Postgrest)
                install(Realtime)
            }
        }.getOrNull()
    }

    override suspend fun pushTimerStart(session: TimeSession) {
        pushTimerEvent(session)
    }

    override suspend fun pushTimerStop(session: TimeSession) {
        pushTimerEvent(session)
    }

    private suspend fun pushTimerEvent(session: TimeSession) {
        val supabase = client ?: return
        withContext(Dispatchers.IO) {
            runCatching {
                _syncState.value = SyncState.Syncing
                supabase.from("time_sessions").upsert(session.toSyncPayload())
                database.focusFlowQueries.markSessionSynced(session.id)
                _syncState.value = SyncState.Idle
            }.onFailure { err ->
                // Remains marked pending_sync = 1 in SQLite for next sync
                _syncState.value = SyncState.Error(err.message ?: "Error sincronizando cronómetro")
            }
        }
    }

    override suspend fun syncPendingChanges(): Result<Int> = withContext(Dispatchers.IO) {
        val supabase = client ?: return@withContext Result.success(0)
        _syncState.value = SyncState.Syncing
        runCatching {
            var syncedCount = 0
            val queries = database.focusFlowQueries

            queries.selectPendingTasks().executeAsList().forEach { row ->
                val payload = TaskSyncPayload(
                    id = row.id,
                    projectId = row.project_id,
                    title = row.title,
                    status = row.status,
                    gtdBucket = row.gtd_bucket,
                    isUrgent = row.is_urgent != 0L,
                    isImportant = row.is_important != 0L,
                    isMit = row.is_mit != 0L,
                    scheduledDateIso = row.scheduled_date_iso,
                    estimatedMinutes = row.estimated_minutes?.toInt(),
                    actualSeconds = row.actual_seconds,
                    updatedAtUtc = row.updated_at_utc,
                )
                supabase.from("tasks").upsert(payload)
                queries.markTaskSynced(row.id)
                syncedCount++
            }

            queries.selectPendingSessions().executeAsList().forEach { row ->
                val payload = TimerSyncPayload(
                    id = row.id,
                    taskId = row.task_id,
                    mode = row.mode,
                    status = row.status,
                    startedAtUtc = row.started_at_utc,
                    endedAtUtc = row.ended_at_utc,
                    durationSeconds = row.duration_seconds,
                    updatedAtUtc = row.updated_at_utc,
                )
                supabase.from("time_sessions").upsert(payload)
                queries.markSessionSynced(row.id)
                syncedCount++
            }

            _syncState.value = SyncState.Idle
            syncedCount
        }.onFailure { err ->
            _syncState.value = SyncState.Error(err.message ?: "Fallo de sincronización")
        }
    }

    override fun startRealtimeSubscription() {
        val supabase = client ?: return
        realtimeJob?.cancel()
        realtimeJob = scope.launch {
            runCatching {
                val channel = supabase.realtime.channel("focusflow-timer-sync")
                val changes = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = "time_sessions"
                }
                channel.subscribe()
                changes.collect {
                    // Remote timer event arrived; sync pending local state
                    syncPendingChanges()
                }
            }.onFailure { err ->
                _syncState.value = SyncState.Error(err.message ?: "WebSocket desconectado")
            }
        }
    }

    override fun stopRealtimeSubscription() {
        realtimeJob?.cancel()
        realtimeJob = null
    }

    private fun TimeSession.toSyncPayload() = TimerSyncPayload(
        id = id,
        taskId = taskId,
        mode = mode.name,
        status = status.name,
        startedAtUtc = startedAtUtc.toEpochMilliseconds(),
        endedAtUtc = endedAtUtc?.toEpochMilliseconds(),
        durationSeconds = durationSeconds,
        updatedAtUtc = updatedAtUtc.toEpochMilliseconds(),
    )
}
