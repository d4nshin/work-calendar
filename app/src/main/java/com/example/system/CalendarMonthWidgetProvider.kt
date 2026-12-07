package com.example.system

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.ScheduleStorage
import com.example.model.ScheduleEngine
import com.example.model.ShiftType
import com.example.model.SimpleDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class CalendarMonthWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == ACTION_PREV_MONTH || action == ACTION_NEXT_MONTH || action == ACTION_RESET_MONTH) {
            val widgetId = intent.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID,
            )
            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val currentOffset = prefs.getInt(offsetKey(widgetId), 0)
                val nextOffset = when (action) {
                    ACTION_PREV_MONTH -> currentOffset - 1
                    ACTION_NEXT_MONTH -> currentOffset + 1
                    else -> 0
                }
                prefs.edit().putInt(offsetKey(widgetId), nextOffset).apply()
                onUpdate(context, AppWidgetManager.getInstance(context), intArrayOf(widgetId))
                return
            }
        }
        super.onReceive(context, intent)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        appWidgetIds.forEach { editor.remove(offsetKey(it)) }
        editor.apply()
        super.onDeleted(context, appWidgetIds)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val state = ScheduleStorage(appContext).stateFlow.first()
                val today = SimpleDate.today()
                val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

                val rowIds = intArrayOf(
                    R.id.widget_week_row_0,
                    R.id.widget_week_row_1,
                    R.id.widget_week_row_2,
                    R.id.widget_week_row_3,
                    R.id.widget_week_row_4,
                    R.id.widget_week_row_5,
                )

                val launchIntent = Intent(appContext, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val openAppPending = PendingIntent.getActivity(
                    appContext,
                    100,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                appWidgetIds.forEach { widgetId ->
                    val offset = prefs.getInt(offsetKey(widgetId), 0)
                    val targetMonth = SimpleDate(today.year, today.month, 1).plusMonths(offset)
                    val weeks = ScheduleEngine.buildMonthWeeks(targetMonth.year, targetMonth.month, state, today)
                    val stats = ScheduleEngine.computeMonthStats(targetMonth.year, targetMonth.month, state, today)

                    val views = RemoteViews(appContext.packageName, R.layout.widget_calendar_month)
                    views.setTextViewText(R.id.widget_month_title, targetMonth.monthTitleRu())
                    views.setTextViewText(
                        R.id.widget_month_subtitle,
                        "${ScheduleEngine.formatHours(stats.totalHours)} ч • ${stats.workShifts} см.",
                    )

                    views.setOnClickPendingIntent(R.id.widget_month_root, openAppPending)
                    views.setOnClickPendingIntent(
                        R.id.widget_month_header_center,
                        if (offset != 0) buildActionPending(appContext, widgetId, ACTION_RESET_MONTH, 200 + widgetId)
                        else openAppPending,
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_month_prev,
                        buildActionPending(appContext, widgetId, ACTION_PREV_MONTH, 300 + widgetId),
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_month_next,
                        buildActionPending(appContext, widgetId, ACTION_NEXT_MONTH, 400 + widgetId),
                    )

                    rowIds.forEachIndexed { rowIdx, rowId ->
                        views.removeAllViews(rowId)
                        val week = weeks.getOrNull(rowIdx)
                        if (week == null) {
                            views.setViewVisibility(rowId, View.GONE)
                        } else {
                            views.setViewVisibility(rowId, View.VISIBLE)
                            week.days.forEach { day ->
                                val cell = RemoteViews(appContext.packageName, R.layout.widget_calendar_cell)
                                val bgRes = when {
                                    day.isToday -> R.drawable.widget_cell_today
                                    day.isOtherMonth -> R.drawable.widget_cell_other
                                    else -> cellBgDrawable(day.type)
                                }
                                cell.setInt(R.id.widget_cell_root, "setBackgroundResource", bgRes)
                                cell.setTextViewText(R.id.widget_cell_day, day.date.day.toString())
                                cell.setTextViewText(R.id.widget_cell_shift, day.type.shortRu)

                                val textColor = when {
                                    day.isOtherMonth -> Color.parseColor("#475569")
                                    day.isToday -> Color.parseColor("#FFFFFF")
                                    else -> shiftTextColor(day.type)
                                }
                                val dayNumColor = when {
                                    day.isOtherMonth -> Color.parseColor("#475569")
                                    day.holidayName != null -> Color.parseColor("#F87171")
                                    else -> Color.parseColor("#F1F5F9")
                                }
                                cell.setTextColor(R.id.widget_cell_day, dayNumColor)
                                cell.setTextColor(R.id.widget_cell_shift, textColor)
                                views.addView(rowId, cell)
                            }
                        }
                    }

                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun buildActionPending(
        context: Context,
        widgetId: Int,
        action: String,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(context, CalendarMonthWidgetProvider::class.java).apply {
            this.action = action
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        private const val PREFS_NAME = "calendar_month_widget_prefs"
        private const val ACTION_PREV_MONTH = "com.example.widget.ACTION_PREV_MONTH"
        private const val ACTION_NEXT_MONTH = "com.example.widget.ACTION_NEXT_MONTH"
        private const val ACTION_RESET_MONTH = "com.example.widget.ACTION_RESET_MONTH"

        private fun offsetKey(widgetId: Int) = "month_offset_$widgetId"

        fun requestUpdate(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, CalendarMonthWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                val intent = Intent(context, CalendarMonthWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }

        fun requestPin(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val appWidgetManager = AppWidgetManager.getInstance(context)
            if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, CalendarMonthWidgetProvider::class.java)
            return appWidgetManager.requestPinAppWidget(provider, null, null)
        }

        private fun cellBgDrawable(type: ShiftType): Int = when (type) {
            ShiftType.DAY -> R.drawable.widget_cell_day
            ShiftType.NIGHT -> R.drawable.widget_cell_night
            ShiftType.FULL -> R.drawable.widget_cell_full
            ShiftType.EXTRA -> R.drawable.widget_cell_extra
            ShiftType.SLEEP -> R.drawable.widget_cell_sleep
            ShiftType.OFF -> R.drawable.widget_cell_off
            ShiftType.VACATION -> R.drawable.widget_cell_vac
            ShiftType.SICK -> R.drawable.widget_cell_sick
        }

        private fun shiftTextColor(type: ShiftType): Int = when (type) {
            ShiftType.DAY -> Color.parseColor("#93C5FD")
            ShiftType.NIGHT -> Color.parseColor("#C4B5FD")
            ShiftType.FULL -> Color.parseColor("#67E8F9")
            ShiftType.EXTRA -> Color.parseColor("#FCD34D")
            ShiftType.SLEEP -> Color.parseColor("#CBD5E1")
            ShiftType.OFF -> Color.parseColor("#64748B")
            ShiftType.VACATION -> Color.parseColor("#86EFAC")
            ShiftType.SICK -> Color.parseColor("#FCA5A5")
        }
    }
}
