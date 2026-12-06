package com.lockstep.app.ui.screens.alarms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lockstep.app.data.local.entity.AlarmEntity
import com.lockstep.app.data.model.MathDifficulty
import com.lockstep.app.data.model.TaskType
import com.lockstep.app.ui.components.HapticButton
import java.time.DayOfWeek

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AlarmEditorSheet(
    initial: AlarmEntity?,
    defaultWakeCheckEnabled: Boolean,
    defaultWakeCheckDelay: Int,
    onDismiss: () -> Unit,
    onSave: (AlarmEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var hour by remember { mutableIntStateOf(initial?.hour ?: 6) }
    var minute by remember { mutableIntStateOf(initial?.minute ?: 30) }
    var label by remember { mutableStateOf(initial?.label ?: "Morning Lock-In") }
    var repeatDays by remember { mutableStateOf(initial?.repeatDays ?: emptySet()) }
    var taskType by remember { mutableStateOf(initial?.taskType ?: TaskType.PUSHUPS) }
    var mathDifficulty by remember { mutableStateOf(initial?.mathDifficulty ?: MathDifficulty.MEDIUM) }
    var targetCount by remember { mutableIntStateOf(initial?.targetCount ?: 15) }
    var customPhrase by remember { mutableStateOf(initial?.customPhrase ?: "I am awake and locked in") }
    var expectedQr by remember { mutableStateOf(initial?.expectedQrValue ?: "LOCKSTEP_WAKE") }
    var wakeCheckEnabled by remember { mutableStateOf(initial?.wakeCheckEnabled ?: defaultWakeCheckEnabled) }
    var wakeCheckDelay by remember { mutableIntStateOf(initial?.wakeCheckDelayMinutes ?: defaultWakeCheckDelay) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "New Strict Alarm" else "Edit Strict Alarm",
                style = MaterialTheme.typography.headlineMedium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    OutlinedButton(onClick = { hour = (hour + 1) % 24 }) { Text("+") }
                    Text(
                        text = "%02d".format(hour),
                        style = MaterialTheme.typography.displayLarge
                    )
                    OutlinedButton(onClick = { hour = (hour + 23) % 24 }) { Text("-") }
                }
                Text(":", style = MaterialTheme.typography.displayLarge)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    OutlinedButton(onClick = { minute = (minute + 5) % 60 }) { Text("+5") }
                    Text(
                        text = "%02d".format(minute),
                        style = MaterialTheme.typography.displayLarge
                    )
                    OutlinedButton(onClick = { minute = (minute + 55) % 60 }) { Text("-5") }
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Alarm Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Repeat Days", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DayOfWeek.entries.forEach { day ->
                    val selected = repeatDays.contains(day)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            repeatDays = if (selected) repeatDays - day else repeatDays + day
                        },
                        label = { Text(day.name.take(3)) }
                    )
                }
            }

            Text("Mandatory Dismissal Task (No Snooze)", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskType.entries.forEach { type ->
                    FilterChip(
                        selected = taskType == type,
                        onClick = { taskType = type },
                        label = { Text(type.displayName) }
                    )
                }
            }

            when (taskType) {
                TaskType.MATH -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MathDifficulty.entries.forEach { diff ->
                            FilterChip(
                                selected = mathDifficulty == diff,
                                onClick = { mathDifficulty = diff },
                                label = { Text("${diff.displayName} (${diff.problemCount})") }
                            )
                        }
                    }
                }
                TaskType.PUSHUPS, TaskType.SHAKE -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Target Reps/Shakes: $targetCount")
                        OutlinedButton(onClick = { targetCount = (targetCount - 5).coerceAtLeast(5) }) {
                            Text("-5")
                        }
                        OutlinedButton(onClick = { targetCount = (targetCount + 5).coerceAtMost(100) }) {
                            Text("+5")
                        }
                    }
                }
                TaskType.PHRASE -> {
                    OutlinedTextField(
                        value = customPhrase,
                        onValueChange = { customPhrase = it },
                        label = { Text("Target Phrase") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                TaskType.QR_PHOTO -> {
                    OutlinedTextField(
                        value = expectedQr,
                        onValueChange = { expectedQr = it },
                        label = { Text("Expected QR Payload") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Wake Check Follow-Up", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Re-triggers alarm if not confirmed after $wakeCheckDelay min",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = wakeCheckEnabled, onCheckedChange = { wakeCheckEnabled = it })
            }

            if (wakeCheckEnabled) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Delay: $wakeCheckDelay min")
                    OutlinedButton(onClick = { wakeCheckDelay = (wakeCheckDelay - 1).coerceAtLeast(1) }) {
                        Text("-1m")
                    }
                    OutlinedButton(onClick = { wakeCheckDelay = (wakeCheckDelay + 1).coerceAtMost(15) }) {
                        Text("+1m")
                    }
                }
            }

            HapticButton(
                text = "Save Strict Alarm",
                onClick = {
                    onSave(
                        AlarmEntity(
                            id = initial?.id ?: 0L,
                            hour = hour,
                            minute = minute,
                            label = label.ifBlank { "LockStep Alarm" },
                            isEnabled = true,
                            repeatDays = repeatDays,
                            taskType = taskType,
                            mathDifficulty = mathDifficulty,
                            targetCount = targetCount,
                            customPhrase = customPhrase,
                            expectedQrValue = expectedQr,
                            wakeCheckEnabled = wakeCheckEnabled,
                            wakeCheckDelayMinutes = wakeCheckDelay
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}
