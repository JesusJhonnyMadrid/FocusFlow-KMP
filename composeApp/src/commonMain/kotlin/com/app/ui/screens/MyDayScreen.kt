package com.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.domain.model.ActiveTimerState
import com.app.domain.model.DueUrgency
import com.app.domain.model.Task
import com.app.domain.model.TaskDueAlert
import com.app.ui.components.TaskCard
import com.app.ui.state.MainUiEvent
import com.app.ui.theme.FocusColors

@Composable
fun MyDayContent(
    myDayTasks: List<Task>,
    dueAlerts: List<TaskDueAlert>,
    activeTimer: ActiveTimerState,
    onEvent: (MainUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var quickTitle by remember { mutableStateOf("") }
    val runningTaskId = (activeTimer as? ActiveTimerState.Running)?.session?.taskId

    val mits = myDayTasks.filter { it.isMit }
    val regularToday = myDayTasks.filter { !it.isMit }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                text = "Mi Día",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Regla de las 3 MITs · Fija tus 3 tareas obligatorias de hoy",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = quickTitle,
                    onValueChange = { quickTitle = it },
                    placeholder = { Text("Agregar tarea para hoy...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        if (quickTitle.isNotBlank()) {
                            onEvent(MainUiEvent.CaptureTask(title = quickTitle, scheduleForToday = true))
                            quickTitle = ""
                        }
                    },
                ) {
                    Text("Añadir")
                }
            }
        }

        if (dueAlerts.isNotEmpty()) {
            item {
                DueAlertsBanner(dueAlerts)
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "3 MITs de Hoy (${mits.count { !it.isDone }}/3)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = FocusColors.Warning,
            )
        }

        if (mits.isEmpty()) {
            item {
                Text(
                    text = "Aún no fijaste MITs. Toca la estrella ★ en cualquier tarea para anclarla aquí.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(mits, key = { "mit-${it.id}" }) { task ->
                MyDayTaskRow(task, runningTaskId, onEvent)
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Planificadas para hoy (${regularToday.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        items(regularToday, key = { "day-${it.id}" }) { task ->
            MyDayTaskRow(task, runningTaskId, onEvent)
        }
    }
}

@Composable
private fun MyDayTaskRow(
    task: Task,
    runningTaskId: String?,
    onEvent: (MainUiEvent) -> Unit,
) {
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
        trailingAction = {
            if (!task.isDone) {
                IconButton(
                    onClick = { onEvent(MainUiEvent.PostponeToTomorrow(task.id)) },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EventRepeat,
                        contentDescription = "Posponer a mañana",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
    )
}

@Composable
private fun DueAlertsBanner(alerts: List<TaskDueAlert>) {
    val hasOverdue = alerts.any { it.urgency == DueUrgency.OVERDUE }
    val accent = if (hasOverdue) FocusColors.Danger else FocusColors.Warning

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.12f)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(
                    text = "Alertas de vencimiento (${alerts.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
            }
            alerts.take(4).forEach { alert ->
                Text(
                    text = "• ${alert.taskTitle} — ${alert.summary}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
