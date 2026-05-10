package com.autocaretracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.util.UUID

@Entity(
    tableName = "future_needs",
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
data class FutureNeedEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val vehicleId: String,
    val title: String,
    val priority: String = FutureNeedPriorities.MEDIUM,
    val estimatedCost: Double? = null,
    val notes: String = "",
    val status: String = FutureNeedStates.OPEN,
    val createdAt: LocalDate = LocalDate.now(),
    val updatedAt: LocalDate = LocalDate.now(),
)

object FutureNeedPriorities {
    const val LOW = "low"
    const val MEDIUM = "medium"
    const val HIGH = "high"
    const val CRITICAL = "critical"

    val all = listOf(LOW, MEDIUM, HIGH, CRITICAL)
}

object FutureNeedStates {
    const val OPEN = "open"
    const val DONE = "done"
}
