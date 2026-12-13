package com.app.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.domain.model.ActiveTimerState
import com.app.domain.model.EisenhowerQuadrant
import com.app.domain.model.Task
import com.app.ui.components.TaskCard
import com.app.ui.state.MainUiEvent
import com.app.ui.theme.FocusColors

@Composable
fun MatrixContent(
    allTasks: List<Task>,
    activeTimer: ActiveTimerState,
    onEvent: (MainUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeTasks = allTasks.filter { !it.isDone }
    val runningTaskId = (activeTimer as? ActiveTimerState.Running)?.session?.taskId

    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Matriz de Eisenhower",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Priorización automática basada en Urgencia e Importancia",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            QuadrantColumn(
                quadrant = EisenhowerQuadrant.DO_NOW,
                accentColor = FocusColors.Danger,
                tasks = activeTasks.filter { it.quadrant == EisenhowerQuadrant.DO_NOW },
                runningTaskId = runningTaskId,
                onEvent = onEvent,
                modifier = Modifier.weight(1f),
            )
            QuadrantColumn(
                quadrant = EisenhowerQuadrant.SCHEDULE,
                accentColor = FocusColors.Primary,
                tasks = activeTasks.filter { it.quadrant == EisenhowerQuadrant.SCHEDULE },
                runningTaskId = runningTaskId,
                onEvent = onEvent,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            QuadrantColumn(
                quadrant = EisenhowerQuadrant.DELEGATE,
                accentColor = FocusColors.Warning,
                tasks = activeTasks.filter { it.quadrant == EisenhowerQuadrant.DELEGATE },
                runningTaskId = runningTaskId,
                onEvent = onEvent,
                modifier = Modifier.weight(1f),
            )
            QuadrantColumn(
                quadrant = EisenhowerQuadrant.ELIMINATE,
                accentColor = FocusColors.Muted,
                tasks = activeTasks.filter { it.quadrant == EisenhowerQuadrant.ELIMINATE },
                runningTaskId = runningTaskId,
                onEvent = onEvent,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QuadrantColumn(
    quadrant: EisenhowerQuadrant,
    accentColor: Color,
    tasks: List<Task>,
    runningTaskId: String?,
    onEvent: (MainUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(14.dp),
        color = accentColor.copy(alpha = 0.08f),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "${quadrant.title} (${tasks.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor,
            )
            Text(
                text = quadrant.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(tasks, key = { it.id }) { task ->
                    val isRunning = runningTaskId == task.id
                    TaskCard(
                        task = task,
                        isTimerRunningForTask = isRunning,
                        onToggleDone = { onEvent(MainUiEvent.ToggleTaskDone(task)) },
                        onToggleMit = { onEvent(MainUiEvent.ToggleMit(task.id)) },
                        onTimerToggle = {
                            if (isRunning) onEvent(MainUiEvent.StopTimer)
                            else onEvent(MainUiEvent.StartTimer(task.id))
                        },
                    )
                }
            }
        }
    }
}
