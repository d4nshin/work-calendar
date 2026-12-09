package com.example.system

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.ScheduleStorage
import com.example.model.ScheduleEngine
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
                val style = WidgetThemeStyle.resolve(appContext, state)
                val today = SimpleDate.today()
                val todayDay = ScheduleEngine.resolveDay(today, state, today.month, today)

                val chipBoxIds = intArrayOf(
                    R.id.widget_d1_box,
                    R.id.widget_d2_box,
                    R.id.widget_d3_box,
                    R.id.widget_d4_box,
                )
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
                    views.setInt(R.id.widget_root, "setBackgroundResource", style.bgDrawableRes)

                    views.setTextViewText(
                        R.id.widget_today_title,
                        "Сегодня: ${todayDay.displayLabel}",
                    )
                    views.setTextColor(R.id.widget_today_title, style.titleColor)

                    views.setTextViewText(
                        R.id.widget_today_hours,
                        if (todayDay.hours > 0.0) "${ScheduleEngine.formatHours(todayDay.hours)} ч" else "Отдых",
                    )
                    views.setTextColor(
                        R.id.widget_today_hours,
                        if (todayDay.hours > 0.0) style.accentColor else style.mutedColor,
                    )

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
                    views.setTextColor(R.id.widget_today_sub, style.mutedColor)

                    for (i in 0..3) {
                        val d = today.plusDays((i + 1).toLong())
                        val resolved = ScheduleEngine.resolveDay(d, state, d.month, today)
                        val wd = SimpleDate.WEEKDAYS_SHORT[d.dayOfWeek - 1]
                        views.setInt(chipBoxIds[i], "setBackgroundResource", style.chipDrawableRes)
                        views.setTextViewText(dateViewIds[i], "$wd ${d.day}")
                        views.setTextColor(dateViewIds[i], style.mutedColor)
                        views.setTextViewText(shiftViewIds[i], resolved.displayShortLabel)
                        views.setTextColor(shiftViewIds[i], style.shiftColor(resolved))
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
    }
}
