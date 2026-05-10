package com.autocaretracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.autocaretracker.data.local.entity.ServiceItemEntity
import com.autocaretracker.data.local.entity.ServiceItemPriorities
import com.autocaretracker.data.local.entity.VehicleEntity
import com.autocaretracker.data.local.entity.displayName
import com.autocaretracker.domain.ServiceItemDisplayStatus
import com.autocaretracker.domain.describeServiceItemDue
import com.autocaretracker.domain.evaluateServiceItemStatus
import com.autocaretracker.domain.serviceItemStatusLabel
import com.autocaretracker.ui.toDisplayDate
import com.autocaretracker.ui.toMileageString
import com.autocaretracker.ui.components.SectionCard
import com.autocaretracker.ui.components.SectionTitle
import com.autocaretracker.ui.components.SummaryPill
import com.autocaretracker.ui.components.VehiclePhoto
import com.autocaretracker.ui.theme.GreenGood
import com.autocaretracker.ui.theme.RedOverdue
import com.autocaretracker.ui.theme.YellowDueSoon
import com.autocaretracker.ui.viewmodel.AutoCareUiState
import java.time.LocalDate

@Composable
fun HomeScreen(
    uiState: AutoCareUiState,
    onVehicleClick: (String) -> Unit,
    onAddVehicle: () -> Unit,
    onUploadOwnersManual: () -> Unit,
    onViewMaintenancePlan: () -> Unit,
) {
    var showDemoDashboard by rememberSaveable { mutableStateOf(false) }
    val vehicles = uiState.vehicles
    val serviceItems = uiState.serviceItems
    val dashboardVehicles = vehicles
        .map { vehicle ->
            buildVehicleDashboardModel(
                vehicle = vehicle,
                serviceItems = serviceItems.filter { it.vehicleId == vehicle.id },
            )
        }
        .sortedBy { dashboardStatusRank(it.status) }
    val dueSoonCount = dashboardVehicles.sumOf { it.dueSoonCount }
    val overdueCount = dashboardVehicles.sumOf { it.overdueCount }
    val upcomingItems = dashboardVehicles
        .flatMap { dashboardVehicle ->
            dashboardVehicle.actionableItems.map { item ->
                DashboardServiceItemSummary(
                    vehicle = dashboardVehicle.vehicle,
                    serviceItem = item,
                    status = evaluateServiceItemStatus(item, dashboardVehicle.vehicle.currentMileage),
                    dueText = describeServiceItemDue(item, dashboardVehicle.vehicle.currentMileage),
                )
            }
        }
        .sortedWith(
            compareBy<DashboardServiceItemSummary> { serviceStatusRank(it.status) }
                .thenBy { it.serviceItem.dueMileage ?: Int.MAX_VALUE }
                .thenBy { it.serviceItem.dueDate ?: LocalDate.MAX },
        )
    val recommendedItem = upcomingItems.firstOrNull()
    val recentActivity = serviceItems
        .filter { it.completedAt != null }
        .sortedWith(compareByDescending<ServiceItemEntity> { it.completedAt }.thenByDescending { it.updatedAt })
        .take(4)
    val vehiclesById = vehicles.associateBy { it.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionTitle(
                title = "Vehicle Dashboard",
                subtitle = "Track mileage, upcoming service, and what needs attention next.",
            )
        }

        if (vehicles.isEmpty()) {
            item {
                EmptyDashboardCard(
                    showDemoDashboard = showDemoDashboard,
                    onAddVehicle = onAddVehicle,
                    onUploadOwnersManual = onUploadOwnersManual,
                    onToggleDemoDashboard = { showDemoDashboard = !showDemoDashboard },
                )
            }
            item { GetStartedChecklist() }
            if (showDemoDashboard) {
                item { DemoDashboardPreview() }
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { SummaryPill("Vehicles", vehicles.size.toString(), MaterialTheme.colorScheme.primary) }
                    item { SummaryPill("Due Soon", dueSoonCount.toString(), YellowDueSoon) }
                    item { SummaryPill("Overdue", overdueCount.toString(), RedOverdue) }
                }
            }
            item {
                SectionTitle(
                    title = "At a glance",
                    subtitle = "Your vehicles, next service items, and what needs attention first.",
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(dashboardVehicles, key = { it.vehicle.id }) { dashboardVehicle ->
                        VehicleSummaryCard(
                            dashboardVehicle = dashboardVehicle,
                            onClick = { onVehicleClick(dashboardVehicle.vehicle.id) },
                        )
                    }
                }
            }
            recommendedItem?.let { nextItem ->
                item {
                    RecommendedNextActionCard(
                        item = nextItem,
                        onViewMaintenancePlan = onViewMaintenancePlan,
                    )
                }
            }
            item {
                UpcomingServiceSection(items = upcomingItems.take(5))
            }
            item {
                RecentActivitySection(
                    items = recentActivity,
                    vehiclesById = vehiclesById,
                )
            }
        }
    }
}

@Composable
private fun EmptyDashboardCard(
    showDemoDashboard: Boolean,
    onAddVehicle: () -> Unit,
    onUploadOwnersManual: () -> Unit,
    onToggleDemoDashboard: () -> Unit,
) {
    SectionCard {
        Text("No vehicles yet", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Add your first vehicle to start tracking maintenance, repairs, reminders, and upcoming service needs.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = onAddVehicle, modifier = Modifier.fillMaxWidth()) {
            Text("Add vehicle")
        }
        OutlinedButton(onClick = onUploadOwnersManual, modifier = Modifier.fillMaxWidth()) {
            Text("Upload owner's manual")
        }
        OutlinedButton(onClick = onToggleDemoDashboard, modifier = Modifier.fillMaxWidth()) {
            Text(if (showDemoDashboard) "Hide demo dashboard" else "View demo dashboard")
        }
    }
}

@Composable
private fun GetStartedChecklist() {
    SectionCard {
        SectionTitle(
            title = "Get started",
            subtitle = "A few quick steps will turn the dashboard into a real service plan.",
        )
        DashboardChecklistStep(1, "Add your vehicle", "Start with the basics so the dashboard knows what you're driving.")
        DashboardChecklistStep(2, "Enter current mileage", "Mileage powers due-soon reminders and what gets flagged next.")
        DashboardChecklistStep(3, "Add service items", "Track maintenance, repairs, inspections, upgrades, and open issues.")
        DashboardChecklistStep(4, "Upload owner's manual", "Use the manual to help populate service intervals and details.")
    }
}

@Composable
private fun DashboardChecklistStep(
    stepNumber: Int,
    title: String,
    description: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stepNumber.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DemoDashboardPreview() {
    SectionCard {
        SectionTitle(
            title = "Demo dashboard",
            subtitle = "Here is a quick preview of how the dashboard looks once your first vehicle is added.",
        )
        DemoVehicleSummaryCard()
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text("Upcoming service", style = MaterialTheme.typography.titleMedium)
        DemoMaintenanceRow("Oil change", "Due in 1,200 miles", "Due Soon", YellowDueSoon)
        DemoMaintenanceRow("Tire rotation", "Due in 2,000 miles", "Upcoming", GreenGood)
        DemoMaintenanceRow("Brake inspection", "Due in 5,000 miles", "Upcoming", GreenGood)
    }
}

@Composable
private fun DemoVehicleSummaryCard() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, YellowDueSoon.copy(alpha = 0.24f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("2019 Toyota Highlander", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Current mileage: 82,450 miles",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                DashboardVehicleStatusBadge("Due Soon", YellowDueSoon)
            }
            DemoInfoRow("Next item", "Oil change in 1,200 miles")
            DemoInfoRow("Overdue", "None")
            HealthScorePlaceholder()
        }
    }
}

@Composable
private fun DemoInfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun DemoMaintenanceRow(
    title: String,
    dueText: String,
    label: String,
    color: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(dueText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DashboardVehicleStatusBadge(label, color)
    }
}

@Composable
private fun VehicleSummaryCard(
    dashboardVehicle: VehicleDashboardModel,
    onClick: () -> Unit,
) {
    val accent = dashboardStatusColor(dashboardVehicle.status)

    Card(
        modifier = Modifier.width(328.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(accent.copy(alpha = 0.12f), MaterialTheme.colorScheme.surface),
                    ),
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            VehiclePhoto(
                photoUri = dashboardVehicle.vehicle.photoUri,
                contentDescription = "${dashboardVehicle.vehicle.nickname} photo",
                modifier = Modifier.height(160.dp),
                emptyLabel = dashboardVehicle.vehicle.displayName(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(dashboardVehicle.vehicle.nickname, style = MaterialTheme.typography.titleLarge)
                    Text(
                        dashboardVehicle.vehicle.displayName(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                DashboardVehicleStatusBadge(dashboardVehicle.status.label, accent)
            }
            VehicleSummaryDetail("Current mileage", "${dashboardVehicle.vehicle.currentMileage.toMileageString()} miles")
            VehicleSummaryDetail("Next service", dashboardVehicle.nextServiceSummary)
            VehicleSummaryDetail(
                "Overdue",
                if (dashboardVehicle.overdueCount == 0) "None" else "${dashboardVehicle.overdueCount} item${if (dashboardVehicle.overdueCount == 1) "" else "s"}",
            )
            if (dashboardVehicle.attentionNote != null) {
                VehicleSummaryDetail("Needs attention", dashboardVehicle.attentionNote)
            }
            HealthScorePlaceholder()
        }
    }
}

@Composable
private fun VehicleSummaryDetail(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun HealthScorePlaceholder() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Vehicle health score", style = MaterialTheme.typography.labelLarge)
            Text("Coming soon", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Text(
                "This will combine service status, mileage, repairs, and inspection data.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RecommendedNextActionCard(
    item: DashboardServiceItemSummary,
    onViewMaintenancePlan: () -> Unit,
) {
    SectionCard {
        SectionTitle(
            title = "Recommended next action",
            subtitle = item.vehicle.displayName(),
        )
        Text(item.serviceItem.title, style = MaterialTheme.typography.headlineSmall)
        Text(
            recommendedActionDescription(item),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = onViewMaintenancePlan, modifier = Modifier.fillMaxWidth()) {
            Text("View service plan")
        }
    }
}

@Composable
private fun UpcomingServiceSection(items: List<DashboardServiceItemSummary>) {
    SectionCard {
        SectionTitle(
            title = "Upcoming service",
            subtitle = "See what is coming up next across your vehicles.",
        )
        if (items.isEmpty()) {
            Text(
                "No service items yet. Add a service item to start building your plan.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            items.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                UpcomingServiceRow(item)
            }
        }
    }
}

@Composable
private fun UpcomingServiceRow(item: DashboardServiceItemSummary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(item.serviceItem.title, style = MaterialTheme.typography.titleSmall)
            Text(item.vehicle.displayName(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(item.dueText, style = MaterialTheme.typography.bodyMedium)
        }
        DashboardVehicleStatusBadge(serviceItemStatusLabel(item.status), statusColor(item.status))
    }
}

@Composable
private fun RecentActivitySection(
    items: List<ServiceItemEntity>,
    vehiclesById: Map<String, VehicleEntity>,
) {
    SectionCard {
        SectionTitle(
            title = "Recent activity",
            subtitle = "Completed service items appear here so you can quickly see what was done last.",
        )
        if (items.isEmpty()) {
            Text(
                "No recent activity yet. Completed service items will appear here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            items.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                val vehicleName = vehiclesById[item.vehicleId]?.displayName() ?: "Vehicle"
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(item.title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "$vehicleName - ${item.completedAt?.toDisplayDate() ?: "Not recorded"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardVehicleStatusBadge(label: String, color: Color) {
    AssistChip(
        onClick = {},
        label = { Text(label) },
        colors = AssistChipDefaults.assistChipColors(
            labelColor = color,
            containerColor = color.copy(alpha = 0.12f),
        ),
        border = BorderStroke(1.dp, color.copy(alpha = 0.32f)),
    )
}

private data class VehicleDashboardModel(
    val vehicle: VehicleEntity,
    val status: DashboardVehicleStatus,
    val actionableItems: List<ServiceItemEntity>,
    val nextServiceSummary: String,
    val overdueCount: Int,
    val dueSoonCount: Int,
    val attentionNote: String? = null,
)

private data class DashboardServiceItemSummary(
    val vehicle: VehicleEntity,
    val serviceItem: ServiceItemEntity,
    val status: ServiceItemDisplayStatus,
    val dueText: String,
)

private enum class DashboardVehicleStatus(val label: String) {
    GOOD("Good"),
    DUE_SOON("Due Soon"),
    OVERDUE("Overdue"),
    NEEDS_ATTENTION("Needs Attention"),
}

private fun buildVehicleDashboardModel(
    vehicle: VehicleEntity,
    serviceItems: List<ServiceItemEntity>,
): VehicleDashboardModel {
    val actionableItems = serviceItems
        .filter { it.completedAt == null }
        .sortedWith(
            compareBy<ServiceItemEntity> { item -> serviceStatusRank(evaluateServiceItemStatus(item, vehicle.currentMileage)) }
                .thenBy { it.dueMileage ?: Int.MAX_VALUE }
                .thenBy { it.dueDate ?: LocalDate.MAX },
        )
    val overdueCount = actionableItems.count {
        evaluateServiceItemStatus(it, vehicle.currentMileage) == ServiceItemDisplayStatus.OVERDUE
    }
    val dueSoonCount = actionableItems.count {
        evaluateServiceItemStatus(it, vehicle.currentMileage) == ServiceItemDisplayStatus.DUE_SOON
    }
    val attentionItem = actionableItems.firstOrNull {
        it.priority == ServiceItemPriorities.HIGH
    }
    val status = when {
        attentionItem != null && (itIsRepairOrIssue(attentionItem) || overdueCount > 0) -> DashboardVehicleStatus.NEEDS_ATTENTION
        overdueCount > 0 -> DashboardVehicleStatus.OVERDUE
        dueSoonCount > 0 -> DashboardVehicleStatus.DUE_SOON
        else -> DashboardVehicleStatus.GOOD
    }
    val nextItem = actionableItems.firstOrNull()
    val nextServiceSummary = nextItem?.let { "${it.title} - ${describeServiceItemDue(it, vehicle.currentMileage)}" }
        ?: "Add a service item to build your service plan."

    return VehicleDashboardModel(
        vehicle = vehicle,
        status = status,
        actionableItems = actionableItems,
        nextServiceSummary = nextServiceSummary,
        overdueCount = overdueCount,
        dueSoonCount = dueSoonCount,
        attentionNote = attentionItem?.title,
    )
}

private fun itIsRepairOrIssue(serviceItem: ServiceItemEntity): Boolean =
    serviceItem.type == "Repair" || serviceItem.type == "Issue"

@Composable
private fun dashboardStatusColor(status: DashboardVehicleStatus): Color = when (status) {
    DashboardVehicleStatus.GOOD -> GreenGood
    DashboardVehicleStatus.DUE_SOON -> YellowDueSoon
    DashboardVehicleStatus.OVERDUE -> RedOverdue
    DashboardVehicleStatus.NEEDS_ATTENTION -> MaterialTheme.colorScheme.tertiary
}

private fun dashboardStatusRank(status: DashboardVehicleStatus): Int = when (status) {
    DashboardVehicleStatus.NEEDS_ATTENTION -> 0
    DashboardVehicleStatus.OVERDUE -> 1
    DashboardVehicleStatus.DUE_SOON -> 2
    DashboardVehicleStatus.GOOD -> 3
}

private fun serviceStatusRank(status: ServiceItemDisplayStatus): Int = when (status) {
    ServiceItemDisplayStatus.OVERDUE -> 0
    ServiceItemDisplayStatus.DUE_SOON -> 1
    ServiceItemDisplayStatus.OPEN -> 2
    ServiceItemDisplayStatus.UPCOMING -> 3
    ServiceItemDisplayStatus.COMPLETED -> 4
}

@Composable
private fun statusColor(status: ServiceItemDisplayStatus): Color = when (status) {
    ServiceItemDisplayStatus.OPEN -> MaterialTheme.colorScheme.secondary
    ServiceItemDisplayStatus.UPCOMING -> GreenGood
    ServiceItemDisplayStatus.DUE_SOON -> YellowDueSoon
    ServiceItemDisplayStatus.OVERDUE -> RedOverdue
    ServiceItemDisplayStatus.COMPLETED -> MaterialTheme.colorScheme.primary
}

private fun recommendedActionDescription(item: DashboardServiceItemSummary): String {
    return when (item.status) {
        ServiceItemDisplayStatus.OVERDUE -> "${item.serviceItem.title} is already overdue for ${item.vehicle.displayName()}. ${item.dueText}."
        ServiceItemDisplayStatus.DUE_SOON -> "Based on the current mileage, this item is coming up soon for ${item.vehicle.displayName()}. ${item.dueText}."
        ServiceItemDisplayStatus.UPCOMING -> "This is the next scheduled item for ${item.vehicle.displayName()}. ${item.dueText}."
        ServiceItemDisplayStatus.OPEN -> "This item is open for ${item.vehicle.displayName()} and does not have a due mileage or date yet."
        ServiceItemDisplayStatus.COMPLETED -> "This item was already completed."
    }
}
