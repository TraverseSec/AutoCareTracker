package com.autocaretracker.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.autocaretracker.data.local.entity.FutureNeedEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FutureNeedDao {
    @Query("SELECT * FROM future_needs ORDER BY CASE priority WHEN 'high' THEN 0 WHEN 'medium' THEN 1 ELSE 2 END, updatedAt DESC")
    fun observeAll(): Flow<List<FutureNeedEntity>>

    @Upsert
    suspend fun upsert(need: FutureNeedEntity)

    @Delete
    suspend fun delete(need: FutureNeedEntity)
}

