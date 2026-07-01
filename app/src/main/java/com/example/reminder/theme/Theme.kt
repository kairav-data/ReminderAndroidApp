package com.example.reminder.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private fun getThemeColorScheme(darkTheme: Boolean, themeName: String): ColorScheme {
    return when (themeName) {
        "Midnight" -> {
            if (darkTheme) {
                darkColorScheme(
                    primary            = Color(0xFFB493FF),
                    onPrimary          = Color.Black,
                    primaryContainer   = MidnightSurface,
                    onPrimaryContainer = DarkTextLight,
                    background         = MidnightBackground,
                    onBackground       = DarkTextLight,
                    surface            = MidnightSurface,
                    onSurface          = DarkTextLight,
                    surfaceVariant     = MidnightSurface,
                    onSurfaceVariant   = DarkTextMuted,
                    outline            = Color(0xFF2C253D),
                    error              = PriorityHigh,
                    onError            = Color.White
                )
            } else {
                lightColorScheme(
                    primary            = MidnightAccent,
                    onPrimary          = Color.White,
                    primaryContainer   = Color.White,
                    onPrimaryContainer = Color(0xFF1A1230),
                    background         = Color(0xFFF9F7FF),
                    onBackground       = Color(0xFF1A1230),
                    surface            = Color.White,
                    onSurface          = Color(0xFF1A1230),
                    surfaceVariant     = Color.White,
                    onSurfaceVariant   = Color(0xFF6D6A80),
                    outline            = Color(0xFFE5E0F5),
                    error              = PriorityHigh,
                    onError            = Color.White
                )
            }
        }
        "Forest" -> {
            if (darkTheme) {
                darkColorScheme(
                    primary            = Color(0xFF81C784),
                    onPrimary          = Color.Black,
                    primaryContainer   = Color(0xFF142017),
                    onPrimaryContainer = Color(0xFFE8F5E9),
                    background         = Color(0xFF0C140E),
                    onBackground       = Color(0xFFE8F5E9),
                    surface            = Color(0xFF142017),
                    onSurface          = Color(0xFFE8F5E9),
                    surfaceVariant     = Color(0xFF142017),
                    onSurfaceVariant   = Color(0xFFA5D6A7),
                    outline            = Color(0xFF243628),
                    error              = PriorityHigh,
                    onError            = Color.White
                )
            } else {
                lightColorScheme(
                    primary            = ForestAccent,
                    onPrimary          = Color.White,
                    primaryContainer   = ForestSurface,
                    onPrimaryContainer = Color(0xFF1B301E),
                    background         = ForestBackground,
                    onBackground       = Color(0xFF1B301E),
                    surface            = ForestSurface,
                    onSurface          = Color(0xFF1B301E),
                    surfaceVariant     = ForestSurface,
                    onSurfaceVariant   = Color(0xFF5A665D),
                    outline            = Color(0xFFE0E5E0),
                    error              = PriorityHigh,
                    onError            = Color.White
                )
            }
        }
        "Rose" -> {
            if (darkTheme) {
                darkColorScheme(
                    primary            = Color(0xFFFF80AB),
                    onPrimary          = Color.Black,
                    primaryContainer   = Color(0xFF2A121A),
                    onPrimaryContainer = Color(0xFFFCE4EC),
                    background         = Color(0xFF1A0A0F),
                    onBackground       = Color(0xFFFCE4EC),
                    surface            = Color(0xFF2A121A),
                    onSurface          = Color(0xFFFCE4EC),
                    surfaceVariant     = Color(0xFF2A121A),
                    onSurfaceVariant   = Color(0xFFF8BBD0),
                    outline            = Color(0xFF45202D),
                    error              = PriorityHigh,
                    onError            = Color.White
                )
            } else {
                lightColorScheme(
                    primary            = RoseAccent,
                    onPrimary          = Color.White,
                    primaryContainer   = RoseSurface,
                    onPrimaryContainer = Color(0xFF330E1A),
                    background         = RoseBackground,
                    onBackground       = Color(0xFF330E1A),
                    surface            = RoseSurface,
                    onSurface          = Color(0xFF330E1A),
                    surfaceVariant     = RoseSurface,
                    onSurfaceVariant   = Color(0xFF70525C),
                    outline            = Color(0xFFF5E0E5),
                    error              = PriorityHigh,
                    onError            = Color.White
                )
            }
        }
        "Ocean" -> {
            if (darkTheme) {
                darkColorScheme(
                    primary            = Color(0xFF90CAF9),
                    onPrimary          = Color.Black,
                    primaryContainer   = Color(0xFF102030),
                    onPrimaryContainer = Color(0xFFE3F2FD),
                    background         = Color(0xFF08121E),
                    onBackground       = Color(0xFFE3F2FD),
                    surface            = Color(0xFF102030),
                    onSurface          = Color(0xFFE3F2FD),
                    surfaceVariant     = Color(0xFF102030),
                    onSurfaceVariant   = Color(0xFF90CAF9),
                    outline            = Color(0xFF1B3550),
                    error              = PriorityHigh,
                    onError            = Color.White
                )
            } else {
                lightColorScheme(
                    primary            = OceanAccent,
                    onPrimary          = Color.White,
                    primaryContainer   = OceanSurface,
                    onPrimaryContainer = Color(0xFF0D1E30),
                    background         = OceanBackground,
                    onBackground       = Color(0xFF0D1E30),
                    surface            = OceanSurface,
                    onSurface          = Color(0xFF0D1E30),
                    surfaceVariant     = OceanSurface,
                    onSurfaceVariant   = Color(0xFF526170),
                    outline            = Color(0xFFD0E0F0),
                    error              = PriorityHigh,
                    onError            = Color.White
                )
            }
        }
        else -> { // Mono
            if (darkTheme) {
                darkColorScheme(
                    primary            = Color.White,
                    onPrimary          = Color.Black,
                    primaryContainer   = DarkSurface,
                    onPrimaryContainer = DarkTextLight,
                    background         = DarkBackground,
                    onBackground       = DarkTextLight,
                    surface            = DarkSurface,
                    onSurface          = DarkTextLight,
                    surfaceVariant     = DarkSurface,
                    onSurfaceVariant   = DarkTextMuted,
                    outline            = DarkBorder,
                    error              = PriorityHigh,
                    onError            = Color.White
                )
            } else {
                lightColorScheme(
                    primary            = Color.Black,
                    onPrimary          = Color.White,
                    primaryContainer   = LightSurface,
                    onPrimaryContainer = LightTextDark,
                    background         = LightBackground,
                    onBackground       = LightTextDark,
                    surface            = LightSurface,
                    onSurface          = LightTextDark,
                    surfaceVariant     = LightSurface,
                    onSurfaceVariant   = LightTextMuted,
                    outline            = LightBorder,
                    error              = PriorityHigh,
                    onError            = Color.White
                )
            }
        }
    }
}

@Composable
fun ReminderTheme(
    darkTheme: Boolean = false,
    themeName: String = "Mono",
    content: @Composable () -> Unit,
) {
    val colorScheme = getThemeColorScheme(darkTheme, themeName)
    MaterialTheme(
        colorScheme = colorScheme,
        typography  = Typography,
        content     = content,
    )
}

