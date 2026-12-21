package com.abdulrahman.qurancontinuous.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.abdulrahman.qurancontinuous.data.model.AppSettings
import com.abdulrahman.qurancontinuous.data.model.ReadingPosition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.minimalPrefsDataStore by preferencesDataStore(name = "quran_minimal_prefs_v5")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val AUTO_SCROLL_SPEED = floatPreferencesKey("auto_scroll_speed")
        val LAST_SURAH_ID = intPreferencesKey("last_surah_id")
        val LAST_SCROLL_Y = intPreferencesKey("last_scroll_y")
    }

    val settingsFlow: Flow<AppSettings> = context.minimalPrefsDataStore.data.map { prefs ->
        AppSettings(
            isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: true,
            fontSizeSp = (prefs[Keys.FONT_SIZE_SP] ?: 22.5f).coerceIn(18f, 34f),
            autoScrollSpeed = (prefs[Keys.AUTO_SCROLL_SPEED] ?: 1.0f).coerceIn(0.3f, 3.0f)
        )
    }

    val readingPositionFlow: Flow<ReadingPosition> = context.minimalPrefsDataStore.data.map { prefs ->
        ReadingPosition(
            surahId = (prefs[Keys.LAST_SURAH_ID] ?: 1).coerceIn(1, 114),
            scrollY = (prefs[Keys.LAST_SCROLL_Y] ?: 0).coerceAtLeast(0)
        )
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.minimalPrefsDataStore.edit { it[Keys.IS_DARK_THEME] = isDark }
    }

    suspend fun setFontSize(sizeSp: Float) {
        context.minimalPrefsDataStore.edit { it[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(18f, 34f) }
    }

    suspend fun setAutoScrollSpeed(speed: Float) {
        context.minimalPrefsDataStore.edit { it[Keys.AUTO_SCROLL_SPEED] = speed.coerceIn(0.3f, 3.0f) }
    }

    suspend fun saveReadingPosition(surahId: Int, scrollY: Int) {
        context.minimalPrefsDataStore.edit {
            it[Keys.LAST_SURAH_ID] = surahId.coerceIn(1, 114)
            it[Keys.LAST_SCROLL_Y] = scrollY.coerceAtLeast(0)
        }
    }
}
