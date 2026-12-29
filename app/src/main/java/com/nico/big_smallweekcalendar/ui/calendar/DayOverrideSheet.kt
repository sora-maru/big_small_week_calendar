package com.nico.big_smallweekcalendar.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nico.big_smallweekcalendar.calendar.ChineseCalendar
import com.nico.big_smallweekcalendar.calendar.CustomDayStatus
import com.nico.big_smallweekcalendar.calendar.DayOverride
import com.nico.big_smallweekcalendar.calendar.WeekType
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DayOverrideSheet(
    date: LocalDate,
    initial: DayOverride,
    weekType: WeekType?,
    onSetWeekType: (WeekType) -> Unit,
    onDismiss: () -> Unit,
    onSave: (DayOverride) -> Unit,
) {
    var status by rememberSaveable(date) { mutableStateOf(initial.status) }
    var note by rememberSaveable(date) { mutableStateOf(initial.note) }
    val lunar = remember(date) { ChineseCalendar.fromSolar(date) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(date.format(fullDateFormat), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (lunar != null) {
                Text("农历 ${lunar.yearName} · ${lunar.monthName}${lunar.dayName}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val choices = listOf(null to "跟随规则", CustomDayStatus.OFF to "自定义休", CustomDayStatus.WORK to "自定义班")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                choices.forEachIndexed { index, (value, title) ->
                    SegmentedButton(
                        selected = status == value,
                        onClick = { status = value },
                        shape = SegmentedButtonDefaults.itemShape(index, choices.size),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                        icon = {},
                        label = { Text(title) },
                    )
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { text ->
                    val line = text.lineSequence().first()
                    note = if (line.codePointCount(0, line.length) > 20) line.substring(0, line.offsetByCodePoints(0, 20)) else line
                },
                singleLine = true,
                label = { Text("备注") },
                supportingText = { Text("${note.codePointCount(0, note.length)}/20") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            )
            Text(
                "本周：${weekType?.displayName ?: "未启用"} · 切换后立即重排所有大小周",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WeekType.entries.forEach { type ->
                    FilledTonalButton(
                        onClick = { onSetWeekType(type) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) { Text("本周设为${type.displayName}") }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = { onSave(DayOverride()) }) { Text("恢复默认") }
                Button(onClick = { onSave(DayOverride(status, note.trim())) }) { Text("保存") }
            }
        }
    }
}
