package com.nico.big_smallweekcalendar.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色"),
}

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFABC7FF), onPrimary = Color(0xFF002E69),
    primaryContainer = Color(0xFF1D478E), onPrimaryContainer = Color(0xFFDCE7FF),
    secondary = Color(0xFFFFC66F), onSecondary = Color(0xFF452B00),
    secondaryContainer = Color(0xFF634000), onSecondaryContainer = Color(0xFFFFE8BE),
    tertiary = Color(0xFFFFB4A9), onTertiary = Color(0xFF680F0A),
    tertiaryContainer = Color(0xFF873027), onTertiaryContainer = Color(0xFFFFDAD4),
    background = Color(0xFF111318), onBackground = Color(0xFFE2E2E9),
    surface = Color(0xFF111318), onSurface = Color(0xFFE2E2E9),
    surfaceVariant = Color(0xFF424750), onSurfaceVariant = Color(0xFFC2C6D1),
    outline = Color(0xFF8C909A), outlineVariant = Color(0xFF424750),
    surfaceContainerLowest = Color(0xFF0C0E12), surfaceContainerLow = Color(0xFF191B20),
    surfaceContainer = Color(0xFF1D1F24), surfaceContainerHigh = Color(0xFF282A30),
    surfaceContainerHighest = Color(0xFF33353B),
)

private val LightColorScheme = lightColorScheme(
    primary = CalendarBlue, onPrimary = Color.White,
    primaryContainer = CalendarBlueContainer, onPrimaryContainer = Color(0xFF103667),
    secondary = CalendarAmber, onSecondary = Color(0xFF352000),
    secondaryContainer = CalendarAmberContainer, onSecondaryContainer = Color(0xFF523600),
    tertiary = CalendarTerracotta, onTertiary = Color.White,
    tertiaryContainer = CalendarTerracottaContainer, onTertiaryContainer = Color(0xFF480B07),
    background = Paper, onBackground = Ink, surface = Color(0xFFFFFFFF), onSurface = Ink,
    surfaceVariant = Color(0xFFE9ECE8), onSurfaceVariant = Color(0xFF44474A),
    outline = Color(0xFF74777A), outlineVariant = Color(0xFFC4C7CA),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF6F3F0),
    surfaceContainer = Color(0xFFF0EDEB), surfaceContainerHigh = Color(0xFFEAE7E5),
    surfaceContainerHighest = Color(0xFFE4E1DF),
)

@Composable
fun BigSmallWeekCalendarTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val colorScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (darkTheme) DarkColorScheme else LightColorScheme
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
    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
