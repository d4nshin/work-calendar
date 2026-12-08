package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.model.AccentPalette
import com.example.model.ThemeMode

@Immutable
data class ShiftPalette(
    val bg: Color,
    val text: Color,
    val border: Color,
)

@Immutable
data class ScheduleColors(
    val isDark: Boolean,
    val isAmoled: Boolean = false,
    val isLiquidGlass: Boolean = false,
    val bg: Color,
    val card: Color,
    val cardSub: Color,
    val text: Color,
    val muted: Color,
    val border: Color,
    val primary: Color,
    val onPrimary: Color,
    val primarySoft: Color,
    val danger: Color,
    val day: ShiftPalette,
    val night: ShiftPalette,
    val full: ShiftPalette,
    val extra: ShiftPalette,
    val sleep: ShiftPalette,
    val off: ShiftPalette,
    val vacation: ShiftPalette,
    val sick: ShiftPalette,
    val holiday: ShiftPalette,
    val noteDot: Color,
    val sharedDot: Color,
    val customHr: Color,
)

@Immutable
data class AccentSpec(
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val glassPrimary: Color,
    val glassOnPrimary: Color,
    val swatch: Color,
)

fun accentSpecFor(accent: AccentPalette): AccentSpec = when (accent) {
    AccentPalette.GRAPHITE -> AccentSpec(
        lightPrimary = Color(0xFF1C1D22),
        lightOnPrimary = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFFE4E4E7),
        darkOnPrimary = Color(0xFF09090B),
        glassPrimary = Color(0xFFD6DAE2),
        glassOnPrimary = Color(0xFF0E1015),
        swatch = Color(0xFF525866),
    )
    AccentPalette.EMERALD -> AccentSpec(
        lightPrimary = Color(0xFF059669),
        lightOnPrimary = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFF10B981),
        darkOnPrimary = Color(0xFF032018),
        glassPrimary = Color(0xFF34D399),
        glassOnPrimary = Color(0xFF05241A),
        swatch = Color(0xFF10B981),
    )
    AccentPalette.AMBER -> AccentSpec(
        lightPrimary = Color(0xFFC26D0A),
        lightOnPrimary = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFFF59E0B),
        darkOnPrimary = Color(0xFF231302),
        glassPrimary = Color(0xFFFBBF24),
        glassOnPrimary = Color(0xFF241403),
        swatch = Color(0xFFF59E0B),
    )
    AccentPalette.INDIGO -> AccentSpec(
        lightPrimary = Color(0xFF4338CA),
        lightOnPrimary = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFF818CF8),
        darkOnPrimary = Color(0xFF0F1035),
        glassPrimary = Color(0xFF8E97FA),
        glassOnPrimary = Color(0xFF0E1033),
        swatch = Color(0xFF6366F1),
    )
    AccentPalette.TEAL -> AccentSpec(
        lightPrimary = Color(0xFF0F766E),
        lightOnPrimary = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFF2DD4BF),
        darkOnPrimary = Color(0xFF04221F),
        glassPrimary = Color(0xFF5EEAD4),
        glassOnPrimary = Color(0xFF052421),
        swatch = Color(0xFF14B8A6),
    )
    AccentPalette.CORAL -> AccentSpec(
        lightPrimary = Color(0xFFD9483B),
        lightOnPrimary = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFFFB7185),
        darkOnPrimary = Color(0xFF2A060F),
        glassPrimary = Color(0xFFFDA4AF),
        glassOnPrimary = Color(0xFF290710),
        swatch = Color(0xFFF43F5E),
    )
}

fun ScheduleColors.withAccent(accent: AccentPalette): ScheduleColors {
    val spec = accentSpecFor(accent)
    val resolvedPrimary = when {
        isLiquidGlass -> spec.glassPrimary
        isDark -> spec.darkPrimary
        else -> spec.lightPrimary
    }
    val resolvedOnPrimary = when {
        isLiquidGlass -> spec.glassOnPrimary
        isDark -> spec.darkOnPrimary
        else -> spec.lightOnPrimary
    }
    val softAlpha = when {
        isLiquidGlass -> 0.22f
        isAmoled -> 0.16f
        isDark -> 0.18f
        else -> 0.11f
    }
    return copy(
        primary = resolvedPrimary,
        onPrimary = resolvedOnPrimary,
        primarySoft = resolvedPrimary.copy(alpha = softAlpha),
    )
}

/**
 * Warm-paper architectural Light palette — distinct from generic Google grey/blue.
 */
val LightScheduleColors = ScheduleColors(
    isDark = false,
    isAmoled = false,
    isLiquidGlass = false,
    bg = Color(0xFFF6F5F1),
    card = Color(0xFFFFFFFF),
    cardSub = Color(0xFFF1EFE9),
    text = Color(0xFF141518),
    muted = Color(0xFF686B74),
    border = Color(0xFFE3E0D7),
    primary = Color(0xFF1C1D22),
    onPrimary = Color(0xFFFFFFFF),
    primarySoft = Color(0x1C1C1D22),
    danger = Color(0xFFDC2626),
    day = ShiftPalette(
        bg = Color(0xFFDBEAFE),
        text = Color(0xFF1E40AF),
        border = Color(0xFF93C5FD),
    ),
    night = ShiftPalette(
        bg = Color(0xFFEDE9FE),
        text = Color(0xFF5B21B6),
        border = Color(0xFFC4B5FD),
    ),
    full = ShiftPalette(
        bg = Color(0xFFCFFAFE),
        text = Color(0xFF155E75),
        border = Color(0xFF67E8F9),
    ),
    extra = ShiftPalette(
        bg = Color(0xFFFEF3C7),
        text = Color(0xFF92400E),
        border = Color(0xFFFCD34D),
    ),
    sleep = ShiftPalette(
        bg = Color(0xFFE7E5E0),
        text = Color(0xFF4B505C),
        border = Color(0xFFD2CFC6),
    ),
    off = ShiftPalette(
        bg = Color(0xFFFAF9F6),
        text = Color(0xFF9A9DA6),
        border = Color(0xFFE8E5DC),
    ),
    vacation = ShiftPalette(
        bg = Color(0xFFDCFCE7),
        text = Color(0xFF166534),
        border = Color(0xFF86EFAC),
    ),
    sick = ShiftPalette(
        bg = Color(0xFFFEE2E2),
        text = Color(0xFF991B1B),
        border = Color(0xFFFCA5A5),
    ),
    holiday = ShiftPalette(
        bg = Color(0xFFEF233C),
        text = Color(0xFFFFFFFF),
        border = Color(0xFFB91C1C),
    ),
    noteDot = Color(0xFFD97706),
    sharedDot = Color(0xFF059669),
    customHr = Color(0xFFDC2626),
)

/**
 * Neutral charcoal-graphite Dark palette — calm, executive, high legibility.
 */
val DarkScheduleColors = ScheduleColors(
    isDark = true,
    isAmoled = false,
    isLiquidGlass = false,
    bg = Color(0xFF101114),
    card = Color(0xFF181A1F),
    cardSub = Color(0xFF131519),
    text = Color(0xFFF3F4F6),
    muted = Color(0xFF9398A6),
    border = Color(0xFF282B34),
    primary = Color(0xFFE4E4E7),
    onPrimary = Color(0xFF09090B),
    primarySoft = Color(0x2EE4E4E7),
    danger = Color(0xFFF87171),
    day = ShiftPalette(
        bg = Color(0xFF172544),
        text = Color(0xFF93C5FD),
        border = Color(0xFF254B9E),
    ),
    night = ShiftPalette(
        bg = Color(0xFF27154B),
        text = Color(0xFFC4B5FD),
        border = Color(0xFF5B32B0),
    ),
    full = ShiftPalette(
        bg = Color(0xFF0B2F3D),
        text = Color(0xFF67E8F9),
        border = Color(0xFF156580),
    ),
    extra = ShiftPalette(
        bg = Color(0xFF3A1F07),
        text = Color(0xFFFCD34D),
        border = Color(0xFFA16207),
    ),
    sleep = ShiftPalette(
        bg = Color(0xFF20232B),
        text = Color(0xFFCBD5E1),
        border = Color(0xFF3B404E),
    ),
    off = ShiftPalette(
        bg = Color(0xFF14161B),
        text = Color(0xFF686E7D),
        border = Color(0xFF22252E),
    ),
    vacation = ShiftPalette(
        bg = Color(0xFF082D19),
        text = Color(0xFF86EFAC),
        border = Color(0xFF15803D),
    ),
    sick = ShiftPalette(
        bg = Color(0xFF3F1012),
        text = Color(0xFFFCA5A5),
        border = Color(0xFFB91C1C),
    ),
    holiday = ShiftPalette(
        bg = Color(0xFFDC2626),
        text = Color(0xFFFFFFFF),
        border = Color(0xFFFF6B6B),
    ),
    noteDot = Color(0xFFF59E0B),
    sharedDot = Color(0xFF10B981),
    customHr = Color(0xFFFB923C),
)

/**
 * True-Black AMOLED palette — pure #000000 background, crisp 1dp graphite borders,
 * recessed off-days so working shifts stand out cleanly at night without harsh glare.
 */
val AmoledScheduleColors = ScheduleColors(
    isDark = true,
    isAmoled = true,
    isLiquidGlass = false,
    bg = Color(0xFF000000),
    card = Color(0xFF060709),
    cardSub = Color(0xFF0B0C10),
    text = Color(0xFFF5F6F8),
    muted = Color(0xFF8C92A0),
    border = Color(0xFF20232B),
    primary = Color(0xFFE4E4E7),
    onPrimary = Color(0xFF09090B),
    primarySoft = Color(0x28E4E4E7),
    danger = Color(0xFFF87171),
    day = ShiftPalette(
        bg = Color(0xFF0D1A33),
        text = Color(0xFF93C5FD),
        border = Color(0xFF234794),
    ),
    night = ShiftPalette(
        bg = Color(0xFF1D0E3B),
        text = Color(0xFFC4B5FD),
        border = Color(0xFF5630A6),
    ),
    full = ShiftPalette(
        bg = Color(0xFF062531),
        text = Color(0xFF67E8F9),
        border = Color(0xFF115E75),
    ),
    extra = ShiftPalette(
        bg = Color(0xFF2D1604),
        text = Color(0xFFFCD34D),
        border = Color(0xFF9A5B06),
    ),
    sleep = ShiftPalette(
        bg = Color(0xFF13151B),
        text = Color(0xFFCBD5E1),
        border = Color(0xFF2E3340),
    ),
    off = ShiftPalette(
        bg = Color(0xFF030406),
        text = Color(0xFF525866),
        border = Color(0xFF15171E),
    ),
    vacation = ShiftPalette(
        bg = Color(0xFF052312),
        text = Color(0xFF86EFAC),
        border = Color(0xFF147236),
    ),
    sick = ShiftPalette(
        bg = Color(0xFF330A0C),
        text = Color(0xFFFCA5A5),
        border = Color(0xFFA81D22),
    ),
    holiday = ShiftPalette(
        bg = Color(0xFFDC2626),
        text = Color(0xFFFFFFFF),
        border = Color(0xFFFF6B6B),
    ),
    noteDot = Color(0xFFF59E0B),
    sharedDot = Color(0xFF10B981),
    customHr = Color(0xFFFB923C),
)

/**
 * Neutral smoky-titanium Liquid Glass palette — calm executive frosted glass
 * without distracting cyan neon glare.
 */
val LiquidGlassScheduleColors = ScheduleColors(
    isDark = true,
    isAmoled = false,
    isLiquidGlass = true,
    bg = Color(0xFF0F1116),
    card = Color(0x2E181B22),
    cardSub = Color(0x1CFFFFFF),
    text = Color(0xFFF4F5F7),
    muted = Color(0xFFB5BCC8),
    border = Color(0x42FFFFFF),
    primary = Color(0xFFD6DAE2),
    onPrimary = Color(0xFF0E1015),
    primarySoft = Color(0x36D6DAE2),
    danger = Color(0xFFFB7185),
    day = ShiftPalette(
        bg = Color(0x303B82F6),
        text = Color(0xFFDBEAFE),
        border = Color(0x6693C5FD),
    ),
    night = ShiftPalette(
        bg = Color(0x36818CF8),
        text = Color(0xFFEEF2FF),
        border = Color(0x66A5B4FC),
    ),
    full = ShiftPalette(
        bg = Color(0x3222D3EE),
        text = Color(0xFFECFEFF),
        border = Color(0x6667E8F9),
    ),
    extra = ShiftPalette(
        bg = Color(0x36F59E0B),
        text = Color(0xFFFFFBEB),
        border = Color(0x66FCD34D),
    ),
    sleep = ShiftPalette(
        bg = Color(0x20CBD5E1),
        text = Color(0xFFE2E8F0),
        border = Color(0x46E2E8F0),
    ),
    off = ShiftPalette(
        bg = Color(0x12FFFFFF),
        text = Color(0xFFBDC4D0),
        border = Color(0x2BFFFFFF),
    ),
    vacation = ShiftPalette(
        bg = Color(0x3210B981),
        text = Color(0xFFECFDF5),
        border = Color(0x666EE7B7),
    ),
    sick = ShiftPalette(
        bg = Color(0x36EF4444),
        text = Color(0xFFFEF2F2),
        border = Color(0x66FCA5A5),
    ),
    holiday = ShiftPalette(
        bg = Color(0xD9EF233C),
        text = Color(0xFFFFFFFF),
        border = Color(0xFFFF8FA3),
    ),
    noteDot = Color(0xFFFBBF24),
    sharedDot = Color(0xFF34D399),
    customHr = Color(0xFFFDBA74),
)

fun materialYouScheduleColors(scheme: ColorScheme, isDark: Boolean): ScheduleColors {
    val base = if (isDark) DarkScheduleColors else LightScheduleColors
    return base.copy(
        isDark = isDark,
        isAmoled = false,
        isLiquidGlass = false,
        bg = scheme.surfaceContainerLowest,
        card = scheme.surfaceContainerLow,
        cardSub = scheme.surfaceContainer,
        text = scheme.onSurface,
        muted = scheme.onSurfaceVariant,
        border = scheme.outlineVariant,
        primary = scheme.primary,
        onPrimary = scheme.onPrimary,
        primarySoft = scheme.primaryContainer.copy(alpha = if (isDark) 0.45f else 0.72f),
        danger = scheme.error,
        day = ShiftPalette(
            bg = scheme.primaryContainer,
            text = scheme.onPrimaryContainer,
            border = scheme.primary.copy(alpha = 0.45f),
        ),
        night = ShiftPalette(
            bg = scheme.tertiaryContainer,
            text = scheme.onTertiaryContainer,
            border = scheme.tertiary.copy(alpha = 0.45f),
        ),
        off = ShiftPalette(
            bg = scheme.surfaceContainerHigh.copy(alpha = 0.65f),
            text = scheme.onSurfaceVariant,
            border = scheme.outlineVariant,
        ),
    )
}

fun resolveStaticScheduleColors(
    themeMode: ThemeMode,
    accentPalette: AccentPalette,
    systemDark: Boolean,
): ScheduleColors = when (themeMode) {
    ThemeMode.LIGHT -> LightScheduleColors.withAccent(accentPalette)
    ThemeMode.DARK -> DarkScheduleColors.withAccent(accentPalette)
    ThemeMode.AMOLED -> AmoledScheduleColors.withAccent(accentPalette)
    ThemeMode.LIQUID_GLASS -> LiquidGlassScheduleColors.withAccent(accentPalette)
    ThemeMode.AUTO -> (if (systemDark) DarkScheduleColors else LightScheduleColors).withAccent(accentPalette)
    ThemeMode.MATERIAL_YOU -> (if (systemDark) DarkScheduleColors else LightScheduleColors).withAccent(accentPalette)
}
