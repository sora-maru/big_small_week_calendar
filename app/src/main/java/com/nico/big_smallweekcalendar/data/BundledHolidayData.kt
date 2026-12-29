package com.nico.big_smallweekcalendar.data

import com.nico.big_smallweekcalendar.calendar.OfficialHoliday
import java.time.LocalDate

/** Official holiday arrangements shipped for reliable offline use. */
object BundledHolidayData {
    val availableYears: Set<Int> = setOf(2025, 2026, 2027)

    fun forYear(year: Int): Map<LocalDate, OfficialHoliday> = buildMap {
        when (year) {
            2025 -> {
                addHoliday("元旦", "2025-01-01", "2025-01-01")
                addWorkday("春节", "2025-01-26")
                addHoliday("春节", "2025-01-28", "2025-02-04")
                addWorkday("春节", "2025-02-08")
                addHoliday("清明节", "2025-04-04", "2025-04-06")
                addWorkday("劳动节", "2025-04-27")
                addHoliday("劳动节", "2025-05-01", "2025-05-05")
                addHoliday("端午节", "2025-05-31", "2025-06-02")
                addWorkday("国庆/中秋", "2025-09-28")
                addHoliday("国庆/中秋", "2025-10-01", "2025-10-08")
                addWorkday("国庆/中秋", "2025-10-11")
            }

            2026 -> {
                addHoliday("元旦", "2026-01-01", "2026-01-03")
                addWorkday("元旦", "2026-01-04")
                addWorkday("春节", "2026-02-14")
                addHoliday("春节", "2026-02-15", "2026-02-23")
                addWorkday("春节", "2026-02-28")
                addHoliday("清明节", "2026-04-04", "2026-04-06")
                addHoliday("劳动节", "2026-05-01", "2026-05-05")
                addWorkday("劳动节", "2026-05-09")
                addHoliday("端午节", "2026-06-19", "2026-06-21")
                addWorkday("国庆节", "2026-09-20")
                addHoliday("中秋节", "2026-09-25", "2026-09-27")
                addHoliday("国庆节", "2026-10-01", "2026-10-07")
                addWorkday("国庆节", "2026-10-10")
            }

            2027 -> {
                addHoliday("元旦", "2027-01-01", "2027-01-03")
                addWorkday("春节", "2027-01-31")
                addHoliday("春节", "2027-02-05", "2027-02-13")
                addWorkday("春节", "2027-02-14")
                addHoliday("清明节", "2027-04-03", "2027-04-05")
                addHoliday("劳动节", "2027-05-01", "2027-05-05")
                addWorkday("劳动节", "2027-05-08")
                addHoliday("端午节", "2027-06-09", "2027-06-09")
                addHoliday("中秋节", "2027-09-15", "2027-09-15")
                addWorkday("国庆节", "2027-09-26")
                addHoliday("国庆节", "2027-10-01", "2027-10-07")
                addWorkday("国庆节", "2027-10-09")
            }
        }
    }

    private fun MutableMap<LocalDate, OfficialHoliday>.addHoliday(
        name: String,
        start: String,
        end: String,
    ) {
        var date = LocalDate.parse(start)
        val last = LocalDate.parse(end)
        while (!date.isAfter(last)) {
            put(date, OfficialHoliday(name, isOffDay = true))
            date = date.plusDays(1)
        }
    }

    private fun MutableMap<LocalDate, OfficialHoliday>.addWorkday(name: String, date: String) {
        put(LocalDate.parse(date), OfficialHoliday(name, isOffDay = false))
    }
}
