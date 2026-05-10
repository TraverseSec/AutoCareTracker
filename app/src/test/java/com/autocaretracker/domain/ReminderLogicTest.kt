package com.autocaretracker.domain

import com.autocaretracker.data.ReminderSettings
import com.autocaretracker.data.local.entity.MaintenanceTaskEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ReminderLogicTest {

    private val settings = ReminderSettings(
        defaultNotifyBeforeDays = 30,
        defaultNotifyBeforeMiles = 500,
    )

    @Test
    fun `task is due soon when mileage is within threshold`() {
        val task = MaintenanceTaskEntity(
            vehicleId = "vehicle-1",
            title = "Oil change",
            dueMileage = 145_000,
        )

        val status = evaluateTaskStatus(
            task = task,
            currentMileage = 144_700,
            settings = settings,
            today = LocalDate.of(2026, 4, 23),
        )

        assertEquals(MaintenanceHealthStatus.DUE_SOON, status)
    }

    @Test
    fun `task is overdue when due date has passed`() {
        val task = MaintenanceTaskEntity(
            vehicleId = "vehicle-1",
            title = "Registration renewal",
            dueDate = LocalDate.of(2026, 4, 1),
        )

        val status = evaluateTaskStatus(
            task = task,
            currentMileage = 120_000,
            settings = settings,
            today = LocalDate.of(2026, 4, 23),
        )

        assertEquals(MaintenanceHealthStatus.OVERDUE, status)
    }

    @Test
    fun `task stays good when thresholds are not close`() {
        val task = MaintenanceTaskEntity(
            vehicleId = "vehicle-1",
            title = "Transmission service",
            dueDate = LocalDate.of(2026, 8, 1),
            dueMileage = 160_000,
        )

        val status = evaluateTaskStatus(
            task = task,
            currentMileage = 150_000,
            settings = settings,
            today = LocalDate.of(2026, 4, 23),
        )

        assertEquals(MaintenanceHealthStatus.GOOD, status)
    }
}
