package com.lockstep.app.ui.screens.settings

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lockstep.app.AppContainer
import com.lockstep.app.data.repository.SettingsRepository
import com.lockstep.app.data.repository.UserSettings
import com.lockstep.app.engine.alarm.ExactAlarmScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PermissionsHealth(
    val exactAlarmGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val fullScreenIntentGranted: Boolean = true,
    val cameraGranted: Boolean = false,
    val batteryOptimizationIgnored: Boolean = false
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val scheduler: ExactAlarmScheduler
) : ViewModel() {

    val userSettings: StateFlow<UserSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    private val _permissionsHealth = MutableStateFlow(PermissionsHealth())
    val permissionsHealth: StateFlow<PermissionsHealth> = _permissionsHealth.asStateFlow()

    fun refreshPermissionsHealth(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager

        val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            nm.areNotificationsEnabled()
        }

        val fullScreenGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            nm.canUseFullScreenIntent()
        } else {
            true
        }

        val cameraGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        val batteryIgnored = pm.isIgnoringBatteryOptimizations(context.packageName)

        _permissionsHealth.value = PermissionsHealth(
            exactAlarmGranted = scheduler.canScheduleExactAlarms(),
            notificationsGranted = notificationsGranted,
            fullScreenIntentGranted = fullScreenGranted,
            cameraGranted = cameraGranted,
            batteryOptimizationIgnored = batteryIgnored
        )
    }

    fun setDefaultWakeCheckEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDefaultWakeCheckEnabled(enabled) }
    }

    fun setDefaultWakeCheckDelay(minutes: Int) {
        viewModelScope.launch { settingsRepository.setDefaultWakeCheckDelay(minutes) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
    }

    fun setMockTaskVerification(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setMockTaskVerificationEnabled(enabled) }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                settingsRepository = container.settingsRepository,
                scheduler = container.scheduler
            ) as T
        }
    }
}
