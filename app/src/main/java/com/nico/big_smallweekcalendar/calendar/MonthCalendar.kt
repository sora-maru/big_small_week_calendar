package com.nico.big_smallweekcalendar.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

data class CalendarWeek(
    val monday: LocalDate,
    val days: List<LocalDate>,
)

fun calendarWeeks(month: YearMonth): List<CalendarWeek> {
    val firstMonday = month.atDay(1)
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return (0 until 6).map { weekIndex ->
        val monday = firstMonday.plusWeeks(weekIndex.toLong())
        CalendarWeek(
            monday = monday,
            days = (0 until 7).map { monday.plusDays(it.toLong()) },
        )
    }
}
