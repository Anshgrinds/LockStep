package com.lockstep.app.engine.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.lockstep.app.MainActivity
import com.lockstep.app.data.local.entity.AlarmEntity
import com.lockstep.app.data.local.entity.ReminderEntity
import java.time.ZonedDateTime

class ExactAlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleAlarm(alarm: AlarmEntity) {
        val triggerAtMillis = computeNextAlarmTriggerMillis(alarm)
        val pendingIntent = alarmPendingIntent(alarm.id)

        val showAppIntent = PendingIntent.getActivity(
            context,
            alarm.id.toInt(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (canScheduleExactAlarms()) {
            val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showAppIntent)
            alarmManager.setAlarmClock(info, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelAlarm(alarmId: Long) {
        alarmManager.cancel(alarmPendingIntent(alarmId))
        cancelWakeCheck(alarmId)
    }

    fun scheduleWakeCheckPrompt(alarmId: Long, delayMinutes: Int) {
        val triggerAt = System.currentTimeMillis() + delayMinutes * 60_000L
        scheduleExactRtc(triggerAt, wakeCheckPromptPendingIntent(alarmId))
    }

    fun scheduleWakeCheckTimeoutRetrigger(alarmId: Long, timeoutSeconds: Int = 90) {
        val triggerAt = System.currentTimeMillis() + timeoutSeconds * 1_000L
        scheduleExactRtc(triggerAt, wakeCheckTimeoutPendingIntent(alarmId))
    }

    fun cancelWakeCheck(alarmId: Long) {
        alarmManager.cancel(wakeCheckPromptPendingIntent(alarmId))
        alarmManager.cancel(wakeCheckTimeoutPendingIntent(alarmId))
    }

    fun scheduleReminder(reminder: ReminderEntity) {
        val triggerAt = reminder.triggerAtEpochMillis.coerceAtLeast(System.currentTimeMillis() + 1_000L)
        scheduleExactRtc(triggerAt, reminderPendingIntent(reminder.id))
    }

    fun scheduleReminderNudge(reminderId: Long, intervalMinutes: Int) {
        val triggerAt = System.currentTimeMillis() + intervalMinutes * 60_000L
        scheduleExactRtc(triggerAt, reminderPendingIntent(reminderId))
    }

    fun cancelReminder(reminderId: Long) {
        alarmManager.cancel(reminderPendingIntent(reminderId))
    }

    private fun scheduleExactRtc(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        if (canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun alarmPendingIntent(alarmId: Long): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_TRIGGERED
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun wakeCheckPromptPendingIntent(alarmId: Long): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_WAKE_CHECK_PROMPT
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getBroadcast(
            context,
            (10_000 + alarmId).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun wakeCheckTimeoutPendingIntent(alarmId: Long): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_WAKE_CHECK_TIMEOUT
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getBroadcast(
            context,
            (15_000 + alarmId).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun reminderPendingIntent(reminderId: Long): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_REMINDER_TRIGGERED
            putExtra(AlarmReceiver.EXTRA_REMINDER_ID, reminderId)
        }
        return PendingIntent.getBroadcast(
            context,
            (60_000 + reminderId).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        fun computeNextAlarmTriggerMillis(alarm: AlarmEntity): Long {
            val now = ZonedDateTime.now()
            var candidate = now
                .withHour(alarm.hour)
                .withMinute(alarm.minute)
                .withSecond(0)
                .withNano(0)

            if (alarm.repeatDays.isEmpty()) {
                if (!candidate.isAfter(now)) {
                    candidate = candidate.plusDays(1)
                }
                return candidate.toInstant().toEpochMilli()
            }

            for (offset in 0L..7L) {
                val dayCandidate = candidate.plusDays(offset)
                if (alarm.repeatDays.contains(dayCandidate.dayOfWeek) && dayCandidate.isAfter(now)) {
                    return dayCandidate.toInstant().toEpochMilli()
                }
            }
            return candidate.plusDays(1).toInstant().toEpochMilli()
        }
    }
}
