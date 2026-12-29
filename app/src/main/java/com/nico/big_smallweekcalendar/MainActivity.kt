package com.nico.big_smallweekcalendar

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.nico.big_smallweekcalendar.calendar.ChineseCalendar
import com.nico.big_smallweekcalendar.calendar.LunarDate
import com.nico.big_smallweekcalendar.calendar.OfficialHoliday
import com.nico.big_smallweekcalendar.calendar.WeekPattern
import com.nico.big_smallweekcalendar.calendar.WeekType
import com.nico.big_smallweekcalendar.calendar.calendarWeeks
import com.nico.big_smallweekcalendar.data.HolidayRepository
import com.nico.big_smallweekcalendar.data.UserPreferences
import com.nico.big_smallweekcalendar.ui.theme.BigSmallWeekCalendarTheme
import com.nico.big_smallweekcalendar.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private const val FIRST_PAGE = 10_000
private const val PAGE_COUNT = 20_001

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        preferHighRefreshRate()
        setContent { CalendarAppRoot() }
    }

    override fun onResume() {
        super.onResume()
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
private fun CalendarAppRoot() {
    val context = LocalContext.current
    val preferences = remember { UserPreferences(context) }
    var themeMode by remember { mutableStateOf(preferences.loadThemeMode()) }
    BigSmallWeekCalendarTheme(themeMode = themeMode) {
        CalendarApp(
            themeMode = themeMode,
            onThemeModeChange = {
                preferences.saveThemeMode(it)
                themeMode = it
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun CalendarApp(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    val context = LocalContext.current
    val repository = remember { HolidayRepository(context) }
    val preferences = remember { UserPreferences(context) }
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }
    val baseMonth = remember { YearMonth.from(today) }
    val pagerState = rememberPagerState(initialPage = FIRST_PAGE, pageCount = { PAGE_COUNT })
    var visibleMonthText by rememberSaveable { mutableStateOf(baseMonth.toString()) }
    val visibleMonth = runCatching { YearMonth.parse(visibleMonthText) }.getOrDefault(baseMonth)
    val initialHolidayYears = remember(baseMonth) { monthYears(baseMonth) }
    var holidays by remember { mutableStateOf(repository.load(initialHolidayYears)) }
    val loadedHolidayYears = remember { initialHolidayYears.toMutableSet() }
    var weekPattern by remember { mutableStateOf(preferences.loadWeekPattern()) }
    var apiKey by remember { mutableStateOf(preferences.loadTianApiKey()) }
    var syncing by remember { mutableStateOf(false) }
    var syncNotice by remember { mutableStateOf<String?>(null) }
    var selectedDateText by rememberSaveable { mutableStateOf(today.toString()) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showWeekSetup by rememberSaveable {
        mutableStateOf(weekPattern == null && !preferences.hasSeenWeekPrompt())
    }
    val selectedDate = runCatching { LocalDate.parse(selectedDateText) }.getOrDefault(today)
    val selectedDateState = rememberUpdatedState(selectedDate)
    val onDateClick = remember { { date: LocalDate -> selectedDateText = date.toString() } }

    fun saveCurrentWeekType(type: WeekType) {
        val anchor = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val patternValue = WeekPattern(anchor, type)
        preferences.saveWeekPattern(patternValue)
        preferences.markWeekPromptSeen()
        weekPattern = patternValue
    }

    fun syncCurrentYear(force: Boolean = false, key: String = apiKey) {
        if (syncing) return
        val year = visibleMonth.year
        if (!force && !repository.shouldRefresh(year)) return
        syncing = true
        syncNotice = null
        scope.launch {
            val (result, loadedHolidays) = withContext(Dispatchers.IO) {
                val refreshResult = repository.refresh(setOf(year), key)
                refreshResult to repository.load(setOf(year))
            }
            if (pagerState.isScrollInProgress) {
                snapshotFlow { pagerState.isScrollInProgress }.first { !it }
            }
            holidays = holidays.filterKeys { it.year != year } + loadedHolidays
            loadedHolidayYears += year
            syncing = false
            syncNotice = when {
                result.updatedYears.isNotEmpty() -> if (key.isBlank()) {
                    "节假日已更新 · 公开接口"
                } else {
                    "节假日已更新 · ${HolidayRepository.SOURCE_NAME}"
                }
                result.errorMessage != null -> "更新失败：${result.errorMessage}"
                else -> "暂无新的节假日安排"
            }
            if (result.errorMessage != null) {
                Toast.makeText(context, "节假日更新失败：${result.errorMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(Unit) { syncCurrentYear(force = true) }

    LaunchedEffect(pagerState.settledPage) {
        val targetMonth = baseMonth.plusMonths((pagerState.settledPage - FIRST_PAGE).toLong())
        if (targetMonth.toString() != visibleMonthText) {
            visibleMonthText = targetMonth.toString()
            selectedDateText = targetMonth.atDay(1).toString()
        }
    }

    LaunchedEffect(visibleMonth.year) {
        val missingYears = monthYears(visibleMonth) - loadedHolidayYears
        if (missingYears.isNotEmpty()) {
            val loaded = withContext(Dispatchers.IO) { repository.load(missingYears) }
            holidays = holidays + loaded
            loadedHolidayYears += missingYears
        }
    }

    if (showWeekSetup) {
        val skipSetup = {
            preferences.markWeekPromptSeen()
            showWeekSetup = false
        }
        BackHandler(onBack = skipSetup)
        WeekSetupScreen(
            today = today,
            onSelect = { type ->
                saveCurrentWeekType(type)
                showWeekSetup = false
            },
            onSkip = skipSetup,
        )
        return
    }

    if (showSettings) {
        BackHandler { showSettings = false }
        SettingsScreen(
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            pattern = weekPattern,
            today = today,
            apiKey = apiKey,
            syncing = syncing,
            lastRefresh = repository.lastRefresh(visibleMonth.year),
            syncNotice = syncNotice,
            onBack = { showSettings = false },
            onWeekTypeChange = ::saveCurrentWeekType,
            onClearWeekPattern = {
                preferences.clearWeekPattern()
                weekPattern = null
            },
            onSaveKey = {
                preferences.saveTianApiKey(it)
                apiKey = it.trim()
            },
            onSync = { key -> syncCurrentYear(force = true, key = key) },
            onOpenDocs = {
                context.startActivity(Intent(Intent.ACTION_VIEW, HolidayRepository.SOURCE_PAGE.toUri()))
            },
        )
        return
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text("大小周日历", fontWeight = FontWeight.Bold)
                },
                actions = {
                    if (syncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(end = 14.dp).size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Outlined.Settings, contentDescription = "配置")
                    }
                },
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = selectedDate != today,
                enter = fadeIn(tween(160)) + scaleIn(initialScale = .82f, animationSpec = spring()),
                exit = fadeOut(tween(120)) + scaleOut(targetScale = .82f, animationSpec = tween(120)),
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(FIRST_PAGE)
                            selectedDateText = today.toString()
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) { Text("今", fontWeight = FontWeight.Bold) }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding),
        ) {
            MonthHeader(date = selectedDate, syncing = syncing)
            WeekdayHeader(showWeekType = weekPattern != null)
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth().height(390.dp),
                beyondViewportPageCount = 1,
                key = { it },
            ) { page ->
                val pageMonth = baseMonth.plusMonths((page - FIRST_PAGE).toLong())
                Box(modifier = Modifier.fillMaxSize().graphicsLayer()) {
                    CalendarGrid(
                        month = pageMonth,
                        today = today,
                        holidays = holidays,
                        weekPattern = weekPattern,
                        selectedDateState = selectedDateState,
                        onDateClick = onDateClick,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                    )
                }
            }
            AnimatedContent(
                targetState = selectedDate,
                transitionSpec = {
                    (fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 10 }) togetherWith
                        (fadeOut(tween(120)) + slideOutVertically(tween(120)) { -it / 12 })
                },
                label = "selected date details",
            ) { date ->
                SelectedDateDetails(
                    date = date,
                    holiday = holidays[date],
                    weekType = weekPattern?.typeFor(date),
                )
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

private fun monthYears(month: YearMonth): Set<Int> = buildSet {
    add(month.year)
    add(month.minusMonths(1).year)
    add(month.plusMonths(1).year)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeekSetupScreen(
    today: LocalDate,
    onSelect: (WeekType) -> Unit,
    onSkip: () -> Unit,
) {
    val monday = remember(today) { today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
    val sunday = remember(monday) { monday.plusDays(6) }
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("设置大小周", fontWeight = FontWeight.Bold) },
                actions = { TextButton(onClick = onSkip) { Text("跳过") } },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "本周是大周还是小周？",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "${monday.monthValue}月${monday.dayOfMonth}日 - ${sunday.monthValue}月${sunday.dayOfMonth}日",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .65f),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    WeekType.entries.forEach { type ->
                        SettingsChoiceRow(
                            title = type.displayName,
                            subtitle = if (type == WeekType.BIG) {
                                "本周标记为大周，下周自动标记为小周"
                            } else {
                                "本周标记为小周，下周自动标记为大周"
                            },
                            selected = false,
                            onClick = { onSelect(type) },
                        )
                    }
                }
            }
            Text(
                "此项非必选，稍后仍可在配置页面中设置。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MonthHeader(date: LocalDate, syncing: Boolean) {
    val month = YearMonth.from(date)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 13.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                text = date.format(DateTimeFormatter.ofPattern("M月d日", Locale.SIMPLIFIED_CHINESE)),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
            Text("${date.year} · 本月共 ${month.lengthOfMonth()} 天", style = MaterialTheme.typography.labelSmall)
        }
        if (syncing) CircularProgressIndicator(modifier = Modifier.size(19.dp), strokeWidth = 2.dp)
    }
}

@Composable
private fun WeekdayHeader(showWeekType: Boolean) {
    val labels = listOf("一", "二", "三", "四", "五", "六", "日")
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 3.dp)) {
        if (showWeekType) Spacer(Modifier.width(34.dp))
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
                WeekType.BIG -> MaterialTheme.colorScheme.primary.copy(alpha = 0.055f)
                WeekType.SMALL -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.06f)
                null -> Color.Transparent
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 1.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(rowColor),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (weekPattern != null) {
                    Box(modifier = Modifier.width(34.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        Text(
                            text = type?.displayName.orEmpty(),
                            color = if (type == WeekType.BIG) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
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
    val shape = RoundedCornerShape(10.dp)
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
                .padding(top = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                color = dateTextColor,
                fontSize = 17.sp,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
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
                    .clip(RoundedCornerShape(50))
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
private fun SelectedDateDetails(
    date: LocalDate,
    holiday: OfficialHoliday?,
    weekType: WeekType?,
) {
    val lunar = remember(date) { ChineseCalendar.fromSolar(date) }
    val labels = remember(date, lunar) { ChineseCalendar.labels(date, lunar) }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                Text(
                    text = lunar?.let { "${it.monthName}${it.dayName}" } ?: "${date.monthValue}月${date.dayOfMonth}日",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = lunar?.let { "${it.yearName} · 农历${it.monthName}${it.dayName}" } ?: "农历数据暂不可用",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(
                            date.format(DateTimeFormatter.ofPattern("M月d日 · EEEE", Locale.SIMPLIFIED_CHINESE)),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            date.format(DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.SIMPLIFIED_CHINESE)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    weekType?.let {
                        Text(
                            it.displayName,
                            color = if (it == WeekType.BIG) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (labels.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(labels.joinToString(" · "), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                }
                holiday?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (it.isOffDay) "${it.name} · 休息日" else "${it.name} · 调休上班",
                        color = if (it.isOffDay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold,
                    )
                } ?: if (date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY) {
                    Spacer(Modifier.height(8.dp))
                    Text("周末", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else Unit
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    pattern: WeekPattern?,
    today: LocalDate,
    apiKey: String,
    syncing: Boolean,
    lastRefresh: Long,
    syncNotice: String?,
    onBack: () -> Unit,
    onWeekTypeChange: (WeekType) -> Unit,
    onClearWeekPattern: () -> Unit,
    onSaveKey: (String) -> Unit,
    onSync: (String) -> Unit,
    onOpenDocs: () -> Unit,
) {
    var draftKey by remember(apiKey) { mutableStateOf(apiKey) }
    val currentType = pattern?.typeFor(today)
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("配置", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            SettingsSectionTitle("大小周")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .65f),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    WeekType.entries.forEach { type ->
                        SettingsChoiceRow(
                            title = type.displayName,
                            subtitle = if (type == WeekType.BIG) "本周及后续每隔一周标记为大周" else "本周及后续每隔一周标记为小周",
                            selected = currentType == type,
                            onClick = { onWeekTypeChange(type) },
                        )
                    }
                    TextButton(
                        onClick = onClearWeekPattern,
                        modifier = Modifier.padding(start = 14.dp),
                    ) { Text("清除大小周设置") }
                }
            }

            SettingsSectionTitle("外观")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .65f),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        SettingsChoiceRow(
                            title = mode.label,
                            subtitle = when (mode) {
                                ThemeMode.SYSTEM -> "跟随手机系统的浅色或深色设置"
                                ThemeMode.LIGHT -> "始终使用浅色界面"
                                ThemeMode.DARK -> "始终使用深色界面"
                            },
                            selected = themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                        )
                    }
                }
            }

            SettingsSectionTitle("节假日数据")
            Text(
                "打开应用会自动更新当前年份；未填写 Key 时使用公开接口兜底。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = draftKey,
                onValueChange = { draftKey = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("TianAPI Key（可选）") },
                placeholder = { Text("填写后使用天聚数行年度接口") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    if (lastRefresh == 0L) "本年尚未从网络更新" else "上次更新：${formatRefreshDate(lastRefresh)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = {
                        onSaveKey(draftKey)
                        onSync(draftKey)
                    },
                    enabled = !syncing,
                ) {
                    if (syncing) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("立即更新")
                }
            }
            syncNotice?.let {
                Text(
                    text = it,
                    color = if (it.startsWith("更新失败")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            TextButton(onClick = onOpenDocs) {
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("查看 TianAPI 接口说明")
            }
            Text(
                "已公布年份会保存在本地，网络失败时继续使用缓存和内置安排。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(22.dp))
        }
    }
}

private fun formatRefreshDate(lastRefresh: Long): String =
    java.time.Instant.ofEpochMilli(lastRefresh)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalDate()
        .toString()

@Composable
private fun SettingsSectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
private fun SettingsChoiceRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(modifier = Modifier.padding(start = 8.dp)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
