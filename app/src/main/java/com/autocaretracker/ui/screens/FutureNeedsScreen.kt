package com.autocaretracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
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
import androidx.compose.ui.unit.dp
import com.autocaretracker.data.local.entity.FutureNeedEntity
import com.autocaretracker.data.local.entity.FutureNeedPriorities
import com.autocaretracker.data.local.entity.FutureNeedStates
import com.autocaretracker.data.local.entity.displayName
import com.autocaretracker.ui.components.EmptyStateCard
import com.autocaretracker.ui.components.PriorityChip
import com.autocaretracker.ui.components.SectionCard
import com.autocaretracker.ui.components.SectionTitle
import com.autocaretracker.ui.components.SummaryPill
import com.autocaretracker.ui.theme.GreenGood
import com.autocaretracker.ui.theme.RedOverdue
import com.autocaretracker.ui.theme.YellowDueSoon
import com.autocaretracker.ui.toCurrencyString
import com.autocaretracker.ui.viewmodel.AutoCareUiState

@Composable
fun FutureNeedsScreen(
    uiState: AutoCareUiState,
    onAddNeed: () -> Unit,
    onEditNeed: (String) -> Unit,
    onToggleNeedStatus: (FutureNeedEntity) -> Unit,
    onDeleteNeed: (FutureNeedEntity) -> Unit,
) {
    val openNeeds = uiState.futureNeeds.filter { it.status == FutureNeedStates.OPEN }
    val doneNeeds = uiState.futureNeeds.filter { it.status == FutureNeedStates.DONE }
    val vehiclesById = uiState.vehicles.associateBy { it.id }
    var needPendingDelete by remember { mutableStateOf<FutureNeedEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle(
                    title = "Repair Watchlist",
                    subtitle = "Track repairs, upgrades, strange noises, leaks, and issues you want to handle later.",
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { SummaryPill("Open", openNeeds.size.toString(), YellowDueSoon) }
                    item { SummaryPill("Done", doneNeeds.size.toString(), GreenGood) }
                    item {
                        SummaryPill(
                            "High Priority",
                            openNeeds.count { it.priority == FutureNeedPriorities.HIGH || it.priority == FutureNeedPriorities.CRITICAL }.toString(),
                            RedOverdue,
                        )
                    }
                }
            }
        }

        if (uiState.futureNeeds.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No repair items yet",
                    message = "Add things like tires, AC work, brake noise, leaks, interior upgrades, or anything you want to fix later.",
                    actionLabel = "Add item",
                    onAction = onAddNeed,
                )
            }
        }

        if (openNeeds.isNotEmpty()) {
            item {
                Text("Open", style = MaterialTheme.typography.titleMedium)
            }
        }
        items(openNeeds, key = { it.id }) { need ->
            val vehicle = vehiclesById[need.vehicleId] ?: return@items
            RepairWatchlistCard(
                need = need,
                vehicleLabel = "${vehicle.nickname} - ${vehicle.displayName()}",
                onEditNeed = { onEditNeed(need.id) },
                onToggleNeedStatus = { onToggleNeedStatus(need) },
                onDeleteNeed = { needPendingDelete = need },
            )
        }

        if (doneNeeds.isNotEmpty()) {
            item {
                Text("Done", style = MaterialTheme.typography.titleMedium)
            }
        }
        items(doneNeeds, key = { it.id }) { need ->
            val vehicle = vehiclesById[need.vehicleId] ?: return@items
            RepairWatchlistCard(
                need = need,
                vehicleLabel = "${vehicle.nickname} - ${vehicle.displayName()}",
                onEditNeed = { onEditNeed(need.id) },
                onToggleNeedStatus = { onToggleNeedStatus(need) },
                onDeleteNeed = null,
            )
        }
    }

    needPendingDelete?.let { need ->
        AlertDialog(
            onDismissRequest = { needPendingDelete = null },
            title = { Text("Delete repair item?") },
            text = { Text("This will remove ${need.title} from the repair watchlist.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteNeed(need)
                    needPendingDelete = null
                }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { needPendingDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun RepairWatchlistCard(
    need: FutureNeedEntity,
    vehicleLabel: String,
    onEditNeed: () -> Unit,
    onToggleNeedStatus: () -> Unit,
    onDeleteNeed: (() -> Unit)?,
) {
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(need.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    vehicleLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RepairStatusChip(status = need.status)
                PriorityChip(
                    if (need.priority == FutureNeedPriorities.CRITICAL) {
                        FutureNeedPriorities.HIGH
                    } else {
                        need.priority
                    },
                )
            }
        }

        need.estimatedCost?.let {
            Text(
                "Estimated cost: ${it.toCurrencyString()}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (need.notes.isNotBlank()) {
            Text(
                need.notes,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onToggleNeedStatus) {
                Text(if (need.status == FutureNeedStates.DONE) "Reopen" else "Mark done")
            }
            OutlinedButton(onClick = onEditNeed) {
                Text("Edit")
            }
            if (onDeleteNeed != null) {
                TextButton(onClick = onDeleteNeed) {
                    Text("Delete")
                }
            }
        }
    }
}

@Composable
private fun RepairStatusChip(status: String) {
    val isDone = status == FutureNeedStates.DONE
    val color = if (isDone) GreenGood else YellowDueSoon
    val label = if (isDone) "Done" else "Open"
    AssistChip(
        onClick = {},
        label = { Text(label) },
        colors = AssistChipDefaults.assistChipColors(
            labelColor = color,
            containerColor = color.copy(alpha = 0.12f),
        ),
        border = BorderStroke(1.dp, color.copy(alpha = 0.28f)),
    )
}
