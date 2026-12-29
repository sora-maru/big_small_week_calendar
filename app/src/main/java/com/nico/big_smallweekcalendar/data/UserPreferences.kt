package com.nico.big_smallweekcalendar.data

import android.content.Context
import androidx.core.content.edit
import com.nico.big_smallweekcalendar.calendar.CustomDayStatus
import com.nico.big_smallweekcalendar.calendar.DayOverride
import com.nico.big_smallweekcalendar.calendar.WeekPattern
import com.nico.big_smallweekcalendar.calendar.WeekType
import com.nico.big_smallweekcalendar.ui.theme.ThemeMode
import org.json.JSONObject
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

    private fun dayOverridesJson(): JSONObject = runCatching {
        JSONObject(preferences.getString(KEY_DAY_OVERRIDES, null) ?: "{}")
    }.getOrElse { JSONObject() }

    fun loadDayOverrides(): Map<LocalDate, DayOverride> = buildMap {
        val json = dayOverridesJson()
        json.keys().forEach { key ->
            val date = runCatching { LocalDate.parse(key) }.getOrNull() ?: return@forEach
            val item = json.optJSONObject(key) ?: return@forEach
            val status = CustomDayStatus.entries.find { it.name == item.optString("status") }
            val value = DayOverride(status, item.opt("note") as? String ?: "")
            if (!value.isEmpty) put(date, value)
        }
    }

    fun saveDayOverride(date: LocalDate, override: DayOverride) {
        val json = dayOverridesJson()
        if (override.isEmpty) {
            json.remove(date.toString())
        } else {
            val item = JSONObject().put("status", override.status?.name).put("note", override.note)
            json.put(date.toString(), item)
        }
        preferences.edit { putString(KEY_DAY_OVERRIDES, json.toString()) }
    }

    fun clearDayOverride(date: LocalDate) = saveDayOverride(date, DayOverride())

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
        const val KEY_DAY_OVERRIDES = "day_overrides_json"
    }
}
