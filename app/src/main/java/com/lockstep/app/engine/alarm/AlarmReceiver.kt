package com.lockstep.app.engine.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.lockstep.app.LockStepApplication
import com.lockstep.app.data.model.ReminderPriority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as LockStepApplication
        val container = app.container

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_ALARM_TRIGGERED -> {
                        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
                        if (alarmId != -1L) {
                            val alarm = container.alarmRepository.getAlarm(alarmId)
                            if (alarm != null) {
                                if (alarm.repeatDays.isNotEmpty()) {
                                    container.scheduler.scheduleAlarm(alarm)
                                } else {
                                    container.alarmRepository.toggleAlarm(alarm, false)
                                }
                            }
                            startAlarmService(context, alarmId, isWakeRetrigger = false)
                        }
                    }

                    ACTION_WAKE_CHECK_PROMPT -> {
                        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
                        if (alarmId != -1L) {
                            val alarm = container.alarmRepository.getAlarm(alarmId)
                            NotificationHelper.showWakeCheckPromptNotification(
                                context = context,
                                alarmId = alarmId,
                                label = alarm?.label ?: "Morning Alarm"
                            )
                            container.scheduler.scheduleWakeCheckTimeoutRetrigger(alarmId, 90)
                        }
                    }

                    ACTION_WAKE_CHECK_TIMEOUT -> {
                        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
                        if (alarmId != -1L) {
                            NotificationHelper.cancelWakeCheckNotification(context, alarmId)
                            startAlarmService(context, alarmId, isWakeRetrigger = true)
                        }
                    }

                    ACTION_WAKE_CHECK_CONFIRMED -> {
                        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
                        if (alarmId != -1L) {
                            container.scheduler.cancelWakeCheck(alarmId)
                            NotificationHelper.cancelWakeCheckNotification(context, alarmId)
                        }
                    }

                    ACTION_REMINDER_TRIGGERED -> {
                        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
                        if (reminderId != -1L) {
                            val reminder = container.reminderRepository.getReminder(reminderId)
                            if (reminder != null && !reminder.isCompleted) {
                                val nextNudge = reminder.nudgeCount + 1
                                NotificationHelper.showReminderNotification(
                                    context = context,
                                    reminderId = reminder.id,
                                    title = reminder.title,
                                    notes = reminder.notes,
                                    priority = reminder.priority,
                                    nudgeCount = nextNudge
                                )
                                if (reminder.priority == ReminderPriority.PERSISTENT_NUDGE &&
                                    nextNudge < reminder.maxNudges
                                ) {
                                    container.reminderDao.updateNudgeCount(reminder.id, nextNudge)
                                    container.scheduler.scheduleReminderNudge(
                                        reminder.id,
                                        reminder.nudgeIntervalMinutes
                                    )
                                }
                            }
                        }
                    }

                    ACTION_REMINDER_CONFIRMED -> {
                        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
                        if (reminderId != -1L) {
                            NotificationHelper.cancelReminderNotification(context, reminderId)
                            val reminder = container.reminderRepository.getReminder(reminderId)
                            if (reminder != null) {
                                container.reminderRepository.completeReminder(reminder)
                            }
                        }
                    }

                    Intent.ACTION_BOOT_COMPLETED,
                    AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                        container.alarmRepository.rescheduleAllEnabled()
                        container.reminderRepository.rescheduleAllActive()
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun startAlarmService(context: Context, alarmId: Long, isWakeRetrigger: Boolean) {
        val serviceIntent = Intent(context, AlarmService::class.java).apply {
            action = AlarmService.ACTION_START_ALARM
            putExtra(AlarmService.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmService.EXTRA_WAKE_CHECK_RETRIGGER, isWakeRetrigger)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    companion object {
        const val ACTION_ALARM_TRIGGERED = "com.lockstep.app.ACTION_ALARM_TRIGGERED"
        const val ACTION_WAKE_CHECK_PROMPT = "com.lockstep.app.ACTION_WAKE_CHECK_PROMPT"
        const val ACTION_WAKE_CHECK_TIMEOUT = "com.lockstep.app.ACTION_WAKE_CHECK_TIMEOUT"
        const val ACTION_WAKE_CHECK_CONFIRMED = "com.lockstep.app.ACTION_WAKE_CHECK_CONFIRMED"
        const val ACTION_REMINDER_TRIGGERED = "com.lockstep.app.ACTION_REMINDER_TRIGGERED"
        const val ACTION_REMINDER_CONFIRMED = "com.lockstep.app.ACTION_REMINDER_CONFIRMED"
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
    }
}
