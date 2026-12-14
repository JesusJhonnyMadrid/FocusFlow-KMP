package com.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.domain.model.AccentTheme
import com.app.domain.model.AppearanceSettings
import com.app.domain.model.SyncState
import com.app.domain.model.ThemeMode
import com.app.domain.model.UpdateInfo
import com.app.ui.state.MainUiEvent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsContent(
    appVersion: String,
    appearance: AppearanceSettings,
    dueAlertsCount: Int,
    syncState: SyncState,
    updateInfo: UpdateInfo?,
    exportedPreview: String?,
    onEvent: (MainUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var supabaseUrl by remember { mutableStateOf("") }
    var supabaseKey by remember { mutableStateOf("") }
    val uriHandler = LocalUriHandler.current

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Ajustes, Temas & Sync", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        item {
            AppearanceCard(appearance = appearance, onEvent = onEvent)
        }

        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Notificaciones de Vencimiento", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "Alertas activas (vencidas / hoy / mañana): $dueAlertsCount",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(onClick = { onEvent(MainUiEvent.CheckDueAlertsNow) }) {
                            Text("Revisar vencimientos", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = { onEvent(MainUiEvent.SendTestNotification) }) {
                            Text("Probar notificación", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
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
                    Text("Versión actual: v$appVersion", style = MaterialTheme.typography.bodySmall)
                    if (updateInfo != null) {
                        val msg = if (updateInfo.isUpdateAvailable) {
                            "Nueva versión disponible: ${updateInfo.latestVersion}"
                        } else {
                            "Estás al día (${updateInfo.latestVersion})"
                        }
                        Text(msg, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(onClick = { onEvent(MainUiEvent.CheckUpdates) }) {
                            Text("Buscar actualizaciones", maxLines = 1, softWrap = false)
                        }
                        if (updateInfo != null && updateInfo.isUpdateAvailable) {
                            Button(
                                onClick = {
                                    val targetUrl = updateInfo.downloadUrl ?: updateInfo.releaseUrl
                                    uriHandler.openUri(targetUrl)
                                },
                            ) {
                                Text("Descargar actualización", maxLines = 1, softWrap = false)
                            }
                        }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceCard(
    appearance: AppearanceSettings,
    onEvent: (MainUiEvent) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Apariencia · Modo Día / Noche y Color de Líneas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = appearance.themeMode == mode,
                        onClick = { onEvent(MainUiEvent.SetThemeMode(mode)) },
                        label = { Text(mode.label, maxLines = 1, softWrap = false) },
                    )
                }
            }

            Text(
                text = "Color principal (${appearance.accentTheme.label})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AccentTheme.entries.forEach { accent ->
                    val swatch = Color(accent.primaryHex)
                    val isSelected = appearance.accentTheme == accent
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { onEvent(MainUiEvent.SetAccentTheme(accent)) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = accent.label,
                                    tint = if (accent == AccentTheme.YELLOW) Color.Black else Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Text(
                            text = accent.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}
