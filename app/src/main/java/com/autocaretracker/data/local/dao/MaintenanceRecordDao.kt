package com.autocaretracker.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.autocaretracker.data.local.entity.MaintenanceRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MaintenanceRecordDao {
    @Query("SELECT * FROM maintenance_records ORDER BY dateCompleted DESC, createdAt DESC")
    fun observeAll(): Flow<List<MaintenanceRecordEntity>>

    @Upsert
    suspend fun upsert(record: MaintenanceRecordEntity)
}

