package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smart_dokan_prefs")

data class DokanSettings(
    val darkMode: Boolean? = null, // null = follow system
    val stockManagementEnabled: Boolean = false, // Disabled by default (simple notebook mode)
    val autoSyncEnabled: Boolean = true,
    val lastSyncEpochMs: Long = 0L,
    val lastActiveOwnerUid: String = ""
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val DARK_MODE_OVERRIDE = stringPreferencesKey("dark_mode_override") // SYSTEM, LIGHT, DARK
        val STOCK_ENABLED = booleanPreferencesKey("stock_management_enabled")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync_enabled")
        val LAST_SYNC = longPreferencesKey("last_sync_epoch_ms")
        val LAST_UID = stringPreferencesKey("last_active_owner_uid")
    }

    val settings: Flow<DokanSettings> = context.dataStore.data.map { prefs ->
        val mode = when (prefs[Keys.DARK_MODE_OVERRIDE]) {
            "LIGHT" -> false
            "DARK" -> true
            else -> null
        }
        DokanSettings(
            darkMode = mode,
            stockManagementEnabled = prefs[Keys.STOCK_ENABLED] ?: false,
            autoSyncEnabled = prefs[Keys.AUTO_SYNC] ?: true,
            lastSyncEpochMs = prefs[Keys.LAST_SYNC] ?: 0L,
            lastActiveOwnerUid = prefs[Keys.LAST_UID] ?: ""
        )
    }

    suspend fun setThemeMode(darkMode: Boolean?) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DARK_MODE_OVERRIDE] = when (darkMode) {
                true -> "DARK"
                false -> "LIGHT"
                null -> "SYSTEM"
            }
        }
    }

    suspend fun setStockManagementEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.STOCK_ENABLED] = enabled
        }
    }

    suspend fun setAutoSyncEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_SYNC] = enabled
        }
    }

    suspend fun setLastSyncEpochMs(epochMs: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC] = epochMs
        }
    }

    suspend fun setLastActiveOwnerUid(uid: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_UID] = uid
        }
    }
}
