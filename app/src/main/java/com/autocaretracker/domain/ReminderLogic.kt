package com.autocaretracker.domain

import com.autocaretracker.data.ReminderSettings
import com.autocaretracker.data.local.entity.MaintenanceTaskEntity
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class MaintenanceHealthStatus {
    GOOD,
    DUE_SOON,
    OVERDUE,
    COMPLETED,
}

fun evaluateTaskStatus(
    task: MaintenanceTaskEntity,
    currentMileage: Int,
    settings: ReminderSettings,
    today: LocalDate = LocalDate.now(),
): MaintenanceHealthStatus {
    if (task.status == "completed") return MaintenanceHealthStatus.COMPLETED

    val notifyBeforeDays = task.notifyBeforeDays ?: settings.defaultNotifyBeforeDays
    val notifyBeforeMiles = task.notifyBeforeMiles ?: settings.defaultNotifyBeforeMiles

    val daysUntilDue = task.dueDate?.let { ChronoUnit.DAYS.between(today, it) }
    val milesUntilDue = task.dueMileage?.minus(currentMileage)

    val isOverdueByDate = daysUntilDue != null && daysUntilDue < 0
    val isOverdueByMileage = milesUntilDue != null && milesUntilDue < 0
    if (isOverdueByDate || isOverdueByMileage) return MaintenanceHealthStatus.OVERDUE

    val isDueSoonByDate = daysUntilDue != null && daysUntilDue <= notifyBeforeDays
    val isDueSoonByMileage = milesUntilDue != null && milesUntilDue <= notifyBeforeMiles
    return if (isDueSoonByDate || isDueSoonByMileage) {
        MaintenanceHealthStatus.DUE_SOON
    } else {
        MaintenanceHealthStatus.GOOD
    }
}

fun describeDueTiming(
    task: MaintenanceTaskEntity,
    currentMileage: Int,
    today: LocalDate = LocalDate.now(),
): String {
    val parts = buildList {
        task.dueMileage?.let { dueMileage ->
            val delta = dueMileage - currentMileage
            add(
                when {
                    delta < 0 -> "Over by ${kotlin.math.abs(delta).formatMileage()} miles"
                    delta == 0 -> "Due now by mileage"
                    else -> "Due in ${delta.formatMileage()} miles"
                },
            )
        }

        task.dueDate?.let { dueDate ->
            val delta = ChronoUnit.DAYS.between(today, dueDate)
            add(
                when {
                    delta < 0 -> "Over by ${kotlin.math.abs(delta)} days"
                    delta == 0L -> "Due today"
                    else -> "Due in $delta days"
                },
            )
        }
    }

    return if (parts.isEmpty()) "No due date or mileage set" else parts.joinToString(" or ")
}

fun maintenanceStatusLabel(status: MaintenanceHealthStatus): String = when (status) {
    MaintenanceHealthStatus.GOOD -> "Good"
    MaintenanceHealthStatus.DUE_SOON -> "Due Soon"
    MaintenanceHealthStatus.OVERDUE -> "Overdue"
    MaintenanceHealthStatus.COMPLETED -> "Completed"
}

private fun Int.formatMileage(): String = java.text.NumberFormat.getIntegerInstance().format(this)

