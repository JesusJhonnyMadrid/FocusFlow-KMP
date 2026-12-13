package com.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.ViewKanban
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppDestination(
    val label: String,
    val icon: ImageVector,
) {
    MY_DAY("Mi Día", Icons.Outlined.WbSunny),
    INBOX("Inbox", Icons.Outlined.Inbox),
    PROJECTS("Proyectos", Icons.Outlined.ViewKanban),
    MATRIX("Matriz", Icons.Outlined.GridView),
    TIMER("Foco", Icons.Outlined.Timer),
    DASHBOARD("Métricas", Icons.Outlined.BarChart),
    SETTINGS("Ajustes", Icons.Outlined.Settings),
}
