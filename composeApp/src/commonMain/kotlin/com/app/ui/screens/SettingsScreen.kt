package com.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.domain.model.SyncState
import com.app.domain.model.UpdateInfo
import com.app.ui.state.MainUiEvent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsContent(
    syncState: SyncState,
    updateInfo: UpdateInfo?,
    exportedPreview: String?,
    onEvent: (MainUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var supabaseUrl by remember { mutableStateOf("") }
    var supabaseKey by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Ajustes, Sync & Respaldos", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }

        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sincronización Supabase (Capa Gratuita)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    val statusLabel = when (syncState) {
                        SyncState.OfflineLocalOnly -> "Modo 100% Local (SQLite)"
                        SyncState.Idle -> "Conectado y sincronizado"
                        SyncState.Syncing -> "Sincronizando..."
                        is SyncState.Error -> "Error: ${syncState.message}"
                    }
                    Text("Estado: $statusLabel", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = supabaseUrl,
                        onValueChange = { supabaseUrl = it },
                        label = { Text("Supabase Project URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = supabaseKey,
                        onValueChange = { supabaseKey = it },
                        label = { Text("Supabase Anon Key") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(onClick = { onEvent(MainUiEvent.ConfigureSupabase(supabaseUrl, supabaseKey)) }) {
                            Text("Guardar credenciales", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = { onEvent(MainUiEvent.SyncNow) }) {
                            Text("Sincronizar ahora", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Exportación de Respaldos (Local-First)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(onClick = { onEvent(MainUiEvent.ExportJson) }) {
                            Text("Exportar JSON", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = { onEvent(MainUiEvent.ExportCsv) }) {
                            Text("Exportar CSV", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Actualizaciones (GitHub Releases)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Versión actual: v1.0.0", style = MaterialTheme.typography.bodySmall)
                    if (updateInfo != null) {
                        val msg = if (updateInfo.isUpdateAvailable) {
                            "Nueva versión disponible: ${updateInfo.latestVersion}"
                        } else {
                            "Estás al día (${updateInfo.latestVersion})"
                        }
                        Text(msg, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(onClick = { onEvent(MainUiEvent.CheckUpdates) }) {
                        Text("Buscar actualizaciones")
                    }
                }
            }
        }
    }

    if (exportedPreview != null) {
        AlertDialog(
            onDismissRequest = { onEvent(MainUiEvent.ClearExportPreview) },
            title = { Text("Respaldo generado") },
            text = { Text(exportedPreview.take(1500), style = MaterialTheme.typography.bodySmall) },
            confirmButton = {
                TextButton(onClick = { onEvent(MainUiEvent.ClearExportPreview) }) { Text("Cerrar") }
            },
        )
    }
}
