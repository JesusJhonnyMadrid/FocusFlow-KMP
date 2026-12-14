package com.app.platform

import com.app.domain.model.DueUrgency
import com.app.domain.model.TaskDueAlert
import com.app.domain.repository.NotificationDispatcher
import java.awt.Image
import java.awt.SystemTray
import java.awt.Toolkit
import java.awt.TrayIcon
import java.awt.image.BufferedImage

class DesktopNotificationDispatcher : NotificationDispatcher {

    private var trayIcon: TrayIcon? = null

    private fun ensureTrayIcon(): TrayIcon? {
        if (trayIcon != null) return trayIcon
        if (!SystemTray.isSupported()) return null
        return runCatching {
            val stream = javaClass.classLoader?.getResourceAsStream("app_icon.png")
            val image: Image = if (stream != null) {
                Toolkit.getDefaultToolkit().createImage(stream.readBytes())
            } else {
                BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB)
            }
            val icon = TrayIcon(image, "Tasks and Projects").apply {
                isImageAutoSize = true
            }
            SystemTray.getSystemTray().add(icon)
            trayIcon = icon
            icon
        }.getOrNull()
    }

    override fun notifyDueAlerts(alerts: List<TaskDueAlert>) {
        if (alerts.isEmpty()) return
        val icon = ensureTrayIcon() ?: return
        val hasOverdue = alerts.any { it.urgency == DueUrgency.OVERDUE }
        val title = if (hasOverdue) {
            "Tasks and Projects · Tareas vencidas (${alerts.size})"
        } else {
            "Tasks and Projects · Próximos vencimientos (${alerts.size})"
        }
        val body = alerts.take(3).joinToString(" | ") { "${it.taskTitle} (${it.summary})" }
        val type = if (hasOverdue) TrayIcon.MessageType.WARNING else TrayIcon.MessageType.INFO
        runCatching { icon.displayMessage(title, body, type) }
    }

    override fun sendTestNotification() {
        val icon = ensureTrayIcon() ?: return
        runCatching {
            icon.displayMessage(
                "Tasks and Projects · Alertas activas",
                "Recibirás avisos cuando una tarea esté por vencer o vencida.",
                TrayIcon.MessageType.INFO,
            )
        }
    }
}
