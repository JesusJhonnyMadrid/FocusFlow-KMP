package com.app.domain.model

data class CalibrationMetrics(
    val totalEstimatedMinutes: Long,
    val totalActualMinutes: Long,
    val deviationPercent: Double,
)

data class AreaFocusMetrics(
    val areaName: String,
    val colorHex: Long,
    val focusMinutes: Long,
)

data class EisenhowerBalance(
    val doNowMinutes: Long,
    val scheduleMinutes: Long,
    val delegateMinutes: Long,
    val eliminateMinutes: Long,
) {
    val totalMinutes: Long
        get() = doNowMinutes + scheduleMinutes + delegateMinutes + eliminateMinutes

    val strategicRatioPercent: Double
        get() = if (totalMinutes == 0L) 0.0 else (scheduleMinutes.toDouble() / totalMinutes) * 100.0
}

data class HourlyFocus(
    val hourOfDay: Int,
    val focusMinutes: Long,
)

data class CarryOverMetrics(
    val plannedCount: Int,
    val carriedOverCount: Int,
    val carryOverRatePercent: Double,
)

data class DashboardMetrics(
    val calibration: CalibrationMetrics,
    val focusByArea: List<AreaFocusMetrics>,
    val eisenhowerBalance: EisenhowerBalance,
    val peakHours: List<HourlyFocus>,
    val carryOver: CarryOverMetrics,
    val totalFocusMinutesToday: Long,
    val totalFocusMinutesWeek: Long,
)

sealed interface SyncState {
    data object OfflineLocalOnly : SyncState
    data object Idle : SyncState
    data object Syncing : SyncState
    data class Error(val message: String) : SyncState
}

data class UpdateInfo(
    val latestVersion: String,
    val releaseUrl: String,
    val downloadUrl: String?,
    val releaseNotes: String,
    val isUpdateAvailable: Boolean,
)
