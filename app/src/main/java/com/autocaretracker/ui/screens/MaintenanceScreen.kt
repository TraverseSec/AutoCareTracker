package com.autocaretracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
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
import com.autocaretracker.data.local.entity.MaintenanceTaskEntity
import com.autocaretracker.data.local.entity.displayName
import com.autocaretracker.domain.MaintenanceHealthStatus
import com.autocaretracker.domain.describeDueTiming
import com.autocaretracker.domain.evaluateTaskStatus
import com.autocaretracker.ui.components.DateField
import com.autocaretracker.ui.components.EmptyStateCard
import com.autocaretracker.ui.components.LabeledTextField
import com.autocaretracker.ui.components.SectionCard
import com.autocaretracker.ui.components.SectionTitle
import com.autocaretracker.ui.theme.GreenGood
import com.autocaretracker.ui.theme.RedOverdue
import com.autocaretracker.ui.theme.YellowDueSoon
import com.autocaretracker.ui.toDisplayDate
import com.autocaretracker.ui.toMileageString
import com.autocaretracker.ui.viewmodel.AutoCareUiState
import java.time.LocalDate
import kotlin.math.abs

@Composable
fun MaintenanceScreen(
    uiState: AutoCareUiState,
    onAddRecord: () -> Unit,
    onEditTask: (String) -> Unit,
    onDeleteTask: (MaintenanceTaskEntity) -> Unit,
    onCompleteTask: (taskId: String, completedDate: LocalDate, completedMileage: Int, cost: Double?, shopName: String, notes: String) -> Unit,
) {
    val vehiclesById = uiState.vehicles.associateBy { it.id }
    val taskCards = uiState.maintenanceTasks
        .mapNotNull { task ->
            val vehicle = vehiclesById[task.vehicleId] ?: return@mapNotNull null
            task.toMaintenanceCard(vehicle = vehicle.displayName(), nickname = vehicle.nickname, currentMileage = vehicle.currentMileage, settings = uiState.settings)
        }
        .sortedWith(
            compareBy<MaintenanceTaskCardModel> { maintenanceStatusRank(it.status) }
                .thenBy { it.dueMileage ?: Int.MAX_VALUE }
                .thenBy { it.task.dueDate ?: LocalDate.MAX },
        )

    var selectedFilter by rememberSaveable { mutableStateOf(MaintenanceFilter.ALL) }
    var taskPendingDelete by remember { mutableStateOf<MaintenanceTaskEntity?>(null) }
    var taskPendingCompletion by remember { mutableStateOf<MaintenanceTaskEntity?>(null) }
    var menuExpandedTaskId by remember { mutableStateOf<String?>(null) }

    val counts = MaintenanceCounts(
        all = taskCards.size,
        upcoming = taskCards.count { it.status == MaintenanceListStatus.UPCOMING },
        dueSoon = taskCards.count { it.status == MaintenanceListStatus.DUE_SOON },
        overdue = taskCards.count { it.status == MaintenanceListStatus.OVERDUE },
    )

    val visibleTasks = taskCards.filter { card ->
        when (selectedFilter) {
            MaintenanceFilter.ALL -> true
            MaintenanceFilter.UPCOMING -> card.status == MaintenanceListStatus.UPCOMING
            MaintenanceFilter.DUE_SOON -> card.status == MaintenanceListStatus.DUE_SOON
            MaintenanceFilter.OVERDUE -> card.status == MaintenanceListStatus.OVERDUE
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle(
                    title = "Maintenance",
                    subtitle = "Review upcoming service, what is due soon, and what needs immediate attention.",
                )
                OutlinedButton(onClick = onAddRecord) {
                    Text("Log completed service")
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(MaintenanceFilter.entries) { filter ->
                        MaintenanceFilterChip(
                            filter = filter,
                            count = counts.countFor(filter),
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                        )
                    }
                }
            }
        }

        if (taskCards.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No maintenance tasks yet",
                    message = "Add upcoming service items like oil changes, tire rotations, or other scheduled maintenance.",
                )
            }
        } else if (visibleTasks.isEmpty()) {
            item {
                EmptyStateCard(
                    title = filterEmptyStateTitle(selectedFilter),
                    message = filterEmptyStateMessage(selectedFilter),
                )
            }
        } else {
            items(visibleTasks, key = { it.task.id }) { card ->
                MaintenanceTaskCard(
                    card = card,
                    menuExpanded = menuExpandedTaskId == card.task.id,
                    onMenuExpandedChange = { expanded ->
                        menuExpandedTaskId = if (expanded) card.task.id else null
                    },
                    onComplete = { taskPendingCompletion = card.task },
                    onEdit = { onEditTask(card.task.id) },
                    onDelete = { taskPendingDelete = card.task },
                )
            }
        }
    }

    taskPendingDelete?.let { task ->
        AlertDialog(
            onDismissRequest = { taskPendingDelete = null },
            title = { Text("Delete task?") },
            text = { Text("This will remove ${task.maintenanceType.ifBlank { task.title }} from upcoming maintenance.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteTask(task)
                    taskPendingDelete = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { taskPendingDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    taskPendingCompletion?.let { task ->
        val vehicle = vehiclesById[task.vehicleId]
        if (vehicle != null) {
            CompleteTaskDialog(
                task = task,
                defaultMileage = vehicle.currentMileage,
                onDismiss = { taskPendingCompletion = null },
                onComplete = { completedDate, completedMileage, cost, shopName, notes ->
                    onCompleteTask(task.id, completedDate, completedMileage, cost, shopName, notes)
                    taskPendingCompletion = null
                },
            )
        }
    }
}

@Composable
private fun MaintenanceTaskCard(
    card: MaintenanceTaskCardModel,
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
                Text(card.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${card.nickname} - ${card.vehicleName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MaintenanceStatusBadge(status = card.status)
                Box {
                    IconButton(onClick = { onMenuExpandedChange(true) }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Task actions")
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

        MaintenanceInfoRow(
            label = "Current mileage",
            value = "${card.currentMileage.toMileageString()} miles",
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        MaintenanceInfoRow(
            label = "Due mileage",
            value = card.dueMileage?.let { "${it.toMileageString()} miles" } ?: "Not set",
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        MaintenanceInfoRow(
            label = "Miles remaining",
            value = card.milesRemainingLabel,
        )

        card.task.dueDate?.let { dueDate ->
            Text(
                "Due date: ${dueDate.toDisplayDate()}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text(
            describeDueTiming(card.task, card.currentMileage),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (card.task.notes.isNotBlank()) {
            Text(card.task.notes, style = MaterialTheme.typography.bodyMedium)
        }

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

@Composable
private fun MaintenanceFilterChip(
    filter: MaintenanceFilter,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text("${filter.label} ($count)") },
    )
}

@Composable
private fun MaintenanceStatusBadge(status: MaintenanceListStatus) {
    val color = when (status) {
        MaintenanceListStatus.UPCOMING -> MaterialTheme.colorScheme.primary
        MaintenanceListStatus.DUE_SOON -> YellowDueSoon
        MaintenanceListStatus.OVERDUE -> RedOverdue
        MaintenanceListStatus.COMPLETED -> GreenGood
    }
    AssistChip(
        onClick = {},
        label = { Text(status.label) },
        colors = AssistChipDefaults.assistChipColors(
            labelColor = color,
            containerColor = color.copy(alpha = 0.12f),
        ),
        border = BorderStroke(1.dp, color.copy(alpha = 0.28f)),
    )
}

@Composable
private fun MaintenanceInfoRow(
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
        Text(
            value,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun CompleteTaskDialog(
    task: MaintenanceTaskEntity,
    defaultMileage: Int,
    onDismiss: () -> Unit,
    onComplete: (LocalDate, Int, Double?, String, String) -> Unit,
) {
    var completedDate by remember(task.id) { mutableStateOf(LocalDate.now()) }
    var mileageText by remember(task.id) { mutableStateOf(defaultMileage.toString()) }
    var costText by remember(task.id) { mutableStateOf("") }
    var shopName by remember(task.id) { mutableStateOf("") }
    var notes by remember(task.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Complete ${task.maintenanceType.ifBlank { task.title }}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DateField(
                    label = "Date completed",
                    date = completedDate,
                    onDateSelected = { completedDate = it },
                )
                LabeledTextField(
                    value = mileageText,
                    onValueChange = { mileageText = it.filter(Char::isDigit) },
                    label = "Mileage at service",
                )
                LabeledTextField(
                    value = costText,
                    onValueChange = { costText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = "Cost",
                )
                LabeledTextField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = "Shop name",
                )
                LabeledTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Notes",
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

private data class MaintenanceTaskCardModel(
    val task: MaintenanceTaskEntity,
    val title: String,
    val nickname: String,
    val vehicleName: String,
    val currentMileage: Int,
    val dueMileage: Int?,
    val status: MaintenanceListStatus,
    val milesRemainingLabel: String,
)

private data class MaintenanceCounts(
    val all: Int,
    val upcoming: Int,
    val dueSoon: Int,
    val overdue: Int,
) {
    fun countFor(filter: MaintenanceFilter): Int = when (filter) {
        MaintenanceFilter.ALL -> all
        MaintenanceFilter.UPCOMING -> upcoming
        MaintenanceFilter.DUE_SOON -> dueSoon
        MaintenanceFilter.OVERDUE -> overdue
    }
}

private enum class MaintenanceListStatus(val label: String) {
    UPCOMING("Upcoming"),
    DUE_SOON("Due Soon"),
    OVERDUE("Overdue"),
    COMPLETED("Completed"),
}

private enum class MaintenanceFilter(val label: String) {
    ALL("All"),
    UPCOMING("Upcoming"),
    DUE_SOON("Due Soon"),
    OVERDUE("Overdue"),
}

private fun MaintenanceTaskEntity.toMaintenanceCard(
    vehicle: String,
    nickname: String,
    currentMileage: Int,
    settings: com.autocaretracker.data.ReminderSettings,
): MaintenanceTaskCardModel {
    val status = resolveMaintenanceListStatus(
        task = this,
        currentMileage = currentMileage,
        settings = settings,
    )
    val remainingMiles = dueMileage?.minus(currentMileage)
    return MaintenanceTaskCardModel(
        task = this,
        title = maintenanceType.ifBlank { title },
        nickname = nickname,
        vehicleName = vehicle,
        currentMileage = currentMileage,
        dueMileage = dueMileage,
        status = status,
        milesRemainingLabel = when {
            remainingMiles == null -> "Not available"
            remainingMiles < 0 -> "Overdue by ${abs(remainingMiles).toMileageString()} miles"
            remainingMiles == 0 -> "Due now"
            else -> "${remainingMiles.toMileageString()} miles"
        },
    )
}

private fun resolveMaintenanceListStatus(
    task: MaintenanceTaskEntity,
    currentMileage: Int,
    settings: com.autocaretracker.data.ReminderSettings,
): MaintenanceListStatus {
    if (task.status == "completed") return MaintenanceListStatus.COMPLETED

    task.dueMileage?.let { dueMileage ->
        val delta = dueMileage - currentMileage
        return when {
            delta < 0 -> MaintenanceListStatus.OVERDUE
            delta <= 1_000 -> MaintenanceListStatus.DUE_SOON
            else -> MaintenanceListStatus.UPCOMING
        }
    }

    return when (evaluateTaskStatus(task, currentMileage, settings)) {
        MaintenanceHealthStatus.OVERDUE -> MaintenanceListStatus.OVERDUE
        MaintenanceHealthStatus.DUE_SOON -> MaintenanceListStatus.DUE_SOON
        MaintenanceHealthStatus.GOOD -> MaintenanceListStatus.UPCOMING
        MaintenanceHealthStatus.COMPLETED -> MaintenanceListStatus.COMPLETED
    }
}

private fun maintenanceStatusRank(status: MaintenanceListStatus): Int = when (status) {
    MaintenanceListStatus.OVERDUE -> 0
    MaintenanceListStatus.DUE_SOON -> 1
    MaintenanceListStatus.UPCOMING -> 2
    MaintenanceListStatus.COMPLETED -> 3
}

private fun filterEmptyStateTitle(filter: MaintenanceFilter): String = when (filter) {
    MaintenanceFilter.ALL -> "No maintenance tasks yet"
    MaintenanceFilter.UPCOMING -> "No upcoming maintenance"
    MaintenanceFilter.DUE_SOON -> "Nothing due soon"
    MaintenanceFilter.OVERDUE -> "Nothing overdue"
}

private fun filterEmptyStateMessage(filter: MaintenanceFilter): String = when (filter) {
    MaintenanceFilter.ALL -> "Add upcoming service items like oil changes, tire rotations, or other scheduled maintenance."
    MaintenanceFilter.UPCOMING -> "Tasks due more than 1,000 miles out will appear here."
    MaintenanceFilter.DUE_SOON -> "Tasks due within the next 1,000 miles will appear here."
    MaintenanceFilter.OVERDUE -> "Tasks past their due mileage will appear here."
}
