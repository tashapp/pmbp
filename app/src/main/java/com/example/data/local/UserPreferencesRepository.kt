package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.LanguageMode
import com.example.data.model.ShiftType
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "palm_metric_prefs")

data class UserPreferences(
    val staffName: String = "",
    val shift: ShiftType = ShiftType.MORNING,
    val targetLiters: Double = 25.0,
    val shiftNotes: String = "",
    val languageMode: LanguageMode = LanguageMode.ENGLISH,
    val themeMode: ThemeMode = ThemeMode.LIGHT
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val STAFF_NAME = stringPreferencesKey("palm_staff")
        val SHIFT = stringPreferencesKey("palm_shift")
        val TARGET_LITERS = doublePreferencesKey("palm_target_liters")
        val SHIFT_NOTES = stringPreferencesKey("palm_shift_notes")
        val LANGUAGE_MODE = stringPreferencesKey("palm_language_mode")
        val THEME_MODE = stringPreferencesKey("palm_theme_mode")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            staffName = prefs[Keys.STAFF_NAME] ?: "",
            shift = ShiftType.fromValue(prefs[Keys.SHIFT] ?: ShiftType.MORNING.apiValue),
            targetLiters = prefs[Keys.TARGET_LITERS] ?: 25.0,
            shiftNotes = prefs[Keys.SHIFT_NOTES] ?: "",
            languageMode = prefs[Keys.LANGUAGE_MODE]?.let { name ->
                LanguageMode.entries.firstOrNull { it.name == name }
            } ?: LanguageMode.ENGLISH,
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: ThemeMode.LIGHT
        )
    }

    suspend fun setStaffName(name: String) {
        context.dataStore.edit { it[Keys.STAFF_NAME] = name }
    }

    suspend fun setShift(shift: ShiftType) {
        context.dataStore.edit { it[Keys.SHIFT] = shift.apiValue }
    }

    suspend fun setTargetLiters(target: Double) {
        context.dataStore.edit { it[Keys.TARGET_LITERS] = target.coerceAtLeast(1.0) }
    }

    suspend fun setShiftNotes(notes: String) {
        context.dataStore.edit { it[Keys.SHIFT_NOTES] = notes }
    }

    suspend fun setLanguageMode(mode: LanguageMode) {
        context.dataStore.edit { it[Keys.LANGUAGE_MODE] = mode.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }
}
