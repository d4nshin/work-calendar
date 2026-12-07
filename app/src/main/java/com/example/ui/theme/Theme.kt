package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.model.ThemeMode

val LocalScheduleColors = staticCompositionLocalOf { LightScheduleColors }

private val AppLightColorScheme = lightColorScheme(
    primary = LightScheduleColors.primary,
    onPrimary = Color.White,
    primaryContainer = LightScheduleColors.day.bg,
    onPrimaryContainer = LightScheduleColors.day.text,
    secondary = LightScheduleColors.sharedDot,
    onSecondary = Color.White,
    tertiary = LightScheduleColors.noteDot,
    onTertiary = Color.White,
    background = LightScheduleColors.bg,
    onBackground = LightScheduleColors.text,
    surface = LightScheduleColors.card,
    onSurface = LightScheduleColors.text,
    surfaceVariant = LightScheduleColors.cardSub,
    onSurfaceVariant = LightScheduleColors.muted,
    outline = LightScheduleColors.border,
    outlineVariant = LightScheduleColors.border,
    error = LightScheduleColors.danger,
    onError = Color.White,
)

private val AppDarkColorScheme = darkColorScheme(
    primary = DarkScheduleColors.primary,
    onPrimary = Color.White,
    primaryContainer = DarkScheduleColors.day.bg,
    onPrimaryContainer = DarkScheduleColors.day.text,
    secondary = DarkScheduleColors.sharedDot,
    onSecondary = Color.Black,
    tertiary = DarkScheduleColors.noteDot,
    onTertiary = Color.Black,
    background = DarkScheduleColors.bg,
    onBackground = DarkScheduleColors.text,
    surface = DarkScheduleColors.card,
    onSurface = DarkScheduleColors.text,
    surfaceVariant = DarkScheduleColors.cardSub,
    onSurfaceVariant = DarkScheduleColors.muted,
    outline = DarkScheduleColors.border,
    outlineVariant = DarkScheduleColors.border,
    error = DarkScheduleColors.danger,
    onError = Color.Black,
)

private val FallbackMaterialYouLight = lightColorScheme(
    primary = Color(0xFF0061A4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1E4FF),
    onPrimaryContainer = Color(0xFF001D36),
    secondary = Color(0xFF535F70),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7E3F7),
    onSecondaryContainer = Color(0xFF101C2B),
    tertiary = Color(0xFF6B5778),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF2DAFF),
    onTertiaryContainer = Color(0xFF251431),
    surfaceContainerLowest = Color(0xFFF6F9FF),
    surfaceContainerLow = Color(0xFFEDF2FA),
    surfaceContainer = Color(0xFFE7EDF6),
    surfaceContainerHigh = Color(0xFFE1E7F0),
)

private val FallbackMaterialYouDark = darkColorScheme(
    primary = Color(0xFF9ECAFF),
    onPrimary = Color(0xFF003258),
    primaryContainer = Color(0xFF00497D),
    onPrimaryContainer = Color(0xFFD1E4FF),
    secondary = Color(0xFFBBC7DB),
    onSecondary = Color(0xFF253140),
    secondaryContainer = Color(0xFF3B4858),
    onSecondaryContainer = Color(0xFFD7E3F7),
    tertiary = Color(0xFFD6BEE4),
    onTertiary = Color(0xFF3B2948),
    tertiaryContainer = Color(0xFF523F5F),
    onTertiaryContainer = Color(0xFFF2DAFF),
    surfaceContainerLowest = Color(0xFF0B1118),
    surfaceContainerLow = Color(0xFF151C25),
    surfaceContainer = Color(0xFF1C242F),
    surfaceContainerHigh = Color(0xFF262E3A),
)

private val LiquidGlassColorScheme = darkColorScheme(
    primary = LiquidGlassScheduleColors.primary,
    onPrimary = Color(0xFF081426),
    primaryContainer = Color(0xFF1E3A6D),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = LiquidGlassScheduleColors.sharedDot,
    onSecondary = Color(0xFF042F2E),
    tertiary = LiquidGlassScheduleColors.noteDot,
    onTertiary = Color(0xFF2E1A04),
    background = LiquidGlassScheduleColors.bg,
    onBackground = LiquidGlassScheduleColors.text,
    surface = Color(0xFF152038),
    onSurface = LiquidGlassScheduleColors.text,
    surfaceVariant = Color(0xFF1C2B4A),
    onSurfaceVariant = LiquidGlassScheduleColors.muted,
    outline = LiquidGlassScheduleColors.border,
    outlineVariant = LiquidGlassScheduleColors.border,
    error = LiquidGlassScheduleColors.danger,
    onError = Color(0xFF2A0710),
)

@Composable
fun WorkScheduleTheme(
    themeMode: ThemeMode,
    systemDark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current

    val (colorScheme, scheduleColors) = when (themeMode) {
        ThemeMode.LIGHT -> AppLightColorScheme to LightScheduleColors
        ThemeMode.DARK -> AppDarkColorScheme to DarkScheduleColors
        ThemeMode.AUTO -> if (systemDark) {
            AppDarkColorScheme to DarkScheduleColors
        } else {
            AppLightColorScheme to LightScheduleColors
        }
        ThemeMode.MATERIAL_YOU -> {
            val dynamicScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (systemDark) FallbackMaterialYouDark else FallbackMaterialYouLight
            }
            dynamicScheme to materialYouScheduleColors(dynamicScheme, systemDark)
        }
        ThemeMode.LIQUID_GLASS -> LiquidGlassColorScheme to LiquidGlassScheduleColors
    }

    val colorSpec = tween<Color>(durationMillis = 320, easing = FastOutSlowInEasing)
    val animBg by animateColorAsState(scheduleColors.bg, colorSpec, label = "theme_bg")
    val animCard by animateColorAsState(scheduleColors.card, colorSpec, label = "theme_card")
    val animCardSub by animateColorAsState(scheduleColors.cardSub, colorSpec, label = "theme_card_sub")
    val animText by animateColorAsState(scheduleColors.text, colorSpec, label = "theme_text")
    val animMuted by animateColorAsState(scheduleColors.muted, colorSpec, label = "theme_muted")
    val animBorder by animateColorAsState(scheduleColors.border, colorSpec, label = "theme_border")
    val animPrimary by animateColorAsState(scheduleColors.primary, colorSpec, label = "theme_primary")
    val animPrimarySoft by animateColorAsState(scheduleColors.primarySoft, colorSpec, label = "theme_primary_soft")
    val animDanger by animateColorAsState(scheduleColors.danger, colorSpec, label = "theme_danger")

    val animatedScheduleColors = scheduleColors.copy(
        bg = animBg,
        card = animCard,
        cardSub = animCardSub,
        text = animText,
        muted = animMuted,
        border = animBorder,
        primary = animPrimary,
        primarySoft = animPrimarySoft,
        danger = animDanger,
    )

    CompositionLocalProvider(LocalScheduleColors provides animatedScheduleColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
