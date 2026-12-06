package com.lockstep.app.ui.screens.alarms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lockstep.app.data.local.entity.AlarmEntity
import com.lockstep.app.ui.components.Orbital3DProgressRing
import com.lockstep.app.ui.components.StatusBadge
import com.lockstep.app.ui.components.TaskChallengeCard
import com.lockstep.app.ui.theme.AmberPrimary
import com.lockstep.app.ui.theme.CrimsonAlert
import com.lockstep.app.ui.theme.CrimsonContainer
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun AlarmRingScreen(
    alarm: AlarmEntity,
    isWakeCheckRetrigger: Boolean,
    useMockVerifier: Boolean,
    onVerifiedDismiss: () -> Unit
) {
    val nowTime = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF07090D), Color(0xFF141923))
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        StatusBadge(
            text = if (isWakeCheckRetrigger) "WAKE CHECK MISSED • RE-TRIGGERED" else "STRICT ALARM • NO SNOOZE",
            containerColor = CrimsonContainer,
            contentColor = CrimsonAlert
        )
        Spacer(Modifier.height(16.dp))

        Orbital3DProgressRing(
            progress = 1f,
            accentColor = if (isWakeCheckRetrigger) CrimsonAlert else AmberPrimary,
            size = 180.dp
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = nowTime,
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = alarm.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        TaskChallengeCard(
            config = alarm.toTaskConfig(),
            useMockVerifier = useMockVerifier,
            onTaskCompleted = onVerifiedDismiss
        )
    }
}
