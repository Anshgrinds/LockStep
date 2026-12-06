package com.lockstep.app.engine.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.lockstep.app.LockStepApplication
import com.lockstep.app.ui.screens.alarms.AlarmRingActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AlarmService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var currentAlarmId: Long = -1L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_ALARM -> {
                val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
                val isWakeRetrigger = intent.getBooleanExtra(EXTRA_WAKE_CHECK_RETRIGGER, false)
                if (alarmId != -1L) {
                    startRinging(alarmId, isWakeRetrigger)
                }
            }
            ACTION_DISMISS_VERIFIED -> {
                val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
                if (alarmId == currentAlarmId || currentAlarmId == -1L) {
                    stopRingingAndSelf()
                }
            }
        }
        return START_STICKY
    }

    private fun startRinging(alarmId: Long, isWakeRetrigger: Boolean) {
        currentAlarmId = alarmId
        acquireWakeLock()

        val notification = NotificationHelper.buildAlarmForegroundNotification(
            context = this,
            alarmId = alarmId,
            label = "LockStep Alarm",
            isWakeCheckRetrigger = isWakeRetrigger
        )
        startForeground(NotificationHelper.ALARM_NOTIFICATION_ID, notification)

        val app = application as LockStepApplication
        scope.launch {
            val alarm = app.container.alarmRepository.getAlarm(alarmId)
            val label = alarm?.label ?: "LockStep Alarm"
            val updatedNotif = NotificationHelper.buildAlarmForegroundNotification(
                context = this@AlarmService,
                alarmId = alarmId,
                label = label,
                isWakeCheckRetrigger = isWakeRetrigger
            )
            startForeground(NotificationHelper.ALARM_NOTIFICATION_ID, updatedNotif)

            startAlarmAudio()
            if (alarm?.vibrate != false) {
                startContinuousVibration()
            }

            val ringIntent = Intent(this@AlarmService, AlarmRingActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                )
                putExtra(AlarmRingActivity.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmRingActivity.EXTRA_WAKE_CHECK_RETRIGGER, isWakeRetrigger)
            }
            startActivity(ringIntent)
        }
    }

    private fun startAlarmAudio() {
        stopAlarmAudio()
        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

        runCatching {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmService, alarmUri)
                isLooping = true
                prepare()
                start()
            }
        }
    }

    private fun stopAlarmAudio() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    private fun startContinuousVibration() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        val pattern = longArrayOf(0, 600, 350, 800, 350)
        vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
    }

    private fun stopVibration() {
        vibrator?.cancel()
        vibrator = null
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "LockStep::AlarmWakeLock"
        ).apply {
            acquire(15 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    private fun stopRingingAndSelf() {
        stopAlarmAudio()
        stopVibration()
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopAlarmAudio()
        stopVibration()
        releaseWakeLock()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_ALARM = "com.lockstep.app.START_ALARM"
        const val ACTION_DISMISS_VERIFIED = "com.lockstep.app.DISMISS_VERIFIED"
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_WAKE_CHECK_RETRIGGER = "extra_wake_check_retrigger"
    }
}
