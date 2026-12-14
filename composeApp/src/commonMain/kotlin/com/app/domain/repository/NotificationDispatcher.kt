package com.app.domain.repository

import com.app.domain.model.TaskDueAlert

interface NotificationDispatcher {
    fun notifyDueAlerts(alerts: List<TaskDueAlert>)
    fun sendTestNotification()
}
