package com.nico.big_smallweekcalendar.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

enum class WeekType(val displayName: String) {
    BIG("大周"),
    SMALL("小周");

    fun opposite(): WeekType = if (this == BIG) SMALL else BIG
}

data class WeekPattern(
    val anchorMonday: LocalDate,
    val anchorType: WeekType,
) {
    fun typeFor(date: LocalDate): WeekType {
        val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val distance = ChronoUnit.WEEKS.between(anchorMonday, monday).toInt()
        return if (Math.floorMod(distance, 2) == 0) anchorType else anchorType.opposite()
    }
}

data class OfficialHoliday(
    val name: String,
    val isOffDay: Boolean,
)

enum class CustomDayStatus { OFF, WORK }

data class DayOverride(val status: CustomDayStatus? = null, val note: String = "") {
    val isEmpty: Boolean get() = status == null && note.isBlank()
}
