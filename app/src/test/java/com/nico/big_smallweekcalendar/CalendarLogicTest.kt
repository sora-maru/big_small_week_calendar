package com.nico.big_smallweekcalendar

import com.nico.big_smallweekcalendar.calendar.ChineseCalendar
import com.nico.big_smallweekcalendar.calendar.WeekPattern
import com.nico.big_smallweekcalendar.calendar.WeekType
import com.nico.big_smallweekcalendar.calendar.calendarWeeks
import com.nico.big_smallweekcalendar.data.BundledHolidayData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class CalendarLogicTest {
    @Test
    fun weekPatternAlternatesInBothDirections() {
        val pattern = WeekPattern(LocalDate.of(2026, 8, 3), WeekType.BIG)

        assertEquals(WeekType.BIG, pattern.typeFor(LocalDate.of(2026, 8, 8)))
        assertEquals(WeekType.SMALL, pattern.typeFor(LocalDate.of(2026, 8, 10)))
        assertEquals(WeekType.BIG, pattern.typeFor(LocalDate.of(2026, 8, 17)))
        assertEquals(WeekType.SMALL, pattern.typeFor(LocalDate.of(2026, 7, 27)))
    }

    @Test
    fun monthGridAlwaysContainsSixMondayBasedWeeks() {
        val weeks = calendarWeeks(YearMonth.of(2026, 8))

        assertEquals(6, weeks.size)
        assertTrue(weeks.all { it.days.size == 7 })
        assertTrue(weeks.all { it.monday.dayOfWeek == DayOfWeek.MONDAY })
        assertEquals(LocalDate.of(2026, 7, 27), weeks.first().days.first())
        assertEquals(LocalDate.of(2026, 9, 6), weeks.last().days.last())
    }

    @Test
    fun lunarNewYearDatesAreConvertedCorrectly() {
        val lunar2025 = ChineseCalendar.fromSolar(LocalDate.of(2025, 1, 29))
        val lunar2026 = ChineseCalendar.fromSolar(LocalDate.of(2026, 2, 17))

        assertEquals(1, lunar2025?.month)
        assertEquals(1, lunar2025?.day)
        assertEquals(1, lunar2026?.month)
        assertEquals(1, lunar2026?.day)
        assertTrue("春节" in ChineseCalendar.labels(LocalDate.of(2026, 2, 17)))
    }

    @Test
    fun midAutumnFestivalIsShownFromLunarDate() {
        val date = LocalDate.of(2026, 9, 25)
        val lunar = ChineseCalendar.fromSolar(date)

        assertEquals(8, lunar?.month)
        assertEquals(15, lunar?.day)
        assertTrue("中秋节" in ChineseCalendar.labels(date, lunar))
    }

    @Test
    fun bundledScheduleDistinguishesHolidayAndMakeUpWorkday() {
        val schedule = BundledHolidayData.forYear(2026)

        assertTrue(schedule.getValue(LocalDate.of(2026, 2, 17)).isOffDay)
        assertFalse(schedule.getValue(LocalDate.of(2026, 2, 28)).isOffDay)
        assertEquals("春节", schedule.getValue(LocalDate.of(2026, 2, 28)).name)
    }
}
