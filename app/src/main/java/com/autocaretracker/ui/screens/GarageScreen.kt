package com.autocaretracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.autocaretracker.data.local.entity.VehicleEntity
import com.autocaretracker.data.local.entity.displayName
import com.autocaretracker.domain.ServiceItemDisplayStatus
import com.autocaretracker.domain.describeServiceItemDue
import com.autocaretracker.domain.evaluateServiceItemStatus
import com.autocaretracker.ui.components.EmptyStateCard
import com.autocaretracker.ui.components.VehiclePhoto
import com.autocaretracker.ui.theme.GreenGood
import com.autocaretracker.ui.theme.RedOverdue
import com.autocaretracker.ui.theme.YellowDueSoon
import com.autocaretracker.ui.toMileageString
import com.autocaretracker.ui.viewmodel.AutoCareUiState

@Composable
fun GarageScreen(
    uiState: AutoCareUiState,
    onVehicleClick: (String) -> Unit,
    onAddVehicle: () -> Unit,
) {
    val vehicles = uiState.vehicles
    val serviceItemsByVehicleId = uiState.serviceItems.groupBy { it.vehicleId }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
    ) {
        item {
            Text(
                text = "Manage your vehicles and quickly see what each one needs next.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (vehicles.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No vehicles yet",
                    message = "Add your first vehicle to track maintenance, mileage, repairs, and service history all in one place.",
                    actionLabel = "Add vehicle",
                    onAction = onAddVehicle,
                )
            }
        } else {
            items(vehicles, key = { it.id }) { vehicle ->
                val serviceItems = serviceItemsByVehicleId[vehicle.id].orEmpty()
                GarageVehicleCard(
                    vehicle = vehicle,
                    serviceItems = serviceItems,
                    onClick = { onVehicleClick(vehicle.id) },
                )
            }
        }
    }
}

@Composable
private fun GarageVehicleCard(
    vehicle: VehicleEntity,
    serviceItems: List<com.autocaretracker.data.local.entity.ServiceItemEntity>,
    onClick: () -> Unit,
) {
    val actionableItems = serviceItems.filter { it.completedAt == null }
    val nextItem = actionableItems.minByOrNull {
        when (evaluateServiceItemStatus(it, vehicle.currentMileage)) {
            ServiceItemDisplayStatus.OVERDUE -> 0
            ServiceItemDisplayStatus.DUE_SOON -> 1
            ServiceItemDisplayStatus.OPEN -> 2
            ServiceItemDisplayStatus.UPCOMING -> 3
            ServiceItemDisplayStatus.COMPLETED -> 4
        }
    }
    val overdueCount = actionableItems.count {
        evaluateServiceItemStatus(it, vehicle.currentMileage) == ServiceItemDisplayStatus.OVERDUE
    }
    val badge = when {
        overdueCount > 0 -> "Overdue" to RedOverdue
        actionableItems.any { evaluateServiceItemStatus(it, vehicle.currentMileage) == ServiceItemDisplayStatus.DUE_SOON } -> "Due Soon" to YellowDueSoon
        actionableItems.isNotEmpty() -> "Upcoming" to GreenGood
        else -> "Open" to MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, badge.second.copy(alpha = 0.22f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            VehiclePhoto(
                photoUri = vehicle.photoUri,
                contentDescription = "${vehicle.nickname} photo",
                modifier = Modifier.height(150.dp),
                emptyLabel = vehicle.displayName(),
            )
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(vehicle.nickname, style = MaterialTheme.typography.titleMedium)
                        Text(
                            vehicle.displayName(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        badge.first,
                        style = MaterialTheme.typography.labelLarge,
                        color = badge.second,
                    )
                }
                Text(
                    "Current mileage: ${vehicle.currentMileage.toMileageString()} miles",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    nextItem?.let { "Next item: ${it.title} - ${describeServiceItemDue(it, vehicle.currentMileage)}" }
                        ?: "No open service items yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
