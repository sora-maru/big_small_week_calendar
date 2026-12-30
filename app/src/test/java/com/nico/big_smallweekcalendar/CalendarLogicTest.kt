package com.nico.big_smallweekcalendar

import com.nico.big_smallweekcalendar.calendar.ChineseCalendar
import com.nico.big_smallweekcalendar.calendar.CustomDayStatus
import com.nico.big_smallweekcalendar.calendar.DayOverride
import com.nico.big_smallweekcalendar.calendar.MonthWorkSummary
import com.nico.big_smallweekcalendar.calendar.OfficialHoliday
import com.nico.big_smallweekcalendar.calendar.PAGE_COUNT
import com.nico.big_smallweekcalendar.calendar.WeekPattern
import com.nico.big_smallweekcalendar.calendar.WeekType
import com.nico.big_smallweekcalendar.calendar.calendarWeeks
import com.nico.big_smallweekcalendar.calendar.isRestDay
import com.nico.big_smallweekcalendar.calendar.monthForPage
import com.nico.big_smallweekcalendar.calendar.monthWorkSummary
import com.nico.big_smallweekcalendar.calendar.nextOfficialHolidayCountdown
import com.nico.big_smallweekcalendar.calendar.nextRestDayCountdown
import com.nico.big_smallweekcalendar.calendar.pageForMonth
import com.nico.big_smallweekcalendar.data.BundledHolidayData
import com.nico.big_smallweekcalendar.data.filterHolidaysForYear
import com.nico.big_smallweekcalendar.data.isNewerVersion
import com.nico.big_smallweekcalendar.data.timorHoliday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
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
    fun holidayFilterKeepsOnlyRequestedYearIncludingBothBoundaries() {
        val first = LocalDate.of(2027, 1, 1)
        val last = LocalDate.of(2027, 12, 31)
        val expected = mapOf(
            first to OfficialHoliday("元旦", true),
            last to OfficialHoliday("调休", false),
        )
        val adjacent = mapOf(
            first.minusDays(1) to OfficialHoliday("调休", false),
            last.plusDays(1) to OfficialHoliday("元旦", true),
        )

        assertEquals(expected, filterHolidaysForYear(expected + adjacent, 2027))
        assertTrue(filterHolidaysForYear(adjacent, 2027).isEmpty())
    }

    @Test
    fun timorUsesTargetOnlyForMakeUpWorkdays() {
        assertEquals(OfficialHoliday("春节", false), timorHoliday(false, "春节前补班", "春节"))
        assertEquals(OfficialHoliday("元旦", true), timorHoliday(true, "元旦", "春节"))
        assertEquals(OfficialHoliday("国庆节", false), timorHoliday(false, "国庆节", " "))
        assertEquals(OfficialHoliday("法定节假日", true), timorHoliday(true, "", ""))
    }

    @Test
    fun bundledScheduleDistinguishesHolidayAndMakeUpWorkday() {
        val schedule = BundledHolidayData.forYear(2026)

        assertTrue(schedule.getValue(LocalDate.of(2026, 2, 17)).isOffDay)
        assertFalse(schedule.getValue(LocalDate.of(2026, 2, 28)).isOffDay)
        assertEquals("春节", schedule.getValue(LocalDate.of(2026, 2, 28)).name)
    }

    @Test
    fun bundled2027ScheduleIncludesAllHolidaysAndMakeUpDays() {
        val schedule = BundledHolidayData.forYear(2027)
        assertTrue(2027 in BundledHolidayData.availableYears)
        assertEquals(29, schedule.values.count { it.isOffDay })
        assertEquals(
            setOf("2027-01-31", "2027-02-14", "2027-05-08", "2027-09-26", "2027-10-09"),
            schedule.filterValues { !it.isOffDay }.keys.map { it.toString() }.toSet(),
        )
        val ranges = listOf(
            Triple("元旦", "2027-01-01", 3), Triple("春节", "2027-02-05", 9),
            Triple("清明节", "2027-04-03", 3), Triple("劳动节", "2027-05-01", 5),
            Triple("端午节", "2027-06-09", 1), Triple("中秋节", "2027-09-15", 1),
            Triple("国庆节", "2027-10-01", 7),
        )
        ranges.forEach { (name, start, length) ->
            repeat(length) { offset ->
                assertEquals(OfficialHoliday(name, true), schedule[LocalDate.parse(start).plusDays(offset.toLong())])
            }
        }
    }

    @Test
    fun customStatusWinsOverOfficialScheduleButNotesDoNot() {
        val schedule = BundledHolidayData.forYear(2027)
        val holiday = LocalDate.of(2027, 2, 13)
        val makeUp = holiday.plusDays(1)
        val overrides = mapOf(
            holiday to DayOverride(CustomDayStatus.WORK),
            makeUp to DayOverride(CustomDayStatus.OFF, "调休"),
        )
        assertFalse(isRestDay(holiday, schedule, null, overrides))
        assertTrue(isRestDay(makeUp, schedule, null, overrides))
        assertEquals(makeUp, nextRestDayCountdown(holiday, schedule, null, overrides = overrides)?.targetDate)
        val notes = mapOf(makeUp to DayOverride(note = "会议"))
        assertFalse(isRestDay(makeUp, schedule, null, notes))
        assertFalse(notes.getValue(makeUp).isEmpty)
        assertTrue(DayOverride(note = "  ").isEmpty)
        assertFalse(DayOverride(CustomDayStatus.OFF).isEmpty)
    }

    @Test
    fun monthSummaryCountsOnlyDaysInMonthUsingEffectiveRules() {
        val month = YearMonth.of(2027, 2)
        val pattern = WeekPattern(month.atDay(1), WeekType.SMALL)
        val schedule = BundledHolidayData.forYear(2027)
        val overrides = mapOf(
            month.atDay(14) to DayOverride(CustomDayStatus.OFF),
            month.atDay(20) to DayOverride(CustomDayStatus.OFF),
            month.atDay(21) to DayOverride(note = "出游"),
            month.atEndOfMonth().plusDays(1) to DayOverride(CustomDayStatus.OFF),
        )
        assertEquals(MonthWorkSummary(20, 8), monthWorkSummary(month, emptyMap(), null))
        assertEquals(MonthWorkSummary(15, 13), monthWorkSummary(month, schedule, null))
        assertEquals(MonthWorkSummary(16, 12), monthWorkSummary(month, schedule, pattern))
        assertEquals(MonthWorkSummary(14, 14), monthWorkSummary(month, schedule, pattern, overrides))
    }

    @Test
    fun versionsCompareNumericComponentsRatherThanTagText() {
        assertTrue(isNewerVersion("v1.10.0", "1.9.9"))
        assertTrue(isNewerVersion("V2.0.0", "1.12.3"))
        assertTrue(isNewerVersion("1.2.1", "1.2.0"))
        assertFalse(isNewerVersion("v1.2", "1.2.0"))
        assertFalse(isNewerVersion("1.2.0", "1.2.0"))
        assertFalse(isNewerVersion("v1.2.0-rc1", "1.2.0"))
        assertFalse(isNewerVersion("v1.3.0-rc1", "1.2.0"))
        assertFalse(isNewerVersion("v1.1.9", "1.2.0"))
    }

    @Test
    fun malformedReleaseVersionsReportFormatError() {
        listOf("invalid", "v1..3", "v1.3.0+build", "v1.2147483648").forEach { tag ->
            val error = assertThrows(IllegalArgumentException::class.java) { isNewerVersion(tag, "1.2.0") }
            assertEquals("版本信息格式异常", error.message)
        }
    }

    @Test
    fun bigWeekSaturdayIsRestAndSmallWeekSaturdayIsWork() {
        val saturday = LocalDate.of(2026, 8, 8)
        val bigWeek = WeekPattern(LocalDate.of(2026, 8, 3), WeekType.BIG)
        val smallWeek = bigWeek.copy(anchorType = WeekType.SMALL)

        assertTrue(isRestDay(saturday, emptyMap(), bigWeek))
        assertEquals(saturday, nextRestDayCountdown(saturday, emptyMap(), bigWeek)?.targetDate)
        assertFalse(isRestDay(saturday, emptyMap(), smallWeek))
        assertEquals(saturday.plusDays(1), nextRestDayCountdown(saturday, emptyMap(), smallWeek)?.targetDate)
    }

    @Test
    fun makeUpWorkDayOverridesWeekendRest() {
        val saturday = LocalDate.of(2026, 8, 8)
        val schedule = mapOf(saturday to OfficialHoliday("调休", isOffDay = false))

        assertFalse(isRestDay(saturday, schedule, null))
        assertEquals(saturday.plusDays(1), nextRestDayCountdown(saturday, schedule, null)?.targetDate)
    }

    @Test
    fun holidayTodayHasZeroCountdown() {
        val date = LocalDate.of(2026, 2, 17)
        val countdown = nextOfficialHolidayCountdown(date, mapOf(date to OfficialHoliday("春节", true)))

        assertEquals(0, countdown?.daysUntil)
        assertEquals(date, countdown?.targetDate)
        assertEquals("春节", countdown?.name)
    }

    @Test
    fun officialHolidayCountdownSkipsFirstDayOverriddenToWork() {
        val from = LocalDate.of(2027, 2, 5)
        val holidays = BundledHolidayData.forYear(2027)
        val overrides = mapOf(from to DayOverride(CustomDayStatus.WORK))

        val countdown = nextOfficialHolidayCountdown(from, holidays, overrides)

        assertEquals(from.plusDays(1), countdown?.targetDate)
        assertEquals(1, countdown?.daysUntil)
        assertEquals("春节", countdown?.name)
    }

    @Test
    fun officialHolidayCountdownSkipsEntireHolidayOverriddenToWork() {
        val from = LocalDate.of(2027, 2, 5)
        val holidays = BundledHolidayData.forYear(2027)
        val overrides = holidays.filterValues { it.name == "春节" && it.isOffDay }
            .mapValues { DayOverride(CustomDayStatus.WORK) }

        val countdown = nextOfficialHolidayCountdown(from, holidays, overrides)

        assertEquals(LocalDate.of(2027, 4, 3), countdown?.targetDate)
        assertEquals("清明节", countdown?.name)
    }

    @Test
    fun nearestUpcomingHolidayUsesDaysAndTruncatedName() {
        val from = LocalDate.of(2026, 2, 15)
        val holidays = mapOf(
            LocalDate.of(2026, 2, 14) to OfficialHoliday("过去的假期", true),
            LocalDate.of(2026, 2, 16) to OfficialHoliday("补班", false),
            LocalDate.of(2026, 2, 17) to OfficialHoliday("春节,除夕", true),
            LocalDate.of(2026, 10, 1) to OfficialHoliday("国庆节", true),
        )

        val countdown = nextOfficialHolidayCountdown(from, holidays)

        assertEquals(2, countdown?.daysUntil)
        assertEquals("春节", countdown?.name)
        assertEquals(LocalDate.of(2026, 2, 17), countdown?.targetDate)
    }

    @Test
    fun pagerMonthsHaveFixedAbsolutePositions() {
        assertEquals(10_000, pageForMonth(YearMonth.of(2000, 1)))
        assertEquals(YearMonth.of(2026, 12), monthForPage(10_323))
        assertEquals(YearMonth.of(2027, 1), monthForPage(10_324))
        for (page in 0 until PAGE_COUNT) {
            assertEquals(page, pageForMonth(monthForPage(page)))
        }
    }

    @Test
    fun noWeekPatternUsesStandardWeekend() {
        val saturday = LocalDate.of(2026, 8, 8)
        assertTrue(isRestDay(saturday, emptyMap(), null))
        assertTrue(isRestDay(saturday.plusDays(1), emptyMap(), null))
        assertFalse(isRestDay(saturday.plusDays(2), emptyMap(), null))
    }

    @Test
    fun officialDayOffOverridesSmallWeekSaturday() {
        val saturday = LocalDate.of(2026, 8, 8)
        val pattern = WeekPattern(LocalDate.of(2026, 8, 3), WeekType.SMALL)
        val holidays = mapOf(saturday to OfficialHoliday("放假", true))

        assertTrue(isRestDay(saturday, holidays, pattern))
        assertEquals(0, nextRestDayCountdown(saturday, holidays, pattern)?.daysUntil)
    }

    @Test
    fun sundayMakeUpWorkSkipsToNextSaturday() {
        val sunday = LocalDate.of(2026, 8, 9)
        val holidays = mapOf(sunday to OfficialHoliday("补班", false))
        val countdown = nextRestDayCountdown(sunday, holidays, null)

        assertFalse(isRestDay(sunday, holidays, null))
        assertEquals(6, countdown?.daysUntil)
        assertEquals(LocalDate.of(2026, 8, 15), countdown?.targetDate)
    }

    @Test
    fun newYearsDayIsOneDayAfterDecember31() {
        val from = LocalDate.of(2026, 12, 31)
        val newYear = LocalDate.of(2027, 1, 1)
        val holidays = mapOf(newYear to OfficialHoliday("元旦", true))
        val countdown = nextOfficialHolidayCountdown(from, holidays)

        assertEquals(1, countdown?.daysUntil)
        assertEquals("元旦", countdown?.name)
        assertEquals(newYear, countdown?.targetDate)
        assertEquals(1, nextRestDayCountdown(from, holidays, null)?.daysUntil)
    }

    @Test
    fun noUpcomingOfficialDayOffReturnsNull() {
        val from = LocalDate.of(2026, 1, 2)
        val past = mapOf(from.minusDays(1) to OfficialHoliday("元旦", true))
        val workOnly = mapOf(from.plusDays(1) to OfficialHoliday("补班", false))

        assertNull(nextOfficialHolidayCountdown(from, emptyMap()))
        assertNull(nextOfficialHolidayCountdown(from, past))
        assertNull(nextOfficialHolidayCountdown(from, workOnly))
    }

    @Test
    fun restDaySearchIncludesBothEndpoints() {
        val monday = LocalDate.of(2026, 8, 3)
        val saturday = monday.plusDays(5)

        assertEquals(0, nextRestDayCountdown(saturday, emptyMap(), null, maxSearchDays = 0)?.daysUntil)
        assertNull(nextRestDayCountdown(monday, emptyMap(), null, maxSearchDays = 0))
        assertEquals(saturday, nextRestDayCountdown(monday, emptyMap(), null, maxSearchDays = 5)?.targetDate)
        assertNull(nextRestDayCountdown(monday, emptyMap(), null, maxSearchDays = 4))
    }
}
