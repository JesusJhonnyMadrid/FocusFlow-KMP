package com.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.domain.model.ActiveTimerState
import com.app.domain.model.Task
import com.app.domain.model.TimeSession
import com.app.domain.model.TimerMode
import com.app.ui.components.TaskCard
import com.app.ui.components.formatDuration
import com.app.ui.state.MainUiEvent
import com.app.ui.theme.FocusColors
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock

@Composable
fun TimerContent(
    activeTimer: ActiveTimerState,
    selectedMode: TimerMode,
    allTasks: List<Task>,
    recentSessions: List<TimeSession>,
    isWindowVisible: Boolean,
    onEvent: (MainUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeTasks = allTasks.filter { !it.isDone }
    val runningTaskId = (activeTimer as? ActiveTimerState.Running)?.session?.taskId

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Cronómetro Multimodal",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TimerMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = { onEvent(MainUiEvent.SelectTimerMode(mode)) },
                        label = { Text(mode.label, maxLines = 1, softWrap = false) },
                    )
                }
            }
        }

        item {
            TimerClockCard(
                activeTimer = activeTimer,
                isWindowVisible = isWindowVisible,
                onStop = { onEvent(MainUiEvent.StopTimer) },
            )
        }

        item {
            Text(
                text = "Iniciar foco en 1 clic",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        items(activeTasks.take(10), key = { "timer-task-${it.id}" }) { task ->
            val isRunning = runningTaskId == task.id
            TaskCard(
                task = task,
                isTimerRunningForTask = isRunning,
                onToggleDone = { onEvent(MainUiEvent.ToggleTaskDone(task)) },
                onToggleMit = { onEvent(MainUiEvent.ToggleMit(task.id)) },
                onTimerToggle = {
                    if (isRunning) onEvent(MainUiEvent.StopTimer)
                    else onEvent(MainUiEvent.StartTimer(task.id, selectedMode))
                },
            )
        }

        if (recentSessions.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Sesiones recientes (${recentSessions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            items(recentSessions.take(8), key = { it.id }) { session ->
                Card(shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(session.mode.label, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = formatDuration(session.durationSeconds),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = FocusColors.Primary,
                        )
                    }
                }
            }
        }
    }
}

/** Isolated leaf Composable so only this card recomposes once per second while running. */
@Composable
private fun TimerClockCard(
    activeTimer: ActiveTimerState,
    isWindowVisible: Boolean,
    onStop: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (activeTimer is ActiveTimerState.Running) {
                var elapsed by remember(activeTimer.session.id) {
                    mutableStateOf(activeTimer.session.elapsedSecondsAt(Clock.System.now()))
                }
                LaunchedEffect(activeTimer.session.id, isWindowVisible) {
                    if (!isWindowVisible) return@LaunchedEffect
                    while (true) {
                        elapsed = activeTimer.session.elapsedSecondsAt(Clock.System.now())
                        delay(1_000L)
                    }
                }
                val limit = activeTimer.session.mode.focusMinutes?.times(60L)
                val clockText = if (limit != null) {
                    formatDuration((limit - elapsed).coerceAtLeast(0L))
                } else {
                    formatDuration(elapsed)
                }

                Text(
                    text = activeTimer.taskTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = clockText,
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = FocusColors.Primary,
                )
                Button(
                    onClick = onStop,
                    colors = ButtonDefaults.buttonColors(containerColor = FocusColors.Danger),
                ) {
                    Text("Detener y guardar sesión")
                }
            } else {
                Text(
                    text = "00:00",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Selecciona una tarea abajo y presiona ▶ para iniciar",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
