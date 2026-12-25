package com.salihkartal.vakit.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.salihkartal.vakit.data.VakitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = VakitRepository(appContext)
                val state = repository.getSnapshot()

                when (action) {
                    ReminderScheduler.ACTION_EVENING_REMINDER -> {
                        if (state.reminderEnabled) {
                            val todayIso = LocalDate.now().toString()
                            val pendingCount = state.pendingPrayersFor(todayIso).size
                            val shouldNotify = !state.skipReminderIfDone || pendingCount > 0
                            if (shouldNotify) {
                                ReminderScheduler.showReminderNotification(
                                    context = appContext,
                                    pendingCount = pendingCount,
                                    isTest = false,
                                )
                            }
                            ReminderScheduler.scheduleDailyReminder(
                                context = appContext,
                                hour = state.reminderHour,
                                minute = state.reminderMinute,
                            )
                        }
                    }

                    Intent.ACTION_BOOT_COMPLETED,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED -> {
                        if (state.reminderEnabled) {
                            ReminderScheduler.scheduleDailyReminder(
                                context = appContext,
                                hour = state.reminderHour,
                                minute = state.reminderMinute,
                            )
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
