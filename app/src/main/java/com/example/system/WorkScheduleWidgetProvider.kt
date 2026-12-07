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

class WorkScheduleWidgetProvider : AppWidgetProvider() {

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
                val todayDay = ScheduleEngine.resolveDay(today, state, today.month, today)

                val dateViewIds = intArrayOf(
                    R.id.widget_d1_date,
                    R.id.widget_d2_date,
                    R.id.widget_d3_date,
                    R.id.widget_d4_date,
                )
                val shiftViewIds = intArrayOf(
                    R.id.widget_d1_shift,
                    R.id.widget_d2_shift,
                    R.id.widget_d3_shift,
                    R.id.widget_d4_shift,
                )

                val launchIntent = Intent(appContext, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val clickPending = PendingIntent.getActivity(
                    appContext,
                    1,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                appWidgetIds.forEach { widgetId ->
                    val views = RemoteViews(appContext.packageName, R.layout.widget_work_schedule)
                    views.setOnClickPendingIntent(R.id.widget_root, clickPending)

                    views.setTextViewText(
                        R.id.widget_today_title,
                        "Сегодня: ${todayDay.type.labelRu}",
                    )
                    views.setTextViewText(
                        R.id.widget_today_hours,
                        if (todayDay.hours > 0.0) "${ScheduleEngine.formatHours(todayDay.hours)} ч" else "Отдых",
                    )
                    views.setTextColor(R.id.widget_today_hours, shiftAccentColor(todayDay.type))

                    val subText = buildString {
                        todayDay.timeRange?.let { append(it) }
                        if (todayDay.note.isNotEmpty()) {
                            if (isNotEmpty()) append(" • ")
                            append(todayDay.note)
                        }
                        if (isEmpty()) {
                            append(today.fullDateRu())
                        }
                    }
                    views.setTextViewText(R.id.widget_today_sub, subText)

                    for (i in 0..3) {
                        val d = today.plusDays((i + 1).toLong())
                        val resolved = ScheduleEngine.resolveDay(d, state, d.month, today)
                        val wd = SimpleDate.WEEKDAYS_SHORT[d.dayOfWeek - 1]
                        views.setTextViewText(dateViewIds[i], "$wd ${d.day}")
                        views.setTextViewText(shiftViewIds[i], resolved.type.shortRu)
                        views.setTextColor(shiftViewIds[i], shiftAccentColor(resolved.type))
                    }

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
            val component = ComponentName(context, WorkScheduleWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                val intent = Intent(context, WorkScheduleWidgetProvider::class.java).apply {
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
            val provider = ComponentName(context, WorkScheduleWidgetProvider::class.java)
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
