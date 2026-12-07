package com.example.notificationlog.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

val LocalAppDarkTheme = staticCompositionLocalOf { false }

val Accent = Color(0xFF4F46E5)
val Danger = Color(0xFFDC2626)
val LinkCyan = Color(0xFF0891B2)

val LightBg = Color(0xFFF3F4F8)
val DarkBg = Color(0xFF111116)
val LightCard = Color(0xFFFFFFFF)
val DarkCard = Color(0xFF1D1D24)

private val LightColors = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    background = LightBg,
    onBackground = Color(0xFF111827),
    surface = LightCard,
    onSurface = Color(0xFF111827),
    surfaceVariant = LightCard,
    onSurfaceVariant = Color(0xFF4B5563),
    error = Danger
)

private val DarkColors = darkColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    background = DarkBg,
    onBackground = Color(0xFFF3F4F6),
    surface = DarkCard,
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = DarkCard,
    onSurfaceVariant = Color(0xFF9CA3AF),
    error = Danger
)

@Composable
fun NotificationLogTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalAppDarkTheme provides darkTheme
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            content = content
        )
    }
}
