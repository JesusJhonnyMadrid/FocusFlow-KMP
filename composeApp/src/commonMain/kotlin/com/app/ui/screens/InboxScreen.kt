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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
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
import com.app.domain.model.GtdBucket
import com.app.domain.model.Project
import com.app.domain.model.Task
import com.app.ui.components.TaskCard
import com.app.ui.state.MainUiEvent

@Composable
fun InboxContent(
    inboxTasks: List<Task>,
    projects: List<Project>,
    activeTimer: ActiveTimerState,
    onEvent: (MainUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var captureText by remember { mutableStateOf("") }
    val runningTaskId = (activeTimer as? ActiveTimerState.Running)?.session?.taskId
    val defaultProjectId = projects.firstOrNull()?.id

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                text = "Inbox (GTD)",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Captura en 2 segundos · Clarifica rápido a Próxima Acción, Proyecto o Algún Día",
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
                    value = captureText,
                    onValueChange = { captureText = it },
                    placeholder = { Text("Captura rápida al Inbox...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        if (captureText.isNotBlank()) {
                            onEvent(MainUiEvent.CaptureTask(title = captureText))
                            captureText = ""
                        }
                    },
                ) {
                    Text("Capturar")
                }
            }
        }

        if (inboxTasks.isEmpty()) {
            item {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Inbox Cero. Todo clarificado.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(inboxTasks, key = { it.id }) { task ->
                val isRunning = runningTaskId == task.id
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TaskCard(
                        task = task,
                        isTimerRunningForTask = isRunning,
                        onToggleDone = { onEvent(MainUiEvent.ToggleTaskDone(task)) },
                        onToggleMit = { onEvent(MainUiEvent.ToggleMit(task.id)) },
                        onTimerToggle = {
                            if (isRunning) onEvent(MainUiEvent.StopTimer)
                            else onEvent(MainUiEvent.StartTimer(task.id))
                        },
                        onDelete = { onEvent(MainUiEvent.DeleteTask(task.id)) },
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(start = 8.dp),
                    ) {
                        AssistChip(
                            onClick = { onEvent(MainUiEvent.ClarifyTask(task.id, GtdBucket.NEXT_ACTION)) },
                            label = { Text("→ Próxima acción", maxLines = 1, softWrap = false) },
                        )
                        if (defaultProjectId != null) {
                            AssistChip(
                                onClick = {
                                    onEvent(MainUiEvent.ClarifyTask(task.id, GtdBucket.PROJECT, defaultProjectId))
                                },
                                label = { Text("→ Proyecto", maxLines = 1, softWrap = false) },
                            )
                        }
                        AssistChip(
                            onClick = { onEvent(MainUiEvent.ClarifyTask(task.id, GtdBucket.SOMEDAY)) },
                            label = { Text("→ Algún día", maxLines = 1, softWrap = false) },
                        )
                    }
                }
            }
        }
    }
}
