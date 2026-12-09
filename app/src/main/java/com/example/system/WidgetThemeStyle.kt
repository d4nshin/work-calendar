package com.example.system

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.graphics.toArgb
import com.example.R
import com.example.model.PersistedAppState
import com.example.model.ResolvedDay
import com.example.model.ShiftType
import com.example.model.ThemeMode
import com.example.model.paletteFor
import com.example.ui.theme.ScheduleColors
import com.example.ui.theme.resolveStaticScheduleColors

internal data class WidgetVisualStyle(
    val bgDrawableRes: Int,
    val chipDrawableRes: Int,
    val titleColor: Int,
    val mutedColor: Int,
    val accentColor: Int,
    val colors: ScheduleColors,
) {
    fun shiftColor(type: ShiftType): Int = when (type) {
        ShiftType.OFF -> mutedColor
        ShiftType.HOLIDAY -> colors.danger.toArgb()
        else -> colors.paletteFor(type).text.toArgb()
    }

    fun shiftColor(day: ResolvedDay): Int = when (day.type) {
        ShiftType.OFF -> mutedColor
        ShiftType.HOLIDAY -> colors.danger.toArgb()
        else -> colors.paletteFor(day).text.toArgb()
    }
}

internal object WidgetThemeStyle {
    fun resolve(context: Context, state: PersistedAppState): WidgetVisualStyle {
        val uiNightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val systemDark = uiNightMask == Configuration.UI_MODE_NIGHT_YES
        val colors = resolveStaticScheduleColors(
            themeMode = state.themeMode,
            accentPalette = state.accentPalette,
            systemDark = systemDark,
        )

        val (bgRes, chipRes) = when (state.themeMode) {
            ThemeMode.AMOLED -> R.drawable.widget_bg_amoled to R.drawable.widget_chip_bg_amoled
            ThemeMode.LIQUID_GLASS -> R.drawable.widget_bg_glass to R.drawable.widget_chip_bg_glass
            ThemeMode.LIGHT -> R.drawable.widget_bg_light to R.drawable.widget_chip_bg_light
            ThemeMode.DARK -> R.drawable.widget_bg to R.drawable.widget_chip_bg
            ThemeMode.AUTO, ThemeMode.MATERIAL_YOU -> if (systemDark) {
                R.drawable.widget_bg to R.drawable.widget_chip_bg
            } else {
                R.drawable.widget_bg_light to R.drawable.widget_chip_bg_light
            }
        }

        return WidgetVisualStyle(
            bgDrawableRes = bgRes,
            chipDrawableRes = chipRes,
            titleColor = colors.text.toArgb(),
            mutedColor = colors.muted.toArgb(),
            accentColor = colors.primary.toArgb(),
            colors = colors,
        )
    }
}
