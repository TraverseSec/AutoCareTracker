package com.autocaretracker.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.autocaretracker.AutoCareContainer
import com.autocaretracker.data.ReminderSettings
import com.autocaretracker.data.local.entity.FutureNeedEntity
import com.autocaretracker.data.local.entity.FutureNeedStates
import com.autocaretracker.data.local.entity.MaintenanceRecordEntity
import com.autocaretracker.data.local.entity.MaintenanceTaskEntity
import com.autocaretracker.data.local.entity.ServiceItemEntity
import com.autocaretracker.data.local.entity.VehicleEntity
import com.autocaretracker.domain.ParsedVehicleInfo
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AutoCareUiState(
    val vehicles: List<VehicleEntity> = emptyList(),
    val maintenanceRecords: List<MaintenanceRecordEntity> = emptyList(),
    val maintenanceTasks: List<MaintenanceTaskEntity> = emptyList(),
    val futureNeeds: List<FutureNeedEntity> = emptyList(),
    val serviceItems: List<ServiceItemEntity> = emptyList(),
    val settings: ReminderSettings = ReminderSettings(),
    val vehicleDraftManualImporting: Boolean = false,
    val vehicleDraftManualError: String? = null,
    val vehicleDraftManualImport: VehicleDraftManualImport? = null,
    val ownersManualImportingVehicleId: String? = null,
    val ownersManualErrors: Map<String, String> = emptyMap(),
)

data class VehicleDraftManualImport(
    val sourceUri: String,
    val displayName: String,
    val extractedText: String,
    val parsedVehicleInfo: ParsedVehicleInfo?,
)

private data class OwnersManualImportState(
    val draftImporting: Boolean = false,
    val draftImportError: String? = null,
    val draftImport: VehicleDraftManualImport? = null,
    val importingVehicleId: String? = null,
    val errors: Map<String, String> = emptyMap(),
)

class AutoCareViewModel(private val container: AutoCareContainer) : ViewModel() {

    private val ownersManualImportState = MutableStateFlow(OwnersManualImportState())

    private data class BaseCollections(
        val vehicles: List<VehicleEntity>,
        val maintenanceRecords: List<MaintenanceRecordEntity>,
        val maintenanceTasks: List<MaintenanceTaskEntity>,
        val futureNeeds: List<FutureNeedEntity>,
        val serviceItems: List<ServiceItemEntity>,
    )

    private val baseCollections = combine(
        container.repository.observeVehicles(),
        container.repository.observeMaintenanceRecords(),
        container.repository.observeMaintenanceTasks(),
        container.repository.observeFutureNeeds(),
        container.repository.observeServiceItems(),
    ) { vehicles, records, tasks, needs, serviceItems ->
        BaseCollections(
            vehicles = vehicles,
            maintenanceRecords = records,
            maintenanceTasks = tasks,
            futureNeeds = needs,
            serviceItems = serviceItems,
        )
    }

    private val baseUiState = combine(
        baseCollections,
        container.settingsRepository.settings,
    ) { collections, settings ->
        AutoCareUiState(
            vehicles = collections.vehicles,
            maintenanceRecords = collections.maintenanceRecords,
            maintenanceTasks = collections.maintenanceTasks,
            futureNeeds = collections.futureNeeds,
            serviceItems = collections.serviceItems,
            settings = settings,
        )
    }

    val uiState: StateFlow<AutoCareUiState> = combine(
        baseUiState,
        ownersManualImportState,
    ) { baseState, manualState ->
        baseState.copy(
            vehicleDraftManualImporting = manualState.draftImporting,
            vehicleDraftManualError = manualState.draftImportError,
            vehicleDraftManualImport = manualState.draftImport,
            ownersManualImportingVehicleId = manualState.importingVehicleId,
            ownersManualErrors = manualState.errors,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AutoCareUiState(),
    )

    fun saveVehicle(vehicle: VehicleEntity) {
        viewModelScope.launch {
            container.repository.upsertVehicle(vehicle)
            ownersManualImportState.update { state ->
                state.copy(
                    draftImporting = false,
                    draftImportError = null,
                    draftImport = null,
                )
            }
        }
    }

    fun clearVehicleDraftManualImport() {
        ownersManualImportState.update { state ->
            state.copy(
                draftImporting = false,
                draftImportError = null,
                draftImport = null,
            )
        }
    }

    fun importVehicleDraftFromOwnersManual(manualUri: String) {
        viewModelScope.launch {
            ownersManualImportState.update { state ->
                state.copy(
                    draftImporting = true,
                    draftImportError = null,
                )
            }

            runCatching {
                container.ownersManualImportService.importOwnersManual(manualUri)
            }.onSuccess { importResult ->
                ownersManualImportState.update { state ->
                    state.copy(
                        draftImporting = false,
                        draftImportError = null,
                        draftImport = VehicleDraftManualImport(
                            sourceUri = manualUri,
                            displayName = importResult.displayName,
                            extractedText = importResult.extractedText,
                            parsedVehicleInfo = importResult.parsedVehicleInfo,
                        ),
                    )
                }
            }.onFailure { error ->
                ownersManualImportState.update { state ->
                    state.copy(
                        draftImporting = false,
                        draftImportError = error.toOwnersManualMessage(),
                    )
                }
            }
        }
    }

    fun importOwnersManual(vehicleId: String, manualUri: String) {
        viewModelScope.launch {
            ownersManualImportState.update { state ->
                state.copy(
                    importingVehicleId = vehicleId,
                    errors = state.errors - vehicleId,
                )
            }

            val vehicle = container.repository.getVehicle(vehicleId)
            if (vehicle == null) {
                ownersManualImportState.update { state ->
                    state.copy(
                        importingVehicleId = null,
                        errors = state.errors + (vehicleId to "That vehicle could not be found anymore."),
                    )
                }
                return@launch
            }

            runCatching {
                container.ownersManualImportService.importOwnersManual(manualUri)
            }.onSuccess { importResult ->
                container.repository.upsertVehicle(
                    vehicle.copy(
                        ownersManualUri = manualUri,
                        ownersManualName = importResult.displayName,
                        ownersManualExtractedText = importResult.extractedText,
                        updatedAt = LocalDate.now(),
                    ),
                )
                ownersManualImportState.update { state ->
                    state.copy(importingVehicleId = null)
                }
            }.onFailure { error ->
                ownersManualImportState.update { state ->
                    state.copy(
                        importingVehicleId = null,
                        errors = state.errors + (vehicleId to error.toOwnersManualMessage()),
                    )
                }
            }
        }
    }

    fun deleteVehicle(vehicle: VehicleEntity) {
        viewModelScope.launch {
            container.repository.deleteVehicle(vehicle)
        }
    }

    fun saveMaintenanceRecord(record: MaintenanceRecordEntity) {
        viewModelScope.launch {
            container.repository.upsertMaintenanceRecord(record)
        }
    }

    fun saveMaintenanceTask(task: MaintenanceTaskEntity) {
        viewModelScope.launch {
            container.repository.upsertMaintenanceTask(task)
        }
    }

    fun deleteMaintenanceTask(task: MaintenanceTaskEntity) {
        viewModelScope.launch {
            container.repository.deleteMaintenanceTask(task)
        }
    }

    fun completeTask(
        taskId: String,
        completedDate: LocalDate,
        completedMileage: Int,
        cost: Double?,
        shopName: String,
        notes: String,
    ) {
        viewModelScope.launch {
            container.repository.completeTask(
                taskId = taskId,
                completedDate = completedDate,
                completedMileage = completedMileage,
                cost = cost,
                shopName = shopName,
                notes = notes,
            )
        }
    }

    fun saveFutureNeed(need: FutureNeedEntity) {
        viewModelScope.launch {
            container.repository.upsertFutureNeed(need)
        }
    }

    fun saveServiceItem(serviceItem: ServiceItemEntity) {
        viewModelScope.launch {
            container.repository.upsertServiceItem(serviceItem)
        }
    }

    fun deleteServiceItem(serviceItem: ServiceItemEntity) {
        viewModelScope.launch {
            container.repository.deleteServiceItem(serviceItem)
        }
    }

    fun completeServiceItem(
        serviceItemId: String,
        completedDate: LocalDate,
        completedMileage: Int,
        cost: Double?,
        shopName: String,
        notes: String,
    ) {
        viewModelScope.launch {
            container.repository.completeServiceItem(
                serviceItemId = serviceItemId,
                completedDate = completedDate,
                completedMileage = completedMileage,
                cost = cost,
                shopName = shopName,
                notes = notes,
            )
        }
    }

    fun deleteFutureNeed(need: FutureNeedEntity) {
        viewModelScope.launch {
            container.repository.deleteFutureNeed(need)
        }
    }

    fun toggleFutureNeedStatus(need: FutureNeedEntity) {
        viewModelScope.launch {
            val nextStatus = if (need.status == FutureNeedStates.OPEN) {
                FutureNeedStates.DONE
            } else {
                FutureNeedStates.OPEN
            }
            container.repository.upsertFutureNeed(
                need.copy(
                    status = nextStatus,
                    updatedAt = LocalDate.now(),
                ),
            )
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.setNotificationsEnabled(enabled)
        }
    }

    fun setDefaultNotifyBeforeDays(days: Int) {
        viewModelScope.launch {
            container.settingsRepository.setDefaultNotifyBeforeDays(days)
        }
    }

    fun setDefaultNotifyBeforeMiles(miles: Int) {
        viewModelScope.launch {
            container.settingsRepository.setDefaultNotifyBeforeMiles(miles)
        }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.setUseDynamicColor(enabled)
        }
    }

    companion object {
        fun Factory(container: AutoCareContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AutoCareViewModel(container) as T
                }
            }
    }
}

private fun Throwable.toOwnersManualMessage(): String = when (this) {
    is SecurityException -> "This PDF could not be opened. Try a standard, non-password-protected owner's manual."
    is IOException -> "The PDF could not be read. Try the file again or pick a different owner's manual PDF."
    else -> "The owner's manual could not be analyzed yet. Please try another PDF."
}
