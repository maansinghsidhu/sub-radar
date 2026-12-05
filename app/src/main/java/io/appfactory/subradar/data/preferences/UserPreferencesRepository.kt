package io.appfactory.subradar.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.subradar.domain.model.DarkModePreference
import io.appfactory.subradar.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "subradar_preferences",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

class UserPreferencesRepository(private val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.userPreferencesDataStore)

    private object Keys {
        val baseCurrency = stringPreferencesKey("base_currency_code")
        val dynamicColor = booleanPreferencesKey("dynamic_color_enabled")
        val darkMode = stringPreferencesKey("dark_mode_preference")
        val defaultReminderDays = intPreferencesKey("default_reminder_days")
        val notificationsEnabled = booleanPreferencesKey("notifications_enabled")
        val reminderHour = intPreferencesKey("reminder_hour")
        val reminderMinute = intPreferencesKey("reminder_minute")
        val hapticsEnabled = booleanPreferencesKey("haptics_enabled")
        val starterDataSeeded = booleanPreferencesKey("starter_data_seeded")
    }

    val preferences: Flow<UserPreferences> =
        dataStore.data
            .catch { err ->
                if (err is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw err
                }
            }.map { prefs ->
                UserPreferences(
                    baseCurrencyCode = prefs[Keys.baseCurrency] ?: "USD",
                    dynamicColorEnabled = prefs[Keys.dynamicColor] ?: false,
                    darkModePreference =
                    prefs[Keys.darkMode]?.let {
                        runCatching { DarkModePreference.valueOf(it) }.getOrNull()
                    } ?: DarkModePreference.SYSTEM,
                    defaultReminderDays = (prefs[Keys.defaultReminderDays] ?: 3).coerceIn(0, 30),
                    notificationsEnabled = prefs[Keys.notificationsEnabled] ?: true,
                    reminderHour = (prefs[Keys.reminderHour] ?: 9).coerceIn(0, 23),
                    reminderMinute = (prefs[Keys.reminderMinute] ?: 0).coerceIn(0, 59),
                    hapticsEnabled = prefs[Keys.hapticsEnabled] ?: true,
                    starterDataSeeded = prefs[Keys.starterDataSeeded] ?: false,
                )
            }

    suspend fun current(): UserPreferences = preferences.first()

    suspend fun setBaseCurrencyCode(code: String) {
        dataStore.edit { it[Keys.baseCurrency] = code.uppercase() }
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.dynamicColor] = enabled }
    }

    suspend fun setDarkModePreference(mode: DarkModePreference) {
        dataStore.edit { it[Keys.darkMode] = mode.name }
    }

    suspend fun setDefaultReminderDays(days: Int) {
        dataStore.edit { it[Keys.defaultReminderDays] = days.coerceIn(0, 30) }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.notificationsEnabled] = enabled }
    }

    suspend fun setReminderTime(hour: Int, minute: Int) {
        dataStore.edit {
            it[Keys.reminderHour] = hour.coerceIn(0, 23)
            it[Keys.reminderMinute] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.hapticsEnabled] = enabled }
    }

    suspend fun setStarterDataSeeded(seeded: Boolean) {
        dataStore.edit { it[Keys.starterDataSeeded] = seeded }
    }

    suspend fun applyRestoredPreferences(restored: UserPreferences) {
        dataStore.edit { prefs ->
            prefs[Keys.baseCurrency] = restored.baseCurrencyCode.uppercase()
            prefs[Keys.dynamicColor] = restored.dynamicColorEnabled
            prefs[Keys.darkMode] = restored.darkModePreference.name
            prefs[Keys.defaultReminderDays] = restored.defaultReminderDays.coerceIn(0, 30)
            prefs[Keys.notificationsEnabled] = restored.notificationsEnabled
            prefs[Keys.reminderHour] = restored.reminderHour.coerceIn(0, 23)
            prefs[Keys.reminderMinute] = restored.reminderMinute.coerceIn(0, 59)
            prefs[Keys.hapticsEnabled] = restored.hapticsEnabled
            prefs[Keys.starterDataSeeded] = true
        }
    }
}
