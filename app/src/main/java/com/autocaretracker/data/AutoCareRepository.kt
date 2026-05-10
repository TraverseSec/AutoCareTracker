package com.autocaretracker.data

import com.autocaretracker.data.local.dao.FutureNeedDao
import com.autocaretracker.data.local.dao.MaintenanceRecordDao
import com.autocaretracker.data.local.dao.MaintenanceTaskDao
import com.autocaretracker.data.local.dao.ServiceItemDao
import com.autocaretracker.data.local.dao.VehicleDao
import com.autocaretracker.data.local.entity.FutureNeedEntity
import com.autocaretracker.data.local.entity.MaintenanceRecordEntity
import com.autocaretracker.data.local.entity.MaintenanceTaskEntity
import com.autocaretracker.data.local.entity.ServiceItemEntity
import com.autocaretracker.data.local.entity.ServiceItemStatuses
import com.autocaretracker.data.local.entity.TaskStates
import com.autocaretracker.data.local.entity.VehicleEntity
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class AutoCareRepository(
    private val vehicleDao: VehicleDao,
    private val maintenanceRecordDao: MaintenanceRecordDao,
    private val maintenanceTaskDao: MaintenanceTaskDao,
    private val futureNeedDao: FutureNeedDao,
    private val serviceItemDao: ServiceItemDao,
) {

    fun observeVehicles(): Flow<List<VehicleEntity>> = vehicleDao.observeAll()

    fun observeMaintenanceRecords(): Flow<List<MaintenanceRecordEntity>> =
        maintenanceRecordDao.observeAll()

    fun observeMaintenanceTasks(): Flow<List<MaintenanceTaskEntity>> =
        maintenanceTaskDao.observeAllActive()

    fun observeFutureNeeds(): Flow<List<FutureNeedEntity>> = futureNeedDao.observeAll()

    fun observeServiceItems(): Flow<List<ServiceItemEntity>> = serviceItemDao.observeAll()

    suspend fun getVehicle(vehicleId: String): VehicleEntity? = vehicleDao.getById(vehicleId)

    suspend fun getTask(taskId: String): MaintenanceTaskEntity? = maintenanceTaskDao.getById(taskId)

    suspend fun getServiceItem(serviceItemId: String): ServiceItemEntity? = serviceItemDao.getById(serviceItemId)

    suspend fun upsertVehicle(vehicle: VehicleEntity) {
        vehicleDao.upsert(vehicle.copy(updatedAt = LocalDate.now()))
    }

    suspend fun deleteVehicle(vehicle: VehicleEntity) {
        vehicleDao.delete(vehicle)
    }

    suspend fun upsertMaintenanceRecord(record: MaintenanceRecordEntity) {
        maintenanceRecordDao.upsert(record)
        updateVehicleMileageIfHigher(record.vehicleId, record.mileage)
    }

    suspend fun upsertMaintenanceTask(task: MaintenanceTaskEntity) {
        val resolvedMaintenanceType = task.maintenanceType.ifBlank { task.title.trim() }
        maintenanceTaskDao.upsert(
            task.copy(
                title = resolvedMaintenanceType,
                maintenanceType = resolvedMaintenanceType,
                updatedAt = LocalDate.now(),
            ),
        )
    }

    suspend fun deleteMaintenanceTask(task: MaintenanceTaskEntity) {
        maintenanceTaskDao.delete(task)
    }

    suspend fun upsertFutureNeed(need: FutureNeedEntity) {
        futureNeedDao.upsert(need.copy(updatedAt = LocalDate.now()))
    }

    suspend fun deleteFutureNeed(need: FutureNeedEntity) {
        futureNeedDao.delete(need)
    }

    suspend fun upsertServiceItem(serviceItem: ServiceItemEntity) {
        serviceItemDao.upsert(
            serviceItem.copy(
                title = serviceItem.title.trim(),
                status = if (serviceItem.completedAt != null) {
                    ServiceItemStatuses.COMPLETED
                } else {
                    ServiceItemStatuses.OPEN
                },
                updatedAt = LocalDate.now(),
            ),
        )
    }

    suspend fun deleteServiceItem(serviceItem: ServiceItemEntity) {
        serviceItemDao.delete(serviceItem)
    }

    suspend fun completeServiceItem(
        serviceItemId: String,
        completedDate: LocalDate,
        completedMileage: Int,
        cost: Double?,
        shopName: String,
        notes: String,
    ) {
        val serviceItem = serviceItemDao.getById(serviceItemId) ?: return
        updateVehicleMileageIfHigher(serviceItem.vehicleId, completedMileage)
        serviceItemDao.upsert(
            serviceItem.copy(
                status = ServiceItemStatuses.COMPLETED,
                completedAt = completedDate,
                completedMileage = completedMileage,
                completionCost = cost,
                completionShopName = shopName.trim(),
                completionNotes = notes.trim(),
                updatedAt = LocalDate.now(),
            ),
        )
    }

    suspend fun completeTask(
        taskId: String,
        completedDate: LocalDate,
        completedMileage: Int,
        cost: Double?,
        shopName: String,
        notes: String,
    ) {
        val task = maintenanceTaskDao.getById(taskId) ?: return
        val recordNotes = buildString {
            if (task.notes.isNotBlank()) {
                append(task.notes)
            }
            if (notes.isNotBlank()) {
                if (isNotEmpty()) append("\n\n")
                append(notes)
            }
        }
        val record = MaintenanceRecordEntity(
            id = UUID.randomUUID().toString(),
            vehicleId = task.vehicleId,
            type = task.maintenanceType.ifBlank { task.title },
            dateCompleted = completedDate,
            mileage = completedMileage,
            cost = cost,
            shopName = shopName,
            notes = recordNotes,
            createdAt = LocalDate.now(),
        )

        maintenanceRecordDao.upsert(record)
        updateVehicleMileageIfHigher(task.vehicleId, completedMileage)

        maintenanceTaskDao.upsert(
            task.copy(
                status = TaskStates.COMPLETED,
                updatedAt = LocalDate.now(),
            ),
        )

        if ((task.repeatEveryMiles ?: 0) > 0 || (task.repeatEveryMonths ?: 0) > 0) {
            val nextTask = task.copy(
                id = UUID.randomUUID().toString(),
                dueMileage = task.repeatEveryMiles?.let { completedMileage + it },
                dueDate = task.repeatEveryMonths?.let { completedDate.plusMonths(it.toLong()) },
                status = TaskStates.UPCOMING,
                createdAt = LocalDate.now(),
                updatedAt = LocalDate.now(),
            )
            maintenanceTaskDao.upsert(nextTask)
        }
    }

    private suspend fun updateVehicleMileageIfHigher(vehicleId: String, mileage: Int) {
        val vehicle = vehicleDao.getById(vehicleId) ?: return
        if (mileage > vehicle.currentMileage) {
            vehicleDao.upsert(
                vehicle.copy(
                    currentMileage = mileage,
                    updatedAt = LocalDate.now(),
                ),
            )
        }
    }
}
