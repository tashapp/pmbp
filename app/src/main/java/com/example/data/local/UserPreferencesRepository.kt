package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.LanguageMode
import com.example.data.model.ShiftType
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "palm_metric_prefs")

data class UserPreferences(
    val staffName: String = "",
    val shift: ShiftType = ShiftType.MORNING,
    val shiftNotes: String = "",
    val languageMode: LanguageMode = LanguageMode.ENGLISH,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val activeWorkingDate: String = "",
    val selectedDate: String = ""
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val STAFF_NAME = stringPreferencesKey("palm_staff")
        val SHIFT = stringPreferencesKey("palm_shift")
        val SHIFT_NOTES = stringPreferencesKey("palm_shift_notes")
        val LANGUAGE_MODE = stringPreferencesKey("palm_language_mode")
        val THEME_MODE = stringPreferencesKey("palm_theme_mode")
        val ACTIVE_WORKING_DATE = stringPreferencesKey("palm_active_date")
        val SELECTED_DATE = stringPreferencesKey("palm_selected_date")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            staffName = prefs[Keys.STAFF_NAME] ?: "",
            shift = ShiftType.fromValue(prefs[Keys.SHIFT] ?: ShiftType.MORNING.apiValue),
            shiftNotes = prefs[Keys.SHIFT_NOTES] ?: "",
            languageMode = prefs[Keys.LANGUAGE_MODE]?.let { name ->
                LanguageMode.entries.firstOrNull { it.name == name }
            } ?: LanguageMode.ENGLISH,
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: ThemeMode.LIGHT,
            activeWorkingDate = prefs[Keys.ACTIVE_WORKING_DATE] ?: "",
            selectedDate = prefs[Keys.SELECTED_DATE] ?: ""
        )
    }

    suspend fun getPreferencesOnce(): UserPreferences = preferencesFlow.first()

    suspend fun setStaffName(name: String) {
        context.dataStore.edit { it[Keys.STAFF_NAME] = name }
    }

    suspend fun setShift(shift: ShiftType) {
        context.dataStore.edit { it[Keys.SHIFT] = shift.apiValue }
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

    suspend fun setActiveWorkingDate(date: String) {
        context.dataStore.edit { it[Keys.ACTIVE_WORKING_DATE] = date }
    }

    suspend fun setSelectedDate(date: String) {
        context.dataStore.edit { it[Keys.SELECTED_DATE] = date }
    }
}
