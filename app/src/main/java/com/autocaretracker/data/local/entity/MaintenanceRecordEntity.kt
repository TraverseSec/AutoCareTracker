package com.autocaretracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(
    tableName = "maintenance_records",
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
data class MaintenanceRecordEntity(
    @PrimaryKey val id: String,
    val vehicleId: String,
    val type: String,
    val dateCompleted: LocalDate,
    val mileage: Int,
    val cost: Double? = null,
    val shopName: String = "",
    val notes: String = "",
    val createdAt: LocalDate = LocalDate.now(),
)

object MaintenanceTypes {
    val all = listOf(
        "Oil change",
        "Oil filter replacement",
        "Tire rotation",
        "Tire pressure check",
        "Brake inspection",
        "Brake pad replacement",
        "Brake fluid change",
        "Engine air filter replacement",
        "Cabin air filter replacement",
        "Windshield wiper replacement",
        "Battery check/replacement",
        "Coolant check/flush",
        "Transmission fluid change",
        "Spark plug replacement",
        "Wheel alignment",
        "Tire replacement",
        "Belt inspection/replacement",
        "Hose inspection/replacement",
        "Power steering fluid check",
        "Differential fluid change",
        "Transfer case fluid change",
        "Washer fluid refill",
        "Headlight/taillight bulb replacement",
        "Fuel system cleaning",
        "Suspension inspection",
        "AC service",
    )
}
