package com.nico.big_smallweekcalendar.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

data class RestCountdown(val daysUntil: Int, val targetDate: LocalDate)
data class HolidayCountdown(val daysUntil: Int, val name: String, val targetDate: LocalDate)
data class MonthWorkSummary(val workDays: Int, val restDays: Int)

fun isRestDay(
    date: LocalDate,
    holidays: Map<LocalDate, OfficialHoliday>,
    weekPattern: WeekPattern?,
    overrides: Map<LocalDate, DayOverride> = emptyMap(),
): Boolean {
    overrides[date]?.status?.let { return it == CustomDayStatus.OFF }
    holidays[date]?.let { return it.isOffDay }
    return when (date.dayOfWeek) {
        DayOfWeek.SUNDAY -> true
        DayOfWeek.SATURDAY -> weekPattern == null || weekPattern.typeFor(date) == WeekType.BIG
        else -> false
    }
}

fun monthWorkSummary(
    month: YearMonth,
    holidays: Map<LocalDate, OfficialHoliday>,
    weekPattern: WeekPattern?,
    overrides: Map<LocalDate, DayOverride> = emptyMap(),
): MonthWorkSummary {
    val days = month.lengthOfMonth()
    val restDays = (1..days).count { isRestDay(month.atDay(it), holidays, weekPattern, overrides) }
    return MonthWorkSummary(days - restDays, restDays)
}

fun nextRestDayCountdown(
    from: LocalDate,
    holidays: Map<LocalDate, OfficialHoliday>,
    weekPattern: WeekPattern?,
    maxSearchDays: Int = 31,
    overrides: Map<LocalDate, DayOverride> = emptyMap(),
): RestCountdown? {
    if (maxSearchDays < 0) return null
    for (offset in 0..maxSearchDays) {
        val target = from.plusDays(offset.toLong())
        if (isRestDay(target, holidays, weekPattern, overrides)) return RestCountdown(offset, target)
    }
    return null
}

fun nextOfficialHolidayCountdown(
    from: LocalDate,
    holidays: Map<LocalDate, OfficialHoliday>,
    overrides: Map<LocalDate, DayOverride> = emptyMap(),
): HolidayCountdown? = holidays.entries.asSequence()
    .filter { (date, holiday) -> date >= from && holiday.isOffDay && overrides[date]?.status != CustomDayStatus.WORK }
    .minByOrNull { it.key }
    ?.let { (date, holiday) ->
        HolidayCountdown(ChronoUnit.DAYS.between(from, date).toInt(), holiday.name.substringBefore(","), date)
    }
