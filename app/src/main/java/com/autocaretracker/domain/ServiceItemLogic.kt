package com.autocaretracker.domain

import com.autocaretracker.data.local.entity.ServiceItemEntity
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

enum class ServiceItemDisplayStatus {
    OPEN,
    UPCOMING,
    DUE_SOON,
    OVERDUE,
    COMPLETED,
}

fun evaluateServiceItemStatus(
    serviceItem: ServiceItemEntity,
    currentMileage: Int,
    today: LocalDate = LocalDate.now(),
): ServiceItemDisplayStatus {
    if (serviceItem.completedAt != null) return ServiceItemDisplayStatus.COMPLETED

    val milesUntilDue = serviceItem.dueMileage?.minus(currentMileage)
    val daysUntilDue = serviceItem.dueDate?.let { ChronoUnit.DAYS.between(today, it) }

    val hasDueMileage = serviceItem.dueMileage != null
    val hasDueDate = serviceItem.dueDate != null
    if (!hasDueMileage && !hasDueDate) return ServiceItemDisplayStatus.OPEN

    val isOverdueByMileage = milesUntilDue != null && milesUntilDue < 0
    val isOverdueByDate = daysUntilDue != null && daysUntilDue < 0
    if (isOverdueByMileage || isOverdueByDate) return ServiceItemDisplayStatus.OVERDUE

    val isDueSoonByMileage = milesUntilDue != null && milesUntilDue <= 1_000
    val isDueSoonByDate = daysUntilDue != null && daysUntilDue <= 30
    return if (isDueSoonByMileage || isDueSoonByDate) {
        ServiceItemDisplayStatus.DUE_SOON
    } else {
        ServiceItemDisplayStatus.UPCOMING
    }
}

fun describeServiceItemDue(
    serviceItem: ServiceItemEntity,
    currentMileage: Int,
    today: LocalDate = LocalDate.now(),
): String {
    val parts = buildList {
        serviceItem.dueMileage?.let { dueMileage ->
            val delta = dueMileage - currentMileage
            add(
                when {
                    delta < 0 -> "Overdue by ${abs(delta).formatMileage()} miles"
                    delta == 0 -> "Due now by mileage"
                    else -> "Due in ${delta.formatMileage()} miles"
                },
            )
        }
        serviceItem.dueDate?.let { dueDate ->
            val delta = ChronoUnit.DAYS.between(today, dueDate)
            add(
                when {
                    delta < 0 -> "Overdue by ${abs(delta)} days"
                    delta == 0L -> "Due today"
                    else -> "Due in $delta days"
                },
            )
        }
    }

    return if (parts.isEmpty()) "No due date or mileage set" else parts.joinToString(" or ")
}

fun serviceItemStatusLabel(status: ServiceItemDisplayStatus): String = when (status) {
    ServiceItemDisplayStatus.OPEN -> "Open"
    ServiceItemDisplayStatus.UPCOMING -> "Upcoming"
    ServiceItemDisplayStatus.DUE_SOON -> "Due Soon"
    ServiceItemDisplayStatus.OVERDUE -> "Overdue"
    ServiceItemDisplayStatus.COMPLETED -> "Completed"
}

private fun Int.formatMileage(): String = java.text.NumberFormat.getIntegerInstance().format(this)
