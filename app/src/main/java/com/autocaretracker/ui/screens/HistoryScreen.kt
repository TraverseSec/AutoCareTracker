package com.autocaretracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.autocaretracker.data.local.entity.ServiceItemEntity
import com.autocaretracker.data.local.entity.ServiceItemTypes
import com.autocaretracker.data.local.entity.displayName
import com.autocaretracker.ui.components.EmptyStateCard
import com.autocaretracker.ui.components.SectionCard
import com.autocaretracker.ui.theme.GreenGood
import com.autocaretracker.ui.toCurrencyString
import com.autocaretracker.ui.toDisplayDate
import com.autocaretracker.ui.toMileageString
import com.autocaretracker.ui.viewmodel.AutoCareUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    uiState: AutoCareUiState,
    onAddServiceItem: () -> Unit,
    onViewServicePlan: () -> Unit,
) {
    val vehiclesById = uiState.vehicles.associateBy { it.id }
    val completedItems = uiState.serviceItems
        .filter { it.completedAt != null }
        .sortedWith(compareByDescending<ServiceItemEntity> { it.completedAt }.thenByDescending { it.updatedAt })

    var selectedFilter by rememberSaveable { mutableStateOf(HistoryFilter.ALL) }

    val visibleItems = completedItems.filter { serviceItem ->
        when (selectedFilter) {
            HistoryFilter.ALL -> true
            HistoryFilter.MAINTENANCE -> serviceItem.type == ServiceItemTypes.MAINTENANCE
            HistoryFilter.REPAIRS -> serviceItem.type == ServiceItemTypes.REPAIR
            HistoryFilter.INSPECTIONS -> serviceItem.type == ServiceItemTypes.INSPECTION
            HistoryFilter.ISSUES -> serviceItem.type == ServiceItemTypes.ISSUE
            HistoryFilter.UPGRADES -> serviceItem.type == ServiceItemTypes.UPGRADE
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
    ) {
        item {
            Text(
                text = "Review completed maintenance, repairs, inspections, and service records.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (completedItems.isEmpty()) {
            item {
                SectionCard {
                    Text("No service history yet", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Completed service records will appear here after you mark a service item as done.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = onAddServiceItem) {
                        Text("Add service item")
                    }
                }
            }
        } else {
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HistoryFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label) },
                        )
                    }
                }
            }
        }

        if (completedItems.isNotEmpty() && visibleItems.isEmpty()) {
            item {
                EmptyStateCard(
                    title = filterEmptyTitle(selectedFilter),
                    message = filterEmptyMessage(selectedFilter),
                    actionLabel = "View service plan",
                    onAction = onViewServicePlan,
                )
            }
        } else if (completedItems.isNotEmpty()) {
            items(visibleItems, key = { it.id }) { serviceItem ->
                val vehicle = vehiclesById[serviceItem.vehicleId] ?: return@items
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
                                "${vehicle.nickname} - ${vehicle.displayName()}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        AssistChip(
                            onClick = {},
                            label = { Text(serviceItem.type) },
                            colors = AssistChipDefaults.assistChipColors(
                                labelColor = GreenGood,
                                containerColor = GreenGood.copy(alpha = 0.12f),
                            ),
                            border = BorderStroke(1.dp, GreenGood.copy(alpha = 0.24f)),
                        )
                    }
                    Text(
                        "Completed: ${serviceItem.completedAt?.toDisplayDate() ?: "Not recorded"}",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    serviceItem.completedMileage?.let {
                        Text(
                            "Completion mileage: ${it.toMileageString()} miles",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    serviceItem.completionCost?.let {
                        Text(
                            "Cost: ${it.toCurrencyString()}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (serviceItem.completionShopName.isNotBlank()) {
                        Text(
                            "Shop: ${serviceItem.completionShopName}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (serviceItem.completionNotes.isNotBlank()) {
                        Text(
                            "Notes: ${serviceItem.completionNotes}",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else if (serviceItem.notes.isNotBlank()) {
                        Text(
                            "Planned notes: ${serviceItem.notes}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private enum class HistoryFilter(val label: String) {
    ALL("All"),
    MAINTENANCE("Maintenance"),
    REPAIRS("Repairs"),
    INSPECTIONS("Inspections"),
    ISSUES("Issues"),
    UPGRADES("Upgrades"),
}

private fun filterEmptyTitle(filter: HistoryFilter): String = when (filter) {
    HistoryFilter.ALL -> "No service history yet"
    HistoryFilter.MAINTENANCE -> "No maintenance history yet"
    HistoryFilter.REPAIRS -> "No repair history yet"
    HistoryFilter.INSPECTIONS -> "No inspection history yet"
    HistoryFilter.ISSUES -> "No issue history yet"
    HistoryFilter.UPGRADES -> "No upgrade history yet"
}

private fun filterEmptyMessage(filter: HistoryFilter): String = when (filter) {
    HistoryFilter.ALL -> "Completed service records will appear here after you mark a service item as done."
    HistoryFilter.MAINTENANCE -> "Completed maintenance items will appear here after you mark them done."
    HistoryFilter.REPAIRS -> "Completed repairs will appear here after you mark them done."
    HistoryFilter.INSPECTIONS -> "Completed inspections will appear here after you mark them done."
    HistoryFilter.ISSUES -> "Completed issue items will appear here after you mark them done."
    HistoryFilter.UPGRADES -> "Completed upgrades will appear here after you mark them done."
}
