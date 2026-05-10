package com.autocaretracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.util.UUID

@Entity(
    tableName = "maintenance_tasks",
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
data class MaintenanceTaskEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val vehicleId: String,
    val title: String,
    val maintenanceType: String = "",
    val dueDate: LocalDate? = null,
    val dueMileage: Int? = null,
    val repeatEveryMiles: Int? = null,
    val repeatEveryMonths: Int? = null,
    val notifyBeforeMiles: Int? = 500,
    val notifyBeforeDays: Int? = 30,
    val status: String = TaskStates.UPCOMING,
    val notes: String = "",
    val createdAt: LocalDate = LocalDate.now(),
    val updatedAt: LocalDate = LocalDate.now(),
)

object TaskStates {
    const val UPCOMING = "upcoming"
    const val COMPLETED = "completed"
}

