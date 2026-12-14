package com.app.platform

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.app.domain.model.DueUrgency
import com.app.domain.model.TaskDueAlert
import com.app.domain.repository.NotificationDispatcher
import com.app.focusflow.R

class AndroidNotificationDispatcher(
    private val context: Context,
) : NotificationDispatcher {

    private companion object {
        const val CHANNEL_ID = "tasks_due_alerts_channel"
        const val SUMMARY_NOTIFICATION_ID = 2001
        const val TEST_NOTIFICATION_ID = 2099
    }

    init {
        createChannel()
    }

    override fun notifyDueAlerts(alerts: List<TaskDueAlert>) {
        if (alerts.isEmpty() || !hasNotificationPermission()) return

        val overdueCount = alerts.count { it.urgency == DueUrgency.OVERDUE }
        val soonCount = alerts.size - overdueCount

        val title = when {
            overdueCount > 0 && soonCount > 0 ->
                "$overdueCount vencida(s) y $soonCount por vencer"
            overdueCount > 0 ->
                if (overdueCount == 1) "Tienes 1 tarea vencida" else "Tienes $overdueCount tareas vencidas"
            else ->
                if (soonCount == 1) "1 tarea próxima a vencer" else "$soonCount tareas próximas a vencer"
        }

        val body = alerts.take(4).joinToString("\n") { "• ${it.taskTitle} (${it.summary})" }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Tasks and Projects · $title")
            .setContentText(alerts.first().taskTitle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(SUMMARY_NOTIFICATION_ID, notification)
        }
    }

    override fun sendTestNotification() {
        if (!hasNotificationPermission()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Tasks and Projects · Alertas activas")
            .setContentText("Recibirás avisos cuando una tarea esté por vencer o vencida.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(TEST_NOTIFICATION_ID, notification)
        }
    }

    private fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Vencimientos de Tareas",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Alertas de tareas vencidas y próximas a vencer"
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
}
