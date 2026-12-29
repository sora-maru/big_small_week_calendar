package com.nico.big_smallweekcalendar.calendar

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.concurrent.ConcurrentHashMap

data class LunarDate(
    val year: Int,
    val month: Int,
    val day: Int,
    val isLeapMonth: Boolean,
) {
    val yearName: String
        get() {
            val stems = arrayOf("庚", "辛", "壬", "癸", "甲", "乙", "丙", "丁", "戊", "己")
            val branches = arrayOf("申", "酉", "戌", "亥", "子", "丑", "寅", "卯", "辰", "巳", "午", "未")
            val zodiac = arrayOf("猴", "鸡", "狗", "猪", "鼠", "牛", "虎", "兔", "龙", "蛇", "马", "羊")
            return "${stems[year % 10]}${branches[year % 12]}${zodiac[year % 12]}年"
        }

    val monthName: String
        get() {
            val names = arrayOf("正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "冬", "腊")
            return "${if (isLeapMonth) "闰" else ""}${names[month - 1]}月"
        }

    val dayName: String
        get() = when (day) {
            10 -> "初十"
            20 -> "二十"
            30 -> "三十"
            else -> {
                val prefixes = arrayOf("初", "十", "廿", "三")
                val numbers = arrayOf("一", "二", "三", "四", "五", "六", "七", "八", "九")
                prefixes[(day - 1) / 10] + numbers[(day - 1) % 10]
            }
        }

    val shortName: String get() = if (day == 1) monthName else dayName
}

object ChineseCalendar {
    private val baseDate = LocalDate.of(1900, 1, 31)
    private val shanghaiZone = ZoneId.of("Asia/Shanghai")
    private val solarTermBaseMillis = Instant.parse("1900-01-06T02:05:00Z").toEpochMilli()
    private val lunarDateCache = ConcurrentHashMap<LocalDate, LunarDate>()
    private val solarTermsByYear = ConcurrentHashMap<Int, Map<LocalDate, String>>()

    // Encoded lunar year data from 1900 through 2049.
    private val lunarYearInfo = intArrayOf(
        0x04bd8, 0x04ae0, 0x0a570, 0x054d5, 0x0d260, 0x0d950, 0x16554, 0x056a0, 0x09ad0, 0x055d2,
        0x04ae0, 0x0a5b6, 0x0a4d0, 0x0d250, 0x1d255, 0x0b540, 0x0d6a0, 0x0ada2, 0x095b0, 0x14977,
        0x04970, 0x0a4b0, 0x0b4b5, 0x06a50, 0x06d40, 0x1ab54, 0x02b60, 0x09570, 0x052f2, 0x04970,
        0x06566, 0x0d4a0, 0x0ea50, 0x06e95, 0x05ad0, 0x02b60, 0x186e3, 0x092e0, 0x1c8d7, 0x0c950,
        0x0d4a0, 0x1d8a6, 0x0b550, 0x056a0, 0x1a5b4, 0x025d0, 0x092d0, 0x0d2b2, 0x0a950, 0x0b557,
        0x06ca0, 0x0b550, 0x15355, 0x04da0, 0x0a5b0, 0x14573, 0x052b0, 0x0a9a8, 0x0e950, 0x06aa0,
        0x0aea6, 0x0ab50, 0x04b60, 0x0aae4, 0x0a570, 0x05260, 0x0f263, 0x0d950, 0x05b57, 0x056a0,
        0x096d0, 0x04dd5, 0x04ad0, 0x0a4d0, 0x0d4d4, 0x0d250, 0x0d558, 0x0b540, 0x0b5a0, 0x195a6,
        0x095b0, 0x049b0, 0x0a974, 0x0a4b0, 0x0b27a, 0x06a50, 0x06d40, 0x0af46, 0x0ab60, 0x09570,
        0x04af5, 0x04970, 0x064b0, 0x074a3, 0x0ea50, 0x06b58, 0x055c0, 0x0ab60, 0x096d5, 0x092e0,
        0x0c960, 0x0d954, 0x0d4a0, 0x0da50, 0x07552, 0x056a0, 0x0abb7, 0x025d0, 0x092d0, 0x0cab5,
        0x0a950, 0x0b4a0, 0x0baa4, 0x0ad50, 0x055d9, 0x04ba0, 0x0a5b0, 0x15176, 0x052b0, 0x0a930,
        0x07954, 0x06aa0, 0x0ad50, 0x05b52, 0x04b60, 0x0a6e6, 0x0a4e0, 0x0d260, 0x0ea65, 0x0d530,
        0x05aa0, 0x076a3, 0x096d0, 0x04afb, 0x04ad0, 0x0a4d0, 0x1d0b6, 0x0d250, 0x0d520, 0x0dd45,
        0x0b5a0, 0x056d0, 0x055b2, 0x049b0, 0x0a577, 0x0a4b0, 0x0aa50, 0x1b255, 0x06d20, 0x0ada0,
    )

    private val lunarYearStartOffsets = IntArray(lunarYearInfo.size + 1).also { offsets ->
        lunarYearInfo.indices.forEach { index ->
            offsets[index + 1] = offsets[index] + yearDays(1900 + index)
        }
    }

    private val solarFestivals = mapOf(
        "01-01" to "元旦", "02-14" to "情人节", "03-08" to "妇女节", "03-12" to "植树节",
        "05-01" to "劳动节", "05-04" to "青年节", "06-01" to "儿童节", "07-01" to "建党节",
        "08-01" to "建军节", "09-10" to "教师节", "10-01" to "国庆节", "12-25" to "圣诞节",
    )

    private val lunarFestivals = mapOf(
        "1-1" to "春节", "1-15" to "元宵节", "2-2" to "龙抬头", "5-5" to "端午节",
        "7-7" to "七夕", "7-15" to "中元节", "8-15" to "中秋节", "9-9" to "重阳节",
        "12-8" to "腊八节", "12-23" to "小年",
    )

    private val solarTermNames = arrayOf(
        "小寒", "大寒", "立春", "雨水", "惊蛰", "春分", "清明", "谷雨", "立夏", "小满", "芒种", "夏至",
        "小暑", "大暑", "立秋", "处暑", "白露", "秋分", "寒露", "霜降", "立冬", "小雪", "大雪", "冬至",
    )

    private val solarTermMinutes = intArrayOf(
        0, 21208, 42467, 63836, 85337, 107014, 128867, 150921, 173149, 195551, 218072, 240693,
        263343, 285989, 308563, 331033, 353350, 375494, 397447, 419210, 440795, 462224, 483532, 504758,
    )

    fun fromSolar(date: LocalDate): LunarDate? = lunarDateCache[date] ?: calculateLunarDate(date)?.also {
        lunarDateCache.putIfAbsent(date, it)
    }

    private fun calculateLunarDate(date: LocalDate): LunarDate? {
        if (date.isBefore(baseDate)) return null
        val totalOffset = ChronoUnit.DAYS.between(baseDate, date).toInt()
        if (totalOffset !in 0 until lunarYearStartOffsets.last()) return null
        val searchResult = lunarYearStartOffsets.binarySearch(totalOffset)
        val yearIndex = if (searchResult >= 0) searchResult else -searchResult - 2
        val year = 1900 + yearIndex
        var offset = totalOffset - lunarYearStartOffsets[yearIndex]

        val leapMonth = leapMonth(year)
        for (month in 1..12) {
            val regularDays = monthDays(year, month)
            if (offset < regularDays) return LunarDate(year, month, offset + 1, false)
            offset -= regularDays

            if (leapMonth == month) {
                val leapDays = leapDays(year)
                if (offset < leapDays) return LunarDate(year, month, offset + 1, true)
                offset -= leapDays
            }
        }
        return null
    }

    fun labels(date: LocalDate, lunarDate: LunarDate? = fromSolar(date)): List<String> = buildList {
        solarFestivals["%02d-%02d".format(date.monthValue, date.dayOfMonth)]?.let(::add)
        solarTerm(date)?.let(::add)
        if (lunarDate != null && !lunarDate.isLeapMonth) {
            lunarFestivals["${lunarDate.month}-${lunarDate.day}"]?.let(::add)
            val tomorrow = fromSolar(date.plusDays(1))
            if (tomorrow?.month == 1 && tomorrow.day == 1 && !tomorrow.isLeapMonth) add("除夕")
        }
    }.distinct()

    fun solarTerm(date: LocalDate): String? {
        if (date.year !in 1900..2049) return null
        return solarTermsByYear.getOrPut(date.year) {
            buildMap {
                solarTermNames.indices.forEach { index ->
                    val millis = solarTermBaseMillis +
                        (31556925974.7 * (date.year - 1900)).toLong() +
                        solarTermMinutes[index] * 60_000L
                    val termDate = Instant.ofEpochMilli(millis).atZone(shanghaiZone).toLocalDate()
                    put(termDate, solarTermNames[index])
                }
            }
        }[date]
    }

    private fun yearDays(year: Int): Int {
        var total = 348
        var bit = 0x8000
        while (bit > 0x8) {
            if (lunarYearInfo[year - 1900] and bit != 0) total++
            bit = bit shr 1
        }
        return total + leapDays(year)
    }

    private fun leapMonth(year: Int): Int = lunarYearInfo[year - 1900] and 0xf

    private fun leapDays(year: Int): Int = when {
        leapMonth(year) == 0 -> 0
        lunarYearInfo[year - 1900] and 0x10000 != 0 -> 30
        else -> 29
    }

    private fun monthDays(year: Int, month: Int): Int =
        if (lunarYearInfo[year - 1900] and (0x10000 shr month) != 0) 30 else 29
}
