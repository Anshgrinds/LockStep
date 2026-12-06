package com.lockstep.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "lockstep_settings")

data class UserSettings(
    val defaultWakeCheckEnabled: Boolean = true,
    val defaultWakeCheckDelayMinutes: Int = 5,
    val hapticsEnabled: Boolean = true,
    val mockTaskVerificationEnabled: Boolean = false
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val DEFAULT_WAKE_CHECK_ENABLED = booleanPreferencesKey("default_wake_check_enabled")
        val DEFAULT_WAKE_CHECK_DELAY = intPreferencesKey("default_wake_check_delay")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val MOCK_VERIFIER = booleanPreferencesKey("mock_task_verifier")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            defaultWakeCheckEnabled = prefs[Keys.DEFAULT_WAKE_CHECK_ENABLED] ?: true,
            defaultWakeCheckDelayMinutes = prefs[Keys.DEFAULT_WAKE_CHECK_DELAY] ?: 5,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            mockTaskVerificationEnabled = prefs[Keys.MOCK_VERIFIER] ?: false
        )
    }

    suspend fun setDefaultWakeCheckEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEFAULT_WAKE_CHECK_ENABLED] = enabled }
    }

    suspend fun setDefaultWakeCheckDelay(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_WAKE_CHECK_DELAY] = minutes.coerceIn(1, 15) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setMockTaskVerificationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MOCK_VERIFIER] = enabled }
    }
}
