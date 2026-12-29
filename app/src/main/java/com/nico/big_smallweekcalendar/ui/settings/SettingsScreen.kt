package com.nico.big_smallweekcalendar.ui.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.nico.big_smallweekcalendar.calendar.WeekPattern
import com.nico.big_smallweekcalendar.calendar.WeekType
import com.nico.big_smallweekcalendar.data.AppRelease
import com.nico.big_smallweekcalendar.data.AppUpdateChecker
import com.nico.big_smallweekcalendar.data.VersionFormatException
import com.nico.big_smallweekcalendar.data.isNewerVersion
import com.nico.big_smallweekcalendar.ui.theme.ThemeMode
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    pattern: WeekPattern?,
    today: LocalDate,
    apiKey: String,
    syncing: Boolean,
    syncYear: Int,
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
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val sunday = monday.plusDays(6)
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val colors = MaterialTheme.colorScheme
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            LargeTopAppBar(
                title = { Text("设置", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsGroup(Icons.Rounded.DateRange, "大小周规则") {
                val options = listOf(WeekType.BIG, WeekType.SMALL, null)
                ChoiceSegments(
                    labels = options.map { it?.displayName ?: "不启用" },
                    selectedIndex = options.indexOf(currentType),
                    onSelect = { index ->
                        val type = options[index]
                        if (type == null) onClearWeekPattern() else onWeekTypeChange(type)
                    },
                )
                val range = "${monday.monthValue}月${monday.dayOfMonth}日 – ${sunday.monthValue}月${sunday.dayOfMonth}日"
                val result = when (currentType) {
                    WeekType.BIG -> "大周，周六休息"
                    WeekType.SMALL -> "小周，周六上班"
                    null -> "未启用，默认双休"
                }
                Hint("本周 $range · $result")
            }
            SettingsGroup(Icons.Rounded.Palette, "外观与主题") {
                ChoiceSegments(
                    labels = ThemeMode.entries.map { it.label },
                    selectedIndex = ThemeMode.entries.indexOf(themeMode),
                    onSelect = { onThemeModeChange(ThemeMode.entries[it]) },
                )
                val supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                Row(
                    modifier = Modifier.fillMaxWidth().toggleable(
                        value = dynamicColor,
                        enabled = supported,
                        role = Role.Switch,
                        onValueChange = onDynamicColorChange,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("动态莫奈取色", style = MaterialTheme.typography.titleMedium)
                        Hint(if (supported) "跟随壁纸" else "需 Android 12 及以上")
                    }
                    Switch(checked = dynamicColor, onCheckedChange = null, enabled = supported)
                }
            }
            SettingsGroup(Icons.Rounded.CloudDownload, "节假日数据源") {
                Text(
                    "启动时自动更新当年安排。填写 Key 后使用天聚数行年度接口，留空则使用公开接口。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = draftKey,
                    onValueChange = { draftKey = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    label = { Text("TianAPI Key（可选）") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${syncYear}年", style = MaterialTheme.typography.titleMedium)
                        Hint(if (lastRefresh == 0L) "尚未从网络更新" else "上次更新：${formatRefreshDate(lastRefresh)}")
                    }
                    FilledTonalButton(
                        onClick = {
                            val key = draftKey.trim()
                            onSaveKey(key)
                            onSync(key)
                        },
                        enabled = !syncing,
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (syncing) "更新中…" else "立即更新")
                    }
                }
                syncNotice?.let {
                    Text(
                        text = it,
                        color = if (it.startsWith("更新失败")) colors.error else colors.primary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Hint("已公布的安排会保存在本地，网络失败时继续使用缓存和内置安排。")
                TextButton(onClick = onOpenDocs) {
                    Text("查看 TianAPI 接口说明")
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
            AppUpdateGroup()
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun AppUpdateGroup() {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val version = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
    var checking by remember { mutableStateOf(false) }
    var update by remember { mutableStateOf<AppRelease?>(null) }
    var notice by remember { mutableStateOf("") }
    SettingsGroup(Icons.Rounded.Info, "关于与更新") {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("当前版本 $version", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            FilledTonalButton(
                enabled = !checking,
                onClick = {
                    checking = true
                    update = null
                    notice = ""
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching { AppUpdateChecker.latestRelease()?.takeIf { isNewerVersion(it.tag, version) } }
                        }
                        result.onSuccess { release ->
                            update = release
                            notice = if (release == null) "暂无可用正式更新" else "发现新版本 ${release.tag}"
                        }.onFailure { error ->
                            notice = when (error) {
                                is VersionFormatException -> "检查更新失败：版本信息格式异常"
                                else -> "检查更新失败，请稍后重试"
                            }
                        }
                        checking = false
                    }
                },
            ) { Text(if (checking) "检查中…" else "检查更新") }
        }
        if (notice.isNotEmpty()) Hint(notice)
        update?.let { release ->
            if (release.body.isNotBlank()) Text(release.body, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = {
                runCatching { uriHandler.openUri(release.downloadUrl) }
                    .onFailure { notice = "无法打开下载链接，请检查浏览器设置" }
            }) {
                Text("前往下载")
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun SettingsGroup(icon: ImageVector, title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChoiceSegments(labels: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        labels.forEachIndexed { index, label ->
            SegmentedButton(
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                shape = SegmentedButtonDefaults.itemShape(index, labels.size),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                icon = {},
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun formatRefreshDate(lastRefresh: Long): String =
    Instant.ofEpochMilli(lastRefresh)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
