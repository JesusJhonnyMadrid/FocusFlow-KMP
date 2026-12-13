package com.app.domain.model

import kotlinx.datetime.Instant

enum class TimerMode(
    val label: String,
    val focusMinutes: Int?,
    val breakMinutes: Int?,
) {
    DEEP_WORK("Flujo (Deep Work)", null, null),
    POMODORO_25_5("Pomodoro 25/5", 25, 5),
    POMODORO_50_10("Pomodoro 50/10", 50, 10),
}

enum class SessionStatus {
    RUNNING,
    COMPLETED,
}

data class TimeSession(
    val id: String,
    val taskId: String,
    val mode: TimerMode,
    val status: SessionStatus,
    val startedAtUtc: Instant,
    val endedAtUtc: Instant? = null,
    val durationSeconds: Long = 0L,
    val updatedAtUtc: Instant,
    val pendingSync: Boolean = true,
) {
    fun elapsedSecondsAt(nowUtc: Instant): Long {
        if (status == SessionStatus.COMPLETED) return durationSeconds
        return (nowUtc - startedAtUtc).inWholeSeconds.coerceAtLeast(0L)
    }
}

sealed interface ActiveTimerState {
    data object Idle : ActiveTimerState

    data class Running(
        val session: TimeSession,
        val taskTitle: String,
        val estimatedMinutes: Int?,
    ) : ActiveTimerState
}
