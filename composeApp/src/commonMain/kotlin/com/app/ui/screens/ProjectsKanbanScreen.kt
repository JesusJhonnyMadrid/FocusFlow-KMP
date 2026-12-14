package com.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.domain.model.ActiveTimerState
import com.app.domain.model.Area
import com.app.domain.model.Milestone
import com.app.domain.model.Project
import com.app.domain.model.Task
import com.app.domain.model.TaskStatus
import com.app.ui.components.TaskCard
import com.app.ui.state.MainUiEvent
import com.app.ui.state.ProjectViewMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectsKanbanContent(
    areas: List<Area>,
    projects: List<Project>,
    selectedProjectId: String?,
    viewMode: ProjectViewMode,
    selectedCalendarDateIso: String,
    milestones: List<Milestone>,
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
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Proyectos",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.CenterVertically).padding(end = 4.dp),
            )
            ProjectViewMode.entries.forEach { mode ->
                FilterChip(
                    selected = viewMode == mode,
                    onClick = { onEvent(MainUiEvent.SetProjectViewMode(mode)) },
                    label = { Text(mode.label, maxLines = 1, softWrap = false) },
                )
            }
            OutlinedButton(onClick = { showNewProjectDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Proyecto", maxLines = 1, softWrap = false)
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = selectedProjectId == null,
                onClick = { onEvent(MainUiEvent.SelectProject(null)) },
                label = { Text("Todos (${allTasks.size})", maxLines = 1, softWrap = false) },
            )
            projects.forEach { project ->
                FilterChip(
                    selected = selectedProjectId == project.id,
                    onClick = { onEvent(MainUiEvent.SelectProject(project.id)) },
                    label = { Text(project.name, maxLines = 1, softWrap = false) },
                )
            }
        }

        if (viewMode == ProjectViewMode.KANBAN || viewMode == ProjectViewMode.LIST) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = quickTaskTitle,
                    onValueChange = { quickTaskTitle = it },
                    placeholder = { Text("Nueva tarea...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                    Text("Crear", maxLines = 1, softWrap = false)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        when (viewMode) {
            ProjectViewMode.KANBAN -> KanbanBoard(filteredTasks, runningTaskId, onEvent)
            ProjectViewMode.LIST -> ProjectListView(filteredTasks, runningTaskId, onEvent)
            ProjectViewMode.CALENDAR -> ProjectCalendarView(
                tasks = filteredTasks,
                selectedDateIso = selectedCalendarDateIso,
                selectedProjectId = selectedProjectId,
                runningTaskId = runningTaskId,
                onEvent = onEvent,
            )
            ProjectViewMode.OVERVIEW -> ProjectOverviewView(
                tasks = filteredTasks,
                milestones = milestones,
                selectedProjectId = selectedProjectId,
                onEvent = onEvent,
            )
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
private fun ProjectListView(
    tasks: List<Task>,
    runningTaskId: String?,
    onEvent: (MainUiEvent) -> Unit,
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                onDelete = { onEvent(MainUiEvent.DeleteTask(task.id)) },
            )
        }
    }
}

@Composable
private fun KanbanBoard(
    tasks: List<Task>,
    runningTaskId: String?,
    onEvent: (MainUiEvent) -> Unit,
) {
    val statuses = TaskStatus.entries
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columnWidth = if (maxWidth < 500.dp) (maxWidth - 36.dp).coerceAtLeast(260.dp) else 310.dp

        Row(
            modifier = Modifier.fillMaxSize().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            statuses.forEachIndexed { index, status ->
                val columnTasks = tasks.filter { it.status == status }
                val nextStatus = statuses.getOrNull(index + 1)

                Surface(
                    modifier = Modifier.width(columnWidth).fillMaxSize(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "${status.label} (${columnTasks.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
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
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                    contentDescription = "Mover a ${nextStatus.label}",
                                                    modifier = Modifier.size(18.dp),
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
                            label = { Text(area.name, maxLines = 1, softWrap = false) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(selectedAreaId, name) },
                enabled = name.isNotBlank() && selectedAreaId.isNotBlank(),
            ) { Text("Crear", maxLines = 1, softWrap = false) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", maxLines = 1, softWrap = false) } },
    )
}
