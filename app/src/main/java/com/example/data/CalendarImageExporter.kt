package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.model.PersistedAppState
import com.example.model.ScheduleEngine
import com.example.model.ShiftType
import com.example.model.SimpleDate
import com.example.model.ThemeMode
import com.example.model.paletteFor
import com.example.ui.theme.AmoledScheduleColors
import com.example.ui.theme.DarkScheduleColors
import com.example.ui.theme.LightScheduleColors
import com.example.ui.theme.ScheduleColors
import com.example.ui.theme.withAccent
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt

enum class CalendarImagePreset(val labelRu: String) {
    FULL("Полный"),
    OFF_ONLY("Только вых."),
    WEEKLY("По неделям"),
}

enum class DayDisplayMode(val labelRu: String) {
    ALL_SHIFTS("Все смены"),
    BUSY_FREE("Занят / Свободен"),
    OFF_ONLY("Только выходные"),
}

enum class WeeklySummaryColumn(val labelRu: String) {
    NONE("Нет"),
    HOURS("Часы"),
    SHIFTS("Смены"),
    BOTH("Ч + см."),
}

enum class ImageThemeChoice(val labelRu: String) {
    MATCH_APP("Как в прил."),
    LIGHT("Светлая"),
    DARK("Тёмная"),
    AMOLED("AMOLED"),
}

data class CalendarImageConfig(
    val preset: CalendarImagePreset = CalendarImagePreset.FULL,
    val dayMode: DayDisplayMode = DayDisplayMode.ALL_SHIFTS,
    val showPeriodHours: Boolean = true,
    val showCellHours: Boolean = true,
    val weeklyColumn: WeeklySummaryColumn = WeeklySummaryColumn.NONE,
    val showHolidays: Boolean = true,
    val showSharedOff: Boolean = true,
    val themeChoice: ImageThemeChoice = ImageThemeChoice.MATCH_APP,
    val customTitle: String = "",
    val showBranding: Boolean = true,
) {
    fun applyPreset(target: CalendarImagePreset): CalendarImageConfig = when (target) {
        CalendarImagePreset.FULL -> copy(
            preset = target,
            dayMode = DayDisplayMode.ALL_SHIFTS,
            showCellHours = true,
            weeklyColumn = WeeklySummaryColumn.NONE,
        )
        CalendarImagePreset.OFF_ONLY -> copy(
            preset = target,
            dayMode = DayDisplayMode.OFF_ONLY,
            showCellHours = false,
            weeklyColumn = WeeklySummaryColumn.NONE,
        )
        CalendarImagePreset.WEEKLY -> copy(
            preset = target,
            dayMode = DayDisplayMode.ALL_SHIFTS,
            showCellHours = true,
            weeklyColumn = WeeklySummaryColumn.BOTH,
        )
    }
}

object CalendarImageExporter {

    fun resolveColorsForImage(
        choice: ImageThemeChoice,
        appColors: ScheduleColors,
        state: PersistedAppState,
    ): ScheduleColors = when (choice) {
        ImageThemeChoice.MATCH_APP -> if (appColors.isLiquidGlass) {
            DarkScheduleColors.withAccent(state.accentPalette)
        } else {
            appColors
        }
        ImageThemeChoice.LIGHT -> LightScheduleColors.withAccent(state.accentPalette)
        ImageThemeChoice.DARK -> DarkScheduleColors.withAccent(state.accentPalette)
        ImageThemeChoice.AMOLED -> AmoledScheduleColors.withAccent(state.accentPalette)
    }

    fun renderMonthBitmap(
        year: Int,
        month: Int,
        state: PersistedAppState,
        today: SimpleDate,
        config: CalendarImageConfig,
        colors: ScheduleColors,
        widthPx: Int = 1080,
    ): Bitmap {
        val effectiveState = state.copy(showHolidays = config.showHolidays)
        val weeks = ScheduleEngine.buildMonthWeeks(year, month, effectiveState, today)
        val stats = ScheduleEngine.computeMonthStats(year, month, effectiveState, today)
        val monthTitle = SimpleDate(year, month, 1).monthTitleRu()

        val scale = widthPx / 1080f
        fun dp(v: Float): Float = v * scale

        val padOuter = dp(44f)
        val headerHeight = dp(116f)
        val weekdayRowH = dp(44f)
        val cellGap = dp(10f)
        val rowCount = weeks.size.coerceAtLeast(4)

        val hasWeeklyCol = config.weeklyColumn != WeeklySummaryColumn.NONE
        val weeklyColW = if (hasWeeklyCol) dp(122f) else 0f
        val weeklyColGap = if (hasWeeklyCol) dp(12f) else 0f
        val contentWidth = widthPx - padOuter * 2f
        val gridWidth = contentWidth - weeklyColW - weeklyColGap
        val cellW = (gridWidth - cellGap * 6f) / 7f
        val cellH = dp(118f)

        val gridHeight = rowCount * cellH + (rowCount - 1) * cellGap
        val summaryHeight = if (config.showPeriodHours) dp(108f) else 0f
        val summaryGap = if (config.showPeriodHours) dp(24f) else 0f
        val legendHeight = dp(52f)
        val brandingHeight = if (config.showBranding) dp(42f) else dp(12f)

        val totalHeight = (
            padOuter +
                headerHeight +
                weekdayRowH +
                gridHeight +
                summaryGap +
                summaryHeight +
                dp(18f) +
                legendHeight +
                brandingHeight +
                padOuter
            ).roundToInt()

        val bitmap = Bitmap.createBitmap(widthPx, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.bg.toArgb()
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, widthPx.toFloat(), totalHeight.toFloat(), bgPaint)

        // Subtle inner card canvas frame
        val frameRect = RectF(dp(20f), dp(20f), widthPx - dp(20f), totalHeight - dp(20f))
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.card.toArgb()
            style = Paint.Style.FILL
        }
        val frameStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.border.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = dp(2f)
        }
        canvas.drawRoundRect(frameRect, dp(36f), dp(36f), framePaint)
        canvas.drawRoundRect(frameRect, dp(36f), dp(36f), frameStroke)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.text.toArgb()
            textSize = dp(44f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.muted.toArgb()
            textSize = dp(24f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val yHeaderTop = padOuter + dp(12f)
        val primaryTitle = config.customTitle.trim().ifEmpty { monthTitle }
        val secondarySubtitle = if (config.customTitle.trim().isNotEmpty()) {
            monthTitle
        } else {
            when (config.dayMode) {
                DayDisplayMode.ALL_SHIFTS -> "Рабочий график"
                DayDisplayMode.BUSY_FREE -> "Свободные и занятые дни"
                DayDisplayMode.OFF_ONLY -> "Выходные дни"
            }
        }

        canvas.drawText(primaryTitle, padOuter, yHeaderTop + dp(40f), titlePaint)
        canvas.drawText(secondarySubtitle, padOuter, yHeaderTop + dp(76f), subtitlePaint)

        // Top-right period hours badge when showPeriodHours is enabled
        if (config.showPeriodHours) {
            val badgeText = "${ScheduleEngine.formatHours(stats.totalHours)} ч • ${stats.workShifts} см."
            val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colors.onPrimary.toArgb()
                textSize = dp(24f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val textW = badgeTextPaint.measureText(badgeText)
            val badgePadH = dp(22f)
            val badgeW = textW + badgePadH * 2f
            val badgeH = dp(52f)
            val badgeRect = RectF(
                widthPx - padOuter - badgeW,
                yHeaderTop + dp(14f),
                widthPx - padOuter,
                yHeaderTop + dp(14f) + badgeH,
            )
            val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colors.primary.toArgb()
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(badgeRect, dp(16f), dp(16f), badgeFill)
            val fm = badgeTextPaint.fontMetrics
            val textY = badgeRect.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText(badgeText, badgeRect.left + badgePadH, textY, badgeTextPaint)
        }

        // Weekday header row
        val yWeekdays = padOuter + headerHeight
        val wdPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = dp(22f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        SimpleDate.WEEKDAYS_SHORT.forEachIndexed { idx, wd ->
            wdPaint.color = if (idx >= 5) colors.danger.toArgb() else colors.muted.toArgb()
            val cx = padOuter + idx * (cellW + cellGap) + cellW / 2f
            canvas.drawText(wd, cx, yWeekdays + dp(28f), wdPaint)
        }
        if (hasWeeklyCol) {
            wdPaint.color = colors.primary.toArgb()
            val cx = padOuter + gridWidth + weeklyColGap + weeklyColW / 2f
            val colTitle = when (config.weeklyColumn) {
                WeeklySummaryColumn.HOURS -> "Часы"
                WeeklySummaryColumn.SHIFTS -> "Смены"
                WeeklySummaryColumn.BOTH -> "Неделя"
                WeeklySummaryColumn.NONE -> ""
            }
            canvas.drawText(colTitle, cx, yWeekdays + dp(28f), wdPaint)
        }

        // Calendar grid rows
        val yGridTop = yWeekdays + weekdayRowH
        val cellBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val cellBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dp(2f)
        }
        val dayNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = dp(28f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val shiftCodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = dp(22f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val hoursPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = dp(18f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        val presentLegend = linkedMapOf<String, Int>()

        weeks.forEachIndexed { rowIdx, week ->
            val top = yGridTop + rowIdx * (cellH + cellGap)
            week.days.forEachIndexed { colIdx, day ->
                val left = padOuter + colIdx * (cellW + cellGap)
                val rect = RectF(left, top, left + cellW, top + cellH)
                val isFreeDay = !day.isEffectiveWorking
                val dayPalette = colors.paletteFor(day)

                if (!day.isOtherMonth) {
                    presentLegend.putIfAbsent(day.displayLabel, dayPalette.border.toArgb())
                }

                val alphaScale = if (day.isOtherMonth) 0.32f else 1f

                when (config.dayMode) {
                    DayDisplayMode.ALL_SHIFTS -> {
                        val pal = dayPalette
                        cellBgPaint.color = withAlpha(pal.bg.toArgb(), alphaScale)
                        cellBorderPaint.color = withAlpha(pal.border.toArgb(), alphaScale)
                        canvas.drawRoundRect(rect, dp(18f), dp(18f), cellBgPaint)
                        canvas.drawRoundRect(rect, dp(18f), dp(18f), cellBorderPaint)

                        dayNumPaint.color = withAlpha(
                            if (day.type == ShiftType.HOLIDAY) pal.text.toArgb()
                            else if (day.holidayName != null && config.showHolidays) colors.danger.toArgb()
                            else pal.text.toArgb(),
                            alphaScale,
                        )
                        canvas.drawText(day.date.day.toString(), rect.left + dp(12f), rect.top + dp(32f), dayNumPaint)

                        shiftCodePaint.color = withAlpha(pal.text.toArgb(), alphaScale)
                        val labelY = if (config.showCellHours && day.hours > 0.0) {
                            rect.centerY() + dp(14f)
                        } else {
                            rect.centerY() + dp(24f)
                        }
                        canvas.drawText(day.displayShortLabel, rect.centerX(), labelY, shiftCodePaint)

                        if (config.showCellHours && day.hours > 0.0) {
                            hoursPaint.color = withAlpha(pal.text.toArgb(), alphaScale * 0.85f)
                            canvas.drawText(
                                "${ScheduleEngine.formatHours(day.hours)}ч",
                                rect.centerX(),
                                rect.bottom - dp(14f),
                                hoursPaint,
                            )
                        }
                    }

                    DayDisplayMode.BUSY_FREE -> {
                        val pal = if (isFreeDay) colors.vacation else colors.off
                        cellBgPaint.color = withAlpha(pal.bg.toArgb(), alphaScale)
                        cellBorderPaint.color = withAlpha(pal.border.toArgb(), alphaScale)
                        canvas.drawRoundRect(rect, dp(18f), dp(18f), cellBgPaint)
                        canvas.drawRoundRect(rect, dp(18f), dp(18f), cellBorderPaint)

                        dayNumPaint.color = withAlpha(pal.text.toArgb(), alphaScale)
                        canvas.drawText(day.date.day.toString(), rect.left + dp(12f), rect.top + dp(32f), dayNumPaint)

                        shiftCodePaint.color = withAlpha(pal.text.toArgb(), alphaScale)
                        shiftCodePaint.textSize = dp(19f)
                        canvas.drawText(
                            if (isFreeDay) "Своб" else "Занят",
                            rect.centerX(),
                            rect.centerY() + dp(24f),
                            shiftCodePaint,
                        )
                        shiftCodePaint.textSize = dp(22f)
                    }

                    DayDisplayMode.OFF_ONLY -> {
                        val pal = if (isFreeDay) colors.vacation else colors.off
                        val cellAlpha = if (day.isOtherMonth) 0.25f else if (isFreeDay) 1f else 0.45f
                        cellBgPaint.color = withAlpha(pal.bg.toArgb(), cellAlpha)
                        cellBorderPaint.color = withAlpha(pal.border.toArgb(), cellAlpha)
                        canvas.drawRoundRect(rect, dp(18f), dp(18f), cellBgPaint)
                        canvas.drawRoundRect(rect, dp(18f), dp(18f), cellBorderPaint)

                        dayNumPaint.color = withAlpha(pal.text.toArgb(), cellAlpha)
                        canvas.drawText(day.date.day.toString(), rect.left + dp(12f), rect.top + dp(32f), dayNumPaint)

                        if (isFreeDay) {
                            shiftCodePaint.color = withAlpha(pal.text.toArgb(), alphaScale)
                            canvas.drawText("Вых", rect.centerX(), rect.centerY() + dp(24f), shiftCodePaint)
                        }
                    }
                }

                // Holiday & shared-off indicator dots in top-right of cell
                if (!day.isOtherMonth) {
                    var dotX = rect.right - dp(16f)
                    val dotY = rect.top + dp(20f)
                    if (config.showSharedOff && day.isSharedOff) {
                        dotPaint.color = colors.sharedDot.toArgb()
                        canvas.drawCircle(dotX, dotY, dp(5.5f), dotPaint)
                        dotX -= dp(14f)
                    }
                    if (config.showHolidays && day.holidayName != null && day.type != ShiftType.HOLIDAY) {
                        dotPaint.color = colors.danger.toArgb()
                        canvas.drawCircle(dotX, dotY, dp(5f), dotPaint)
                    }
                }
            }

            // Optional Weekly Summary Column on the right
            if (hasWeeklyCol) {
                val left = padOuter + gridWidth + weeklyColGap
                val rect = RectF(left, top, left + weeklyColW, top + cellH)
                cellBgPaint.color = colors.cardSub.toArgb()
                cellBorderPaint.color = colors.border.toArgb()
                canvas.drawRoundRect(rect, dp(18f), dp(18f), cellBgPaint)
                canvas.drawRoundRect(rect, dp(18f), dp(18f), cellBorderPaint)

                val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors.text.toArgb()
                    textSize = dp(24f)
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors.muted.toArgb()
                    textSize = dp(18f)
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                    textAlign = Paint.Align.CENTER
                }

                when (config.weeklyColumn) {
                    WeeklySummaryColumn.HOURS -> {
                        canvas.drawText(
                            "${ScheduleEngine.formatHours(week.totalHours)} ч",
                            rect.centerX(),
                            rect.centerY() + dp(8f),
                            mainPaint,
                        )
                    }
                    WeeklySummaryColumn.SHIFTS -> {
                        canvas.drawText(
                            "${week.workShifts} см.",
                            rect.centerX(),
                            rect.centerY() + dp(8f),
                            mainPaint,
                        )
                    }
                    WeeklySummaryColumn.BOTH -> {
                        canvas.drawText(
                            "${ScheduleEngine.formatHours(week.totalHours)} ч",
                            rect.centerX(),
                            rect.centerY() - dp(4f),
                            mainPaint,
                        )
                        canvas.drawText(
                            "${week.workShifts} см.",
                            rect.centerX(),
                            rect.centerY() + dp(24f),
                            subPaint,
                        )
                    }
                    WeeklySummaryColumn.NONE -> Unit
                }
            }
        }

        // Bottom period hours summary strip (when enabled)
        var cursorY = yGridTop + gridHeight
        if (config.showPeriodHours) {
            cursorY += summaryGap
            val sumRect = RectF(padOuter, cursorY, widthPx - padOuter, cursorY + summaryHeight)
            cellBgPaint.color = colors.cardSub.toArgb()
            cellBorderPaint.color = colors.border.toArgb()
            canvas.drawRoundRect(sumRect, dp(22f), dp(22f), cellBgPaint)
            canvas.drawRoundRect(sumRect, dp(22f), dp(22f), cellBorderPaint)

            val delta = stats.overtimeDelta
            val deltaText = when {
                delta > 0.05 -> "+${ScheduleEngine.formatHours(delta)} ч"
                delta < -0.05 -> "−${ScheduleEngine.formatHours(abs(delta))} ч"
                else -> "Точно"
            }
            val items = listOf(
                "Часов за месяц" to "${ScheduleEngine.formatHours(stats.totalHours)} ч",
                "Смен" to "${stats.workShifts}",
                (if (stats.isCustomNorm) "Личная цель" else "Норма РФ") to "${ScheduleEngine.formatHours(stats.normHours)} ч",
                "Разница" to deltaText,
            )

            val colW = sumRect.width() / items.size
            val lblP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colors.muted.toArgb()
                textSize = dp(18f)
                textAlign = Paint.Align.CENTER
            }
            val valP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = dp(28f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            items.forEachIndexed { idx, (label, value) ->
                val cx = sumRect.left + idx * colW + colW / 2f
                canvas.drawText(label, cx, sumRect.top + dp(38f), lblP)
                valP.color = when {
                    idx == 3 && delta > 0.05 -> colors.noteDot.toArgb()
                    idx == 3 && abs(delta) <= 0.05 -> colors.sharedDot.toArgb()
                    idx == 0 -> colors.primary.toArgb()
                    else -> colors.text.toArgb()
                }
                canvas.drawText(value, cx, sumRect.top + dp(78f), valP)
            }
            cursorY += summaryHeight
        }

        // Compact legend row
        cursorY += dp(26f)
        val legendEntries: List<Pair<Int, String>> = when (config.dayMode) {
            DayDisplayMode.ALL_SHIFTS -> presentLegend.entries.take(6).map { (label, swatchColor) ->
                swatchColor to label
            }
            DayDisplayMode.BUSY_FREE -> listOf(
                colors.vacation.border.toArgb() to "Свободен",
                colors.off.border.toArgb() to "Занят",
            )
            DayDisplayMode.OFF_ONLY -> listOf(
                colors.vacation.border.toArgb() to "Выходной",
            )
        }
        val legendPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.muted.toArgb()
            textSize = dp(20f)
        }
        var lx = padOuter
        val ly = cursorY + dp(20f)
        legendEntries.forEach { (swatchColor, label) ->
            val itemW = dp(18f) + dp(8f) + legendPaint.measureText(label) + dp(24f)
            if (lx + itemW <= widthPx - padOuter) {
                dotPaint.color = swatchColor
                canvas.drawCircle(lx + dp(8f), ly - dp(7f), dp(7f), dotPaint)
                canvas.drawText(label, lx + dp(22f), ly, legendPaint)
                lx += itemW
            }
        }

        // Optional clean corner branding
        if (config.showBranding) {
            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(colors.muted.toArgb(), 0.72f)
                textSize = dp(19f)
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            canvas.drawText(
                "График работы",
                widthPx - padOuter,
                totalHeight - padOuter + dp(6f),
                brandPaint,
            )
        }

        return bitmap
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, fileName: String): Boolean {
        return try {
            val dir = File(context.cacheDir, "shared_images").apply { mkdirs() }
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Поделиться графиком"))
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Zero-permission MediaStore gallery save on Android 10+ (API 29+).
     * Returns null on API < 29 so the caller can invoke zero-permission SAF CreateDocument.
     */
    fun saveBitmapToGalleryIfSupported(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
    ): Boolean? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return try {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/График работы",
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: return false
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun withAlpha(argb: Int, factor: Float): Int {
        val baseA = (argb ushr 24) and 0xFF
        val nextA = (baseA * factor).roundToInt().coerceIn(0, 255)
        return (nextA shl 24) or (argb and 0x00FFFFFF)
    }
}
