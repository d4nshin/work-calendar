package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.model.AccentPalette
import com.example.model.CustomDayColor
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
    val lightDay: ShiftPalette,
    val darkDay: ShiftPalette,
    val amoledDay: ShiftPalette,
    val glassDay: ShiftPalette,
)

fun accentSpecFor(accent: AccentPalette): AccentSpec = when (accent) {
    AccentPalette.GRAPHITE -> AccentSpec(
        lightPrimary = Color(0xFF1C1D22),
        lightOnPrimary = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFFDCE0E8),
        darkOnPrimary = Color(0xFF0A0B0E),
        glassPrimary = Color(0xFFD8DCE5),
        glassOnPrimary = Color(0xFF0E1015),
        swatch = Color(0xFF4B5260),
        lightDay = ShiftPalette(
            bg = Color(0xFFE7E9EE),
            text = Color(0xFF1D2028),
            border = Color(0xFFB5BAC6),
        ),
        darkDay = ShiftPalette(
            bg = Color(0xFF23262F),
            text = Color(0xFFE6E9F0),
            border = Color(0xFF4C5364),
        ),
        amoledDay = ShiftPalette(
            bg = Color(0xFF15171D),
            text = Color(0xFFE6E9F0),
            border = Color(0xFF434959),
        ),
        glassDay = ShiftPalette(
            bg = Color(0x3894A0B8),
            text = Color(0xFFF1F4F9),
            border = Color(0x70CBD2E1),
        ),
    )
    AccentPalette.EMERALD -> AccentSpec(
        // Deep Ural Malachite
        lightPrimary = Color(0xFF0B6E4F),
        lightOnPrimary = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFF17A37A),
        darkOnPrimary = Color(0xFF021F17),
        glassPrimary = Color(0xFF2CC495),
        glassOnPrimary = Color(0xFF042118),
        swatch = Color(0xFF0D7C5A),
        lightDay = ShiftPalette(
            bg = Color(0xFFD7F2E8),
            text = Color(0xFF08543C),
            border = Color(0xFF63C3A3),
        ),
        darkDay = ShiftPalette(
            bg = Color(0xFF0C2E24),
            text = Color(0xFF6AE0BC),
            border = Color(0xFF1A7A5D),
        ),
        amoledDay = ShiftPalette(
            bg = Color(0xFF062119),
            text = Color(0xFF6AE0BC),
            border = Color(0xFF166A50),
        ),
        glassDay = ShiftPalette(
            bg = Color(0x3C0E8A63),
            text = Color(0xFFD9FFF2),
            border = Color(0x7541D6A8),
        ),
    )
    AccentPalette.AMBER -> AccentSpec(
        // Rich Honey-Cognac Amber
        lightPrimary = Color(0xFFB45309),
        lightOnPrimary = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFFE5921A),
        darkOnPrimary = Color(0xFF211102),
        glassPrimary = Color(0xFFF2AD42),
        glassOnPrimary = Color(0xFF241302),
        swatch = Color(0xFFD47A0E),
        lightDay = ShiftPalette(
            bg = Color(0xFFFAE9D2),
            text = Color(0xFF853C06),
            border = Color(0xFFE5A95E),
        ),
        darkDay = ShiftPalette(
            bg = Color(0xFF332009),
            text = Color(0xFFF7C97E),
            border = Color(0xFF9C5E13),
        ),
        amoledDay = ShiftPalette(
            bg = Color(0xFF241504),
            text = Color(0xFFF7C97E),
            border = Color(0xFF8A510E),
        ),
        glassDay = ShiftPalette(
            bg = Color(0x3CD97E12),
            text = Color(0xFFFFF1DB),
            border = Color(0x75F5B65B),
        ),
    )
    AccentPalette.INDIGO -> AccentSpec(
        // Deep Royal Sapphire
        lightPrimary = Color(0xFF2E2D88),
        lightOnPrimary = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFF6675F5),
        darkOnPrimary = Color(0xFFFFFFFF),
        glassPrimary = Color(0xFF8592FA),
        glassOnPrimary = Color(0xFF0B0E30),
        swatch = Color(0xFF3E4AD6),
        lightDay = ShiftPalette(
            bg = Color(0xFFDFE4FC),
            text = Color(0xFF232572),
            border = Color(0xFF8E9CF2),
        ),
        darkDay = ShiftPalette(
            bg = Color(0xFF161E46),
            text = Color(0xFFA9B4FF),
            border = Color(0xFF3D4DB8),
        ),
        amoledDay = ShiftPalette(
            bg = Color(0xFF0D1333),
            text = Color(0xFFA9B4FF),
            border = Color(0xFF32419E),
        ),
        glassDay = ShiftPalette(
            bg = Color(0x3E4352E0),
            text = Color(0xFFE8ECFF),
            border = Color(0x788F9CFC),
        ),
    )
    AccentPalette.AMETHYST -> AccentSpec(
        // Deep Noble Amethyst
        lightPrimary = Color(0xFF6D28D9),
        lightOnPrimary = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFFA855F7),
        darkOnPrimary = Color(0xFF1A062E),
        glassPrimary = Color(0xFFC084FC),
        glassOnPrimary = Color(0xFF1E0836),
        swatch = Color(0xFF8B3DFF),
        lightDay = ShiftPalette(
            bg = Color(0xFFECE0FD),
            text = Color(0xFF531CA8),
            border = Color(0xFFB78CF9),
        ),
        darkDay = ShiftPalette(
            bg = Color(0xFF281345),
            text = Color(0xFFD9B2FF),
            border = Color(0xFF6F35BA),
        ),
        amoledDay = ShiftPalette(
            bg = Color(0xFF1B0B33),
            text = Color(0xFFD9B2FF),
            border = Color(0xFF5D29A1),
        ),
        glassDay = ShiftPalette(
            bg = Color(0x3E8A3DF0),
            text = Color(0xFFF3E6FF),
            border = Color(0x78C78FFF),
        ),
    )
    AccentPalette.CORAL -> AccentSpec(
        // Deep Ruby in BOTH Light and Dark/AMOLED/Glass
        lightPrimary = Color(0xFF9F1239),
        lightOnPrimary = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFFE11D48),
        darkOnPrimary = Color(0xFFFFFFFF),
        glassPrimary = Color(0xFFF43F5E),
        glassOnPrimary = Color(0xFFFFFFFF),
        swatch = Color(0xFFBE123C),
        lightDay = ShiftPalette(
            bg = Color(0xFFFBDCE4),
            text = Color(0xFF881337),
            border = Color(0xFFE57A96),
        ),
        darkDay = ShiftPalette(
            bg = Color(0xFF3A0E1C),
            text = Color(0xFFFFA8BC),
            border = Color(0xFFA81C44),
        ),
        amoledDay = ShiftPalette(
            bg = Color(0xFF290712),
            text = Color(0xFFFFA8BC),
            border = Color(0xFF91153A),
        ),
        glassDay = ShiftPalette(
            bg = Color(0x40C81744),
            text = Color(0xFFFFE5EC),
            border = Color(0x7AF76582),
        ),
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
    val resolvedDay = when {
        isLiquidGlass -> spec.glassDay
        isAmoled -> spec.amoledDay
        isDark -> spec.darkDay
        else -> spec.lightDay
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
        day = resolvedDay,
    )
}

fun customDaySwatch(color: CustomDayColor): Color = when (color) {
    CustomDayColor.RUBY -> Color(0xFFBE123C)
    CustomDayColor.AMBER -> Color(0xFFD97706)
    CustomDayColor.GOLD -> Color(0xFFCA9A04)
    CustomDayColor.MALACHITE -> Color(0xFF0E8561)
    CustomDayColor.TEAL -> Color(0xFF0E7490)
    CustomDayColor.SAPPHIRE -> Color(0xFF3B52D4)
    CustomDayColor.AMETHYST -> Color(0xFF8B3DFF)
    CustomDayColor.GRAPHITE -> Color(0xFF525866)
}

fun customDayPalette(color: CustomDayColor, colors: ScheduleColors): ShiftPalette = when (color) {
    CustomDayColor.RUBY -> when {
        colors.isLiquidGlass -> ShiftPalette(Color(0x42C81744), Color(0xFFFFE5EC), Color(0x80F76582))
        colors.isAmoled -> ShiftPalette(Color(0xFF2B0813), Color(0xFFFFA8BC), Color(0xFF96183D))
        colors.isDark -> ShiftPalette(Color(0xFF3B101E), Color(0xFFFFB2C4), Color(0xFFAD1E47))
        else -> ShiftPalette(Color(0xFFFBDCE4), Color(0xFF881337), Color(0xFFE57A96))
    }
    CustomDayColor.AMBER -> when {
        colors.isLiquidGlass -> ShiftPalette(Color(0x40D97E12), Color(0xFFFFF1DB), Color(0x80F5B65B))
        colors.isAmoled -> ShiftPalette(Color(0xFF261605), Color(0xFFF7C97E), Color(0xFF8F5410))
        colors.isDark -> ShiftPalette(Color(0xFF36210A), Color(0xFFFAD393), Color(0xFFA36214))
        else -> ShiftPalette(Color(0xFFFAE9D2), Color(0xFF853C06), Color(0xFFE5A95E))
    }
    CustomDayColor.GOLD -> when {
        colors.isLiquidGlass -> ShiftPalette(Color(0x3ECAA008), Color(0xFFFEF9D7), Color(0x80F4D35E))
        colors.isAmoled -> ShiftPalette(Color(0xFF241D04), Color(0xFFFCE277), Color(0xFF856B0C))
        colors.isDark -> ShiftPalette(Color(0xFF332908), Color(0xFFFDE88F), Color(0xFF9A7D12))
        else -> ShiftPalette(Color(0xFFFCF3CF), Color(0xFF755704), Color(0xFFE2C353))
    }
    CustomDayColor.MALACHITE -> when {
        colors.isLiquidGlass -> ShiftPalette(Color(0x400E8A63), Color(0xFFD9FFF2), Color(0x8041D6A8))
        colors.isAmoled -> ShiftPalette(Color(0xFF062219), Color(0xFF6AE0BC), Color(0xFF166E53))
        colors.isDark -> ShiftPalette(Color(0xFF0D3025), Color(0xFF7BE8C6), Color(0xFF1B8062))
        else -> ShiftPalette(Color(0xFFD7F2E8), Color(0xFF08543C), Color(0xFF63C3A3))
    }
    CustomDayColor.TEAL -> when {
        colors.isLiquidGlass -> ShiftPalette(Color(0x400E85A1), Color(0xFFE0FAFF), Color(0x804DD0E1))
        colors.isAmoled -> ShiftPalette(Color(0xFF062129), Color(0xFF74DCEB), Color(0xFF12657A))
        colors.isDark -> ShiftPalette(Color(0xFF0B2E38), Color(0xFF8AE3F0), Color(0xFF187A91))
        else -> ShiftPalette(Color(0xFFD6F1F7), Color(0xFF0E5366), Color(0xFF66C1D4))
    }
    CustomDayColor.SAPPHIRE -> when {
        colors.isLiquidGlass -> ShiftPalette(Color(0x403E52DE), Color(0xFFE8ECFF), Color(0x808F9CFC))
        colors.isAmoled -> ShiftPalette(Color(0xFF0D1436), Color(0xFFA9B4FF), Color(0xFF3343A3))
        colors.isDark -> ShiftPalette(Color(0xFF16204A), Color(0xFFB5BFFF), Color(0xFF4052BD))
        else -> ShiftPalette(Color(0xFFDFE4FC), Color(0xFF232572), Color(0xFF8E9CF2))
    }
    CustomDayColor.AMETHYST -> when {
        colors.isLiquidGlass -> ShiftPalette(Color(0x428A3DF0), Color(0xFFF3E6FF), Color(0x80C78FFF))
        colors.isAmoled -> ShiftPalette(Color(0xFF1C0C36), Color(0xFFD9B2FF), Color(0xFF602AA6))
        colors.isDark -> ShiftPalette(Color(0xFF291447), Color(0xFFE0BFFF), Color(0xFF7437C2))
        else -> ShiftPalette(Color(0xFFECE0FD), Color(0xFF531CA8), Color(0xFFB78CF9))
    }
    CustomDayColor.GRAPHITE -> when {
        colors.isLiquidGlass -> ShiftPalette(Color(0x3C7C8596), Color(0xFFF1F4F9), Color(0x78C2C9D6))
        colors.isAmoled -> ShiftPalette(Color(0xFF16181F), Color(0xFFDDE1EA), Color(0xFF464D5E))
        colors.isDark -> ShiftPalette(Color(0xFF242832), Color(0xFFE4E8F0), Color(0xFF525A6D))
        else -> ShiftPalette(Color(0xFFE6E8ED), Color(0xFF262A34), Color(0xFFB0B6C2))
    }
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
        bg = Color(0xFFE7E9EE),
        text = Color(0xFF1D2028),
        border = Color(0xFFB5BAC6),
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
    primary = Color(0xFFDCE0E8),
    onPrimary = Color(0xFF0A0B0E),
    primarySoft = Color(0x2EDCE0E8),
    danger = Color(0xFFF87171),
    day = ShiftPalette(
        bg = Color(0xFF23262F),
        text = Color(0xFFE6E9F0),
        border = Color(0xFF4C5364),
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
    primary = Color(0xFFDCE0E8),
    onPrimary = Color(0xFF0A0B0E),
    primarySoft = Color(0x28DCE0E8),
    danger = Color(0xFFF87171),
    day = ShiftPalette(
        bg = Color(0xFF15171D),
        text = Color(0xFFE6E9F0),
        border = Color(0xFF434959),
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
 * Neutral smoky-titanium Liquid Glass palette with stained-glass mosaic facets.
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
    primary = Color(0xFFD8DCE5),
    onPrimary = Color(0xFF0E1015),
    primarySoft = Color(0x36D8DCE5),
    danger = Color(0xFFFB7185),
    day = ShiftPalette(
        bg = Color(0x3894A0B8),
        text = Color(0xFFF1F4F9),
        border = Color(0x70CBD2E1),
    ),
    night = ShiftPalette(
        bg = Color(0x3C7C5CFA),
        text = Color(0xFFF0EBFF),
        border = Color(0x76B49CFF),
    ),
    full = ShiftPalette(
        bg = Color(0x3A16B4CF),
        text = Color(0xFFE6FCFF),
        border = Color(0x746CE5F5),
    ),
    extra = ShiftPalette(
        bg = Color(0x3CE08E10),
        text = Color(0xFFFFF5DF),
        border = Color(0x76FAC86B),
    ),
    sleep = ShiftPalette(
        bg = Color(0x24BAC4D4),
        text = Color(0xFFE2E8F0),
        border = Color(0x52D2DAE6),
    ),
    off = ShiftPalette(
        bg = Color(0x14FFFFFF),
        text = Color(0xFFBDC4D0),
        border = Color(0x30FFFFFF),
    ),
    vacation = ShiftPalette(
        bg = Color(0x3A0E9F6E),
        text = Color(0xFFE5FFF4),
        border = Color(0x746EE7B7),
    ),
    sick = ShiftPalette(
        bg = Color(0x3CE0314B),
        text = Color(0xFFFFEBEF),
        border = Color(0x76FA8798),
    ),
    holiday = ShiftPalette(
        bg = Color(0xDCEF233C),
        text = Color(0xFFFFFFFF),
        border = Color(0xFFFF96A8),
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
