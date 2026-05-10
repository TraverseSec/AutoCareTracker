package com.autocaretracker.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.autocaretracker.data.local.entity.ServiceItemTypes
import com.autocaretracker.ui.navigation.Destinations
import com.autocaretracker.ui.screens.GarageScreen
import com.autocaretracker.ui.screens.HistoryScreen
import com.autocaretracker.ui.screens.HomeScreen
import com.autocaretracker.ui.screens.ServiceItemFormScreen
import com.autocaretracker.ui.screens.ServiceScreen
import com.autocaretracker.ui.screens.SettingsScreen
import com.autocaretracker.ui.screens.VehicleDetailScreen
import com.autocaretracker.ui.screens.VehicleFormScreen
import com.autocaretracker.ui.viewmodel.AutoCareViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoCareApp(
    viewModel: AutoCareViewModel,
    onRequestNotificationPermission: () -> Unit,
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Destinations.Home.route
    val isTopLevel = Destinations.topLevel.any { it.route == currentRoute }
    val currentTopLevel = Destinations.topLevel.firstOrNull { it.route == currentRoute }
    val context = LocalContext.current
    var homeQuickActionsExpanded by rememberSaveable { mutableStateOf(false) }
    var garageQuickActionsExpanded by rememberSaveable { mutableStateOf(false) }
    var serviceQuickActionsExpanded by rememberSaveable { mutableStateOf(false) }

    fun navigateToTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.startDestinationId) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (currentRoute) {
                            Destinations.Home.route -> "Auto Care Tracker"
                            Destinations.Garage.route -> "Garage"
                            Destinations.Service.route -> "Service"
                            Destinations.History.route -> "History"
                            Destinations.Settings.route -> "Settings"
                            Destinations.VehicleDetailRoute -> "Vehicle Details"
                            Destinations.VehicleFormRoute -> "Vehicle"
                            Destinations.ServiceItemFormRoute -> "Service Item"
                            else -> "Auto Care Tracker"
                        },
                    )
                },
                navigationIcon = {
                    if (!isTopLevel) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (isTopLevel) {
                NavigationBar {
                    Destinations.topLevel.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = { navigateToTopLevel(destination.route) },
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label) },
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            when (currentTopLevel?.route) {
                Destinations.Home.route -> HomeQuickActionsFab(
                    expanded = homeQuickActionsExpanded,
                    onExpandedChange = { homeQuickActionsExpanded = it },
                    onAddVehicle = { navController.navigate(Destinations.vehicleForm()) },
                    onAddServiceItem = {
                        if (uiState.vehicles.isEmpty()) {
                            Toast.makeText(context, "Add a vehicle first to create a service item.", Toast.LENGTH_SHORT).show()
                        } else {
                            navController.navigate(Destinations.serviceItemForm())
                        }
                    },
                    onUploadObdReport = {
                        Toast.makeText(context, "OBD report upload is coming soon.", Toast.LENGTH_SHORT).show()
                    },
                    onUploadOwnersManual = { navController.navigate(Destinations.vehicleForm()) },
                )

                Destinations.Garage.route -> {
                    if (uiState.vehicles.isNotEmpty()) {
                        GarageQuickActionsFab(
                            expanded = garageQuickActionsExpanded,
                            onExpandedChange = { garageQuickActionsExpanded = it },
                            onAddVehicle = { navController.navigate(Destinations.vehicleForm()) },
                            onAddServiceRecord = {
                                navController.navigate(
                                    Destinations.serviceItemForm(prefillType = ServiceItemTypes.MAINTENANCE),
                                )
                            },
                            onAddRepair = {
                                navController.navigate(
                                    Destinations.serviceItemForm(prefillType = ServiceItemTypes.REPAIR),
                                )
                            },
                        )
                    }
                }

                Destinations.Service.route -> {
                    if (uiState.serviceItems.isNotEmpty()) {
                        ServiceQuickActionsFab(
                            expanded = serviceQuickActionsExpanded,
                            onExpandedChange = { serviceQuickActionsExpanded = it },
                            onAddMaintenanceItem = {
                                navController.navigate(
                                    Destinations.serviceItemForm(prefillType = ServiceItemTypes.MAINTENANCE),
                                )
                            },
                            onAddRepair = {
                                navController.navigate(
                                    Destinations.serviceItemForm(prefillType = ServiceItemTypes.REPAIR),
                                )
                            },
                            onAddInspection = {
                                navController.navigate(
                                    Destinations.serviceItemForm(prefillType = ServiceItemTypes.INSPECTION),
                                )
                            },
                            onAddIssue = {
                                navController.navigate(
                                    Destinations.serviceItemForm(prefillType = ServiceItemTypes.ISSUE),
                                )
                            },
                            onAddUpgrade = {
                                navController.navigate(
                                    Destinations.serviceItemForm(prefillType = ServiceItemTypes.UPGRADE),
                                )
                            },
                        )
                    }
                }

                else -> {}
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Destinations.Home.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Destinations.Home.route) {
                HomeScreen(
                    uiState = uiState,
                    onVehicleClick = { navController.navigate(Destinations.vehicleDetail(it)) },
                    onAddVehicle = { navController.navigate(Destinations.vehicleForm()) },
                    onUploadOwnersManual = { navController.navigate(Destinations.vehicleForm()) },
                    onViewMaintenancePlan = { navigateToTopLevel(Destinations.Service.route) },
                )
            }
            composable(Destinations.Garage.route) {
                GarageScreen(
                    uiState = uiState,
                    onVehicleClick = { navController.navigate(Destinations.vehicleDetail(it)) },
                    onAddVehicle = { navController.navigate(Destinations.vehicleForm()) },
                )
            }
            composable(Destinations.Service.route) {
                ServiceScreen(
                    uiState = uiState,
                    onAddServiceItem = { navController.navigate(Destinations.serviceItemForm()) },
                    onEditServiceItem = { navController.navigate(Destinations.serviceItemForm(serviceItemId = it)) },
                    onDeleteServiceItem = { viewModel.deleteServiceItem(it) },
                    onCompleteServiceItem = { serviceItemId, completedDate, completedMileage, cost, shopName, notes ->
                        viewModel.completeServiceItem(
                            serviceItemId = serviceItemId,
                            completedDate = completedDate,
                            completedMileage = completedMileage,
                            cost = cost,
                            shopName = shopName,
                            notes = notes,
                        )
                    },
                )
            }
            composable(Destinations.History.route) {
                HistoryScreen(
                    uiState = uiState,
                    onAddServiceItem = { navController.navigate(Destinations.serviceItemForm()) },
                    onViewServicePlan = { navigateToTopLevel(Destinations.Service.route) },
                )
            }
            composable(Destinations.Settings.route) {
                SettingsScreen(
                    uiState = uiState,
                    onNotificationsEnabledChanged = viewModel::setNotificationsEnabled,
                    onSaveReminderDefaults = { days, miles ->
                        viewModel.setDefaultNotifyBeforeDays(days)
                        viewModel.setDefaultNotifyBeforeMiles(miles)
                    },
                    onDynamicColorChanged = viewModel::setUseDynamicColor,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                )
            }
            composable(
                route = Destinations.VehicleDetailRoute,
                arguments = listOf(navArgument("vehicleId") { type = NavType.StringType }),
            ) { entry ->
                val vehicleId = entry.arguments?.getString("vehicleId").orEmpty()
                VehicleDetailScreen(
                    vehicleId = vehicleId,
                    uiState = uiState,
                    onEditVehicle = { navController.navigate(Destinations.vehicleForm(it)) },
                    onAddServiceItem = { navController.navigate(Destinations.serviceItemForm(vehicleId = it)) },
                    onImportOwnersManual = { selectedVehicleId, manualUri ->
                        viewModel.importOwnersManual(selectedVehicleId, manualUri)
                    },
                    onDeleteVehicle = {
                        uiState.vehicles.firstOrNull { vehicle -> vehicle.id == it }?.let(viewModel::deleteVehicle)
                        navController.popBackStack()
                    },
                )
            }
            composable(
                route = Destinations.VehicleFormRoute,
                arguments = listOf(
                    navArgument("vehicleId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { entry ->
                VehicleFormScreen(
                    vehicleId = entry.arguments?.getString("vehicleId"),
                    uiState = uiState,
                    onImportOwnersManualPreview = viewModel::importVehicleDraftFromOwnersManual,
                    onClearOwnersManualPreview = viewModel::clearVehicleDraftManualImport,
                    onSave = {
                        viewModel.saveVehicle(it)
                        navController.popBackStack()
                    },
                )
            }
            composable(
                route = Destinations.ServiceItemFormRoute,
                arguments = listOf(
                    navArgument("vehicleId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("serviceItemId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("prefillType") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { entry ->
                ServiceItemFormScreen(
                    vehicleId = entry.arguments?.getString("vehicleId"),
                    serviceItemId = entry.arguments?.getString("serviceItemId"),
                    prefillType = entry.arguments?.getString("prefillType"),
                    uiState = uiState,
                    onSave = {
                        viewModel.saveServiceItem(it)
                        navController.popBackStack()
                    },
                )
            }
        }
    }
}

@Composable
private fun HomeQuickActionsFab(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onAddVehicle: () -> Unit,
    onAddServiceItem: () -> Unit,
    onUploadObdReport: () -> Unit,
    onUploadOwnersManual: () -> Unit,
) {
    Box {
        FloatingActionButton(
            onClick = { onExpandedChange(!expanded) },
            containerColor = MaterialTheme.colorScheme.primary,
        ) {
            Icon(Icons.Default.Add, contentDescription = "Quick actions")
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
        ) {
            DropdownMenuItem(
                text = { Text("Add vehicle") },
                onClick = {
                    onExpandedChange(false)
                    onAddVehicle()
                },
            )
            DropdownMenuItem(
                text = { Text("Add service item") },
                onClick = {
                    onExpandedChange(false)
                    onAddServiceItem()
                },
            )
            DropdownMenuItem(
                text = { Text("Upload OBD report") },
                onClick = {
                    onExpandedChange(false)
                    onUploadObdReport()
                },
            )
            DropdownMenuItem(
                text = { Text("Upload owner's manual") },
                onClick = {
                    onExpandedChange(false)
                    onUploadOwnersManual()
                },
            )
        }
    }
}

@Composable
private fun GarageQuickActionsFab(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onAddVehicle: () -> Unit,
    onAddServiceRecord: () -> Unit,
    onAddRepair: () -> Unit,
) {
    Box {
        FloatingActionButton(
            onClick = { onExpandedChange(!expanded) },
            containerColor = MaterialTheme.colorScheme.primary,
        ) {
            Icon(Icons.Default.Add, contentDescription = "Garage quick actions")
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
        ) {
            DropdownMenuItem(
                text = { Text("Add vehicle") },
                onClick = {
                    onExpandedChange(false)
                    onAddVehicle()
                },
            )
            DropdownMenuItem(
                text = { Text("Add service record") },
                onClick = {
                    onExpandedChange(false)
                    onAddServiceRecord()
                },
            )
            DropdownMenuItem(
                text = { Text("Add repair") },
                onClick = {
                    onExpandedChange(false)
                    onAddRepair()
                },
            )
        }
    }
}

@Composable
private fun ServiceQuickActionsFab(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onAddMaintenanceItem: () -> Unit,
    onAddRepair: () -> Unit,
    onAddInspection: () -> Unit,
    onAddIssue: () -> Unit,
    onAddUpgrade: () -> Unit,
) {
    Box {
        FloatingActionButton(
            onClick = { onExpandedChange(!expanded) },
            containerColor = MaterialTheme.colorScheme.primary,
        ) {
            Icon(Icons.Default.Add, contentDescription = "Service quick actions")
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
        ) {
            DropdownMenuItem(
                text = { Text("Add maintenance item") },
                onClick = {
                    onExpandedChange(false)
                    onAddMaintenanceItem()
                },
            )
            DropdownMenuItem(
                text = { Text("Add repair") },
                onClick = {
                    onExpandedChange(false)
                    onAddRepair()
                },
            )
            DropdownMenuItem(
                text = { Text("Add inspection") },
                onClick = {
                    onExpandedChange(false)
                    onAddInspection()
                },
            )
            DropdownMenuItem(
                text = { Text("Add issue") },
                onClick = {
                    onExpandedChange(false)
                    onAddIssue()
                },
            )
            DropdownMenuItem(
                text = { Text("Add upgrade") },
                onClick = {
                    onExpandedChange(false)
                    onAddUpgrade()
                },
            )
        }
    }
}
