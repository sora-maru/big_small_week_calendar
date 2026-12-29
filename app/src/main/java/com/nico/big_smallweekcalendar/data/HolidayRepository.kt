package com.nico.big_smallweekcalendar.data

import android.content.Context
import androidx.core.content.edit
import com.nico.big_smallweekcalendar.calendar.OfficialHoliday
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.time.LocalDate
import java.util.concurrent.TimeUnit

data class HolidayRefreshResult(
    val updatedYears: Set<Int>,
    val failedYears: Set<Int>,
    val errorMessage: String? = null,
)

class HolidayRepository(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(CACHE_NAME, Context.MODE_PRIVATE)

    fun load(years: Set<Int>): Map<LocalDate, OfficialHoliday> = buildMap {
        years.forEach { year ->
            putAll(BundledHolidayData.forYear(year))
            val json = preferences.getString(cacheKey(year), null) ?: return@forEach
            runCatching { parseCached(json) }.getOrNull()?.let(::putAll)
        }
    }

    fun hasDownloadedData(year: Int): Boolean = preferences.contains(cacheKey(year))

    fun shouldRefresh(year: Int): Boolean {
        if (!hasDownloadedData(year)) return true
        val lastRefresh = preferences.getLong(refreshKey(year), 0L)
        return System.currentTimeMillis() - lastRefresh > TimeUnit.DAYS.toMillis(7)
    }

    fun refresh(years: Set<Int>, apiKey: String): HolidayRefreshResult {
        val updated = mutableSetOf<Int>()
        val failed = mutableSetOf<Int>()
        var lastError: String? = null

        years.sorted().forEach { year ->
            runCatching {
                val holidays = if (apiKey.isBlank()) {
                    parsePublicMirror(download(PUBLIC_ENDPOINT.format(year)))
                } else {
                    parseTianApi(download(buildUrl(year, apiKey.trim())))
                }
                if (holidays.isEmpty()) error("$year 年法定节假日尚未公布")
                preferences.edit {
                    putString(cacheKey(year), encodeCache(holidays))
                    putLong(refreshKey(year), System.currentTimeMillis())
                }
            }.onSuccess {
                updated += year
            }.onFailure { error ->
                failed += year
                lastError = error.message ?: "更新失败"
            }
        }
        return HolidayRefreshResult(updated, failed, lastError)
    }

    fun lastRefresh(year: Int): Long = preferences.getLong(refreshKey(year), 0L)

    private fun parseTianApi(json: String): Map<LocalDate, OfficialHoliday> {
        val root = JSONObject(json)
        if (root.optInt("code") != 200) {
            error(root.optString("msg").ifBlank { "TianAPI 返回异常" })
        }
        val list = root.getJSONObject("result").getJSONArray("list")
        return buildMap {
            for (index in 0 until list.length()) {
                val item = list.getJSONObject(index)
                val name = item.optString("name").ifBlank { "法定节假日" }
                addDates(item.optJSONArray("vacation"), OfficialHoliday(name, isOffDay = true))
                addDates(item.optJSONArray("remark"), OfficialHoliday(name, isOffDay = false))
            }
        }
    }

    /** Public JSON fallback used on first launch; it mirrors official arrangements and needs no key. */
    private fun parsePublicMirror(json: String): Map<LocalDate, OfficialHoliday> {
        val root = JSONObject(json)
        return buildMap {
            root.keys().forEach { dateString ->
                val item = root.getJSONObject(dateString)
                val date = LocalDate.parse(dateString)
                val name = item.optString("name").ifBlank { "法定节假日" }
                val isOffDay = item.optBoolean("isOffDay", false)
                val isOfficialMakeUpDay = !isOffDay &&
                    date.dayOfWeek.value >= 6 &&
                    OFFICIAL_HOLIDAY_NAMES.any(name::contains)
                if (isOffDay || isOfficialMakeUpDay) {
                    put(date, OfficialHoliday(name, isOffDay))
                }
            }
        }
    }

    private fun MutableMap<LocalDate, OfficialHoliday>.addDates(
        dates: JSONArray?,
        holiday: OfficialHoliday,
    ) {
        if (dates == null) return
        for (index in 0 until dates.length()) {
            runCatching { LocalDate.parse(dates.getString(index)) }
                .getOrNull()
                ?.let { put(it, holiday) }
        }
    }

    private fun parseCached(json: String): Map<LocalDate, OfficialHoliday> {
        val days = JSONObject(json).getJSONArray("days")
        return buildMap {
            for (index in 0 until days.length()) {
                val item = days.getJSONObject(index)
                put(
                    LocalDate.parse(item.getString("date")),
                    OfficialHoliday(item.getString("name"), item.getBoolean("isOffDay")),
                )
            }
        }
    }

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

    private fun buildUrl(year: Int, apiKey: String): String {
        val encodedKey = URLEncoder.encode(apiKey, Charsets.UTF_8.name())
        return "$ENDPOINT?key=$encodedKey&type=1&date=$year"
    }

    private fun download(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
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

    companion object {
        const val SOURCE_NAME = "天聚数行 TianAPI"
        const val SOURCE_PAGE = "https://www.tianapi.com/apiview/139"
        const val ACCOUNT_PAGE = "https://www.tianapi.com/"
        private const val ENDPOINT = "https://apis.tianapi.com/jiejiari/index"
        private const val PUBLIC_ENDPOINT = "https://api.jiejiariapi.com/v1/holidays/%d"
        private const val CACHE_NAME = "holiday_cache_v2"
        private val OFFICIAL_HOLIDAY_NAMES = listOf(
            "元旦", "春节", "清明", "劳动", "端午", "中秋", "国庆",
        )
    }
}
