package com.nico.big_smallweekcalendar.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class RestCountdown(val daysUntil: Int, val targetDate: LocalDate)
data class HolidayCountdown(val daysUntil: Int, val name: String, val targetDate: LocalDate)

fun isRestDay(
    date: LocalDate,
    holidays: Map<LocalDate, OfficialHoliday>,
    weekPattern: WeekPattern?,
): Boolean {
    holidays[date]?.let { return it.isOffDay }
    return when (date.dayOfWeek) {
        DayOfWeek.SUNDAY -> true
        DayOfWeek.SATURDAY -> weekPattern == null || weekPattern.typeFor(date) == WeekType.BIG
        else -> false
    }
}

fun nextRestDayCountdown(
    from: LocalDate,
    holidays: Map<LocalDate, OfficialHoliday>,
    weekPattern: WeekPattern?,
    maxSearchDays: Int = 31,
): RestCountdown? {
    if (maxSearchDays < 0) return null
    for (offset in 0..maxSearchDays) {
        val target = from.plusDays(offset.toLong())
        if (isRestDay(target, holidays, weekPattern)) return RestCountdown(offset, target)
    }
    return null
}

fun nextOfficialHolidayCountdown(
    from: LocalDate,
    holidays: Map<LocalDate, OfficialHoliday>,
): HolidayCountdown? = holidays.entries.asSequence()
    .filter { (date, holiday) -> date >= from && holiday.isOffDay }
    .minByOrNull { it.key }
    ?.let { (date, holiday) ->
        HolidayCountdown(ChronoUnit.DAYS.between(from, date).toInt(), holiday.name.substringBefore(","), date)
    }
