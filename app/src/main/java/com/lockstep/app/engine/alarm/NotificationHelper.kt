package com.lockstep.app.engine.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.lockstep.app.MainActivity
import com.lockstep.app.R
import com.lockstep.app.data.model.ReminderPriority
import com.lockstep.app.ui.screens.alarms.AlarmRingActivity

object NotificationHelper {
    const val CHANNEL_ALARM = "lockstep_alarm"
    const val CHANNEL_WAKE_CHECK = "lockstep_wake_check"
    const val CHANNEL_REMINDER = "lockstep_reminder"
    const val CHANNEL_ROUTINE = "lockstep_routine"

    const val ALARM_NOTIFICATION_ID = 9001

    fun createChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARM,
            context.getString(R.string.alarm_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.alarm_channel_desc)
            setSound(null, null) // AlarmService manages audio directly via USAGE_ALARM
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val wakeCheckChannel = NotificationChannel(
            CHANNEL_WAKE_CHECK,
            context.getString(R.string.wakecheck_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.wakecheck_channel_desc)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDER,
            context.getString(R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.reminder_channel_desc)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val routineChannel = NotificationChannel(
            CHANNEL_ROUTINE,
            context.getString(R.string.routine_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.routine_channel_desc)
        }

        nm.createNotificationChannels(
            listOf(alarmChannel, wakeCheckChannel, reminderChannel, routineChannel)
        )
    }

    fun buildAlarmForegroundNotification(
        context: Context,
        alarmId: Long,
        label: String,
        isWakeCheckRetrigger: Boolean
    ): Notification {
        val fullScreenIntent = Intent(context, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmRingActivity.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmRingActivity.EXTRA_WAKE_CHECK_RETRIGGER, isWakeCheckRetrigger)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            alarmId.toInt(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isWakeCheckRetrigger) {
            "Wake Check Missed: $label"
        } else {
            label.ifBlank { "LockStep Alarm" }
        }

        return NotificationCompat.Builder(context, CHANNEL_ALARM)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText("No snooze available. Complete task to stop.")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .build()
    }

    fun showWakeCheckPromptNotification(
        context: Context,
        alarmId: Long,
        label: String
    ) {
        val confirmIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_WAKE_CHECK_CONFIRMED
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        val confirmPending = PendingIntent.getBroadcast(
            context,
            (20_000 + alarmId).toInt(),
            confirmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_WAKE_CHECK_ALARM_ID, alarmId)
        }
        val openAppPending = PendingIntent.getActivity(
            context,
            (21_000 + alarmId).toInt(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_WAKE_CHECK)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Wake Check: Are you up?")
            .setContentText("Confirm \"$label\" within 90s or the alarm re-triggers.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(openAppPending)
            .addAction(0, "I'm Awake", confirmPending)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify((30_000 + alarmId).toInt(), notification)
    }

    fun cancelWakeCheckNotification(context: Context, alarmId: Long) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel((30_000 + alarmId).toInt())
    }

    fun showReminderNotification(
        context: Context,
        reminderId: Long,
        title: String,
        notes: String,
        priority: ReminderPriority,
        nudgeCount: Int
    ) {
        val confirmIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_REMINDER_CONFIRMED
            putExtra(AlarmReceiver.EXTRA_REMINDER_ID, reminderId)
        }
        val confirmPending = PendingIntent.getBroadcast(
            context,
            (40_000 + reminderId).toInt(),
            confirmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            (41_000 + reminderId).toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val header = if (priority == ReminderPriority.PERSISTENT_NUDGE && nudgeCount > 0) {
            "Nudge #$nudgeCount: $title"
        } else {
            title
        }

        val body = buildString {
            if (notes.isNotBlank()) append(notes)
            if (priority == ReminderPriority.PERSISTENT_NUDGE) {
                if (isNotEmpty()) append(" • ")
                append("Persistent Nudge active")
            }
        }.ifBlank { "Scheduled LockStep reminder" }

        val builder = NotificationCompat.Builder(context, CHANNEL_REMINDER)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(header)
            .setContentText(body)
            .setPriority(
                if (priority == ReminderPriority.PERSISTENT_NUDGE) {
                    NotificationCompat.PRIORITY_MAX
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )
            .setOngoing(priority == ReminderPriority.PERSISTENT_NUDGE)
            .setAutoCancel(priority == ReminderPriority.STANDARD)
            .setContentIntent(openPending)
            .addAction(0, "Mark Done", confirmPending)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify((50_000 + reminderId).toInt(), builder.build())
    }

    fun cancelReminderNotification(context: Context, reminderId: Long) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel((50_000 + reminderId).toInt())
    }
}
