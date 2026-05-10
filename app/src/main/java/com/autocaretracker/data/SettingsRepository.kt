package com.autocaretracker.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.reminderDataStore by preferencesDataStore(name = "reminder_settings")

data class ReminderSettings(
    val notificationsEnabled: Boolean = true,
    val defaultNotifyBeforeDays: Int = 30,
    val defaultNotifyBeforeMiles: Int = 500,
    val useDynamicColor: Boolean = true,
)

class SettingsRepository(private val context: Context) {

    val settings: Flow<ReminderSettings> = context.reminderDataStore.data.map { preferences ->
        ReminderSettings(
            notificationsEnabled = preferences[Keys.NotificationsEnabled] ?: true,
            defaultNotifyBeforeDays = preferences[Keys.DefaultNotifyBeforeDays] ?: 30,
            defaultNotifyBeforeMiles = preferences[Keys.DefaultNotifyBeforeMiles] ?: 500,
            useDynamicColor = preferences[Keys.UseDynamicColor] ?: true,
        )
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.reminderDataStore.edit { it[Keys.NotificationsEnabled] = enabled }
    }

    suspend fun setDefaultNotifyBeforeDays(days: Int) {
        context.reminderDataStore.edit { it[Keys.DefaultNotifyBeforeDays] = days.coerceAtLeast(0) }
    }

    suspend fun setDefaultNotifyBeforeMiles(miles: Int) {
        context.reminderDataStore.edit { it[Keys.DefaultNotifyBeforeMiles] = miles.coerceAtLeast(0) }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        context.reminderDataStore.edit { it[Keys.UseDynamicColor] = enabled }
    }

    suspend fun readOnce(): ReminderSettings = settings.first()

    private object Keys {
        val NotificationsEnabled: Preferences.Key<Boolean> =
            booleanPreferencesKey("notifications_enabled")
        val DefaultNotifyBeforeDays: Preferences.Key<Int> =
            intPreferencesKey("default_notify_before_days")
        val DefaultNotifyBeforeMiles: Preferences.Key<Int> =
            intPreferencesKey("default_notify_before_miles")
        val UseDynamicColor: Preferences.Key<Boolean> =
            booleanPreferencesKey("use_dynamic_color")
    }
}
