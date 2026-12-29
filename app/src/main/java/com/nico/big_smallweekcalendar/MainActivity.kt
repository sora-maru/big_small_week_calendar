package com.nico.big_smallweekcalendar

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import com.nico.big_smallweekcalendar.calendar.DayOverride
import com.nico.big_smallweekcalendar.calendar.PAGE_COUNT
import com.nico.big_smallweekcalendar.calendar.WeekPattern
import com.nico.big_smallweekcalendar.calendar.WeekType
import com.nico.big_smallweekcalendar.calendar.monthForPage
import com.nico.big_smallweekcalendar.calendar.pageForMonth
import com.nico.big_smallweekcalendar.data.HolidayRepository
import com.nico.big_smallweekcalendar.data.UserPreferences
import com.nico.big_smallweekcalendar.ui.calendar.CalendarScreen
import com.nico.big_smallweekcalendar.ui.settings.SettingsScreen
import com.nico.big_smallweekcalendar.ui.setup.WeekSetupScreen
import com.nico.big_smallweekcalendar.ui.theme.BigSmallWeekCalendarTheme
import com.nico.big_smallweekcalendar.ui.theme.ThemeMode
import com.nico.big_smallweekcalendar.widget.CalendarWidgetProvider
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var today by mutableStateOf(LocalDate.now())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        preferHighRefreshRate()
        setContent { CalendarAppRoot(today) }
    }

    override fun onResume() {
        super.onResume()
        today = LocalDate.now()
        preferHighRefreshRate()
    }

    @Suppress("DEPRECATION")
    private fun preferHighRefreshRate() {
        val display = windowManager.defaultDisplay
        val currentMode = display.mode
        val preferredMode = display.supportedModes
            .asSequence()
            .filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
            .maxByOrNull { it.refreshRate }
            ?: return
        val attributes = window.attributes
        attributes.preferredDisplayModeId = preferredMode.modeId
        attributes.preferredRefreshRate = preferredMode.refreshRate
        window.attributes = attributes
    }
}

@Composable
private fun CalendarAppRoot(today: LocalDate) {
    val context = LocalContext.current
    val preferences = remember { UserPreferences(context) }
    var themeMode by remember { mutableStateOf(preferences.loadThemeMode()) }
    var dynamicColor by remember { mutableStateOf(preferences.loadDynamicColor()) }
    BigSmallWeekCalendarTheme(themeMode = themeMode, dynamicColor = dynamicColor) {
        CalendarApp(
            today = today,
            themeMode = themeMode,
            dynamicColor = dynamicColor,
            onDynamicColorChange = {
                preferences.saveDynamicColor(it)
                dynamicColor = it
            },
            onThemeModeChange = {
                preferences.saveThemeMode(it)
                themeMode = it
            },
        )
    }
}

private enum class Destination { SETUP, CALENDAR, SETTINGS }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalendarApp(
    today: LocalDate,
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    val context = LocalContext.current
    val repository = remember { HolidayRepository(context) }
    val preferences = remember { UserPreferences(context) }
    val scope = rememberCoroutineScope()
    val currentMonth = YearMonth.from(today)
    val pagerState = rememberPagerState(initialPage = pageForMonth(currentMonth), pageCount = { PAGE_COUNT })
    val calendarScrollState = rememberScrollState()
    val visibleMonth = monthForPage(pagerState.settledPage)
    var holidays by remember {
        mutableStateOf(repository.load(requiredYears(visibleMonth, today.year)))
    }
    val loadedHolidayYears = remember { holidays.keys.mapTo(mutableSetOf()) { it.year } }
    var weekPattern by remember { mutableStateOf(preferences.loadWeekPattern()) }
    var overrides by remember { mutableStateOf(preferences.loadDayOverrides()) }
    var apiKey by remember { mutableStateOf(preferences.loadTianApiKey()) }
    var syncingYears by remember { mutableStateOf(emptySet<Int>()) }
    var syncNotices by remember { mutableStateOf(emptyMap<Int, String>()) }
    var selectedDateText by rememberSaveable { mutableStateOf(today.toString()) }
    var selectionPage by rememberSaveable { mutableStateOf(pagerState.settledPage) }
    var previousToday by rememberSaveable { mutableStateOf(today.toString()) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showWeekSetup by rememberSaveable {
        mutableStateOf(weekPattern == null && !preferences.hasSeenWeekPrompt())
    }
    val selectedDate = remember(selectedDateText, today) {
        runCatching { LocalDate.parse(selectedDateText) }.getOrDefault(today)
    }
    val selectedDateState = rememberUpdatedState(selectedDate)
    val onSelectDate = remember { { date: LocalDate -> selectedDateText = date.toString() } }

    fun saveWeekType(date: LocalDate, type: WeekType) {
        val anchor = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val patternValue = WeekPattern(anchor, type)
        preferences.saveWeekPattern(patternValue)
        preferences.markWeekPromptSeen()
        weekPattern = patternValue
        CalendarWidgetProvider.refreshAll(context)
    }

    fun saveDayOverride(date: LocalDate, value: DayOverride) {
        if (value.isEmpty) {
            preferences.clearDayOverride(date)
            overrides = overrides - date
        } else {
            preferences.saveDayOverride(date, value)
            overrides = overrides + (date to value)
        }
        CalendarWidgetProvider.refreshAll(context)
    }

    fun jumpToMonth(targetMonth: YearMonth, targetDate: LocalDate? = null) {
        val targetPage = pageForMonth(targetMonth)
        if (targetPage !in 0 until PAGE_COUNT) return
        scope.launch {
            if (abs(targetPage - pagerState.currentPage) <= 12) {
                pagerState.animateScrollToPage(targetPage)
            } else {
                pagerState.scrollToPage(targetPage)
            }
            selectionPage = targetPage
            onSelectDate(targetDate ?: if (targetMonth == currentMonth) today else targetMonth.atDay(1))
        }
    }

    suspend fun awaitPagerIdle() {
        if (pagerState.isScrollInProgress) {
            snapshotFlow { pagerState.isScrollInProgress }.first { !it }
        }
    }

    suspend fun loadLocalYears(years: Set<Int>) {
        val missing = years - loadedHolidayYears
        if (missing.isEmpty()) return
        val loaded = withContext(Dispatchers.IO) { repository.load(missing) }
        if (loaded.isEmpty()) return
        awaitPagerIdle()
        val additions = loaded.filterKeys { it.year !in loadedHolidayYears }
        if (additions.isNotEmpty()) {
            holidays = holidays + additions
            additions.keys.mapTo(loadedHolidayYears) { it.year }
        }
    }

    fun syncYear(year: Int, key: String, force: Boolean, showErrorToast: Boolean) {
        if (year in syncingYears || (!force && !repository.shouldRefresh(year))) return
        syncingYears += year
        syncNotices -= year
        scope.launch {
            try {
                val (result, refreshed) = withContext(Dispatchers.IO) {
                    val result = repository.refresh(setOf(year), key)
                    val data = if (year in result.updatedYears) repository.load(setOf(year)) else emptyMap()
                    result to data
                }
                if (year in result.updatedYears) CalendarWidgetProvider.refreshAll(context)
                awaitPagerIdle()
                if (refreshed.isNotEmpty()) {
                    holidays = holidays.filterKeys { it.year != year } + refreshed
                    loadedHolidayYears += year
                }
                val notice = when {
                    result.errorMessage != null -> "更新失败：${result.errorMessage}"
                    year !in result.updatedYears -> "暂无新的节假日安排"
                    key.isBlank() -> "节假日已更新 · 公开接口"
                    else -> "节假日已更新 · ${HolidayRepository.SOURCE_NAME}"
                }
                syncNotices += year to notice
                if (showErrorToast && result.errorMessage != null) {
                    Toast.makeText(context, "节假日更新失败：${result.errorMessage}", Toast.LENGTH_SHORT).show()
                }
            } finally {
                syncingYears -= year
            }
        }
    }

    LaunchedEffect(Unit) {
        syncYear(today.year, apiKey, force = true, showErrorToast = true)
    }

    LaunchedEffect(today) {
        if (selectedDateText == previousToday && visibleMonth == currentMonth) {
            onSelectDate(today)
        }
        previousToday = today.toString()
    }

    LaunchedEffect(visibleMonth) {
        if (selectionPage != pagerState.settledPage) {
            selectionPage = pagerState.settledPage
            onSelectDate(visibleMonth.atDay(1))
        }
    }

    LaunchedEffect(visibleMonth, today.year) {
        loadLocalYears(requiredYears(visibleMonth, today.year) - visibleMonth.year)
    }

    LaunchedEffect(visibleMonth.year) {
        val year = visibleMonth.year
        val alreadySyncing = year in syncingYears
        loadLocalYears(setOf(year))
        if (alreadySyncing) return@LaunchedEffect
        awaitPagerIdle()
        syncYear(year, apiKey, force = false, showErrorToast = false)
    }

    val destination = when {
        showWeekSetup -> Destination.SETUP
        showSettings -> Destination.SETTINGS
        else -> Destination.CALENDAR
    }
    val returnToCalendar = {
        if (showWeekSetup) preferences.markWeekPromptSeen()
        showWeekSetup = false
        showSettings = false
    }
    BackHandler(enabled = destination != Destination.CALENDAR, onBack = returnToCalendar)

    AnimatedContent(
        targetState = destination,
        modifier = Modifier.background(MaterialTheme.colorScheme.background),
        transitionSpec = {
            val direction = if (targetState > initialState) 1 else -1
            val enter = slideInHorizontally(tween(300)) { direction * it / 8 } + fadeIn(tween(180, 90))
            val exit = slideOutHorizontally(tween(300)) { -direction * it / 8 } + fadeOut(tween(120))
            enter togetherWith exit
        },
        label = "calendar navigation",
    ) { screen ->
        when (screen) {
            Destination.SETUP -> WeekSetupScreen(
                today = today,
                onSelect = { type ->
                    saveWeekType(today, type)
                    showWeekSetup = false
                },
                onSkip = returnToCalendar,
            )
            Destination.CALENDAR -> CalendarScreen(
                today = today,
                visibleMonth = visibleMonth,
                pagerState = pagerState,
                scrollState = calendarScrollState,
                selectedDateState = selectedDateState,
                holidays = holidays,
                weekPattern = weekPattern,
                overrides = overrides,
                syncing = visibleMonth.year in syncingYears,
                onSelectDate = { date ->
                    val month = YearMonth.from(date)
                    if (month == visibleMonth) onSelectDate(date) else jumpToMonth(month, date)
                },
                onSelectMonth = { jumpToMonth(it) },
                onSaveOverride = ::saveDayOverride,
                onSetWeekType = ::saveWeekType,
                onOpenSettings = { showSettings = true },
            )
            Destination.SETTINGS -> SettingsScreen(
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                dynamicColor = dynamicColor,
                onDynamicColorChange = onDynamicColorChange,
                pattern = weekPattern,
                today = today,
                apiKey = apiKey,
                syncing = visibleMonth.year in syncingYears,
                syncYear = visibleMonth.year,
                lastRefresh = repository.lastRefresh(visibleMonth.year),
                syncNotice = syncNotices[visibleMonth.year],
                onBack = returnToCalendar,
                onWeekTypeChange = { saveWeekType(today, it) },
                onClearWeekPattern = {
                    preferences.clearWeekPattern()
                    weekPattern = null
                    CalendarWidgetProvider.refreshAll(context)
                },
                onSaveKey = {
                    preferences.saveTianApiKey(it)
                    apiKey = it.trim()
                },
                onSync = { key -> syncYear(visibleMonth.year, key, force = true, showErrorToast = true) },
                onOpenDocs = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, HolidayRepository.SOURCE_PAGE.toUri()))
                },
            )
        }
    }
}

private fun requiredYears(month: YearMonth, todayYear: Int): Set<Int> = buildSet {
    add(todayYear)
    add(todayYear + 1)
    add(month.year)
    add(month.minusMonths(1).year)
    add(month.plusMonths(1).year)
}
