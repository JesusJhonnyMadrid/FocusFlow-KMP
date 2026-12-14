package com.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.app.domain.model.EisenhowerQuadrant
import com.app.domain.model.Milestone
import com.app.domain.model.Task
import com.app.domain.model.TaskStatus
import com.app.ui.state.MainUiEvent
import com.app.ui.theme.FocusColors
import kotlin.math.roundToInt

/**
 * Decision-making overview for a project: progress %, timebox estimate vs actual,
 * Eisenhower priority breakdown, and Milestones checklist.
 */
@Composable
fun ProjectOverviewView(
    tasks: List<Task>,
    milestones: List<Milestone>,
    selectedProjectId: String?,
    onEvent: (MainUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var newMilestoneTitle by remember { mutableStateOf("") }

    val total = tasks.size
    val doneCount = tasks.count { it.status == TaskStatus.DONE }
    val inProgressCount = tasks.count { it.status == TaskStatus.IN_PROGRESS }
    val inReviewCount = tasks.count { it.status == TaskStatus.IN_REVIEW }
    val todoCount = tasks.count { it.status == TaskStatus.TODO }
    val completionPct = if (total == 0) 0 else ((doneCount.toDouble() / total) * 100.0).roundToInt()

    val estimatedMin = tasks.sumOf { it.estimatedMinutes ?: 0 }
    val actualMin = tasks.sumOf { it.actualSeconds } / 60L

    val primaryColor = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Estado del Proyecto", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("$completionPct% completado", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = primaryColor)
                    }

                    Canvas(modifier = Modifier.fillMaxWidth().height(14.dp)) {
                        val safeTotal = total.coerceAtLeast(1).toFloat()
                        val segments = listOf(
                            doneCount to FocusColors.Secondary,
                            inReviewCount to FocusColors.Warning,
                            inProgressCount to primaryColor,
                            todoCount to FocusColors.Muted.copy(alpha = 0.35f),
                        )
                        var offsetX = 0f
                        segments.forEach { (count, color) ->
                            val w = (count / safeTotal) * size.width
                            if (w > 0f) {
                                drawRoundRect(
                                    color = color,
                                    topLeft = Offset(offsetX, 0f),
                                    size = Size(w, size.height),
                                    cornerRadius = CornerRadius(6f, 6f),
                                )
                                offsetX += w
                            }
                        }
                    }

                    Text(
                        text = "Por hacer: $todoCount · En progreso: $inProgressCount · Revisión: $inReviewCount · Hecho: $doneCount",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Esfuerzo estimado: ${estimatedMin}m · Foco real invertido: ${actualMin}m",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Mapa de Decisiones (Prioridad)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    EisenhowerQuadrant.entries.forEach { quadrant ->
                        val count = tasks.count { !it.isDone && it.quadrant == quadrant }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${quadrant.title} (${quadrant.subtitle})", style = MaterialTheme.typography.bodySmall)
                            Text("$count pendientes", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Text("Hitos (Milestones)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (selectedProjectId != null) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = newMilestoneTitle,
                        onValueChange = { newMilestoneTitle = it },
                        placeholder = { Text("Nuevo hito clave del proyecto...", maxLines = 1) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            if (newMilestoneTitle.isNotBlank()) {
                                onEvent(MainUiEvent.CreateMilestone(selectedProjectId, newMilestoneTitle))
                                newMilestoneTitle = ""
                            }
                        },
                    ) {
                        Text("Añadir", maxLines = 1, softWrap = false)
                    }
                }
            } else {
                Text(
                    text = "Selecciona un proyecto específico arriba para crear y gestionar sus hitos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items(milestones, key = { it.id }) { milestone ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = milestone.isCompleted,
                        onCheckedChange = { onEvent(MainUiEvent.ToggleMilestone(milestone.id, !milestone.isCompleted)) },
                    )
                    Text(
                        text = milestone.title,
                        style = MaterialTheme.typography.bodyMedium,
                        textDecoration = if (milestone.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    )
                }
            }
        }
    }
}
