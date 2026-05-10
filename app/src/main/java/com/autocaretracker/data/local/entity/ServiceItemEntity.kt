package com.autocaretracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.util.UUID

@Entity(
    tableName = "service_items",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("vehicleId")],
)
data class ServiceItemEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val vehicleId: String,
    val type: String = ServiceItemTypes.MAINTENANCE,
    val status: String = ServiceItemStatuses.OPEN,
    val priority: String = ServiceItemPriorities.MEDIUM,
    val dueMileage: Int? = null,
    val dueDate: LocalDate? = null,
    val estimatedCost: Double? = null,
    val notes: String = "",
    val createdAt: LocalDate = LocalDate.now(),
    val updatedAt: LocalDate = LocalDate.now(),
    val completedAt: LocalDate? = null,
    val completedMileage: Int? = null,
    val completionCost: Double? = null,
    val completionShopName: String = "",
    val completionNotes: String = "",
)

object ServiceItemTypes {
    const val MAINTENANCE = "Maintenance"
    const val REPAIR = "Repair"
    const val INSPECTION = "Inspection"
    const val UPGRADE = "Upgrade"
    const val ISSUE = "Issue"

    val all = listOf(MAINTENANCE, REPAIR, INSPECTION, UPGRADE, ISSUE)
}

object ServiceItemStatuses {
    const val OPEN = "open"
    const val UPCOMING = "upcoming"
    const val DUE_SOON = "due_soon"
    const val OVERDUE = "overdue"
    const val COMPLETED = "completed"
}

object ServiceItemPriorities {
    const val LOW = "low"
    const val MEDIUM = "medium"
    const val HIGH = "high"

    val all = listOf(LOW, MEDIUM, HIGH)
}
