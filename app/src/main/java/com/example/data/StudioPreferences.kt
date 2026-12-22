package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.engine.CanvasPreset
import com.example.engine.ExportFormat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore by preferencesDataStore(name = "sundit_settings")

data class StudioSettings(
    val autoSaveEnabled: Boolean = true,
    val defaultPresetId: String = CanvasPreset.INSTAGRAM_POST.id,
    val checkerAlpha: Float = 1f,
    val defaultExportFormat: ExportFormat = ExportFormat.PNG,
    val defaultExportQuality: Int = 92,
)

class StudioPreferences(private val context: Context) {
    private object Keys {
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
        val DEFAULT_PRESET = stringPreferencesKey("default_preset")
        val CHECKER_ALPHA = floatPreferencesKey("checker_alpha")
        val EXPORT_FORMAT = stringPreferencesKey("export_format")
        val EXPORT_QUALITY = intPreferencesKey("export_quality")
    }

    val settings: Flow<StudioSettings> = context.studioDataStore.data.map { prefs ->
        StudioSettings(
            autoSaveEnabled = prefs[Keys.AUTO_SAVE] ?: true,
            defaultPresetId = prefs[Keys.DEFAULT_PRESET] ?: CanvasPreset.INSTAGRAM_POST.id,
            checkerAlpha = prefs[Keys.CHECKER_ALPHA] ?: 1f,
            defaultExportFormat = runCatching {
                ExportFormat.valueOf(prefs[Keys.EXPORT_FORMAT] ?: ExportFormat.PNG.name)
            }.getOrDefault(ExportFormat.PNG),
            defaultExportQuality = prefs[Keys.EXPORT_QUALITY] ?: 92,
        )
    }

    suspend fun setAutoSave(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.AUTO_SAVE] = enabled }
    }

    suspend fun setDefaultPreset(presetId: String) {
        context.studioDataStore.edit { it[Keys.DEFAULT_PRESET] = presetId }
    }

    suspend fun setCheckerAlpha(alpha: Float) {
        context.studioDataStore.edit { it[Keys.CHECKER_ALPHA] = alpha.coerceIn(0.25f, 1f) }
    }

    suspend fun setDefaultExportFormat(format: ExportFormat) {
        context.studioDataStore.edit { it[Keys.EXPORT_FORMAT] = format.name }
    }

    suspend fun setDefaultExportQuality(quality: Int) {
        context.studioDataStore.edit { it[Keys.EXPORT_QUALITY] = quality.coerceIn(50, 100) }
    }
}
