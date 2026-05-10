package com.autocaretracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.autocaretracker.data.local.dao.FutureNeedDao
import com.autocaretracker.data.local.dao.MaintenanceRecordDao
import com.autocaretracker.data.local.dao.MaintenanceTaskDao
import com.autocaretracker.data.local.dao.ServiceItemDao
import com.autocaretracker.data.local.dao.VehicleDao
import com.autocaretracker.data.local.entity.FutureNeedEntity
import com.autocaretracker.data.local.entity.MaintenanceRecordEntity
import com.autocaretracker.data.local.entity.MaintenanceTaskEntity
import com.autocaretracker.data.local.entity.ServiceItemEntity
import com.autocaretracker.data.local.entity.VehicleEntity

@Database(
    entities = [
        VehicleEntity::class,
        MaintenanceRecordEntity::class,
        MaintenanceTaskEntity::class,
        FutureNeedEntity::class,
        ServiceItemEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
@TypeConverters(DateConverters::class)
abstract class AutoCareDatabase : RoomDatabase() {

    abstract fun vehicleDao(): VehicleDao
    abstract fun maintenanceRecordDao(): MaintenanceRecordDao
    abstract fun maintenanceTaskDao(): MaintenanceTaskDao
    abstract fun futureNeedDao(): FutureNeedDao
    abstract fun serviceItemDao(): ServiceItemDao

    companion object {
        @Volatile
        private var INSTANCE: AutoCareDatabase? = null

        fun getDatabase(context: Context): AutoCareDatabase =
            INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AutoCareDatabase::class.java,
                    "auto_care_tracker.db",
                ).fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
