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
import com.autocaretracker.data.local.entity.FutureNeedEntity
import com.autocaretracker.data.local.entity.FutureNeedPriorities
import com.autocaretracker.data.local.entity.FutureNeedStates
import com.autocaretracker.data.local.entity.displayName
import com.autocaretracker.ui.asLabel
import com.autocaretracker.ui.components.LabeledTextField
import com.autocaretracker.ui.components.SectionTitle
import com.autocaretracker.ui.components.SelectionField
import com.autocaretracker.ui.viewmodel.AutoCareUiState
import java.time.LocalDate

@Composable
fun FutureNeedFormScreen(
    vehicleId: String?,
    needId: String?,
    uiState: AutoCareUiState,
    onSave: (FutureNeedEntity) -> Unit,
) {
    val existing = uiState.futureNeeds.firstOrNull { it.id == needId }
    val vehicleOptions = uiState.vehicles.associate { it.id to "${it.nickname} - ${it.displayName()}" }
    val initialVehicleId = existing?.vehicleId ?: vehicleId ?: uiState.vehicles.firstOrNull()?.id
    val key = existing?.let { "${it.id}-${it.updatedAt.toEpochDay()}" } ?: "pending-${needId ?: vehicleId ?: "future-need"}-${uiState.vehicles.size}"
    val priorityOptions = FutureNeedPriorities.all.associateBy { it.asLabel() }

    var selectedVehicleId by rememberSaveable(key) { mutableStateOf(initialVehicleId.orEmpty()) }
    var title by rememberSaveable(key) { mutableStateOf(existing?.title.orEmpty()) }
    var priority by rememberSaveable(key) { mutableStateOf(existing?.priority ?: FutureNeedPriorities.MEDIUM) }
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
                title = if (existing == null) "Add Repair Watchlist Item" else "Edit Repair Watchlist Item",
                subtitle = "Capture repairs, upgrades, strange noises, leaks, and issues you want to handle later.",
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
        item { LabeledTextField(title, { title = it }, "Title") }
        item {
            SelectionField(
                label = "Priority",
                selectedValue = priority.asLabel(),
                options = priorityOptions.keys.toList(),
                onValueSelected = { selectedLabel ->
                    priority = priorityOptions[selectedLabel] ?: FutureNeedPriorities.MEDIUM
                },
            )
        }
        item { LabeledTextField(estimatedCostText, { estimatedCostText = it.filter { ch -> ch.isDigit() || ch == '.' } }, "Estimated cost (optional)") }
        item { LabeledTextField(notes, { notes = it }, "Notes (optional)", singleLine = false) }
        item {
            Button(
                enabled = canSave,
                onClick = {
                    val need = FutureNeedEntity(
                        id = existing?.id ?: java.util.UUID.randomUUID().toString(),
                        vehicleId = selectedVehicleId,
                        title = title.trim(),
                        priority = priority,
                        estimatedCost = estimatedCostText.toDoubleOrNull(),
                        notes = notes.trim(),
                        status = existing?.status ?: FutureNeedStates.OPEN,
                        createdAt = existing?.createdAt ?: LocalDate.now(),
                        updatedAt = LocalDate.now(),
                    )
                    onSave(need)
                },
            ) {
                Text(if (existing == null) "Add item" else "Save item")
            }
        }
    }
}
