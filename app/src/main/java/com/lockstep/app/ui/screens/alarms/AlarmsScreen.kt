package com.lockstep.app.ui.screens.alarms

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.lockstep.app.data.local.entity.AlarmEntity
import com.lockstep.app.data.model.toShortSummary
import com.lockstep.app.engine.alarm.AlarmService
import com.lockstep.app.ui.components.LockStepCard
import com.lockstep.app.ui.components.StatusBadge

@Composable
fun AlarmsScreen(viewModel: AlarmsViewModel) {
    val alarms by viewModel.alarms.collectAsState()
    val settings by viewModel.userSettings.collectAsState()
    val context = LocalContext.current

    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var showSheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingAlarm = null
                    showSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Alarm")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Strict Alarms", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "No snooze • Task-gated dismissal + Wake Check",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(alarms, key = { it.id }) { alarm ->
                LockStepCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "%02d:%02d".format(alarm.hour, alarm.minute),
                                style = MaterialTheme.typography.displayLarge,
                                color = if (alarm.isEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = "${alarm.label} • ${alarm.repeatDays.toShortSummary()}",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Switch(
                            checked = alarm.isEnabled,
                            onCheckedChange = { viewModel.toggleAlarm(alarm, it) }
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBadge(
                            text = "GATE: ${alarm.taskType.displayName.uppercase()}",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                        if (alarm.wakeCheckEnabled) {
                            StatusBadge(
                                text = "WAKE CHECK ${alarm.wakeCheckDelayMinutes}M",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(context, AlarmService::class.java).apply {
                                    action = AlarmService.ACTION_START_ALARM
                                    putExtra(AlarmService.EXTRA_ALARM_ID, alarm.id)
                                }
                                ContextCompat.startForegroundService(context, intent)
                            }
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Text("Test Ring")
                        }
                        Row {
                            IconButton(onClick = {
                                editingAlarm = alarm
                                showSheet = true
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                            }
                            IconButton(onClick = { viewModel.deleteAlarm(alarm) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete")
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showSheet) {
        AlarmEditorSheet(
            initial = editingAlarm,
            defaultWakeCheckEnabled = settings.defaultWakeCheckEnabled,
            defaultWakeCheckDelay = settings.defaultWakeCheckDelayMinutes,
            onDismiss = { showSheet = false },
            onSave = { saved ->
                viewModel.saveAlarm(saved)
                showSheet = false
            }
        )
    }
}
