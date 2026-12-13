package com.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.domain.model.EisenhowerQuadrant
import com.app.domain.model.Task
import com.app.ui.theme.FocusColors

@Composable
fun TaskCard(
    task: Task,
    isTimerRunningForTask: Boolean,
    onToggleDone: () -> Unit,
    onToggleMit: () -> Unit,
    onTimerToggle: () -> Unit,
    onDelete: (() -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = task.isDone, onCheckedChange = { onToggleDone() })

            Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (task.isMit) FontWeight.SemiBold else FontWeight.Normal,
                    textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QuadrantBadge(task.quadrant)
                    val actualMin = task.actualSeconds / 60L
                    val timeLabel = when {
                        task.estimatedMinutes != null -> "${actualMin}m / ${task.estimatedMinutes}m"
                        actualMin > 0L -> "${actualMin}m foco"
                        else -> null
                    }
                    if (timeLabel != null) {
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (task.carryOverCount > 0) {
                        Text(
                            text = "↻ ${task.carryOverCount}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = FocusColors.Warning,
                        )
                    }
                }
            }

            trailingAction?.invoke()

            IconButton(onClick = onToggleMit) {
                Icon(
                    imageVector = if (task.isMit) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = "Fijar MIT",
                    tint = if (task.isMit) FocusColors.Warning else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }

            IconButton(onClick = onTimerToggle) {
                Icon(
                    imageVector = if (isTimerRunningForTask) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = if (isTimerRunningForTask) "Detener" else "Iniciar cronómetro",
                    tint = if (isTimerRunningForTask) FocusColors.Danger else FocusColors.Primary,
                )
            }

            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Eliminar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun QuadrantBadge(quadrant: EisenhowerQuadrant) {
    val color = when (quadrant) {
        EisenhowerQuadrant.DO_NOW -> FocusColors.Danger
        EisenhowerQuadrant.SCHEDULE -> FocusColors.Primary
        EisenhowerQuadrant.DELEGATE -> FocusColors.Warning
        EisenhowerQuadrant.ELIMINATE -> FocusColors.Muted
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.14f),
    ) {
        Text(
            text = quadrant.title,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
