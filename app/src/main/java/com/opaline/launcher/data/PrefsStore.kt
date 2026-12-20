package com.opaline.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class GlassQuality { FULL, REDUCED, SOLID }

enum class IconShapeStyle { SQUIRCLE, CIRCLE, ROUNDED }

data class OpalinePrefs(
    val glassQuality: GlassQuality = GlassQuality.FULL,
    val showLabels: Boolean = true,
    val iconShape: IconShapeStyle = IconShapeStyle.SQUIRCLE,
    val columns: Int = 4,
    val wallpaperDim: Float = 0.05f,
    val dock: List<String> = emptyList(),
    val dockCustomized: Boolean = false,
)

private val Context.opalineDataStore: DataStore<Preferences> by preferencesDataStore(name = "opaline_prefs")

class PrefsStore(private val context: Context) {

    private object Keys {
        val glassQuality = stringPreferencesKey("glass_quality")
        val showLabels = booleanPreferencesKey("show_labels")
        val iconShape = stringPreferencesKey("icon_shape")
        val columns = intPreferencesKey("columns")
        val wallpaperDim = floatPreferencesKey("wallpaper_dim")
        val dock = stringPreferencesKey("dock")
        val dockCustomized = booleanPreferencesKey("dock_customized")
    }

    val prefs: Flow<OpalinePrefs> = context.opalineDataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { p ->
            OpalinePrefs(
                glassQuality = enumOrDefault(p[Keys.glassQuality], GlassQuality.FULL),
                showLabels = p[Keys.showLabels] ?: true,
                iconShape = enumOrDefault(p[Keys.iconShape], IconShapeStyle.SQUIRCLE),
                columns = (p[Keys.columns] ?: 4).coerceIn(4, 5),
                wallpaperDim = (p[Keys.wallpaperDim] ?: 0.05f).coerceIn(0f, 0.35f),
                dock = p[Keys.dock]?.split('\n')?.filter { it.isNotBlank() } ?: emptyList(),
                dockCustomized = p[Keys.dockCustomized] ?: false,
            )
        }

    suspend fun setGlassQuality(value: GlassQuality) = edit { it[Keys.glassQuality] = value.name }
    suspend fun setShowLabels(value: Boolean) = edit { it[Keys.showLabels] = value }
    suspend fun setIconShape(value: IconShapeStyle) = edit { it[Keys.iconShape] = value.name }
    suspend fun setColumns(value: Int) = edit { it[Keys.columns] = value.coerceIn(4, 5) }
    suspend fun setWallpaperDim(value: Float) = edit { it[Keys.wallpaperDim] = value.coerceIn(0f, 0.35f) }
    suspend fun setDock(keys: List<String>, customized: Boolean) = edit {
        it[Keys.dock] = keys.joinToString("\n")
        it[Keys.dockCustomized] = customized
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.opalineDataStore.edit { block(it) }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
        name?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default
}
