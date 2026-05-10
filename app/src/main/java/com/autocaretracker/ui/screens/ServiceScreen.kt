package com.autocaretracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.autocaretracker.data.local.entity.ServiceItemEntity
import com.autocaretracker.data.local.entity.ServiceItemPriorities
import com.autocaretracker.data.local.entity.ServiceItemTypes
import com.autocaretracker.data.local.entity.VehicleEntity
import com.autocaretracker.data.local.entity.displayName
import com.autocaretracker.domain.ServiceItemDisplayStatus
import com.autocaretracker.domain.describeServiceItemDue
import com.autocaretracker.domain.evaluateServiceItemStatus
import com.autocaretracker.domain.serviceItemStatusLabel
import com.autocaretracker.ui.asLabel
import com.autocaretracker.ui.components.DateField
import com.autocaretracker.ui.components.EmptyStateCard
import com.autocaretracker.ui.components.LabeledTextField
import com.autocaretracker.ui.components.SectionCard
import com.autocaretracker.ui.theme.GreenGood
import com.autocaretracker.ui.theme.RedOverdue
import com.autocaretracker.ui.theme.YellowDueSoon
import com.autocaretracker.ui.toCurrencyString
import com.autocaretracker.ui.toDisplayDate
import com.autocaretracker.ui.toMileageString
import com.autocaretracker.ui.viewmodel.AutoCareUiState
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServiceScreen(
    uiState: AutoCareUiState,
    onAddServiceItem: () -> Unit,
    onEditServiceItem: (String) -> Unit,
    onDeleteServiceItem: (ServiceItemEntity) -> Unit,
    onCompleteServiceItem: (serviceItemId: String, completedDate: LocalDate, completedMileage: Int, cost: Double?, shopName: String, notes: String) -> Unit,
) {
    val vehiclesById = uiState.vehicles.associateBy { it.id }
    val serviceCards = uiState.serviceItems
        .mapNotNull { item ->
            val vehicle = vehiclesById[item.vehicleId] ?: return@mapNotNull null
            item.toServiceCard(vehicle)
        }
        .sortedWith(
            compareBy<ServiceCardModel> { serviceStatusRank(it.status) }
                .thenBy { it.serviceItem.dueMileage ?: Int.MAX_VALUE }
                .thenBy { it.serviceItem.dueDate ?: LocalDate.MAX }
                .thenByDescending { it.serviceItem.createdAt },
        )

    var selectedFilter by rememberSaveable { mutableStateOf(ServiceFilter.ALL) }
    var pendingDelete by remember { mutableStateOf<ServiceItemEntity?>(null) }
    var pendingCompletion by remember { mutableStateOf<ServiceItemEntity?>(null) }
    var menuExpandedItemId by remember { mutableStateOf<String?>(null) }

    val visibleCards = serviceCards.filter { card ->
        when (selectedFilter) {
            ServiceFilter.ALL -> true
            ServiceFilter.DUE_SOON -> card.status == ServiceItemDisplayStatus.DUE_SOON
            ServiceFilter.OVERDUE -> card.status == ServiceItemDisplayStatus.OVERDUE
            ServiceFilter.REPAIRS -> card.serviceItem.type == ServiceItemTypes.REPAIR
            ServiceFilter.MAINTENANCE -> card.serviceItem.type == ServiceItemTypes.MAINTENANCE
            ServiceFilter.ISSUES -> card.serviceItem.type == ServiceItemTypes.ISSUE
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
    ) {
        item {
            Text(
                text = "Track maintenance, repairs, inspections, upgrades, and issues in one unified workflow.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (serviceCards.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No service items yet",
                    message = "Add your first service item to start building your maintenance, repair, and inspection history.",
                    actionLabel = "Add service item",
                    onAction = onAddServiceItem,
                )
            }
        } else {
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ServiceFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label) },
                        )
                    }
                }
            }
        }

        if (serviceCards.isNotEmpty() && visibleCards.isEmpty()) {
            item {
                EmptyStateCard(
                    title = filterEmptyTitle(selectedFilter),
                    message = filterEmptyMessage(selectedFilter),
                )
            }
        } else if (serviceCards.isNotEmpty()) {
            items(visibleCards, key = { it.serviceItem.id }) { card ->
                ServiceItemCard(
                    card = card,
                    menuExpanded = menuExpandedItemId == card.serviceItem.id,
                    onMenuExpandedChange = { expanded ->
                        menuExpandedItemId = if (expanded) card.serviceItem.id else null
                    },
                    onComplete = { pendingCompletion = card.serviceItem },
                    onEdit = { onEditServiceItem(card.serviceItem.id) },
                    onDelete = { pendingDelete = card.serviceItem },
                )
            }
        }
    }

    pendingDelete?.let { serviceItem ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete service item?") },
            text = { Text("This will remove ${serviceItem.title} from your service plan.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteServiceItem(serviceItem)
                    pendingDelete = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    pendingCompletion?.let { serviceItem ->
        val vehicle = vehiclesById[serviceItem.vehicleId]
        if (vehicle != null) {
            CompleteServiceItemDialog(
                serviceItem = serviceItem,
                defaultMileage = vehicle.currentMileage,
                onDismiss = { pendingCompletion = null },
                onComplete = { completedDate, completedMileage, cost, shopName, notes ->
                    onCompleteServiceItem(
                        serviceItem.id,
                        completedDate,
                        completedMileage,
                        cost,
                        shopName,
                        notes,
                    )
                    pendingCompletion = null
                },
            )
        }
    }
}

@Composable
private fun ServiceItemCard(
    card: ServiceCardModel,
    menuExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit,
    onComplete: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(card.serviceItem.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    card.vehicleLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ServiceStatusBadge(card.status)
                Box {
                    IconButton(onClick = { onMenuExpandedChange(true) }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Service item actions")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { onMenuExpandedChange(false) },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = {
                                onMenuExpandedChange(false)
                                onEdit()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                            onClick = {
                                onMenuExpandedChange(false)
                                onDelete()
                            },
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TypeChip(card.serviceItem.type)
            PriorityChip(card.serviceItem.priority)
        }

        ServiceInfoRow(
            label = "Current mileage",
            value = "${card.currentMileage.toMileageString()} miles",
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ServiceInfoRow(
            label = "Due mileage",
            value = card.serviceItem.dueMileage?.let { "${it.toMileageString()} miles" } ?: "Not set",
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ServiceInfoRow(
            label = "Due date",
            value = card.serviceItem.dueDate?.toDisplayDate() ?: "Not set",
        )
        if (card.serviceItem.estimatedCost != null) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ServiceInfoRow(
                label = "Estimated cost",
                value = card.serviceItem.estimatedCost.toCurrencyString(),
            )
        }

        Text(
            describeServiceItemDue(card.serviceItem, card.currentMileage),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (card.serviceItem.notes.isNotBlank()) {
            Text(card.serviceItem.notes, style = MaterialTheme.typography.bodyMedium)
        }

        if (card.status != ServiceItemDisplayStatus.COMPLETED) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onComplete) {
                    Text("Complete")
                }
                OutlinedButton(onClick = onEdit) {
                    Text("Edit")
                }
            }
        }
    }
}

@Composable
private fun ServiceStatusBadge(status: ServiceItemDisplayStatus) {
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
private fun TypeChip(type: String) {
    AssistChip(
        onClick = {},
        label = { Text(type) },
        colors = AssistChipDefaults.assistChipColors(
            labelColor = MaterialTheme.colorScheme.primary,
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
    )
}

@Composable
private fun PriorityChip(priority: String) {
    val color = when (priority) {
        ServiceItemPriorities.HIGH -> RedOverdue
        ServiceItemPriorities.MEDIUM -> YellowDueSoon
        else -> GreenGood
    }
    AssistChip(
        onClick = {},
        label = { Text(priority.asLabel()) },
        colors = AssistChipDefaults.assistChipColors(
            labelColor = color,
            containerColor = color.copy(alpha = 0.12f),
        ),
        border = BorderStroke(1.dp, color.copy(alpha = 0.28f)),
    )
}

@Composable
private fun ServiceInfoRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun CompleteServiceItemDialog(
    serviceItem: ServiceItemEntity,
    defaultMileage: Int,
    onDismiss: () -> Unit,
    onComplete: (LocalDate, Int, Double?, String, String) -> Unit,
) {
    var completedDate by remember(serviceItem.id) { mutableStateOf(LocalDate.now()) }
    var mileageText by remember(serviceItem.id) { mutableStateOf(defaultMileage.toString()) }
    var costText by remember(serviceItem.id) { mutableStateOf(serviceItem.estimatedCost?.toString().orEmpty()) }
    var shopName by remember(serviceItem.id) { mutableStateOf("") }
    var notes by remember(serviceItem.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Complete ${serviceItem.title}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DateField(
                    label = "Completion date",
                    date = completedDate,
                    onDateSelected = { completedDate = it },
                )
                LabeledTextField(
                    value = mileageText,
                    onValueChange = { mileageText = it.filter(Char::isDigit) },
                    label = "Completion mileage",
                )
                LabeledTextField(
                    value = costText,
                    onValueChange = { costText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = "Cost (optional)",
                )
                LabeledTextField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = "Shop name (optional)",
                )
                LabeledTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Completion notes (optional)",
                    singleLine = false,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    mileageText.toIntOrNull()?.let { mileage ->
                        onComplete(
                            completedDate,
                            mileage,
                            costText.toDoubleOrNull(),
                            shopName.trim(),
                            notes.trim(),
                        )
                    }
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

private data class ServiceCardModel(
    val serviceItem: ServiceItemEntity,
    val vehicleLabel: String,
    val currentMileage: Int,
    val status: ServiceItemDisplayStatus,
)

private enum class ServiceFilter(val label: String) {
    ALL("All"),
    DUE_SOON("Due Soon"),
    OVERDUE("Overdue"),
    REPAIRS("Repairs"),
    MAINTENANCE("Maintenance"),
    ISSUES("Issues"),
}

private fun ServiceItemEntity.toServiceCard(vehicle: VehicleEntity): ServiceCardModel {
    return ServiceCardModel(
        serviceItem = this,
        vehicleLabel = "${vehicle.nickname} - ${vehicle.displayName()}",
        currentMileage = vehicle.currentMileage,
        status = evaluateServiceItemStatus(this, vehicle.currentMileage),
    )
}

private fun serviceStatusRank(status: ServiceItemDisplayStatus): Int = when (status) {
    ServiceItemDisplayStatus.OVERDUE -> 0
    ServiceItemDisplayStatus.DUE_SOON -> 1
    ServiceItemDisplayStatus.OPEN -> 2
    ServiceItemDisplayStatus.UPCOMING -> 3
    ServiceItemDisplayStatus.COMPLETED -> 4
}

private fun filterEmptyTitle(filter: ServiceFilter): String = when (filter) {
    ServiceFilter.ALL -> "No service items yet"
    ServiceFilter.DUE_SOON -> "Nothing due soon"
    ServiceFilter.OVERDUE -> "Nothing overdue"
    ServiceFilter.REPAIRS -> "No repairs yet"
    ServiceFilter.MAINTENANCE -> "No maintenance yet"
    ServiceFilter.ISSUES -> "No issues yet"
}

private fun filterEmptyMessage(filter: ServiceFilter): String = when (filter) {
    ServiceFilter.ALL -> "Add a service item to start tracking maintenance, repairs, inspections, upgrades, and issues."
    ServiceFilter.DUE_SOON -> "Items due within the next 1,000 miles or 30 days will appear here."
    ServiceFilter.OVERDUE -> "Items past due by mileage or date will appear here."
    ServiceFilter.REPAIRS -> "Repair items will appear here once you add them."
    ServiceFilter.MAINTENANCE -> "Maintenance items will appear here once you add them."
    ServiceFilter.ISSUES -> "Issues you want to monitor or resolve will appear here."
}
