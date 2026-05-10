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
import com.autocaretracker.data.local.entity.MaintenanceRecordEntity
import com.autocaretracker.data.local.entity.MaintenanceTypes
import com.autocaretracker.data.local.entity.displayName
import com.autocaretracker.ui.components.DateField
import com.autocaretracker.ui.components.LabeledTextField
import com.autocaretracker.ui.components.SectionTitle
import com.autocaretracker.ui.components.SelectionField
import com.autocaretracker.ui.viewmodel.AutoCareUiState
import java.time.LocalDate
import java.util.UUID

@Composable
fun MaintenanceRecordFormScreen(
    vehicleId: String?,
    uiState: AutoCareUiState,
    onSave: (MaintenanceRecordEntity) -> Unit,
) {
    val vehicleOptions = uiState.vehicles.associate { it.id to "${it.nickname} - ${it.displayName()}" }
    val initialVehicleId = vehicleId ?: uiState.vehicles.firstOrNull()?.id
    val key = "record-${vehicleId ?: uiState.vehicles.firstOrNull()?.id ?: "new"}-${uiState.vehicles.size}"

    var selectedVehicleId by rememberSaveable(key) { mutableStateOf(initialVehicleId.orEmpty()) }
    var selectedType by rememberSaveable(key) { mutableStateOf(MaintenanceTypes.all.first()) }
    var dateCompletedEpochDay by rememberSaveable(key) { mutableStateOf(LocalDate.now().toEpochDay()) }
    var mileageText by rememberSaveable(key) { mutableStateOf("") }
    var costText by rememberSaveable(key) { mutableStateOf("") }
    var shopName by rememberSaveable(key) { mutableStateOf("") }
    var notes by rememberSaveable(key) { mutableStateOf("") }

    val canSave = selectedVehicleId.isNotBlank() && mileageText.toIntOrNull() != null

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
    ) {
        item {
            SectionTitle(
                title = "Log Completed Maintenance",
                subtitle = "Add a service record to keep clean history per vehicle.",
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
                selectedValue = selectedType,
                options = MaintenanceTypes.all,
                onValueSelected = { selectedType = it },
            )
        }
        item {
            DateField(
                label = "Date completed",
                date = LocalDate.ofEpochDay(dateCompletedEpochDay),
                onDateSelected = { dateCompletedEpochDay = it.toEpochDay() },
            )
        }
        item { LabeledTextField(mileageText, { mileageText = it.filter(Char::isDigit) }, "Mileage at service") }
        item { LabeledTextField(costText, { costText = it.filter { ch -> ch.isDigit() || ch == '.' } }, "Cost") }
        item { LabeledTextField(shopName, { shopName = it }, "Shop name (optional)") }
        item { LabeledTextField(notes, { notes = it }, "Notes", singleLine = false) }
        item {
            Button(
                enabled = canSave,
                onClick = {
                    val record = MaintenanceRecordEntity(
                        id = UUID.randomUUID().toString(),
                        vehicleId = selectedVehicleId,
                        type = selectedType,
                        dateCompleted = LocalDate.ofEpochDay(dateCompletedEpochDay),
                        mileage = mileageText.toInt(),
                        cost = costText.toDoubleOrNull(),
                        shopName = shopName.trim(),
                        notes = notes.trim(),
                    )
                    onSave(record)
                },
            ) {
                Text("Save record")
            }
        }
    }
}
