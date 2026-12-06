package com.lockstep.app.ui.screens.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lockstep.app.ui.components.LockStepCard
import com.lockstep.app.ui.components.StatusBadge
import com.lockstep.app.ui.theme.CrimsonAlert
import com.lockstep.app.ui.theme.CrimsonContainer
import com.lockstep.app.ui.theme.EmeraldSuccess

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val health by viewModel.permissionsHealth.collectAsState()
    val settings by viewModel.userSettings.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissionsHealth(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionsHealth(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        viewModel.refreshPermissionsHealth(context)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings & Health", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Permissions required for strict lock-screen reliability",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            LockStepCard {
                Text("Permissions Health", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))

                PermissionRow(
                    title = "Exact Alarms",
                    subtitle = "Required to fire alarms at exact second",
                    granted = health.exactAlarmGranted,
                    onFix = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                            )
                        }
                    }
                )
                PermissionRow(
                    title = "Notifications",
                    subtitle = "Required for Wake Check & Persistent Nudges",
                    granted = health.notificationsGranted,
                    onFix = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
                PermissionRow(
                    title = "Full-Screen Intents",
                    subtitle = "Wakes lock screen when alarm fires",
                    granted = health.fullScreenIntentGranted,
                    onFix = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            context.startActivity(
                                Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                            )
                        }
                    }
                )
                PermissionRow(
                    title = "Camera (QR / Photo Gate)",
                    subtitle = "Used for QR code verification tasks",
                    granted = health.cameraGranted,
                    onFix = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                )
                PermissionRow(
                    title = "Unrestricted Battery",
                    subtitle = "Prevents OEM background killer from stopping alarms",
                    granted = health.batteryOptimizationIgnored,
                    onFix = {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                        )
                    }
                )
            }
        }

        item {
            LockStepCard {
                Text("Alarm & Engine Preferences", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))

                SettingSwitchRow(
                    title = "Default Wake Check",
                    subtitle = "Prompt ${settings.defaultWakeCheckDelayMinutes} min after alarm dismissal",
                    checked = settings.defaultWakeCheckEnabled,
                    onCheckedChange = viewModel::setDefaultWakeCheckEnabled
                )
                SettingSwitchRow(
                    title = "Haptic Feedback",
                    subtitle = "Tactile confirmation on actions and reps",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = viewModel::setHapticsEnabled
                )
                SettingSwitchRow(
                    title = "Mock Task Verifier (Testing)",
                    subtitle = "Allow one-tap mock completion for QR, Shake & Push-Ups",
                    checked = settings.mockTaskVerificationEnabled,
                    onCheckedChange = viewModel::setMockTaskVerification
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onFix: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (granted) {
            StatusBadge(
                text = "HEALTHY",
                containerColor = EmeraldSuccess.copy(alpha = 0.16f),
                contentColor = EmeraldSuccess
            )
        } else {
            OutlinedButton(onClick = onFix) {
                Text("Grant", color = CrimsonAlert)
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
