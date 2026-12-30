package com.nico.big_smallweekcalendar.data

import android.content.Context
import androidx.core.content.edit
import com.nico.big_smallweekcalendar.calendar.OfficialHoliday
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.util.Locale
import java.util.concurrent.TimeUnit

data class HolidayRefreshResult(
    val updatedYears: Set<Int>,
    val failedYears: Set<Int>,
    val sourceName: String? = null,
    val errorMessage: String? = null,
)

private class HolidaySource(
    val name: String,
    val endpoint: String,
    val parse: (String) -> Map<LocalDate, OfficialHoliday>,
)

private val holidaySources = listOf(
    HolidaySource("Timor 节假日", "https://timor.tech/api/holiday/year/%d", ::parseTimor),
    HolidaySource("节假日公开接口", "https://api.jiejiariapi.com/v1/holidays/%d", ::parsePublicMirror),
    HolidaySource(
        "holiday-cn 静态镜像",
        "https://fastly.jsdelivr.net/gh/NateScarlet/holiday-cn@master/%d.json",
        ::parseHolidayCn,
    ),
)

internal fun filterHolidaysForYear(
    holidays: Map<LocalDate, OfficialHoliday>,
    year: Int,
): Map<LocalDate, OfficialHoliday> = holidays.filterKeys { it.year == year }

private fun JSONObject.optStringOrEmpty(key: String): String = (opt(key) as? String)?.trim().orEmpty()

internal fun timorHoliday(isOffDay: Boolean, name: String, target: String): OfficialHoliday {
    val label = if (!isOffDay && target.isNotBlank()) target else name.ifBlank { "法定节假日" }
    return OfficialHoliday(label, isOffDay)
}

internal fun parseTimor(json: String): Map<LocalDate, OfficialHoliday> {
    val root = JSONObject(json)
    check(root.optInt("code", -1) == 0) { "Timor 节假日返回异常" }
    val days = root.optJSONObject("holiday") ?: return emptyMap()
    return buildMap {
        days.keys().forEach { key ->
            val item = days.getJSONObject(key)
            val date = LocalDate.parse(item.getString("date"))
            val isOffDay = item.getBoolean("holiday")
            val name = item.optStringOrEmpty("name")
            val target = item.optStringOrEmpty("target")
            put(date, timorHoliday(isOffDay, name, target))
        }
    }
}

private val OFFICIAL_HOLIDAY_NAMES = listOf("元旦", "春节", "清明", "劳动", "端午", "中秋", "国庆")

internal fun parsePublicMirror(json: String): Map<LocalDate, OfficialHoliday> {
    val root = JSONObject(json)
    return buildMap {
        root.keys().forEach { dateString ->
            val item = root.getJSONObject(dateString)
            val date = LocalDate.parse(dateString)
            val name = item.optStringOrEmpty("name").ifBlank { "法定节假日" }
            require(item.opt("isOffDay") is Boolean)
            val isOffDay = item.getBoolean("isOffDay")
            val isOfficialMakeUpDay = !isOffDay &&
                date.dayOfWeek.value >= 6 &&
                OFFICIAL_HOLIDAY_NAMES.any(name::contains)
            if (isOffDay || isOfficialMakeUpDay) {
                put(date, OfficialHoliday(name, isOffDay))
            }
        }
    }
}

internal fun parseHolidayCn(json: String): Map<LocalDate, OfficialHoliday> {
    val days = JSONObject(json).optJSONArray("days") ?: return emptyMap()
    return buildMap {
        for (index in 0 until days.length()) {
            val item = days.getJSONObject(index)
            val date = LocalDate.parse(item.getString("date"))
            val name = item.optStringOrEmpty("name").ifBlank { "法定节假日" }
            put(date, OfficialHoliday(name, item.getBoolean("isOffDay")))
        }
    }
}

class HolidayRepository(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(CACHE_NAME, Context.MODE_PRIVATE)

    fun load(years: Set<Int>): Map<LocalDate, OfficialHoliday> = buildMap {
        years.forEach { year ->
            putAll(BundledHolidayData.forYear(year))
            val json = preferences.getString(cacheKey(year), null) ?: return@forEach
            val cached = runCatching { parseHolidayCn(json) }.getOrNull() ?: return@forEach
            putAll(filterHolidaysForYear(cached, year))
        }
    }

    fun hasDownloadedData(year: Int): Boolean = preferences.contains(cacheKey(year))

    fun shouldRefresh(year: Int): Boolean {
        if (!hasDownloadedData(year)) return true
        val lastRefresh = preferences.getLong(refreshKey(year), 0L)
        return System.currentTimeMillis() - lastRefresh > TimeUnit.DAYS.toMillis(7)
    }

    fun refresh(years: Set<Int>): HolidayRefreshResult {
        val updated = mutableSetOf<Int>()
        val failed = mutableSetOf<Int>()
        var sourceName: String? = null
        var lastError: String? = null

        for (year in years.sorted()) {
            var yearError: String? = null
            for (source in holidaySources) {
                val holidays = try {
                    val json = download(source.endpoint.format(Locale.ROOT, year))
                    filterHolidaysForYear(source.parse(json), year)
                } catch (error: Exception) {
                    yearError = when (error) {
                        is IOException -> "网络连接失败，请稍后重试"
                        is IllegalStateException -> error.message ?: "更新失败"
                        else -> "${source.name} 数据格式异常"
                    }
                    continue
                }
                if (holidays.isEmpty()) {
                    yearError = "$year 年法定节假日尚未公布"
                    continue
                }
                preferences.edit {
                    putString(cacheKey(year), encodeCache(holidays))
                    putLong(refreshKey(year), System.currentTimeMillis())
                }
                updated += year
                sourceName = source.name
                break
            }
            if (year !in updated) {
                failed += year
                lastError = yearError
            }
        }
        return HolidayRefreshResult(updated, failed, sourceName, lastError)
    }

    fun lastRefresh(year: Int): Long = preferences.getLong(refreshKey(year), 0L)

    private fun encodeCache(holidays: Map<LocalDate, OfficialHoliday>): String {
        val days = JSONArray()
        holidays.toSortedMap().forEach { (date, holiday) ->
            days.put(
                JSONObject()
                    .put("date", date.toString())
                    .put("name", holiday.name)
                    .put("isOffDay", holiday.isOffDay),
            )
        }
        return JSONObject().put("days", days).toString()
    }

    private fun download(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 6_000
            connection.readTimeout = 6_000
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "BigSmallWeekCalendar/1.0 (Android)")
            if (connection.responseCode !in 200..299) error("网络请求失败：HTTP ${connection.responseCode}")
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun cacheKey(year: Int) = "tianapi_holiday_json_$year"
    private fun refreshKey(year: Int) = "tianapi_holiday_refresh_$year"

    private companion object {
        const val CACHE_NAME = "holiday_cache_v2"
    }
}
