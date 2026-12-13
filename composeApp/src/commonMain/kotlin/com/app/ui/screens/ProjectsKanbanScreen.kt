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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.app.domain.model.Area
import com.app.domain.model.Project
import com.app.domain.model.Task
import com.app.domain.model.TaskStatus
import com.app.ui.components.TaskCard
import com.app.ui.state.MainUiEvent
import com.app.ui.state.ProjectViewMode

@Composable
fun ProjectsKanbanContent(
    areas: List<Area>,
    projects: List<Project>,
    selectedProjectId: String?,
    viewMode: ProjectViewMode,
    allTasks: List<Task>,
    activeTimer: ActiveTimerState,
    onEvent: (MainUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var quickTaskTitle by remember { mutableStateOf("") }
    val runningTaskId = (activeTimer as? ActiveTimerState.Running)?.session?.taskId

    val filteredTasks = remember(allTasks, selectedProjectId) {
        if (selectedProjectId == null) allTasks else allTasks.filter { it.projectId == selectedProjectId }
    }

    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Proyectos & Kanban",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = viewMode == ProjectViewMode.KANBAN,
                    onClick = { onEvent(MainUiEvent.SetProjectViewMode(ProjectViewMode.KANBAN)) },
                    label = { Text("Kanban") },
                )
                FilterChip(
                    selected = viewMode == ProjectViewMode.LIST,
                    onClick = { onEvent(MainUiEvent.SetProjectViewMode(ProjectViewMode.LIST)) },
                    label = { Text("Lista") },
                )
                OutlinedButton(onClick = { showNewProjectDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Proyecto")
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Project selector strip
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = selectedProjectId == null,
                onClick = { onEvent(MainUiEvent.SelectProject(null)) },
                label = { Text("Todos (${allTasks.size})") },
            )
            projects.forEach { project ->
                FilterChip(
                    selected = selectedProjectId == project.id,
                    onClick = { onEvent(MainUiEvent.SelectProject(project.id)) },
                    label = { Text(project.name) },
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = quickTaskTitle,
                onValueChange = { quickTaskTitle = it },
                placeholder = { Text("Nueva tarea en este proyecto...") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    if (quickTaskTitle.isNotBlank()) {
                        onEvent(MainUiEvent.CaptureTask(title = quickTaskTitle, projectId = selectedProjectId))
                        quickTaskTitle = ""
                    }
                },
            ) {
                Text("Crear")
            }
        }

        Spacer(Modifier.height(12.dp))

        if (viewMode == ProjectViewMode.KANBAN) {
            KanbanBoard(filteredTasks, runningTaskId, onEvent)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filteredTasks, key = { it.id }) { task ->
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
                        onDelete = { onEvent(MainUiEvent.DeleteTask(task.id)) },
                    )
                }
            }
        }
    }

    if (showNewProjectDialog) {
        NewProjectDialog(
            areas = areas,
            onDismiss = { showNewProjectDialog = false },
            onCreate = { areaId, name ->
                onEvent(MainUiEvent.CreateProject(areaId, name, 0xFF3B82F6))
                showNewProjectDialog = false
            },
        )
    }
}

@Composable
private fun KanbanBoard(
    tasks: List<Task>,
    runningTaskId: String?,
    onEvent: (MainUiEvent) -> Unit,
) {
    val statuses = TaskStatus.entries
    Row(
        modifier = Modifier.fillMaxSize().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        statuses.forEachIndexed { index, status ->
            val columnTasks = tasks.filter { it.status == status }
            val nextStatus = statuses.getOrNull(index + 1)

            Surface(
                modifier = Modifier.width(300.dp).fillMaxSize(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "${status.label} (${columnTasks.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(columnTasks, key = { it.id }) { task ->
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
                                    if (nextStatus != null) {
                                        IconButton(
                                            onClick = { onEvent(MainUiEvent.UpdateTaskStatus(task.id, nextStatus)) },
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = "Mover a ${nextStatus.label}",
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewProjectDialog(
    areas: List<Area>,
    onDismiss: () -> Unit,
    onCreate: (areaId: String, name: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var selectedAreaId by remember { mutableStateOf(areas.firstOrNull()?.id ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo Proyecto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del proyecto") },
                    singleLine = true,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    areas.forEach { area ->
                        FilterChip(
                            selected = selectedAreaId == area.id,
                            onClick = { selectedAreaId = area.id },
                            label = { Text(area.name) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(selectedAreaId, name) },
                enabled = name.isNotBlank() && selectedAreaId.isNotBlank(),
            ) { Text("Crear") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
