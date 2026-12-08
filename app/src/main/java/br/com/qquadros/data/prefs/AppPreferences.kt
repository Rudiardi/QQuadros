package br.com.qquadros.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appStore by preferencesDataStore("qquadros_prefs")

data class AppSettings(
    val language: String = "pt-BR",
    val canvasTheme: String = "LIGHT",
    val showGrid: Boolean = true,
    val snapToGrid: Boolean = true,
    val snapToRail: Boolean = true,
    val autoSave: Boolean = true,
    val hapticFeedback: Boolean = true,
    val defaultWireColor: String = "#2875C7",
    val defaultWireSection: String = "2,5",
    val modulePx: Int = 52,
    val lastVersionSeen: Int = 0
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val LANG = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("canvas_theme")
        val GRID = booleanPreferencesKey("show_grid")
        val SNAP_GRID = booleanPreferencesKey("snap_grid")
        val SNAP_RAIL = booleanPreferencesKey("snap_rail")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
        val HAPTIC = booleanPreferencesKey("haptic")
        val WIRE_COLOR = stringPreferencesKey("wire_color")
        val WIRE_SECTION = stringPreferencesKey("wire_section")
        val MODULE_PX = intPreferencesKey("module_px")
        val LAST_VERSION = intPreferencesKey("last_version_seen")
    }

    val settings: Flow<AppSettings> = context.appStore.data.map { p ->
        AppSettings(
            language = p[Keys.LANG] ?: "pt-BR",
            canvasTheme = p[Keys.THEME] ?: "LIGHT",
            showGrid = p[Keys.GRID] ?: true,
            snapToGrid = p[Keys.SNAP_GRID] ?: true,
            snapToRail = p[Keys.SNAP_RAIL] ?: true,
            autoSave = p[Keys.AUTO_SAVE] ?: true,
            hapticFeedback = p[Keys.HAPTIC] ?: true,
            defaultWireColor = p[Keys.WIRE_COLOR] ?: "#2875C7",
            defaultWireSection = p[Keys.WIRE_SECTION] ?: "2,5",
            modulePx = p[Keys.MODULE_PX] ?: 52,
            lastVersionSeen = p[Keys.LAST_VERSION] ?: 0
        )
    }

    suspend fun setLanguage(value: String) = context.appStore.edit { it[Keys.LANG] = value }
    suspend fun setTheme(value: String) = context.appStore.edit { it[Keys.THEME] = value }
    suspend fun setShowGrid(value: Boolean) = context.appStore.edit { it[Keys.GRID] = value }
    suspend fun setSnapGrid(value: Boolean) = context.appStore.edit { it[Keys.SNAP_GRID] = value }
    suspend fun setSnapRail(value: Boolean) = context.appStore.edit { it[Keys.SNAP_RAIL] = value }
    suspend fun setAutoSave(value: Boolean) = context.appStore.edit { it[Keys.AUTO_SAVE] = value }
    suspend fun setHaptic(value: Boolean) = context.appStore.edit { it[Keys.HAPTIC] = value }
    suspend fun setWireColor(value: String) = context.appStore.edit { it[Keys.WIRE_COLOR] = value }
    suspend fun setWireSection(value: String) = context.appStore.edit { it[Keys.WIRE_SECTION] = value }
    suspend fun setLastVersion(value: Int) = context.appStore.edit { it[Keys.LAST_VERSION] = value }
}
