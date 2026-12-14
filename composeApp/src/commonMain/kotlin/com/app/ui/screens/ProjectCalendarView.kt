package com.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.app.domain.model.Task
import com.app.ui.components.TaskCard
import com.app.ui.state.MainUiEvent
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

@Composable
fun ProjectCalendarView(
    tasks: List<Task>,
    selectedDateIso: String,
    selectedProjectId: String?,
    runningTaskId: String?,
    onEvent: (MainUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedDate = remember(selectedDateIso) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrElse { LocalDate(2026, 1, 1) }
    }
    var visibleMonth by remember(selectedDate.year, selectedDate.monthNumber) {
        mutableStateOf(LocalDate(selectedDate.year, selectedDate.monthNumber, 1))
    }
    var newTaskTitle by remember { mutableStateOf("") }

    val tasksByDate = remember(tasks) {
        tasks.groupBy { it.scheduledDateIso ?: it.dueDateIso }
    }
    val dayTasks = tasksByDate[selectedDateIso].orEmpty()
    val unscheduledTasks = tasksByDate[null].orEmpty().filter { !it.isDone }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            CalendarMonthCard(
                visibleMonth = visibleMonth,
                selectedDate = selectedDate,
                taskCountByDate = tasksByDate.mapValues { it.value.size },
                onPrevMonth = { visibleMonth = visibleMonth.minus(DatePeriod(months = 1)) },
                onNextMonth = { visibleMonth = visibleMonth.plus(DatePeriod(months = 1)) },
                onSelectDate = { date -> onEvent(MainUiEvent.SelectCalendarDate(date.toString())) },
            )
        }

        item {
            Text(
                text = "Tareas para $selectedDateIso (${dayTasks.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = newTaskTitle,
                    onValueChange = { newTaskTitle = it },
                    placeholder = { Text("Programar tarea para $selectedDateIso...", maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        if (newTaskTitle.isNotBlank()) {
                            onEvent(
                                MainUiEvent.CaptureTask(
                                    title = newTaskTitle,
                                    projectId = selectedProjectId,
                                    scheduledDateIso = selectedDateIso,
                                ),
                            )
                            newTaskTitle = ""
                        }
                    },
                ) {
                    Text("Agendar", maxLines = 1, softWrap = false)
                }
            }
        }

        if (dayTasks.isEmpty()) {
            item {
                Text(
                    text = "Día libre. Agenda una tarea arriba o mueve una tarea sin fecha.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(dayTasks, key = { "cal-${it.id}" }) { task ->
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

        if (unscheduledTasks.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Sin fecha (${unscheduledTasks.size}) · Toca el calendario para agendar al $selectedDateIso",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(unscheduledTasks.take(6), key = { "unsched-${it.id}" }) { task ->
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
                        IconButton(
                            onClick = { onEvent(MainUiEvent.ScheduleTaskForDate(task.id, selectedDateIso)) },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = "Agendar a $selectedDateIso",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun CalendarMonthCard(
    visibleMonth: LocalDate,
    selectedDate: LocalDate,
    taskCountByDate: Map<String?, Int>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
) {
    val monthNames = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre",
    )
    val dayHeaders = listOf("L", "M", "X", "J", "V", "S", "D")
    val firstDayOfWeekOffset = visibleMonth.dayOfWeek.ordinal // 0 = Monday .. 6 = Sunday
    val nextMonthStart = visibleMonth.plus(DatePeriod(months = 1))
    val daysInMonth = (nextMonthStart.toEpochDays() - visibleMonth.toEpochDays())
    val totalCells = firstDayOfWeekOffset + daysInMonth
    val rows = (totalCells + 6) / 7

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onPrevMonth) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mes anterior")
                }
                Text(
                    text = "${monthNames[visibleMonth.monthNumber - 1]} ${visibleMonth.year}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                IconButton(onClick = onNextMonth) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Mes siguiente")
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                dayHeaders.forEach { day ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            for (row in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val dayNum = row * 7 + col - firstDayOfWeekOffset + 1
                        if (dayNum in 1..daysInMonth) {
                            val date = LocalDate(visibleMonth.year, visibleMonth.monthNumber, dayNum)
                            val isSelected = date == selectedDate
                            val count = taskCountByDate[date.toString()] ?: 0
                            CalendarDayCell(
                                dayNumber = dayNum,
                                isSelected = isSelected,
                                taskCount = count,
                                onClick = { onSelectDate(date) },
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(Modifier.weight(1f).height(42.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    isSelected: Boolean,
    taskCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
    val textColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

    Surface(
        modifier = modifier.height(42.dp).padding(2.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = dayNumber.toString(),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isSelected || taskCount > 0) FontWeight.Bold else FontWeight.Normal,
                color = textColor,
            )
            if (taskCount > 0) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}
