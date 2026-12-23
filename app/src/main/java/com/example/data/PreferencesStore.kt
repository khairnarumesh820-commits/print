package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.adminDataStore by preferencesDataStore(name = "printsetu_admin_prefs")

data class StoredPrefs(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val biometricLockEnabled: Boolean = false,
    val savedMode: ConnectionMode = ConnectionMode.PROXY,
    val savedUrl: String = "",
    val hasActiveSession: Boolean = false
)

class PreferencesStore(private val context: Context) {
    val prefsFlow: Flow<StoredPrefs> = context.adminDataStore.data.map { prefs ->
        StoredPrefs(
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[KEY_THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            biometricLockEnabled = prefs[KEY_BIOMETRIC_LOCK] ?: false,
            savedMode = ConnectionMode.fromId(prefs[KEY_CONN_MODE]),
            savedUrl = prefs[KEY_CONN_URL] ?: "",
            hasActiveSession = prefs[KEY_HAS_SESSION] ?: false
        )
    }

    suspend fun getSnapshot(): StoredPrefs = prefsFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.adminDataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.adminDataStore.edit { it[KEY_BIOMETRIC_LOCK] = enabled }
    }

    suspend fun saveConnection(mode: ConnectionMode, url: String) {
        context.adminDataStore.edit {
            it[KEY_CONN_MODE] = mode.id
            it[KEY_CONN_URL] = url
            it[KEY_HAS_SESSION] = true
        }
    }

    suspend fun clearConnection() {
        context.adminDataStore.edit {
            it.remove(KEY_CONN_URL)
            it[KEY_HAS_SESSION] = false
        }
    }

    companion object {
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock_enabled")
        private val KEY_CONN_MODE = stringPreferencesKey("conn_mode")
        private val KEY_CONN_URL = stringPreferencesKey("conn_url")
        private val KEY_HAS_SESSION = booleanPreferencesKey("has_active_session")
    }
}
