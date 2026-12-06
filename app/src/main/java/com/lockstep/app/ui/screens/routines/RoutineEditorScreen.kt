package com.lockstep.app.ui.screens.routines

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lockstep.app.data.model.TaskType
import com.lockstep.app.ui.components.HapticButton
import com.lockstep.app.ui.components.LockStepCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoutineEditorScreen(
    routineId: Long,
    viewModel: RoutineEditorViewModel,
    onBack: () -> Unit
) {
    LaunchedEffect(routineId) {
        viewModel.loadRoutine(routineId)
    }

    val state by viewModel.state.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (routineId > 0) "Edit Routine" else "New Routine") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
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
                LockStepCard {
                    OutlinedTextField(
                        value = state.name,
                        onValueChange = viewModel::updateName,
                        label = { Text("Routine Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = state.description,
                        onValueChange = viewModel::updateDescription,
                        label = { Text("Description (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ordered Steps",
                        style = MaterialTheme.typography.titleLarge
                    )
                    OutlinedButton(onClick = viewModel::addStep) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Text("Add Step")
                    }
                }
            }

            itemsIndexed(state.steps, key = { _, s -> s.key }) { index, step ->
                LockStepCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Step ${index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row {
                            IconButton(onClick = { viewModel.moveStep(index, -1) }) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up")
                            }
                            IconButton(onClick = { viewModel.moveStep(index, 1) }) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down")
                            }
                            IconButton(onClick = { viewModel.removeStep(index) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove Step")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = step.title,
                        onValueChange = { title ->
                            viewModel.updateStep(index) { it.copy(title = title) }
                        },
                        label = { Text("Step Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Duration: ${step.durationMinutes} min", style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = {
                            viewModel.updateStep(index) {
                                it.copy(durationMinutes = (it.durationMinutes - 1).coerceAtLeast(1))
                            }
                        }) { Text("-1m") }
                        OutlinedButton(onClick = {
                            viewModel.updateStep(index) {
                                it.copy(durationMinutes = (it.durationMinutes + 1).coerceAtMost(120))
                            }
                        }) { Text("+1m") }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Optional Task Gate",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = step.gateTaskType == null,
                            onClick = { viewModel.updateStep(index) { it.copy(gateTaskType = null) } },
                            label = { Text("None") }
                        )
                        TaskType.entries.forEach { taskType ->
                            FilterChip(
                                selected = step.gateTaskType == taskType,
                                onClick = {
                                    viewModel.updateStep(index) { it.copy(gateTaskType = taskType) }
                                },
                                label = { Text(taskType.displayName) }
                            )
                        }
                    }

                    if (step.gateTaskType == TaskType.PUSHUPS || step.gateTaskType == TaskType.SHAKE) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Target: ${step.gateTargetCount}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            OutlinedButton(onClick = {
                                viewModel.updateStep(index) {
                                    it.copy(gateTargetCount = (it.gateTargetCount - 5).coerceAtLeast(5))
                                }
                            }) { Text("-5") }
                            OutlinedButton(onClick = {
                                viewModel.updateStep(index) {
                                    it.copy(gateTargetCount = (it.gateTargetCount + 5).coerceAtMost(100))
                                }
                            }) { Text("+5") }
                        }
                    }
                }
            }

            item {
                HapticButton(
                    text = if (state.isSaving) "Saving..." else "Save Routine",
                    enabled = state.name.isNotBlank() && !state.isSaving,
                    onClick = { viewModel.saveRoutine(onBack) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
