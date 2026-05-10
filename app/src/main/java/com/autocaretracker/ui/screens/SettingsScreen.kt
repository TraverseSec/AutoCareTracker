package com.autocaretracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.autocaretracker.ui.components.LabeledTextField
import com.autocaretracker.ui.components.SectionCard
import com.autocaretracker.ui.components.SectionTitle
import com.autocaretracker.ui.viewmodel.AutoCareUiState

@Composable
fun SettingsScreen(
    uiState: AutoCareUiState,
    onNotificationsEnabledChanged: (Boolean) -> Unit,
    onSaveReminderDefaults: (days: Int, miles: Int) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
) {
    var daysText by rememberSaveable(uiState.settings.defaultNotifyBeforeDays) {
        mutableStateOf(uiState.settings.defaultNotifyBeforeDays.toString())
    }
    var milesText by rememberSaveable(uiState.settings.defaultNotifyBeforeMiles) {
        mutableStateOf(uiState.settings.defaultNotifyBeforeMiles.toString())
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
    ) {
        item {
            SectionTitle(
                title = "Settings",
                subtitle = "Keep reminders practical and tune the app for your device.",
            )
        }

        item {
            SectionCard {
                Text("Notifications", style = MaterialTheme.typography.titleMedium)
                SettingToggleRow(
                    title = "Enable reminders",
                    subtitle = "Daily background checks create local maintenance notifications.",
                    checked = uiState.settings.notificationsEnabled,
                    onCheckedChange = onNotificationsEnabledChanged,
                )
                Button(onClick = onRequestNotificationPermission) {
                    Text("Request notification permission")
                }
            }
        }

        item {
            SectionCard {
                Text("Reminder defaults", style = MaterialTheme.typography.titleMedium)
                LabeledTextField(
                    value = daysText,
                    onValueChange = { daysText = it.filter(Char::isDigit) },
                    label = "Days before due",
                )
                LabeledTextField(
                    value = milesText,
                    onValueChange = { milesText = it.filter(Char::isDigit) },
                    label = "Miles before due",
                )
                Button(
                    onClick = {
                        onSaveReminderDefaults(
                            daysText.toIntOrNull() ?: uiState.settings.defaultNotifyBeforeDays,
                            milesText.toIntOrNull() ?: uiState.settings.defaultNotifyBeforeMiles,
                        )
                    },
                ) {
                    Text("Save reminder defaults")
                }
                Text(
                    "New tasks use these values unless you customize them per item.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            SectionCard {
                Text("Appearance", style = MaterialTheme.typography.titleMedium)
                SettingToggleRow(
                    title = "Use dynamic color",
                    subtitle = "Blend the app with your Samsung wallpaper colors when supported.",
                    checked = uiState.settings.useDynamicColor,
                    onCheckedChange = onDynamicColorChanged,
                )
                Text(
                    "Dark mode follows your Android system setting automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            SectionCard {
                Text("Storage", style = MaterialTheme.typography.titleMedium)
                Text(
                    "This MVP stores vehicles, service items, history, and reminders locally on the device.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
