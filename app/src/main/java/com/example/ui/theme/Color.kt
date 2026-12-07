package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class ShiftPalette(
    val bg: Color,
    val text: Color,
    val border: Color,
)

@Immutable
data class ScheduleColors(
    val isDark: Boolean,
    val isLiquidGlass: Boolean = false,
    val bg: Color,
    val card: Color,
    val cardSub: Color,
    val text: Color,
    val muted: Color,
    val border: Color,
    val primary: Color,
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

val LightScheduleColors = ScheduleColors(
    isDark = false,
    bg = Color(0xFFF3F4F6),
    card = Color(0xFFFFFFFF),
    cardSub = Color(0xFFF8FAFC),
    text = Color(0xFF111827),
    muted = Color(0xFF6B7280),
    border = Color(0xFFE5E7EB),
    primary = Color(0xFF2563EB),
    primarySoft = Color(0x1F2563EB),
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
        bg = Color(0xFFE2E8F0),
        text = Color(0xFF475569),
        border = Color(0xFFCBD5E1),
    ),
    off = ShiftPalette(
        bg = Color(0xFFF9FAFB),
        text = Color(0xFF9CA3AF),
        border = Color(0xFFE5E7EB),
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
    noteDot = Color(0xFFF59E0B),
    sharedDot = Color(0xFF10B981),
    customHr = Color(0xFFDC2626),
)

val DarkScheduleColors = ScheduleColors(
    isDark = true,
    bg = Color(0xFF0F172A),
    card = Color(0xFF1E293B),
    cardSub = Color(0xFF0F172A),
    text = Color(0xFFF1F5F9),
    muted = Color(0xFF94A3B8),
    border = Color(0xFF334155),
    primary = Color(0xFF3B82F6),
    primarySoft = Color(0x333B82F6),
    danger = Color(0xFFF87171),
    day = ShiftPalette(
        bg = Color(0xFF172554),
        text = Color(0xFF93C5FD),
        border = Color(0xFF1D4ED8),
    ),
    night = ShiftPalette(
        bg = Color(0xFF2E1065),
        text = Color(0xFFC4B5FD),
        border = Color(0xFF6D28D9),
    ),
    full = ShiftPalette(
        bg = Color(0xFF083344),
        text = Color(0xFF67E8F9),
        border = Color(0xFF0E7490),
    ),
    extra = ShiftPalette(
        bg = Color(0xFF451A03),
        text = Color(0xFFFCD34D),
        border = Color(0xFFB45309),
    ),
    sleep = ShiftPalette(
        bg = Color(0xFF1E293B),
        text = Color(0xFFCBD5E1),
        border = Color(0xFF475569),
    ),
    off = ShiftPalette(
        bg = Color(0xFF162032),
        text = Color(0xFF64748B),
        border = Color(0xFF253349),
    ),
    vacation = ShiftPalette(
        bg = Color(0xFF052E16),
        text = Color(0xFF86EFAC),
        border = Color(0xFF15803D),
    ),
    sick = ShiftPalette(
        bg = Color(0xFF450A0A),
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

val LiquidGlassScheduleColors = ScheduleColors(
    isDark = true,
    isLiquidGlass = true,
    bg = Color(0xFF141822),
    card = Color(0x261B2230),
    cardSub = Color(0x1EFFFFFF),
    text = Color(0xFFF8FAFC),
    muted = Color(0xFFCBD5E1),
    border = Color(0x5CFFFFFF),
    primary = Color(0xFF38BDF8),
    primarySoft = Color(0x3638BDF8),
    danger = Color(0xFFFB7185),
    day = ShiftPalette(
        bg = Color(0x3638BDF8),
        text = Color(0xFFF0F9FF),
        border = Color(0x787DD3FC),
    ),
    night = ShiftPalette(
        bg = Color(0x3D818CF8),
        text = Color(0xFFEEF2FF),
        border = Color(0x70A5B4FC),
    ),
    full = ShiftPalette(
        bg = Color(0x3B22D3EE),
        text = Color(0xFFECFEFF),
        border = Color(0x7567E8F9),
    ),
    extra = ShiftPalette(
        bg = Color(0x3DF59E0B),
        text = Color(0xFFFFFBEB),
        border = Color(0x75FCD34D),
    ),
    sleep = ShiftPalette(
        bg = Color(0x24CBD5E1),
        text = Color(0xFFF1F5F9),
        border = Color(0x52E2E8F0),
    ),
    off = ShiftPalette(
        bg = Color(0x16FFFFFF),
        text = Color(0xFFDCE4F0),
        border = Color(0x36FFFFFF),
    ),
    vacation = ShiftPalette(
        bg = Color(0x3B10B981),
        text = Color(0xFFECFDF5),
        border = Color(0x706EE7B7),
    ),
    sick = ShiftPalette(
        bg = Color(0x3DEF4444),
        text = Color(0xFFFEF2F2),
        border = Color(0x70FCA5A5),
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
        isLiquidGlass = false,
        bg = scheme.surfaceContainerLowest,
        card = scheme.surfaceContainerLow,
        cardSub = scheme.surfaceContainer,
        text = scheme.onSurface,
        muted = scheme.onSurfaceVariant,
        border = scheme.outlineVariant,
        primary = scheme.primary,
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
