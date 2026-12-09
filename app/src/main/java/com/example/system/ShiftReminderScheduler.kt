package com.example.system

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.PersistedAppState
import com.example.model.ReminderConfig
import com.example.model.ScheduleEngine
import com.example.model.SimpleDate
import java.util.Calendar

object ShiftReminderScheduler {

    private const val CHANNEL_ID = "shift_reminders_channel"
    private const val ALARM_REQUEST_CODE = 4201
    private const val NOTIFICATION_ID = 4202

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Напоминания о сменах",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Ежедневные напоминания о завтрашней рабочей смене"
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun syncSchedule(context: Context, config: ReminderConfig) {
        ensureChannel(context)
        if (config.enabled) {
            scheduleNext(context, config)
        } else {
            cancel(context)
        }
    }

    fun scheduleNext(context: Context, config: ReminderConfig) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildAlarmPendingIntent(context)

        val now = Calendar.getInstance()
        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, config.hour.coerceIn(0, 23))
            set(Calendar.MINUTE, config.minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            trigger.timeInMillis,
            pendingIntent,
        )
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(buildAlarmPendingIntent(context))
    }

    fun postTomorrowNotification(
        context: Context,
        state: PersistedAppState,
        forceShow: Boolean = false,
    ): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false

        val today = SimpleDate.today()
        val tomorrow = today.plusDays(1)
        val tomorrowDay = ScheduleEngine.resolveDay(tomorrow, state, tomorrow.month, today)

        if (!forceShow && state.reminders.workDaysOnly && !tomorrowDay.isEffectiveWorking) {
            return false
        }

        val title = "Завтра (${tomorrow.shortDateRu()}): ${tomorrowDay.displayLabel}"
        val body = buildString {
            if (tomorrowDay.hours > 0.0) {
                append("${ScheduleEngine.formatHours(tomorrowDay.hours)} ч")
                tomorrowDay.timeRange?.let { append(" • $it") }
            } else {
                append("Отдых и восстановление")
            }
            if (tomorrowDay.note.isNotEmpty()) {
                append("\nЗаметка: ${tomorrowDay.note}")
            }
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ShiftReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
