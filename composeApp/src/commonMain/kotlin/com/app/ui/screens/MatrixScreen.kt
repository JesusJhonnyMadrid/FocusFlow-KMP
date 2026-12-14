package com.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.text.style.TextOverflow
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

    val quadrants = listOf(
        Triple(EisenhowerQuadrant.DO_NOW, FocusColors.Danger, activeTasks.filter { it.quadrant == EisenhowerQuadrant.DO_NOW }),
        Triple(EisenhowerQuadrant.SCHEDULE, FocusColors.Primary, activeTasks.filter { it.quadrant == EisenhowerQuadrant.SCHEDULE }),
        Triple(EisenhowerQuadrant.DELEGATE, FocusColors.Warning, activeTasks.filter { it.quadrant == EisenhowerQuadrant.DELEGATE }),
        Triple(EisenhowerQuadrant.ELIMINATE, FocusColors.Muted, activeTasks.filter { it.quadrant == EisenhowerQuadrant.ELIMINATE }),
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize().padding(16.dp)) {
        val isWide = maxWidth >= 700.dp

        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "Matriz de Eisenhower",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Priorización automática basada en Urgencia e Importancia",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))

            if (isWide) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    QuadrantCard(quadrants[0].first, quadrants[0].second, quadrants[0].third, runningTaskId, onEvent, Modifier.weight(1f).fillMaxSize())
                    QuadrantCard(quadrants[1].first, quadrants[1].second, quadrants[1].third, runningTaskId, onEvent, Modifier.weight(1f).fillMaxSize())
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    QuadrantCard(quadrants[2].first, quadrants[2].second, quadrants[2].third, runningTaskId, onEvent, Modifier.weight(1f).fillMaxSize())
                    QuadrantCard(quadrants[3].first, quadrants[3].second, quadrants[3].third, runningTaskId, onEvent, Modifier.weight(1f).fillMaxSize())
                }
            } else {
                // Stacked full-width layout for mobile / narrow windows so text never crushes
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(quadrants, key = { it.first.name }) { (quadrant, color, tasks) ->
                        QuadrantStackedSection(quadrant, color, tasks, runningTaskId, onEvent)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuadrantCard(
    quadrant: EisenhowerQuadrant,
    accentColor: Color,
    tasks: List<Task>,
    runningTaskId: String?,
    onEvent: (MainUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accentColor.copy(alpha = 0.08f),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            QuadrantHeader(quadrant, accentColor, tasks.size)
            Spacer(Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(tasks, key = { it.id }) { task ->
                    MatrixTaskItem(task, runningTaskId, onEvent)
                }
            }
        }
    }
}

@Composable
private fun QuadrantStackedSection(
    quadrant: EisenhowerQuadrant,
    accentColor: Color,
    tasks: List<Task>,
    runningTaskId: String?,
    onEvent: (MainUiEvent) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = accentColor.copy(alpha = 0.08f),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            QuadrantHeader(quadrant, accentColor, tasks.size)
            if (tasks.isEmpty()) {
                Text(
                    text = "Sin tareas en este cuadrante",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                tasks.forEach { task -> MatrixTaskItem(task, runningTaskId, onEvent) }
            }
        }
    }
}

@Composable
private fun QuadrantHeader(quadrant: EisenhowerQuadrant, accentColor: Color, count: Int) {
    Text(
        text = "${quadrant.title} ($count)",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = accentColor,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
    Text(
        text = quadrant.subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun MatrixTaskItem(task: Task, runningTaskId: String?, onEvent: (MainUiEvent) -> Unit) {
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
