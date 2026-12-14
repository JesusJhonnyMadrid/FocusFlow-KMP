package com.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickCaptureDialog(
    onDismiss: () -> Unit,
    onCapture: (
        title: String,
        estimatedMinutes: Int?,
        isUrgent: Boolean,
        isImportant: Boolean,
        dueDateIso: String?,
    ) -> Unit,
) {
    val todayDate = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date }
    val todayIso = todayDate.toString()
    val tomorrowIso = todayDate.plus(DatePeriod(days = 1)).toString()

    var title by remember { mutableStateOf("") }
    var estimateText by remember { mutableStateOf("") }
    var dueDateText by remember { mutableStateOf("") }
    var isUrgent by remember { mutableStateOf(false) }
    var isImportant by remember { mutableStateOf(true) }

    val submit = {
        if (title.isNotBlank()) {
            val cleanDue = dueDateText.trim().takeIf { it.isNotEmpty() }
            onCapture(title.trim(), estimateText.toIntOrNull(), isUrgent, isImportant, cleanDue)
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Captura rápida → Inbox") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("¿Qué tienes en mente?") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                )
                OutlinedTextField(
                    value = estimateText,
                    onValueChange = { estimateText = it.filter(Char::isDigit) },
                    label = { Text("Timebox estimado (minutos, opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    value = dueDateText,
                    onValueChange = { dueDateText = it },
                    label = { Text("Fecha límite (YYYY-MM-DD, opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = dueDateText == todayIso,
                        onClick = { dueDateText = todayIso },
                        label = { Text("Vence hoy", maxLines = 1, softWrap = false) },
                    )
                    FilterChip(
                        selected = dueDateText == tomorrowIso,
                        onClick = { dueDateText = tomorrowIso },
                        label = { Text("Vence mañana", maxLines = 1, softWrap = false) },
                    )
                    FilterChip(
                        selected = dueDateText.isBlank(),
                        onClick = { dueDateText = "" },
                        label = { Text("Sin fecha", maxLines = 1, softWrap = false) },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isImportant,
                        onClick = { isImportant = !isImportant },
                        label = { Text("Importante", maxLines = 1, softWrap = false) },
                    )
                    FilterChip(
                        selected = isUrgent,
                        onClick = { isUrgent = !isUrgent },
                        label = { Text("Urgente", maxLines = 1, softWrap = false) },
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = submit, enabled = title.isNotBlank()) {
                Text("Guardar", maxLines = 1, softWrap = false)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", maxLines = 1, softWrap = false)
            }
        },
    )
}
