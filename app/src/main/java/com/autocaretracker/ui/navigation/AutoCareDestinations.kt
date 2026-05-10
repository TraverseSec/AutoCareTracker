package com.autocaretracker.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

data class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

object Destinations {
    val Home = TopLevelDestination("home", "Home", Icons.Default.Home)
    val Garage = TopLevelDestination("garage", "Garage", Icons.Default.DirectionsCar)
    val Service = TopLevelDestination("service", "Service", Icons.Default.Build)
    val History = TopLevelDestination("history", "History", Icons.AutoMirrored.Filled.Assignment)
    val Settings = TopLevelDestination("settings", "Settings", Icons.Default.Settings)

    val topLevel = listOf(Home, Garage, Service, History, Settings)

    const val VehicleDetailRoute = "vehicle_detail/{vehicleId}"
    const val VehicleFormRoute = "vehicle_form?vehicleId={vehicleId}"
    const val ServiceItemFormRoute = "service_item_form?vehicleId={vehicleId}&serviceItemId={serviceItemId}&prefillType={prefillType}"
    const val MaintenanceRecordFormRoute = "maintenance_record_form?vehicleId={vehicleId}"
    const val MaintenanceTaskFormRoute = "maintenance_task_form?vehicleId={vehicleId}&taskId={taskId}"
    const val FutureNeedFormRoute = "future_need_form?vehicleId={vehicleId}&needId={needId}"

    fun vehicleDetail(vehicleId: String) = "vehicle_detail/$vehicleId"

    fun vehicleForm(vehicleId: String? = null) =
        if (vehicleId == null) "vehicle_form" else "vehicle_form?vehicleId=$vehicleId"

    fun maintenanceRecordForm(vehicleId: String? = null) =
        if (vehicleId == null) "maintenance_record_form" else "maintenance_record_form?vehicleId=$vehicleId"

    fun serviceItemForm(
        vehicleId: String? = null,
        serviceItemId: String? = null,
        prefillType: String? = null,
    ): String {
        val params = buildList {
            vehicleId?.let { add("vehicleId=$it") }
            serviceItemId?.let { add("serviceItemId=$it") }
            prefillType?.let { add("prefillType=$it") }
        }
        return if (params.isEmpty()) "service_item_form" else "service_item_form?${params.joinToString("&")}"
    }

    fun maintenanceTaskForm(vehicleId: String? = null, taskId: String? = null): String {
        val params = buildList {
            vehicleId?.let { add("vehicleId=$it") }
            taskId?.let { add("taskId=$it") }
        }
        return if (params.isEmpty()) "maintenance_task_form" else "maintenance_task_form?${params.joinToString("&")}"
    }

    fun futureNeedForm(vehicleId: String? = null, needId: String? = null): String {
        val params = buildList {
            vehicleId?.let { add("vehicleId=$it") }
            needId?.let { add("needId=$it") }
        }
        return if (params.isEmpty()) "future_need_form" else "future_need_form?${params.joinToString("&")}"
    }
}
