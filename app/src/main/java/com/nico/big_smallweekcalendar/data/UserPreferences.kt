package com.nico.big_smallweekcalendar.data

import android.content.Context
import androidx.core.content.edit
import com.nico.big_smallweekcalendar.calendar.WeekPattern
import com.nico.big_smallweekcalendar.calendar.WeekType
import com.nico.big_smallweekcalendar.ui.theme.ThemeMode
import java.time.LocalDate

class UserPreferences(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun loadWeekPattern(): WeekPattern? {
        val anchor = preferences.getString(KEY_ANCHOR_MONDAY, null) ?: return null
        val type = preferences.getString(KEY_ANCHOR_TYPE, null) ?: return null
        return runCatching {
            WeekPattern(LocalDate.parse(anchor), WeekType.valueOf(type))
        }.getOrNull()
    }

    fun saveWeekPattern(pattern: WeekPattern) {
        preferences.edit {
            putString(KEY_ANCHOR_MONDAY, pattern.anchorMonday.toString())
            putString(KEY_ANCHOR_TYPE, pattern.anchorType.name)
        }
    }

    fun clearWeekPattern() {
        preferences.edit {
            remove(KEY_ANCHOR_MONDAY)
            remove(KEY_ANCHOR_TYPE)
        }
    }

    fun hasSeenWeekPrompt(): Boolean = preferences.getBoolean(KEY_WEEK_PROMPT_SEEN, false)

    fun markWeekPromptSeen() {
        preferences.edit { putBoolean(KEY_WEEK_PROMPT_SEEN, true) }
    }

    fun loadTianApiKey(): String = preferences.getString(KEY_TIAN_API, "").orEmpty()

    fun saveTianApiKey(apiKey: String) {
        preferences.edit { putString(KEY_TIAN_API, apiKey.trim()) }
    }

    fun loadThemeMode(): ThemeMode = preferences.getString(KEY_THEME_MODE, null)
        ?.let { value -> runCatching { ThemeMode.valueOf(value) }.getOrNull() }
        ?: ThemeMode.SYSTEM

    fun saveThemeMode(mode: ThemeMode) {
        preferences.edit { putString(KEY_THEME_MODE, mode.name) }
    }

    fun loadDynamicColor(): Boolean = preferences.getBoolean(KEY_DYNAMIC_COLOR, false)

    fun saveDynamicColor(enabled: Boolean) {
        preferences.edit { putBoolean(KEY_DYNAMIC_COLOR, enabled) }
    }

    private companion object {
        const val PREFERENCES_NAME = "calendar_preferences"
        const val KEY_ANCHOR_MONDAY = "anchor_monday"
        const val KEY_ANCHOR_TYPE = "anchor_type"
        const val KEY_WEEK_PROMPT_SEEN = "week_prompt_seen"
        const val KEY_TIAN_API = "tian_api_key"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_DYNAMIC_COLOR = "dynamic_color"
    }
}
