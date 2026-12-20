package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.AppThemeMode
import com.example.data.NoteFont

data class TeduhExtendedColors(
    val palette: TeduhPalette,
    val isDark: Boolean,
    val noteFontFamily: FontFamily,
    val noteFontSizeSp: Int
)

val LocalTeduhColors = staticCompositionLocalOf {
    TeduhExtendedColors(
        palette = paletteFor(185, dark = false),
        isDark = false,
        noteFontFamily = PlusJakartaSans,
        noteFontSizeSp = 17
    )
}

private val TeduhShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TeduhTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    hue: Int = 185,
    noteFont: NoteFont = NoteFont.SANS,
    noteFontSizeSp: Int = 17,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> systemDark
    }
    val palette = paletteFor(hue, isDark)
    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.accentInk,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.ink,
            secondary = palette.accent,
            onSecondary = palette.accentInk,
            secondaryContainer = palette.accentSoft,
            onSecondaryContainer = palette.ink,
            background = palette.bg,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surface2,
            onSurfaceVariant = palette.ink2,
            outline = palette.line,
            outlineVariant = palette.line,
            error = palette.danger
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.accentInk,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.ink,
            secondary = palette.accent,
            onSecondary = palette.accentInk,
            secondaryContainer = palette.accentSoft,
            onSecondaryContainer = palette.ink,
            background = palette.bg,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surface2,
            onSurfaceVariant = palette.ink2,
            outline = palette.line,
            outlineVariant = palette.line,
            error = palette.danger
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    val extended = TeduhExtendedColors(
        palette = palette,
        isDark = isDark,
        noteFontFamily = noteFontFamilyOf(noteFont),
        noteFontSizeSp = noteFontSizeSp.coerceIn(14, 24)
    )

    CompositionLocalProvider(LocalTeduhColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TeduhTypography,
            shapes = TeduhShapes,
            content = content
        )
    }
}
