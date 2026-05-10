package com.autocaretracker.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.autocaretracker.data.local.entity.ServiceItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ServiceItemDao {
    @Query("SELECT * FROM service_items ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ServiceItemEntity>>

    @Query("SELECT * FROM service_items WHERE vehicleId = :vehicleId ORDER BY createdAt DESC")
    fun observeByVehicle(vehicleId: String): Flow<List<ServiceItemEntity>>

    @Query("SELECT * FROM service_items WHERE id = :serviceItemId LIMIT 1")
    suspend fun getById(serviceItemId: String): ServiceItemEntity?

    @Upsert
    suspend fun upsert(serviceItem: ServiceItemEntity)

    @Delete
    suspend fun delete(serviceItem: ServiceItemEntity)
}
