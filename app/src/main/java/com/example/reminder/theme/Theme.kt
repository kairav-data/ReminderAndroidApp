package com.example.reminder.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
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

private val DarkColorScheme = darkColorScheme(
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

@Composable
fun ReminderTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography  = Typography,
        content     = content,
    )
}
