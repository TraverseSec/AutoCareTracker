package com.autocaretracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.util.UUID

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val nickname: String,
    val year: Int,
    val make: String,
    val model: String,
    val trim: String = "",
    val currentMileage: Int,
    val vin: String = "",
    val licensePlate: String = "",
    val photoUri: String = "",
    val ownersManualUri: String = "",
    val ownersManualName: String = "",
    val ownersManualExtractedText: String = "",
    val notes: String = "",
    val createdAt: LocalDate = LocalDate.now(),
    val updatedAt: LocalDate = LocalDate.now(),
)

fun VehicleEntity.displayName(): String = buildString {
    append(year)
    append(" ")
    append(make)
    append(" ")
    append(model)
    if (trim.isNotBlank()) {
        append(" ")
        append(trim)
    }
}
