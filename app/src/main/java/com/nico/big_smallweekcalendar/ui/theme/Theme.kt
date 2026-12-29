package com.nico.big_smallweekcalendar.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色"),
}

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF4A86F7),
    onPrimary = Color.White,
    secondary = Color(0xFF8DB7FF),
    tertiary = Color(0xFFE2C16E),
    background = Color.Black,
    surface = DarkSurface,
    surfaceVariant = Color(0xFF343837),
)

private val LightColorScheme = lightColorScheme(
    primary = CalendarBlue,
    onPrimary = Color.White,
    secondary = CalendarTeal,
    tertiary = CalendarGold,
    background = Paper,
    surface = Color.White,
    surfaceVariant = Color(0xFFE9ECE8),
    onSurface = Ink,
)

@Composable
fun BigSmallWeekCalendarTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content,
    )
}
