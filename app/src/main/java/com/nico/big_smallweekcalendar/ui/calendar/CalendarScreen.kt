package com.nico.big_smallweekcalendar.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nico.big_smallweekcalendar.calendar.ChineseCalendar
import com.nico.big_smallweekcalendar.calendar.LunarDate
import com.nico.big_smallweekcalendar.calendar.OfficialHoliday
import com.nico.big_smallweekcalendar.calendar.WeekPattern
import com.nico.big_smallweekcalendar.calendar.WeekType
import com.nico.big_smallweekcalendar.calendar.calendarWeeks
import com.nico.big_smallweekcalendar.calendar.isRestDay
import com.nico.big_smallweekcalendar.calendar.monthForPage
import com.nico.big_smallweekcalendar.calendar.nextOfficialHolidayCountdown
import com.nico.big_smallweekcalendar.calendar.nextRestDayCountdown
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val fullDateFormat = DateTimeFormatter.ofPattern("yyyy年M月d日 · EEEE", Locale.SIMPLIFIED_CHINESE)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CalendarScreen(
    today: LocalDate,
    visibleMonth: YearMonth,
    pagerState: PagerState,
    scrollState: ScrollState,
    selectedDateState: State<LocalDate>,
    holidays: Map<LocalDate, OfficialHoliday>,
    weekPattern: WeekPattern?,
    syncing: Boolean,
    onSelectDate: (LocalDate) -> Unit,
    onSelectMonth: (YearMonth) -> Unit,
    onOpenSettings: () -> Unit,
) {
    var showMonthPicker by remember { mutableStateOf(false) }
    val currentMonth = YearMonth.from(today)
    val haptic = LocalHapticFeedback.current
    val onDateClick = remember(haptic, onSelectDate) {
        { date: LocalDate ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelectDate(date)
        }
    }
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        floatingActionButton = {
            AnimatedVisibility(
                visible = selectedDateState.value != today || visibleMonth != currentMonth,
                enter = fadeIn(tween(160)) + scaleIn(initialScale = .72f, animationSpec = spring(dampingRatio = .68f)),
                exit = fadeOut(tween(120)) + scaleOut(targetScale = .82f, animationSpec = tween(120)),
            ) {
                FloatingActionButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectMonth(currentMonth)
                    },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Text("今", style = MaterialTheme.typography.titleLarge)
                }
            }
        },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            MonthHeader(
                month = visibleMonth,
                syncing = syncing,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showMonthPicker = true
                },
                onOpenSettings = onOpenSettings,
            )
            Column(Modifier.verticalScroll(scrollState)) {
                WeekdayHeader(showWeekType = weekPattern != null)
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth().height(390.dp),
                    beyondViewportPageCount = 1,
                    key = { it },
                ) { page ->
                    CalendarGrid(
                        month = monthForPage(page),
                        today = today,
                        holidays = holidays,
                        weekPattern = weekPattern,
                        selectedDateState = selectedDateState,
                        onDateClick = onDateClick,
                        modifier = Modifier.fillMaxSize().graphicsLayer().padding(horizontal = 10.dp),
                    )
                }
                DateDetailsCard(selectedDateState, today, holidays, weekPattern)
                Spacer(Modifier.height(88.dp))
            }
        }
    }
    if (showMonthPicker) {
        MonthYearPickerSheet(
            visibleMonth = visibleMonth,
            today = today,
            onDismiss = { showMonthPicker = false },
            onSelect = { month ->
                showMonthPicker = false
                onSelectMonth(month)
            },
        )
    }
}

@Composable
private fun MonthHeader(
    month: YearMonth,
    syncing: Boolean,
    onClick: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            Modifier.weight(1f).clip(RoundedCornerShape(20.dp))
                .clickable(onClickLabel = "选择年月", onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${month.year}年 ${month.monthValue}月",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
            }
            Text(
                "本月共 ${month.lengthOfMonth()} 天",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (syncing) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        FilledTonalIconButton(onClick = onOpenSettings) {
            Icon(Icons.Rounded.Settings, contentDescription = "设置")
        }
    }
}

@Composable
private fun WeekdayHeader(showWeekType: Boolean) {
    val labels = listOf("一", "二", "三", "四", "五", "六", "日")
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 3.dp)) {
        if (showWeekType) Spacer(Modifier.width(36.dp))
        labels.forEachIndexed { index, label ->
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = if (index >= 5) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CalendarGrid(
    month: YearMonth,
    today: LocalDate,
    holidays: Map<LocalDate, OfficialHoliday>,
    weekPattern: WeekPattern?,
    selectedDateState: State<LocalDate>,
    onDateClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val weeks = remember(month) {
        calendarWeeks(month).map { week ->
            CalendarWeekContent(
                monday = week.monday,
                days = week.days.map { date ->
                    val lunar = ChineseCalendar.fromSolar(date)
                    CalendarDayContent(
                        date = date,
                        lunar = lunar,
                        labels = ChineseCalendar.labels(date, lunar),
                    )
                },
            )
        }
    }
    Column(modifier = modifier) {
        weeks.forEach { week ->
            val type = weekPattern?.typeFor(week.monday)
            val rowColor = when (type) {
                WeekType.BIG -> MaterialTheme.colorScheme.primary.copy(alpha = 0.045f)
                WeekType.SMALL -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.045f)
                null -> Color.Transparent
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 1.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(rowColor),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (type != null) {
                    Box(Modifier.width(36.dp), contentAlignment = Alignment.Center) {
                        WeekBadge(type, compact = true)
                    }
                }
                week.days.forEach { day ->
                    val date = day.date
                    CalendarDay(
                        date = date,
                        inMonth = date.month == month.month && date.year == month.year,
                        isToday = date == today,
                        selectedDateState = selectedDateState,
                        holiday = holidays[date],
                        lunar = day.lunar,
                        labels = day.labels,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = { onDateClick(date) },
                    )
                }
            }
        }
    }
}

private data class CalendarWeekContent(
    val monday: LocalDate,
    val days: List<CalendarDayContent>,
)

private data class CalendarDayContent(
    val date: LocalDate,
    val lunar: LunarDate?,
    val labels: List<String>,
)

@Composable
private fun CalendarDay(
    date: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    selectedDateState: State<LocalDate>,
    holiday: OfficialHoliday?,
    lunar: LunarDate?,
    labels: List<String>,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val isSelected by remember(date, selectedDateState) {
        derivedStateOf { selectedDateState.value == date }
    }
    val dayColor = when {
        !inMonth -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
        date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val regularLabel = labels.firstOrNull() ?: lunar?.shortName.orEmpty()
    val label = if (holiday?.isOffDay == true) holiday.name.substringBefore(",") else regularLabel
    val shape = RoundedCornerShape(12.dp)
    val statusColor = if (holiday?.isOffDay == false) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val backgroundColor = when {
        isToday -> MaterialTheme.colorScheme.primary
        holiday == null -> Color.Transparent
        else -> statusColor.copy(alpha = if (inMonth) .11f else .05f)
    }
    val dateTextColor = if (isToday) MaterialTheme.colorScheme.onPrimary else dayColor
    Box(
        modifier = modifier.clickable(onClick = onClick).padding(2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(backgroundColor)
                .then(
                    if (isSelected && !isToday) {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                    } else {
                        Modifier
                    },
                )
                .padding(top = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                color = dateTextColor,
                fontSize = 17.sp,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    maxLines = 1,
                    color = when {
                        isToday -> MaterialTheme.colorScheme.onPrimary.copy(alpha = .92f)
                        holiday?.isOffDay == true -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (inMonth) 1f else .45f)
                    },
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
        holiday?.let {
            val badgeContainerColor = if (isToday) MaterialTheme.colorScheme.surface else statusColor
            val badgeContentColor = if (isToday) statusColor else if (it.isOffDay) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onTertiary
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 1.dp)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(badgeContainerColor.copy(alpha = if (inMonth) 1f else .5f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (it.isOffDay) "休" else "班",
                    color = badgeContentColor,
                    style = TextStyle(
                        fontSize = 7.sp,
                        lineHeight = 7.sp,
                        fontWeight = FontWeight.Bold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun WeekBadge(type: WeekType, compact: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val big = type == WeekType.BIG
    Text(
        text = type.displayName,
        modifier = Modifier
            .background(if (big) colors.primaryContainer else colors.secondaryContainer, CircleShape)
            .padding(horizontal = if (compact) 4.dp else 12.dp, vertical = if (compact) 3.dp else 6.dp),
        color = if (big) colors.onPrimaryContainer else colors.onSecondaryContainer,
        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun DateDetailsCard(
    selectedDateState: State<LocalDate>,
    today: LocalDate,
    holidays: Map<LocalDate, OfficialHoliday>,
    weekPattern: WeekPattern?,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = .45f)),
    ) {
        AnimatedContent(
            targetState = selectedDateState.value,
            transitionSpec = {
                (fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 12 }) togetherWith
                    (fadeOut(tween(120)) + slideOutVertically(tween(120)) { -it / 12 })
            },
            label = "selected date details",
        ) { date ->
            val lunar = remember(date) { ChineseCalendar.fromSolar(date) }
            val lunarName = lunar?.let { it.monthName + it.dayName }
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        lunarName ?: "${date.monthValue}月${date.dayOfMonth}日",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                    )
                    weekPattern?.let { WeekBadge(it.typeFor(date)) }
                }
                Text(date.format(fullDateFormat), style = MaterialTheme.typography.titleMedium)
                if (lunar != null) {
                    Text(
                        "${lunar.yearName} · 农历$lunarName",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                DateLabels(date, lunar, holidays[date])
                HorizontalDivider(Modifier.padding(vertical = 6.dp), color = colors.outlineVariant.copy(alpha = .6f))
                CountdownBar(date, today, holidays, weekPattern)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DateLabels(date: LocalDate, lunar: LunarDate?, holiday: OfficialHoliday?) {
    val labels = remember(date, lunar) { ChineseCalendar.labels(date, lunar) }
    val colors = MaterialTheme.colorScheme
    val holidayName = holiday?.name?.substringBefore(",")
    val weekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
    if (labels.isEmpty() && holiday == null && !weekend) return
    FlowRow(
        modifier = Modifier.padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        labels.filterNot { it == holidayName }.forEach {
            DatePill(it, colors.surfaceContainerHighest, colors.onSurface)
        }
        when {
            holiday?.isOffDay == true -> DatePill("$holidayName · 放假", colors.primaryContainer, colors.onPrimaryContainer)
            holiday != null -> DatePill("$holidayName · 调休上班", colors.tertiaryContainer, colors.onTertiaryContainer)
            weekend -> DatePill("周末", colors.surfaceContainerHighest, colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun DatePill(text: String, background: Color, foreground: Color) {
    Text(
        text = text,
        modifier = Modifier.background(background, CircleShape).padding(horizontal = 10.dp, vertical = 5.dp),
        style = MaterialTheme.typography.labelMedium,
        color = foreground,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CountdownBar(
    date: LocalDate,
    today: LocalDate,
    holidays: Map<LocalDate, OfficialHoliday>,
    weekPattern: WeekPattern?,
) {
    val (relative, status) = remember(date, today, holidays, weekPattern) {
        if (date == today) {
            val rest = nextRestDayCountdown(today, holidays, weekPattern)
            val holiday = nextOfficialHolidayCountdown(today, holidays)
            val restText = when {
                rest == null -> "暂无休息安排"
                rest.daysUntil == 0 -> "今日休息"
                else -> "距下次休息 ${rest.daysUntil} 天"
            }
            val holidayText = when {
                holiday == null -> "暂无已公布假期"
                holiday.daysUntil == 0 -> "今天放假 · ${holiday.name}"
                else -> "距 ${holiday.name} 放假 ${holiday.daysUntil} 天"
            }
            restText to holidayText
        } else {
            val days = ChronoUnit.DAYS.between(today, date)
            val relativeText = if (days > 0) "$days 天后" else "${-days} 天前"
            relativeText to if (isRestDay(date, holidays, weekPattern)) "休息日" else "上班日"
        }
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(relative, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
