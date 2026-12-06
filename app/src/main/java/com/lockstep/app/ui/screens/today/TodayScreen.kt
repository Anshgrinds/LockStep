package com.lockstep.app.ui.screens.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lockstep.app.data.local.entity.RoutineWithSteps
import com.lockstep.app.engine.routine.ActiveRoutineState
import com.lockstep.app.ui.components.HapticButton
import com.lockstep.app.ui.components.LockStepCard
import com.lockstep.app.ui.components.Orbital3DProgressRing
import com.lockstep.app.ui.components.StatusBadge
import com.lockstep.app.ui.components.TaskChallengeCard
import com.lockstep.app.ui.components.formatDuration
import com.lockstep.app.ui.theme.CyanSecondary
import com.lockstep.app.ui.theme.EmeraldSuccess

@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    onCreateRoutine: () -> Unit,
    onEditRoutine: (Long) -> Unit
) {
    val routines by viewModel.routines.collectAsState()
    val activeState by viewModel.activeState.collectAsState()
    val settings by viewModel.userSettings.collectAsState()
    val haptic = LocalHapticFeedback.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (activeState.routine == null) {
                FloatingActionButton(
                    onClick = {
                        if (settings.hapticsEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onCreateRoutine()
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create Routine")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Today",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Sequential execution • Zero drift",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (activeState.routine != null) {
                item {
                    ActiveRoutineRunnerCard(
                        state = activeState,
                        useMockVerifier = settings.mockTaskVerificationEnabled,
                        hapticsEnabled = settings.hapticsEnabled,
                        onTogglePause = viewModel::togglePause,
                        onAdvanceStep = viewModel::advanceStep,
                        onCompleteGate = viewModel::completeStepGate,
                        onStop = viewModel::stopRoutine
                    )
                }
            }

            item {
                Text(
                    text = "Routines",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(routines, key = { it.routine.id }) { item ->
                RoutineListCard(
                    routineWithSteps = item,
                    isRunning = activeState.routine?.routine?.id == item.routine.id && !activeState.isCompleted,
                    hapticsEnabled = settings.hapticsEnabled,
                    onStart = { viewModel.startRoutine(item) },
                    onEdit = { onEditRoutine(item.routine.id) },
                    onToggle = { enabled -> viewModel.toggleRoutineEnabled(item, enabled) }
                )
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun ActiveRoutineRunnerCard(
    state: ActiveRoutineState,
    useMockVerifier: Boolean,
    hapticsEnabled: Boolean,
    onTogglePause: () -> Unit,
    onAdvanceStep: () -> Unit,
    onCompleteGate: () -> Unit,
    onStop: () -> Unit
) {
    val routine = state.routine ?: return
    val currentStep = state.currentStep

    if (state.isCompleted) {
        LockStepCard(borderColor = EmeraldSuccess) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = EmeraldSuccess
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "${routine.routine.name} Complete",
                    style = MaterialTheme.typography.titleLarge,
                    color = EmeraldSuccess
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "All ${state.orderedSteps.size} steps locked in.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            HapticButton(
                text = "Finish & Return",
                onClick = onStop,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.fillMaxWidth()
            )
        }
        return
    }

    LockStepCard(borderColor = CyanSecondary.copy(alpha = 0.7f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusBadge(
                text = "ACTIVE ROUTINE • STEP ${state.currentStepIndex + 1}/${state.orderedSteps.size}",
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.secondary
            )
            IconButton(onClick = onStop) {
                Icon(Icons.Rounded.Stop, contentDescription = "Stop Routine")
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = routine.routine.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = currentStep?.title ?: "",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.height(16.dp))

        BoxCenteredRing(
            progress = state.stepProgress,
            remainingText = formatDuration(state.stepRemainingSeconds),
            elapsedText = "Elapsed ${formatDuration(state.stepElapsedSeconds)}"
        )

        Spacer(Modifier.height(14.dp))
        LinearProgressIndicator(
            progress = { state.overallProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Overall routine progress: ${(state.overallProgress * 100).toInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val next = state.nextStep
        if (next != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Next up: ${next.title} (${formatDuration(next.durationSeconds)})" +
                    (next.gateTaskType?.let { " • Gate: ${it.displayName}" } ?: ""),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        Spacer(Modifier.height(14.dp))

        val gate = state.awaitingGateTask
        if (gate != null) {
            TaskChallengeCard(
                config = gate,
                useMockVerifier = useMockVerifier,
                onTaskCompleted = onCompleteGate
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onTogglePause,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.isPaused) "Resume" else "Pause")
                }
                HapticButton(
                    text = if (currentStep?.gateTaskType != null) "Unlock Step" else "Next Step",
                    onClick = onAdvanceStep,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BoxCenteredRing(
    progress: Float,
    remainingText: String,
    elapsedText: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Orbital3DProgressRing(
            progress = progress,
            accentColor = CyanSecondary,
            size = 200.dp
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = remainingText,
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = elapsedText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RoutineListCard(
    routineWithSteps: RoutineWithSteps,
    isRunning: Boolean,
    hapticsEnabled: Boolean,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit
) {
    val steps = routineWithSteps.orderedSteps
    val gatedCount = steps.count { it.gateTaskType != null }

    LockStepCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = routineWithSteps.routine.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (routineWithSteps.routine.description.isNotBlank()) {
                    Text(
                        text = routineWithSteps.routine.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = routineWithSteps.routine.isEnabled,
                onCheckedChange = onToggle
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusBadge(
                text = "${steps.size} STEPS • ${formatDuration(routineWithSteps.totalDurationSeconds)}",
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (gatedCount > 0) {
                StatusBadge(
                    text = "$gatedCount TASK GATE${if (gatedCount > 1) "S" else ""}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HapticButton(
                text = if (isRunning) "Running..." else "Start Sequence",
                onClick = onStart,
                enabled = !isRunning && steps.isNotEmpty(),
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onEdit,
                modifier = Modifier.height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit Routine")
                Spacer(Modifier.width(4.dp))
                Text("Edit")
            }
        }
    }
}
