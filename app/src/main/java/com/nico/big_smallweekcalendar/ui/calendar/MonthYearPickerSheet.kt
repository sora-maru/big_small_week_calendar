package com.nico.big_smallweekcalendar.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthYearPickerSheet(
    visibleMonth: YearMonth,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSelect: (YearMonth) -> Unit,
) {
    var displayedYear by remember(visibleMonth) { mutableIntStateOf(visibleMonth.year.coerceIn(1900, 2049)) }
    val currentMonth = YearMonth.from(today)
    val haptic = LocalHapticFeedback.current
    fun select(month: YearMonth) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onSelect(month)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = { displayedYear = (displayedYear - 1).coerceAtLeast(1900) }, enabled = displayedYear > 1900) {
                    Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "上一年")
                }
                Text(displayedYear.toString() + "年", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                IconButton(onClick = { displayedYear = (displayedYear + 1).coerceAtMost(2049) }, enabled = displayedYear < 2049) {
                    Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = "下一年")
                }
            }
            if (displayedYear != today.year || visibleMonth != currentMonth) {
                FilledTonalButton(
                    onClick = { select(currentMonth) },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) { Text("回到本月") }
            }
            Spacer(Modifier.height(8.dp))
            repeat(4) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(3) { column ->
                        val monthNumber = row * 3 + column + 1
                        val month = YearMonth.of(displayedYear, monthNumber)
                        val selected = month == visibleMonth
                        val isCurrent = month == currentMonth
                        Surface(
                            onClick = { select(month) },
                            modifier = Modifier.weight(1f).height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            border = if (isCurrent && !selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(monthNumber.toString() + "月", fontWeight = if (selected || isCurrent) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}
