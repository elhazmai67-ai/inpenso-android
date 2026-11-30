package com.inpenso.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Immutable
data class Palette(
    val dark: Boolean,
    val background: Color,   // systemBackground
    val grouped: Color,      // systemGroupedBackground
    val card: Color,         // secondarySystemBackground
    val field: Color,        // tertiarySystemBackground
    val track: Color,        // systemGray5
    val text: Color,
    val secondary: Color,
    val separator: Color,
    val blue: Color,
    val green: Color,
    val red: Color,
    val orange: Color,
    val purple: Color
)

val LightPalette = Palette(
    dark = false,
    background = Color(0xFFF1F1F3),
    grouped = Color(0xFFF1F1F3),
    card = Color(0xFFFFFFFF),
    field = Color(0xFFF2F2F4),
    track = Color(0xFFE4E4E8),
    text = Color(0xFF0A0A0A),
    secondary = Color(0xFF8B8B90),
    separator = Color(0xFFE8E8EC),
    blue = Color(0xFF007AFF),
    green = Color(0xFF34C759),
    red = Color(0xFFFF3B30),
    orange = Color(0xFFFF9500),
    purple = Color(0xFFAF52DE)
)

val DarkPalette = Palette(
    dark = true,
    background = Color(0xFF000000),
    grouped = Color(0xFF000000),
    card = Color(0xFF161617),
    field = Color(0xFF242426),
    track = Color(0xFF2E2E30),
    text = Color(0xFFFFFFFF),
    secondary = Color(0xFF98989D),
    separator = Color(0xFF2A2A2C),
    blue = Color(0xFF0A84FF),
    green = Color(0xFF30D158),
    red = Color(0xFFFF453A),
    orange = Color(0xFFFF9F0A),
    purple = Color(0xFFBF5AF2)
)

val LocalPalette = staticCompositionLocalOf { LightPalette }

fun Tone.color(p: Palette): Color = when (this) {
    Tone.RED -> p.red
    Tone.ORANGE -> p.orange
    Tone.GREEN -> p.green
    Tone.BLUE -> p.blue
    Tone.PURPLE -> p.purple
}

@Composable
fun InpensoTheme(theme: AppTheme, content: @Composable () -> Unit) {
    val dark = when (theme) {
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
        AppTheme.SYSTEM -> isSystemInDarkTheme()
    }
    val p = if (dark) DarkPalette else LightPalette

    val scheme = if (dark) {
        darkColorScheme(
            primary = p.blue,
            onPrimary = Color.White,
            background = p.background,
            onBackground = p.text,
            surface = p.card,
            onSurface = p.text,
            surfaceVariant = p.field,
            onSurfaceVariant = p.secondary,
            outline = p.separator,
            error = p.red,
            surfaceContainer = p.card,
            surfaceContainerHigh = p.card,
            surfaceContainerHighest = p.field
        )
    } else {
        lightColorScheme(
            primary = p.blue,
            onPrimary = Color.White,
            background = p.background,
            onBackground = p.text,
            surface = p.card,
            onSurface = p.text,
            surfaceVariant = p.field,
            onSurfaceVariant = p.secondary,
            outline = p.separator,
            error = p.red,
            surfaceContainer = p.card,
            surfaceContainerHigh = p.card,
            surfaceContainerHighest = p.field
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as android.app.Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme) {
            Surface(color = p.background, contentColor = p.text) {
                content()
            }
        }
    }
}
