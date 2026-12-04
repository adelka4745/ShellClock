package com.sova.shellclock.ui.theme

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.sova.shellclock.ThemeStyle

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF90CAF9), secondary = Color(0xFF64B5F6), tertiary = Color(0xFF4DD0E1),
    background = Color(0xFF141218), surface = Color(0xFF141218),
    onBackground = Color(0xFFE6E0E9), onSurface = Color(0xFFE6E0E9)
)

private fun isLightScheme(scheme: ColorScheme) = scheme.background.luminance() > 0.5f

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1565C0), secondary = Color(0xFF1976D2), tertiary = Color(0xFF00838F),
    background = Color(0xFFFEF7FF), surface = Color(0xFFFEF7FF),
    onBackground = Color(0xFF1D1B20), onSurface = Color(0xFF1D1B20)
)

// Схема темы без Compose — нужна, чтобы наложить пользовательский цвет до входа в Theme
fun schemeFor(themeStyle: ThemeStyle): ColorScheme = themeScheme(themeStyle, null, false)

private fun themeScheme(themeStyle: ThemeStyle, context: android.content.Context?, dark: Boolean): ColorScheme = when (themeStyle) {
    ThemeStyle.LIGHT, ThemeStyle.MATERIAL_LIGHT -> LightColorScheme.copy(primary = Color(0xFF1565C0), secondary = Color(0xFF1976D2), tertiary = Color(0xFF00838F))
    ThemeStyle.OLED_BLACK -> DarkColorScheme.copy(background = Color.Black, surface = Color.Black, surfaceVariant = Color.Black, onBackground = Color.White, onSurface = Color.White)
    ThemeStyle.AUTO -> if (context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        // Динамическая схема может оказаться светлой — подгоняем поверхность под выбранный вид
        val scheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        if (dark == isLightScheme(scheme)) scheme else LightColorScheme.copy(primary = scheme.primary, secondary = scheme.secondary, tertiary = scheme.tertiary)
    } else if (dark) {
        DarkColorScheme.copy(primary = Color(0xFF90CAF9), secondary = Color(0xFF64B5F6), tertiary = Color(0xFF4DD0E1))
    } else {
        LightColorScheme.copy(primary = Color(0xFF1565C0), secondary = Color(0xFF1976D2), tertiary = Color(0xFF00838F))
    }
    ThemeStyle.AURORA -> DarkColorScheme.copy(primary = Color(0xFF4FC3F7), secondary = Color(0xFF81D4FA), background = Color(0xFF0B192C), surface = Color(0xFF1A365D), surfaceVariant = Color(0xFF2B4D7A), onPrimary = Color.Black, onBackground = Color.White, onSurface = Color.White)
    ThemeStyle.SUNSET -> DarkColorScheme.copy(primary = Color(0xFFFFB74D), secondary = Color(0xFFFF8A65), background = Color(0xFF2D1B0E), surface = Color(0xFF4A2E1B), surfaceVariant = Color(0xFF6B462E), onPrimary = Color.Black, onBackground = Color.White, onSurface = Color.White)
    ThemeStyle.NEON -> DarkColorScheme.copy(primary = Color(0xFFE040FB), secondary = Color(0xFF00E5FF), background = Color(0xFF12001A), surface = Color(0xFF260033), surfaceVariant = Color(0xFF3D0052), onPrimary = Color.Black, onBackground = Color(0xFFF3E5F5), onSurface = Color(0xFFF3E5F5))
    ThemeStyle.FOREST -> DarkColorScheme.copy(primary = Color(0xFF81C784), secondary = Color(0xFFA5D6A7), background = Color(0xFF0F1A12), surface = Color(0xFF1B3323), surfaceVariant = Color(0xFF2E4D37), onPrimary = Color.Black, onBackground = Color(0xFFE8F5E9), onSurface = Color(0xFFE8F5E9))
    ThemeStyle.ROSE -> DarkColorScheme.copy(primary = Color(0xFFFF80AB), secondary = Color(0xFFFF4081), background = Color(0xFF1F0F15), surface = Color(0xFF3B1A26), surfaceVariant = Color(0xFF572738), onPrimary = Color.Black, onBackground = Color(0xFFFFEBEE), onSurface = Color(0xFFFFEBEE))
    ThemeStyle.MATERIAL_BLUE -> DarkColorScheme.copy(primary = Color(0xFF90CAF9), secondary = Color(0xFF64B5F6), background = Color(0xFF0D1B2A), surface = Color(0xFF1B263B), surfaceVariant = Color(0xFF2E3B55), onPrimary = Color.Black, onBackground = Color(0xFFE3F2FD), onSurface = Color(0xFFE3F2FD))
    ThemeStyle.SEA_WAVE -> DarkColorScheme.copy(primary = Color(0xFF4DD0E1), secondary = Color(0xFF80DEEA), background = Color(0xFF001F24), surface = Color(0xFF00363D), surfaceVariant = Color(0xFF004F58), onPrimary = Color.Black, onBackground = Color.White, onSurface = Color.White)
    ThemeStyle.RETRO -> DarkColorScheme.copy(primary = Color(0xFFFFD54F), secondary = Color(0xFFFF8A80), background = Color(0xFF1A1010), surface = Color(0xFF2D1C1C), surfaceVariant = Color(0xFF4A2E2E), onPrimary = Color.Black, onBackground = Color.White, onSurface = Color.White)
    ThemeStyle.COSMOS -> DarkColorScheme.copy(primary = Color(0xFFB388FF), secondary = Color(0xFF82B1FF), background = Color(0xFF000000), surface = Color(0xFF1A0B2E), surfaceVariant = Color(0xFF2D1B4E), onPrimary = Color.Black, onBackground = Color.White, onSurface = Color.White)
    ThemeStyle.NEW_YEAR -> DarkColorScheme.copy(primary = Color(0xFFFFD54F), secondary = Color(0xFFE53935), tertiary = Color(0xFF66BB6A), background = Color(0xFF1A0A0C), surface = Color(0xFF2B0F13), surfaceVariant = Color(0xFF4A1A20), onPrimary = Color(0xFF2B0F13), onBackground = Color(0xFFFFF3E0), onSurface = Color(0xFFFFF3E0))
    ThemeStyle.CLASSIC_DARK -> DarkColorScheme
}

@Composable
fun ShellClockTheme(
    themeStyle: ThemeStyle,
    customColorScheme: ColorScheme? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    var colorScheme = themeScheme(themeStyle, context, isSystemInDarkTheme())

    // Применяем кастомный цвет, если он есть. Внутри setContent LocalContext — это контекст темы,
    // у него нет getColor, поэтому акценты не берём из ресурсов, а задаём в ColorScheme
    if (customColorScheme != null) colorScheme = customColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val lightBars = isLightScheme(colorScheme)
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            window.setBackgroundDrawable(ColorDrawable(colorScheme.background.toArgb()))
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = lightBars
                isAppearanceLightNavigationBars = lightBars
            }
        }
    }

    // Тёмные схемы не должны светиться светлыми контейнерами поверхностей (белые пятна на карточках и диалогах)
    val surfaces = if (isLightScheme(colorScheme)) colorScheme else colorScheme.copy(
        surfaceContainerLowest = colorScheme.surface,
        surfaceContainerLow = colorScheme.surface,
        surfaceContainer = colorScheme.surface,
        surfaceContainerHigh = colorScheme.surfaceVariant,
        surfaceContainerHighest = colorScheme.surfaceVariant,
        inverseSurface = colorScheme.onBackground,
        inverseOnSurface = colorScheme.background,
        inversePrimary = colorScheme.background
    )

    MaterialTheme(colorScheme = surfaces, content = content)
}