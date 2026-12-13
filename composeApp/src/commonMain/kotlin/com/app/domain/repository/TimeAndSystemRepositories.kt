package com.app.domain.repository

import com.app.domain.model.ActiveTimerState
import com.app.domain.model.DashboardMetrics
import com.app.domain.model.SyncState
import com.app.domain.model.TimeSession
import com.app.domain.model.UpdateInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.datetime.Instant

interface TimeSessionRepository {
    fun observeActiveTimer(): Flow<ActiveTimerState>
    fun observeRecentSessions(limit: Int = 50): Flow<List<TimeSession>>
    suspend fun getRunningSession(): TimeSession?
    suspend fun upsertSession(session: TimeSession)
}

interface MetricsRepository {
    fun observeDashboardMetrics(todayIso: String, weekStartUtc: Instant): Flow<DashboardMetrics>
}

interface SyncGateway {
    val syncState: StateFlow<SyncState>
    suspend fun pushTimerStart(session: TimeSession)
    suspend fun pushTimerStop(session: TimeSession)
    suspend fun syncPendingChanges(): Result<Int>
    fun startRealtimeSubscription()
    fun stopRealtimeSubscription()
}

interface BackupExporter {
    suspend fun exportJson(): Result<String>
    suspend fun exportCsv(): Result<String>
}

interface UpdateChecker {
    suspend fun checkLatestRelease(currentVersion: String): Result<UpdateInfo>
}

fun interface IdGenerator {
    fun nextId(): String
}
