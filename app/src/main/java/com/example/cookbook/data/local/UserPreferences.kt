package com.example.cookbook.data.local

import android.content.Context
import com.example.cookbook.domain.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface PreferencesStorage {
    val themeMode: StateFlow<ThemeMode>
    val lastSyncTimestamp: StateFlow<Long?>
    fun setThemeMode(mode: ThemeMode)
    fun setLastSyncTimestamp(timestamp: Long?)
}

class UserPreferences(context: Context) : PreferencesStorage {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(readThemeMode())
    override val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _lastSyncTimestamp = MutableStateFlow(readLastSync())
    override val lastSyncTimestamp: StateFlow<Long?> = _lastSyncTimestamp.asStateFlow()

    override fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    override fun setLastSyncTimestamp(timestamp: Long?) {
        val editor = prefs.edit()
        if (timestamp == null) {
            editor.remove(KEY_LAST_SYNC)
        } else {
            editor.putLong(KEY_LAST_SYNC, timestamp)
        }
        editor.apply()
        _lastSyncTimestamp.value = timestamp
    }

    private fun readThemeMode(): ThemeMode {
        val stored = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return ThemeMode.entries.firstOrNull { it.name == stored } ?: ThemeMode.SYSTEM
    }

    private fun readLastSync(): Long? {
        return if (prefs.contains(KEY_LAST_SYNC)) prefs.getLong(KEY_LAST_SYNC, 0L) else null
    }

    private companion object {
        const val PREFS_NAME = "cookbook_user_prefs"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_LAST_SYNC = "last_sync_timestamp"
    }
}