package com.autocaretracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.autocaretracker.data.local.entity.ServiceItemEntity
import com.autocaretracker.data.local.entity.ServiceItemPriorities
import com.autocaretracker.data.local.entity.ServiceItemStatuses
import com.autocaretracker.data.local.entity.ServiceItemTypes
import com.autocaretracker.data.local.entity.displayName
import com.autocaretracker.ui.asLabel
import com.autocaretracker.ui.components.DateField
import com.autocaretracker.ui.components.LabeledTextField
import com.autocaretracker.ui.components.SectionTitle
import com.autocaretracker.ui.components.SelectionField
import com.autocaretracker.ui.viewmodel.AutoCareUiState
import java.time.LocalDate

@Composable
fun ServiceItemFormScreen(
    vehicleId: String?,
    serviceItemId: String?,
    prefillType: String?,
    uiState: AutoCareUiState,
    onSave: (ServiceItemEntity) -> Unit,
) {
    val existing = uiState.serviceItems.firstOrNull { it.id == serviceItemId }
    val vehicleOptions = uiState.vehicles.associate { it.id to "${it.nickname} - ${it.displayName()}" }
    val initialVehicleId = existing?.vehicleId ?: vehicleId ?: uiState.vehicles.firstOrNull()?.id
    val key = existing?.let { "${it.id}-${it.updatedAt.toEpochDay()}" }
        ?: "service-item-${serviceItemId ?: vehicleId ?: uiState.vehicles.size}-${prefillType.orEmpty()}"
    val typeOptions = ServiceItemTypes.all
    val priorityOptions = ServiceItemPriorities.all.associateBy { it.asLabel() }

    var selectedVehicleId by rememberSaveable(key) { mutableStateOf(initialVehicleId.orEmpty()) }
    var title by rememberSaveable(key) { mutableStateOf(existing?.title.orEmpty()) }
    var type by rememberSaveable(key) {
        mutableStateOf(existing?.type ?: prefillType ?: ServiceItemTypes.MAINTENANCE)
    }
    var priority by rememberSaveable(key) { mutableStateOf(existing?.priority ?: ServiceItemPriorities.MEDIUM) }
    var dueMileageText by rememberSaveable(key) { mutableStateOf(existing?.dueMileage?.toString().orEmpty()) }
    var dueDateEpochDay by rememberSaveable(key) { mutableStateOf(existing?.dueDate?.toEpochDay()) }
    var estimatedCostText by rememberSaveable(key) { mutableStateOf(existing?.estimatedCost?.toString().orEmpty()) }
    var notes by rememberSaveable(key) { mutableStateOf(existing?.notes.orEmpty()) }

    val canSave = title.isNotBlank() && selectedVehicleId.isNotBlank()

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
    ) {
        item {
            SectionTitle(
                title = if (existing == null) "Add Service Item" else "Edit Service Item",
                subtitle = "Track maintenance, repairs, inspections, upgrades, and issues in one place.",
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
                label = "Type",
                selectedValue = type,
                options = typeOptions,
                onValueSelected = { type = it },
            )
        }
        item { LabeledTextField(title, { title = it }, "Title") }
        item {
            SelectionField(
                label = "Priority",
                selectedValue = priority.asLabel(),
                options = priorityOptions.keys.toList(),
                onValueSelected = { label ->
                    priority = priorityOptions[label] ?: ServiceItemPriorities.MEDIUM
                },
            )
        }
        item {
            LabeledTextField(
                value = dueMileageText,
                onValueChange = { dueMileageText = it.filter(Char::isDigit) },
                label = "Due mileage (optional)",
            )
        }
        item {
            DateField(
                label = "Due date (optional)",
                date = dueDateEpochDay?.let(LocalDate::ofEpochDay),
                onDateSelected = { dueDateEpochDay = it.toEpochDay() },
            )
        }
        if (dueDateEpochDay != null) {
            item {
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { dueDateEpochDay = null }) {
                        Text("Clear due date")
                    }
                }
            }
        }
        item {
            LabeledTextField(
                value = estimatedCostText,
                onValueChange = { estimatedCostText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = "Estimated cost (optional)",
            )
        }
        item {
            LabeledTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes (optional)",
                singleLine = false,
            )
        }
        item {
            Button(
                enabled = canSave,
                onClick = {
                    onSave(
                        ServiceItemEntity(
                            id = existing?.id ?: java.util.UUID.randomUUID().toString(),
                            title = title.trim(),
                            vehicleId = selectedVehicleId,
                            type = type,
                            status = existing?.status ?: ServiceItemStatuses.OPEN,
                            priority = priority,
                            dueMileage = dueMileageText.toIntOrNull(),
                            dueDate = dueDateEpochDay?.let(LocalDate::ofEpochDay),
                            estimatedCost = estimatedCostText.toDoubleOrNull(),
                            notes = notes.trim(),
                            createdAt = existing?.createdAt ?: LocalDate.now(),
                            updatedAt = LocalDate.now(),
                            completedAt = existing?.completedAt,
                            completedMileage = existing?.completedMileage,
                            completionCost = existing?.completionCost,
                            completionShopName = existing?.completionShopName.orEmpty(),
                            completionNotes = existing?.completionNotes.orEmpty(),
                        ),
                    )
                },
            ) {
                Text(if (existing == null) "Add service item" else "Save service item")
            }
        }
    }
}
