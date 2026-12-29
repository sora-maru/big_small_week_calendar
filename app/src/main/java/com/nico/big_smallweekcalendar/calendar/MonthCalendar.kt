package com.nico.big_smallweekcalendar.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

private val PAGER_ANCHOR_MONTH = YearMonth.of(2000, 1)
private const val FIRST_PAGE = 10_000
internal const val PAGE_COUNT = 20_001

internal fun pageForMonth(month: YearMonth): Int =
    FIRST_PAGE + ChronoUnit.MONTHS.between(PAGER_ANCHOR_MONTH, month).toInt()

internal fun monthForPage(page: Int): YearMonth =
    PAGER_ANCHOR_MONTH.plusMonths((page - FIRST_PAGE).toLong())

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
