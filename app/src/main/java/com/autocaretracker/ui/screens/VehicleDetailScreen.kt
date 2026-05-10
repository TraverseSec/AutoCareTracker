package com.autocaretracker.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.autocaretracker.data.local.entity.ServiceItemEntity
import com.autocaretracker.data.local.entity.ServiceItemPriorities
import com.autocaretracker.data.local.entity.displayName
import com.autocaretracker.domain.OwnersManualDueState
import com.autocaretracker.domain.OwnersManualRecommendation
import com.autocaretracker.domain.OwnersManualRecommendationEngine
import com.autocaretracker.domain.ServiceItemDisplayStatus
import com.autocaretracker.domain.describeServiceItemDue
import com.autocaretracker.domain.evaluateServiceItemStatus
import com.autocaretracker.domain.serviceItemStatusLabel
import com.autocaretracker.ui.asLabel
import com.autocaretracker.ui.components.EmptyStateCard
import com.autocaretracker.ui.components.PriorityChip
import com.autocaretracker.ui.components.SectionCard
import com.autocaretracker.ui.components.SectionTitle
import com.autocaretracker.ui.components.VehiclePhoto
import com.autocaretracker.ui.theme.GreenGood
import com.autocaretracker.ui.theme.RedOverdue
import com.autocaretracker.ui.theme.YellowDueSoon
import com.autocaretracker.ui.toCurrencyString
import com.autocaretracker.ui.toDisplayDate
import com.autocaretracker.ui.toMileageString
import com.autocaretracker.ui.viewmodel.AutoCareUiState
import java.time.LocalDate

@Composable
fun VehicleDetailScreen(
    vehicleId: String,
    uiState: AutoCareUiState,
    onEditVehicle: (String) -> Unit,
    onAddServiceItem: (String) -> Unit,
    onImportOwnersManual: (String, String) -> Unit,
    onDeleteVehicle: (String) -> Unit,
) {
    val vehicle = uiState.vehicles.firstOrNull { it.id == vehicleId }
    val serviceItems = uiState.serviceItems.filter { it.vehicleId == vehicleId }
    val openServiceItems = serviceItems
        .filter { it.completedAt == null }
        .sortedWith(
            compareBy<ServiceItemEntity> {
                when (evaluateServiceItemStatus(it, vehicle?.currentMileage ?: 0)) {
                    ServiceItemDisplayStatus.OVERDUE -> 0
                    ServiceItemDisplayStatus.DUE_SOON -> 1
                    ServiceItemDisplayStatus.OPEN -> 2
                    ServiceItemDisplayStatus.UPCOMING -> 3
                    ServiceItemDisplayStatus.COMPLETED -> 4
                }
            }.thenBy { it.dueMileage ?: Int.MAX_VALUE }
                .thenBy { it.dueDate ?: LocalDate.MAX },
        )
    val completedServiceItems = serviceItems
        .filter { it.completedAt != null }
        .sortedWith(compareByDescending<ServiceItemEntity> { it.completedAt }.thenByDescending { it.updatedAt })
    var showDeleteDialog by remember(vehicleId) { mutableStateOf(false) }

    if (vehicle == null) {
        EmptyStateCard(
            title = "Vehicle not found",
            message = "This vehicle may have been deleted.",
        )
        return
    }

    val context = LocalContext.current
    val manualRecommendations = remember(vehicle.currentMileage, vehicle.ownersManualExtractedText) {
        OwnersManualRecommendationEngine.recommend(
            extractedText = vehicle.ownersManualExtractedText,
            currentMileage = vehicle.currentMileage,
        )
    }
    val manualImportError = uiState.ownersManualErrors[vehicle.id]
    val isImportingManual = uiState.ownersManualImportingVehicleId == vehicle.id
    val manualPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            onImportOwnersManual(vehicle.id, uri.toString())
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
    ) {
        item {
            SectionTitle(
                title = vehicle.nickname,
                subtitle = vehicle.displayName(),
            )
        }

        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Vehicle info", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { onEditVehicle(vehicle.id) }) {
                        Text("Edit vehicle info")
                    }
                }
                VehiclePhoto(
                    photoUri = vehicle.photoUri,
                    contentDescription = "${vehicle.nickname} photo",
                    modifier = Modifier.height(148.dp),
                    emptyLabel = vehicle.displayName(),
                )
                VehicleInfoRow("Current mileage", "${vehicle.currentMileage.toMileageString()} miles")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                VehicleInfoRow("VIN", vehicle.vin)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                VehicleInfoRow("License plate", vehicle.licensePlate)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                VehicleInfoRow("Notes", vehicle.notes)
            }
        }

        item {
            SectionCard {
                Text("Owner's manual", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (vehicle.ownersManualName.isBlank()) {
                        "Upload a PDF so the app can scan the maintenance schedule and match it to the current mileage."
                    } else {
                        vehicle.ownersManualName
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedButton(onClick = { manualPicker.launch(arrayOf("application/pdf")) }) {
                    Icon(Icons.Default.Description, contentDescription = "Upload owner's manual PDF")
                    Spacer(Modifier.width(8.dp))
                    Text(if (vehicle.ownersManualName.isBlank()) "Upload PDF" else "Replace PDF")
                }

                if (isImportingManual) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(strokeWidth = 2.dp)
                        Text("Scanning the PDF and matching maintenance schedule text...")
                    }
                }

                if (manualImportError != null) {
                    Text(
                        manualImportError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                if (vehicle.ownersManualExtractedText.isNotBlank()) {
                    Text(
                        "Current mileage: ${vehicle.currentMileage.toMileageString()} miles",
                        style = MaterialTheme.typography.bodyLarge,
                    )

                    if (manualRecommendations.isEmpty()) {
                        Text(
                            "No maintenance schedule items were matched around the current mileage yet. Try a PDF that includes the maintenance schedule pages.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        manualRecommendations.forEach { recommendation ->
                            val recommendationColor = when (recommendation.dueState) {
                                OwnersManualDueState.DUE_NOW -> MaterialTheme.colorScheme.error
                                OwnersManualDueState.UPCOMING -> MaterialTheme.colorScheme.primary
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    recommendation.maintenanceType,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    "${recommendation.statusLabel()} around ${recommendation.referenceMileage.toMileageString()} miles",
                                    color = recommendationColor,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    recommendation.sourceText,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Service items", style = MaterialTheme.typography.titleMedium)
        }
        if (openServiceItems.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No service items yet",
                    message = "Add maintenance, repairs, inspections, upgrades, or issues for this vehicle.",
                    actionLabel = "Add service item",
                    onAction = { onAddServiceItem(vehicle.id) },
                )
            }
        } else {
            items(openServiceItems, key = { it.id }) { serviceItem ->
                VehicleServiceItemCard(
                    serviceItem = serviceItem,
                    currentMileage = vehicle.currentMileage,
                )
            }
        }

        item {
            Text("Service history", style = MaterialTheme.typography.titleMedium)
        }
        if (completedServiceItems.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No service history yet",
                    message = "Completed service items for this vehicle will appear here.",
                )
            }
        } else {
            items(completedServiceItems, key = { it.id }) { serviceItem ->
                VehicleServiceHistoryCard(serviceItem = serviceItem)
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
            ) {
                Button(
                    onClick = { showDeleteDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text("Delete vehicle")
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete vehicle?") },
            text = { Text("This will also remove service items and history for ${vehicle.nickname}.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteVehicle(vehicle.id)
                    showDeleteDialog = false
                }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun VehicleServiceItemCard(
    serviceItem: ServiceItemEntity,
    currentMileage: Int,
) {
    val status = evaluateServiceItemStatus(serviceItem, currentMileage)
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(serviceItem.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    serviceItem.type,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VehicleServiceStatusChip(status)
                PriorityChip(serviceItem.priority)
            }
        }
        Text(
            describeServiceItemDue(serviceItem, currentMileage),
            style = MaterialTheme.typography.bodyLarge,
        )
        serviceItem.estimatedCost?.let {
            Text("Estimated cost: ${it.toCurrencyString()}", style = MaterialTheme.typography.bodyMedium)
        }
        if (serviceItem.notes.isNotBlank()) {
            Text(serviceItem.notes, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun VehicleServiceHistoryCard(serviceItem: ServiceItemEntity) {
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(serviceItem.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    serviceItem.type,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            VehicleServiceStatusChip(ServiceItemDisplayStatus.COMPLETED)
        }
        Text(
            "Completed: ${serviceItem.completedAt?.toDisplayDate() ?: "Not recorded"}",
            style = MaterialTheme.typography.bodyLarge,
        )
        serviceItem.completedMileage?.let {
            Text("Completion mileage: ${it.toMileageString()} miles", style = MaterialTheme.typography.bodyMedium)
        }
        serviceItem.completionCost?.let {
            Text("Cost: ${it.toCurrencyString()}", style = MaterialTheme.typography.bodyMedium)
        }
        if (serviceItem.completionShopName.isNotBlank()) {
            Text("Shop: ${serviceItem.completionShopName}", style = MaterialTheme.typography.bodyMedium)
        }
        if (serviceItem.completionNotes.isNotBlank()) {
            Text(serviceItem.completionNotes, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun VehicleServiceStatusChip(status: ServiceItemDisplayStatus) {
    val color = when (status) {
        ServiceItemDisplayStatus.OPEN -> MaterialTheme.colorScheme.secondary
        ServiceItemDisplayStatus.UPCOMING -> MaterialTheme.colorScheme.primary
        ServiceItemDisplayStatus.DUE_SOON -> YellowDueSoon
        ServiceItemDisplayStatus.OVERDUE -> RedOverdue
        ServiceItemDisplayStatus.COMPLETED -> GreenGood
    }
    AssistChip(
        onClick = {},
        label = { Text(serviceItemStatusLabel(status)) },
        colors = AssistChipDefaults.assistChipColors(
            labelColor = color,
            containerColor = color.copy(alpha = 0.12f),
        ),
        border = BorderStroke(1.dp, color.copy(alpha = 0.28f)),
    )
}

@Composable
private fun VehicleInfoRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value.ifBlank { "Not provided" },
            modifier = Modifier.weight(1.2f),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.End,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun OwnersManualRecommendation.statusLabel(): String =
    when (dueState) {
        OwnersManualDueState.DUE_NOW -> "Recommended now"
        OwnersManualDueState.UPCOMING -> "Coming up"
    }
