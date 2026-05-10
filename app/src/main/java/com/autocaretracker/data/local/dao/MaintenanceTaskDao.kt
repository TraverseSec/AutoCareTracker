package com.autocaretracker.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.autocaretracker.data.local.entity.MaintenanceTaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MaintenanceTaskDao {
    @Query("SELECT * FROM maintenance_tasks WHERE status != 'completed' ORDER BY updatedAt DESC")
    fun observeAllActive(): Flow<List<MaintenanceTaskEntity>>

    @Query("SELECT * FROM maintenance_tasks WHERE id = :taskId LIMIT 1")
    suspend fun getById(taskId: String): MaintenanceTaskEntity?

    @Upsert
    suspend fun upsert(task: MaintenanceTaskEntity)

    @Delete
    suspend fun delete(task: MaintenanceTaskEntity)
}

