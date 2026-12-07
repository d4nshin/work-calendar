package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.ScheduleStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ShiftReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val state = ScheduleStorage(appContext).stateFlow.first()
                if (state.reminders.enabled) {
                    ShiftReminderScheduler.postTomorrowNotification(appContext, state, forceShow = false)
                    ShiftReminderScheduler.scheduleNext(appContext, state.reminders)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
