package com.app.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.app.data.local.FocusFlowDatabase
import com.app.data.local.toDomain
import com.app.data.local.toSqlLong
import com.app.domain.model.ActiveTimerState
import com.app.domain.model.AreaFocusMetrics
import com.app.domain.model.CalibrationMetrics
import com.app.domain.model.CarryOverMetrics
import com.app.domain.model.DashboardMetrics
import com.app.domain.model.EisenhowerBalance
import com.app.domain.model.HourlyFocus
import com.app.domain.model.TimeSession
import com.app.domain.repository.MetricsRepository
import com.app.domain.repository.TimeSessionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn

class SqlDelightTimeSessionRepository(
    private val database: FocusFlowDatabase,
) : TimeSessionRepository {

    private val queries get() = database.focusFlowQueries

    override fun observeActiveTimer(): Flow<ActiveTimerState> =
        queries.selectRunningSession()
            .asFlow()
            .mapToOneOrNull(Dispatchers.IO)
            .map { row ->
                if (row == null) return@map ActiveTimerState.Idle
                val task = queries.selectTaskById(row.task_id).executeAsOneOrNull()
                ActiveTimerState.Running(
                    session = row.toDomain(),
                    taskTitle = task?.title ?: "Tarea activa",
                    estimatedMinutes = task?.estimated_minutes?.toInt(),
                )
            }

    override fun observeRecentSessions(limit: Int): Flow<List<TimeSession>> =
        queries.selectRecentSessions(limit.toLong())
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun getRunningSession(): TimeSession? = withContext(Dispatchers.IO) {
        queries.selectRunningSession().executeAsOneOrNull()?.toDomain()
    }

    override suspend fun upsertSession(session: TimeSession) = withContext(Dispatchers.IO) {
        queries.upsertTimeSession(
            id = session.id,
            task_id = session.taskId,
            mode = session.mode.name,
            status = session.status.name,
            started_at_utc = session.startedAtUtc.toEpochMilliseconds(),
            ended_at_utc = session.endedAtUtc?.toEpochMilliseconds(),
            duration_seconds = session.durationSeconds,
            updated_at_utc = session.updatedAtUtc.toEpochMilliseconds(),
            pending_sync = session.pendingSync.toSqlLong(),
        )
    }
}

class SqlDelightMetricsRepository(
    private val database: FocusFlowDatabase,
) : MetricsRepository {

    private val queries get() = database.focusFlowQueries

    override fun observeDashboardMetrics(
        todayIso: String,
        weekStartUtc: Instant,
    ): Flow<DashboardMetrics> {
        val todayStartMs = runCatching {
            LocalDate.parse(todayIso).atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds()
        }.getOrDefault(weekStartUtc.toEpochMilliseconds())

        val sessionsTrigger = queries.selectRecentSessions(1).asFlow().mapToList(Dispatchers.IO)
        val tasksTrigger = queries.selectCarryOverSummary().asFlow().mapToOneOrNull(Dispatchers.IO)

        return combine(sessionsTrigger, tasksTrigger) { _, _ ->
            withContext(Dispatchers.IO) { computeAggregatedMetrics(todayStartMs, weekStartUtc) }
        }
    }

    private fun computeAggregatedMetrics(
        todayStartMs: Long,
        weekStartUtc: Instant,
    ): DashboardMetrics {
        val cal = queries.selectCalibrationSummary().executeAsOne()
        val estMin = cal.total_estimated_minutes.toLong()
        val actMin = cal.total_actual_seconds.toLong() / 60L
        val deviation = if (estMin == 0L) 0.0 else ((actMin - estMin).toDouble() / estMin) * 100.0

        val focusByArea = queries.selectFocusByArea().executeAsList().map {
            AreaFocusMetrics(
                areaName = it.area_name,
                colorHex = it.area_color_hex,
                focusMinutes = it.total_seconds.toLong() / 60L,
            )
        }

        val balanceRows = queries.selectEisenhowerBalance().executeAsList()
        var doNow = 0L
        var schedule = 0L
        var delegate = 0L
        var eliminate = 0L
        balanceRows.forEach { row ->
            val mins = row.total_seconds.toLong() / 60L
            when {
                row.is_urgent != 0L && row.is_important != 0L -> doNow += mins
                row.is_urgent == 0L && row.is_important != 0L -> schedule += mins
                row.is_urgent != 0L && row.is_important == 0L -> delegate += mins
                else -> eliminate += mins
            }
        }

        val peakHours = queries.selectPeakHoursFocus().executeAsList().map {
            HourlyFocus(
                hourOfDay = (it.hour_of_day ?: 0L).toInt(),
                focusMinutes = it.total_seconds.toLong() / 60L,
            )
        }

        val carry = queries.selectCarryOverSummary().executeAsOne()
        val planned = carry.planned_count.toInt()
        val carried = carry.carried_count.toLong().toInt()
        val carryRate = if (planned == 0) 0.0 else (carried.toDouble() / planned) * 100.0

        val todayMins = queries.selectFocusSecondsSince(todayStartMs).executeAsOne().toLong() / 60L
        val weekMins = queries.selectFocusSecondsSince(weekStartUtc.toEpochMilliseconds()).executeAsOne().toLong() / 60L

        return DashboardMetrics(
            calibration = CalibrationMetrics(estMin, actMin, deviation),
            focusByArea = focusByArea,
            eisenhowerBalance = EisenhowerBalance(doNow, schedule, delegate, eliminate),
            peakHours = peakHours,
            carryOver = CarryOverMetrics(planned, carried, carryRate),
            totalFocusMinutesToday = todayMins,
            totalFocusMinutesWeek = weekMins,
        )
    }
}
