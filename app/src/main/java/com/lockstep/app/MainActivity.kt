package com.lockstep.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lockstep.app.engine.alarm.AlarmReceiver
import com.lockstep.app.engine.alarm.NotificationHelper
import com.lockstep.app.ui.navigation.LockStepNavHost
import com.lockstep.app.ui.theme.LockStepTheme

class MainActivity : ComponentActivity() {

    private var pendingWakeCheckAlarmId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        val container = (application as LockStepApplication).container

        setContent {
            LockStepTheme {
                LockStepNavHost(container = container)

                val wakeAlarmId = pendingWakeCheckAlarmId
                if (wakeAlarmId != null) {
                    AlertDialog(
                        onDismissRequest = {},
                        title = { Text("Wake Check") },
                        text = {
                            Text("Confirm you are awake and out of bed. Ignoring this will re-trigger the alarm.")
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    container.scheduler.cancelWakeCheck(wakeAlarmId)
                                    NotificationHelper.cancelWakeCheckNotification(this, wakeAlarmId)
                                    pendingWakeCheckAlarmId = null
                                }
                            ) {
                                Text("I'm Awake")
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val alarmId = intent?.getLongExtra(EXTRA_WAKE_CHECK_ALARM_ID, -1L) ?: -1L
        if (alarmId != -1L) {
            pendingWakeCheckAlarmId = alarmId
        }
    }

    companion object {
        const val EXTRA_WAKE_CHECK_ALARM_ID = "extra_wake_check_alarm_id"
    }
}
