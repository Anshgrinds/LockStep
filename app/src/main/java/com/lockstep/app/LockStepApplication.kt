package com.lockstep.app

import android.app.Application
import android.content.Context
import com.lockstep.app.data.local.LockStepDatabase
import com.lockstep.app.data.repository.AlarmRepository
import com.lockstep.app.data.repository.ReminderRepository
import com.lockstep.app.data.repository.RoutineRepository
import com.lockstep.app.data.repository.SettingsRepository
import com.lockstep.app.engine.alarm.ExactAlarmScheduler
import com.lockstep.app.engine.alarm.NotificationHelper
import com.lockstep.app.engine.routine.RoutineRunnerManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: LockStepDatabase = LockStepDatabase.build(appContext)
    val alarmDao = database.alarmDao()
    val routineDao = database.routineDao()
    val reminderDao = database.reminderDao()

    val scheduler = ExactAlarmScheduler(appContext)
    val alarmRepository = AlarmRepository(alarmDao, scheduler)
    val routineRepository = RoutineRepository(routineDao)
    val reminderRepository = ReminderRepository(reminderDao, scheduler)
    val settingsRepository = SettingsRepository(appContext)
    val routineRunner = RoutineRunnerManager()
}

class LockStepApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        container = AppContainer(this)
    }
}
