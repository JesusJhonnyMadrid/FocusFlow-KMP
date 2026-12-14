package com.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.domain.model.ActiveTimerState
import com.app.ui.theme.FocusColors
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock

/**
 * Leaf Composable isolating per-second timer recomposition from the rest of the screen.
 * Stops ticking completely when idle or when the window is minimized (0% CPU/GPU).
 */
@Composable
fun ActiveTimerBar(
    timerState: ActiveTimerState,
    isWindowVisible: Boolean,
    onStopClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (timerState !is ActiveTimerState.Running) return

    var elapsedSeconds by remember(timerState.session.id) {
        mutableStateOf(timerState.session.elapsedSecondsAt(Clock.System.now()))
    }

    LaunchedEffect(timerState.session.id, isWindowVisible) {
        if (!isWindowVisible) return@LaunchedEffect
        while (true) {
            elapsedSeconds = timerState.session.elapsedSecondsAt(Clock.System.now())
            delay(1_000L)
        }
    }

    val focusLimitSeconds = timerState.session.mode.focusMinutes?.times(60L)
    val displayText = if (focusLimitSeconds != null) {
        val remaining = (focusLimitSeconds - elapsedSeconds).coerceAtLeast(0L)
        "${formatDuration(remaining)} / ${timerState.session.mode.label}"
    } else {
        "${formatDuration(elapsedSeconds)} · ${timerState.session.mode.label}"
    }

    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(primary.copy(alpha = 0.14f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Timer,
                contentDescription = null,
                tint = primary,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = timerState.taskTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = displayText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = primary,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.width(8.dp))
            FilledTonalIconButton(onClick = onStopClick) {
                Icon(
                    imageVector = Icons.Default.Stop,
                    contentDescription = "Detener cronómetro",
                    tint = FocusColors.Danger,
                )
            }
        }
    }
}

fun formatDuration(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hours = (safe / 3600L).toString().padStart(2, '0')
    val minutes = ((safe % 3600L) / 60L).toString().padStart(2, '0')
    val seconds = (safe % 60L).toString().padStart(2, '0')
    return if (safe >= 3600L) "$hours:$minutes:$seconds" else "$minutes:$seconds"
}
