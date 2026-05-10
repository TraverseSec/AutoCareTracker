package com.autocaretracker

import android.app.Application
import com.autocaretracker.data.AutoCareRepository
import com.autocaretracker.data.SettingsRepository
import com.autocaretracker.data.local.AutoCareDatabase
import com.autocaretracker.data.manual.OwnersManualImportService
import com.autocaretracker.notifications.MaintenanceReminderScheduler

class AutoCareApplication : Application() {

    val container: AutoCareContainer by lazy {
        AutoCareContainer(
            repository = AutoCareRepository(
                vehicleDao = AutoCareDatabase.getDatabase(this).vehicleDao(),
                maintenanceRecordDao = AutoCareDatabase.getDatabase(this).maintenanceRecordDao(),
                maintenanceTaskDao = AutoCareDatabase.getDatabase(this).maintenanceTaskDao(),
                futureNeedDao = AutoCareDatabase.getDatabase(this).futureNeedDao(),
                serviceItemDao = AutoCareDatabase.getDatabase(this).serviceItemDao(),
            ),
            settingsRepository = SettingsRepository(this),
            ownersManualImportService = OwnersManualImportService(this),
        )
    }

    override fun onCreate() {
        super.onCreate()
        MaintenanceReminderScheduler.ensureScheduled(this)
    }
}

data class AutoCareContainer(
    val repository: AutoCareRepository,
    val settingsRepository: SettingsRepository,
    val ownersManualImportService: OwnersManualImportService,
)
