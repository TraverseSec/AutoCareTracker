package com.autocaretracker.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.autocaretracker.data.local.entity.VehicleEntity
import com.autocaretracker.ui.components.LabeledTextField
import com.autocaretracker.ui.components.SectionCard
import com.autocaretracker.ui.components.SectionTitle
import com.autocaretracker.ui.components.VehiclePhoto
import com.autocaretracker.ui.viewmodel.AutoCareUiState
import java.time.LocalDate

@Composable
fun VehicleFormScreen(
    vehicleId: String?,
    uiState: AutoCareUiState,
    onImportOwnersManualPreview: (String) -> Unit,
    onClearOwnersManualPreview: () -> Unit,
    onSave: (VehicleEntity) -> Unit,
) {
    val existing = uiState.vehicles.firstOrNull { it.id == vehicleId }
    val key = existing?.let { "${it.id}-${it.updatedAt.toEpochDay()}" } ?: "pending-${vehicleId ?: "new-vehicle"}"
    val context = LocalContext.current

    var nickname by rememberSaveable(key) { mutableStateOf(existing?.nickname.orEmpty()) }
    var yearText by rememberSaveable(key) { mutableStateOf(existing?.year?.toString().orEmpty()) }
    var make by rememberSaveable(key) { mutableStateOf(existing?.make.orEmpty()) }
    var model by rememberSaveable(key) { mutableStateOf(existing?.model.orEmpty()) }
    var trim by rememberSaveable(key) { mutableStateOf(existing?.trim.orEmpty()) }
    var mileageText by rememberSaveable(key) { mutableStateOf(existing?.currentMileage?.toString().orEmpty()) }
    var vin by rememberSaveable(key) { mutableStateOf(existing?.vin.orEmpty()) }
    var licensePlate by rememberSaveable(key) { mutableStateOf(existing?.licensePlate.orEmpty()) }
    var photoUri by rememberSaveable(key) { mutableStateOf(existing?.photoUri.orEmpty()) }
    var ownersManualUri by rememberSaveable(key) { mutableStateOf(existing?.ownersManualUri.orEmpty()) }
    var ownersManualName by rememberSaveable(key) { mutableStateOf(existing?.ownersManualName.orEmpty()) }
    var ownersManualExtractedText by rememberSaveable(key) { mutableStateOf(existing?.ownersManualExtractedText.orEmpty()) }
    var notes by rememberSaveable(key) { mutableStateOf(existing?.notes.orEmpty()) }

    LaunchedEffect(vehicleId) {
        onClearOwnersManualPreview()
    }

    LaunchedEffect(uiState.vehicleDraftManualImport?.sourceUri) {
        val imported = uiState.vehicleDraftManualImport ?: return@LaunchedEffect
        ownersManualUri = imported.sourceUri
        ownersManualName = imported.displayName
        ownersManualExtractedText = imported.extractedText
        imported.parsedVehicleInfo?.let { parsed ->
            parsed.year?.let { yearText = it.toString() }
            if (parsed.make.isNotBlank()) make = parsed.make
            if (parsed.model.isNotBlank()) model = parsed.model
            if (parsed.trim.isNotBlank()) trim = parsed.trim
            if (nickname.isBlank() || nickname == existing?.nickname.orEmpty()) {
                nickname = parsed.suggestedNickname.ifBlank { nickname }
            }
        }
    }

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
            onImportOwnersManualPreview(uri.toString())
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            photoUri = uri.toString()
        }
    }

    val canSave = nickname.isNotBlank() &&
        yearText.toIntOrNull() != null &&
        make.isNotBlank() &&
        model.isNotBlank() &&
        mileageText.toIntOrNull() != null

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
    ) {
        item {
            SectionTitle(
                title = if (existing == null) "Add Vehicle" else "Edit Vehicle",
                subtitle = "Start with an owner's manual, then add a photo and current mileage.",
            )
        }
        item {
            SectionCard {
                Text("Owner's manual", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (ownersManualName.isBlank()) {
                        "Upload a PDF to prefill year, make, model, trim, and save the maintenance schedule."
                    } else {
                        "Imported from: $ownersManualName"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = { manualPicker.launch(arrayOf("application/pdf")) }) {
                    Text(if (ownersManualName.isBlank()) "Upload owner's manual PDF" else "Replace owner's manual PDF")
                }
                if (uiState.vehicleDraftManualImporting) {
                    Text(
                        "Scanning manual and prefilling vehicle details...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                uiState.vehicleDraftManualError?.let { error ->
                    Text(
                        error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
        item {
            SectionCard {
                Text("Vehicle photo", style = MaterialTheme.typography.titleMedium)
                VehiclePhoto(
                    photoUri = photoUri,
                    contentDescription = "Vehicle photo preview",
                    modifier = Modifier.height(220.dp),
                    emptyLabel = "Add a photo for the dashboard card",
                )
                OutlinedButton(onClick = { photoPicker.launch(arrayOf("image/*")) }) {
                    Text(if (photoUri.isBlank()) "Upload vehicle photo" else "Change vehicle photo")
                }
            }
        }
        item { LabeledTextField(nickname, { nickname = it }, "Nickname") }
        item { LabeledTextField(yearText, { yearText = it.filter(Char::isDigit) }, "Year") }
        item { LabeledTextField(make, { make = it }, "Make") }
        item { LabeledTextField(model, { model = it }, "Model") }
        item { LabeledTextField(trim, { trim = it }, "Trim (optional)") }
        item { LabeledTextField(mileageText, { mileageText = it.filter(Char::isDigit) }, "Current mileage") }
        item { LabeledTextField(vin, { vin = it }, "VIN (optional)") }
        item { LabeledTextField(licensePlate, { licensePlate = it }, "License Plate (optional)") }
        item { LabeledTextField(notes, { notes = it }, "Notes (optional)", singleLine = false) }
        item {
            Button(
                enabled = canSave,
                onClick = {
                    val vehicle = VehicleEntity(
                        id = existing?.id ?: java.util.UUID.randomUUID().toString(),
                        nickname = nickname.trim(),
                        year = yearText.toInt(),
                        make = make.trim(),
                        model = model.trim(),
                        trim = trim.trim(),
                        currentMileage = mileageText.toInt(),
                        vin = vin.trim(),
                        licensePlate = licensePlate.trim(),
                        photoUri = photoUri,
                        ownersManualUri = ownersManualUri,
                        ownersManualName = ownersManualName,
                        ownersManualExtractedText = ownersManualExtractedText,
                        notes = notes.trim(),
                        createdAt = existing?.createdAt ?: LocalDate.now(),
                        updatedAt = LocalDate.now(),
                    )
                    onSave(vehicle)
                },
            ) {
                Text(if (existing == null) "Add vehicle" else "Save vehicle")
            }
        }
    }
}
