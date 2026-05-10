package com.autocaretracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.autocaretracker.data.local.entity.MaintenanceTaskEntity
import com.autocaretracker.data.local.entity.MaintenanceTypes
import com.autocaretracker.data.local.entity.TaskStates
import com.autocaretracker.data.local.entity.displayName
import com.autocaretracker.ui.components.DateField
import com.autocaretracker.ui.components.LabeledTextField
import com.autocaretracker.ui.components.SectionTitle
import com.autocaretracker.ui.components.SelectionField
import com.autocaretracker.ui.viewmodel.AutoCareUiState
import java.time.LocalDate

@Composable
fun MaintenanceTaskFormScreen(
    vehicleId: String?,
    taskId: String?,
    uiState: AutoCareUiState,
    onSave: (MaintenanceTaskEntity) -> Unit,
) {
    val existing = uiState.maintenanceTasks.firstOrNull { it.id == taskId }
    val vehicleOptions = uiState.vehicles.associate { it.id to "${it.nickname} - ${it.displayName()}" }
    val initialVehicleId = existing?.vehicleId ?: vehicleId ?: uiState.vehicles.firstOrNull()?.id
    val key = existing?.let { "${it.id}-${it.updatedAt.toEpochDay()}" } ?: "pending-${taskId ?: vehicleId ?: "new-task"}-${uiState.vehicles.size}"

    var selectedVehicleId by rememberSaveable(key) { mutableStateOf(initialVehicleId.orEmpty()) }
    var maintenanceType by rememberSaveable(key) {
        mutableStateOf(
            existing?.maintenanceType?.ifBlank {
                existing.title.ifBlank { MaintenanceTypes.all.first() }
            } ?: MaintenanceTypes.all.first(),
        )
    }
    var dueDateEpochDay by rememberSaveable(key) { mutableStateOf(existing?.dueDate?.toEpochDay()) }
    var dueMileageText by rememberSaveable(key) { mutableStateOf(existing?.dueMileage?.toString().orEmpty()) }
    var repeatMilesText by rememberSaveable(key) { mutableStateOf(existing?.repeatEveryMiles?.toString().orEmpty()) }
    var repeatMonthsText by rememberSaveable(key) { mutableStateOf(existing?.repeatEveryMonths?.toString().orEmpty()) }
    var notifyBeforeMilesText by rememberSaveable(key) {
        mutableStateOf((existing?.notifyBeforeMiles ?: uiState.settings.defaultNotifyBeforeMiles).toString())
    }
    var notifyBeforeDaysText by rememberSaveable(key) {
        mutableStateOf((existing?.notifyBeforeDays ?: uiState.settings.defaultNotifyBeforeDays).toString())
    }
    var notes by rememberSaveable(key) { mutableStateOf(existing?.notes.orEmpty()) }

    val canSave = selectedVehicleId.isNotBlank() &&
        (dueDateEpochDay != null || dueMileageText.toIntOrNull() != null)

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
    ) {
        item {
            SectionTitle(
                title = if (existing == null) "Add Maintenance Task" else "Edit Maintenance Task",
                subtitle = "Use mileage, date, or both. The maintenance type becomes the task name automatically.",
            )
        }
        item {
            SelectionField(
                label = "Vehicle",
                selectedValue = vehicleOptions[selectedVehicleId].orEmpty(),
                options = vehicleOptions.values.toList(),
                onValueSelected = { label ->
                    selectedVehicleId = vehicleOptions.entries.firstOrNull { it.value == label }?.key.orEmpty()
                },
            )
        }
        item {
            SelectionField(
                label = "Maintenance type",
                selectedValue = maintenanceType,
                options = MaintenanceTypes.all,
                onValueSelected = { maintenanceType = it },
            )
        }
        item {
            DateField(
                label = "Due date (optional)",
                date = dueDateEpochDay?.let(LocalDate::ofEpochDay),
                onDateSelected = { dueDateEpochDay = it.toEpochDay() },
            )
        }
        item { LabeledTextField(dueMileageText, { dueMileageText = it.filter(Char::isDigit) }, "Due mileage (optional)") }
        item { LabeledTextField(repeatMilesText, { repeatMilesText = it.filter(Char::isDigit) }, "Repeat every miles (optional)") }
        item { LabeledTextField(repeatMonthsText, { repeatMonthsText = it.filter(Char::isDigit) }, "Repeat every months (optional)") }
        item { LabeledTextField(notifyBeforeMilesText, { notifyBeforeMilesText = it.filter(Char::isDigit) }, "Notify before miles") }
        item { LabeledTextField(notifyBeforeDaysText, { notifyBeforeDaysText = it.filter(Char::isDigit) }, "Notify before days") }
        item { LabeledTextField(notes, { notes = it }, "Notes (optional)", singleLine = false) }
        item {
            Button(
                enabled = canSave,
                onClick = {
                    val task = MaintenanceTaskEntity(
                        id = existing?.id ?: java.util.UUID.randomUUID().toString(),
                        vehicleId = selectedVehicleId,
                        title = maintenanceType,
                        maintenanceType = maintenanceType,
                        dueDate = dueDateEpochDay?.let(LocalDate::ofEpochDay),
                        dueMileage = dueMileageText.toIntOrNull(),
                        repeatEveryMiles = repeatMilesText.toIntOrNull(),
                        repeatEveryMonths = repeatMonthsText.toIntOrNull(),
                        notifyBeforeMiles = notifyBeforeMilesText.toIntOrNull(),
                        notifyBeforeDays = notifyBeforeDaysText.toIntOrNull(),
                        status = existing?.status ?: TaskStates.UPCOMING,
                        notes = notes.trim(),
                        createdAt = existing?.createdAt ?: LocalDate.now(),
                        updatedAt = LocalDate.now(),
                    )
                    onSave(task)
                },
            ) {
                Text(if (existing == null) "Add task" else "Save task")
            }
        }
    }
}
