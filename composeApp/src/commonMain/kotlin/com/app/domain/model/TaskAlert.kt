package com.app.domain.model

enum class DueUrgency(val label: String) {
    OVERDUE("Vencida"),
    DUE_TODAY("Vence hoy"),
    DUE_SOON("Por vencer"),
}

data class TaskDueAlert(
    val taskId: String,
    val taskTitle: String,
    val dueDateIso: String,
    val urgency: DueUrgency,
    val daysDelta: Int,
) {
    val summary: String
        get() = when (urgency) {
            DueUrgency.OVERDUE -> {
                val overdueDays = -daysDelta
                if (overdueDays == 1) "Vencida hace 1 día" else "Vencida hace $overdueDays días"
            }
            DueUrgency.DUE_TODAY -> "Vence hoy ($dueDateIso)"
            DueUrgency.DUE_SOON -> "Vence mañana ($dueDateIso)"
        }
}
