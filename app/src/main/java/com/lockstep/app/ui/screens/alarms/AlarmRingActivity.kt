package com.lockstep.app.ui.screens.alarms

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lockstep.app.LockStepApplication
import com.lockstep.app.data.local.entity.AlarmEntity
import com.lockstep.app.data.model.TaskType
import com.lockstep.app.engine.alarm.AlarmService
import com.lockstep.app.ui.theme.LockStepTheme

class AlarmRingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Block back button dismissal so the user must complete the verification task
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })

        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        val isWakeRetrigger = intent.getBooleanExtra(EXTRA_WAKE_CHECK_RETRIGGER, false)
        val container = (application as LockStepApplication).container

        setContent {
            LockStepTheme {
                val settings by container.settingsRepository.settings.collectAsState(
                    initial = com.lockstep.app.data.repository.UserSettings()
                )
                var alarm by remember {
                    mutableStateOf(
                        AlarmEntity(
                            id = alarmId,
                            hour = 6,
                            minute = 30,
                            label = "LockStep Alarm",
                            taskType = TaskType.PUSHUPS,
                            targetCount = 15
                        )
                    )
                }

                LaunchedEffect(alarmId) {
                    if (alarmId != -1L) {
                        container.alarmRepository.getAlarm(alarmId)?.let { alarm = it }
                    }
                }

                AlarmRingScreen(
                    alarm = alarm,
                    isWakeCheckRetrigger = isWakeRetrigger,
                    useMockVerifier = settings.mockTaskVerificationEnabled,
                    onVerifiedDismiss = {
                        val stopIntent = Intent(this, AlarmService::class.java).apply {
                            action = AlarmService.ACTION_DISMISS_VERIFIED
                            putExtra(AlarmService.EXTRA_ALARM_ID, alarm.id)
                        }
                        startService(stopIntent)

                        if (alarm.wakeCheckEnabled && !isWakeRetrigger) {
                            container.scheduler.scheduleWakeCheckPrompt(
                                alarmId = alarm.id,
                                delayMinutes = alarm.wakeCheckDelayMinutes
                            )
                        }
                        finish()
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_WAKE_CHECK_RETRIGGER = "extra_wake_check_retrigger"
    }
}
