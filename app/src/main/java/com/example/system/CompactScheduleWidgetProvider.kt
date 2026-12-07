package com.example.system

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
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

class CompactScheduleWidgetProvider : AppWidgetProvider() {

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
                val summary = ScheduleEngine.computeTodayStatus(today, state)
                val todayDay = summary.todayDay
                val tomorrowDay = summary.tomorrowDay

                val launchIntent = Intent(appContext, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val clickPending = PendingIntent.getActivity(
                    appContext,
                    2,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                val wd = SimpleDate.WEEKDAYS_SHORT[today.dayOfWeek - 1]
                val dateLabel = "$wd, ${today.shortDateRu()}"
                val hoursLabel = if (todayDay.hours > 0.0) {
                    "${ScheduleEngine.formatHours(todayDay.hours)} ч"
                } else {
                    "Отдых"
                }
                val subLabel = todayDay.timeRange
                    ?: todayDay.note.takeIf { it.isNotBlank() }
                    ?: todayDay.holidayName
                    ?: if (todayDay.type.isWorking) "Рабочая смена" else "Свободный день"

                val nextHint = if (todayDay.type.isWorking) {
                    when (val offIn = summary.nextOffDaysAhead) {
                        null -> ""
                        1 -> "Завтра выходной"
                        else -> "До вых.: $offIn дн."
                    }
                } else {
                    summary.nextWorkDay?.let { nw ->
                        val nwd = SimpleDate.WEEKDAYS_SHORT[nw.date.dayOfWeek - 1]
                        "Смена: $nwd ${nw.date.day}"
                    } ?: ""
                }

                appWidgetIds.forEach { widgetId ->
                    val views = RemoteViews(appContext.packageName, R.layout.widget_work_schedule_compact)
                    views.setOnClickPendingIntent(R.id.widget_compact_root, clickPending)

                    views.setTextViewText(R.id.widget_compact_date, dateLabel)
                    views.setTextViewText(R.id.widget_compact_hours, hoursLabel)
                    views.setTextColor(R.id.widget_compact_hours, shiftAccentColor(todayDay.type))

                    views.setTextViewText(R.id.widget_compact_shift, todayDay.type.labelRu)
                    views.setTextColor(R.id.widget_compact_shift, shiftAccentColor(todayDay.type))
                    views.setTextViewText(R.id.widget_compact_sub, subLabel)

                    views.setTextViewText(
                        R.id.widget_compact_tomorrow,
                        "Завтра: ${tomorrowDay.type.shortRu}",
                    )
                    views.setTextColor(R.id.widget_compact_tomorrow, shiftAccentColor(tomorrowDay.type))
                    views.setTextViewText(R.id.widget_compact_hint, nextHint)

                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun requestUpdate(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, CompactScheduleWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                val intent = Intent(context, CompactScheduleWidgetProvider::class.java).apply {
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
            val provider = ComponentName(context, CompactScheduleWidgetProvider::class.java)
            return appWidgetManager.requestPinAppWidget(provider, null, null)
        }

        private fun shiftAccentColor(type: ShiftType): Int = when (type) {
            ShiftType.DAY -> Color.parseColor("#93C5FD")
            ShiftType.NIGHT -> Color.parseColor("#C4B5FD")
            ShiftType.FULL -> Color.parseColor("#67E8F9")
            ShiftType.EXTRA -> Color.parseColor("#FCD34D")
            ShiftType.SLEEP -> Color.parseColor("#CBD5E1")
            ShiftType.OFF -> Color.parseColor("#94A3B8")
            ShiftType.VACATION -> Color.parseColor("#86EFAC")
            ShiftType.SICK -> Color.parseColor("#FCA5A5")
            ShiftType.HOLIDAY -> Color.parseColor("#FF4D6D")
        }
    }
}
