package com.lockstep.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.lockstep.app.data.local.dao.AlarmDao
import com.lockstep.app.data.local.dao.ReminderDao
import com.lockstep.app.data.local.dao.RoutineDao
import com.lockstep.app.data.local.entity.AlarmEntity
import com.lockstep.app.data.local.entity.ReminderEntity
import com.lockstep.app.data.local.entity.RoutineEntity
import com.lockstep.app.data.local.entity.RoutineStepEntity
import com.lockstep.app.data.model.MathDifficulty
import com.lockstep.app.data.model.ReminderPriority
import com.lockstep.app.data.model.RepeatFrequency
import com.lockstep.app.data.model.TaskType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.DayOfWeek

@Database(
    entities = [
        AlarmEntity::class,
        RoutineEntity::class,
        RoutineStepEntity::class,
        ReminderEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class LockStepDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun routineDao(): RoutineDao
    abstract fun reminderDao(): ReminderDao

    companion object {
        fun build(context: Context): LockStepDatabase {
            lateinit var instance: LockStepDatabase
            instance = Room.databaseBuilder(
                context.applicationContext,
                LockStepDatabase::class.java,
                "lockstep.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedInitialData(instance)
                        }
                    }
                })
                .build()
            return instance
        }

        private suspend fun seedInitialData(db: LockStepDatabase) {
            db.alarmDao().upsert(
                AlarmEntity(
                    hour = 6,
                    minute = 30,
                    label = "Morning Lock-In",
                    isEnabled = false,
                    repeatDays = setOf(
                        DayOfWeek.MONDAY,
                        DayOfWeek.TUESDAY,
                        DayOfWeek.WEDNESDAY,
                        DayOfWeek.THURSDAY,
                        DayOfWeek.FRIDAY
                    ),
                    taskType = TaskType.PUSHUPS,
                    targetCount = 15,
                    wakeCheckEnabled = true,
                    wakeCheckDelayMinutes = 5
                )
            )
            db.alarmDao().upsert(
                AlarmEntity(
                    hour = 7,
                    minute = 15,
                    label = "Backup Math Gate",
                    isEnabled = false,
                    repeatDays = emptySet(),
                    taskType = TaskType.MATH,
                    mathDifficulty = MathDifficulty.MEDIUM,
                    wakeCheckEnabled = true,
                    wakeCheckDelayMinutes = 3
                )
            )

            db.routineDao().upsertRoutineWithSteps(
                routine = RoutineEntity(
                    name = "Morning Activation",
                    description = "Zero-friction launch sequence with physical push-up gate",
                    isEnabled = true,
                    scheduledHour = 6,
                    scheduledMinute = 35
                ),
                steps = listOf(
                    RoutineStepEntity(
                        routineId = 0,
                        orderIndex = 0,
                        title = "Hydrate (500ml Water)",
                        durationSeconds = 120
                    ),
                    RoutineStepEntity(
                        routineId = 0,
                        orderIndex = 1,
                        title = "15 Floor Push-Ups",
                        durationSeconds = 180,
                        gateTaskType = TaskType.PUSHUPS,
                        gateTargetCount = 15
                    ),
                    RoutineStepEntity(
                        routineId = 0,
                        orderIndex = 2,
                        title = "Cold Rinse & Sunlight",
                        durationSeconds = 300
                    ),
                    RoutineStepEntity(
                        routineId = 0,
                        orderIndex = 3,
                        title = "Top-3 Priority Lock",
                        durationSeconds = 180,
                        gateTaskType = TaskType.PHRASE,
                        gatePhrase = "One mission before distractions"
                    )
                )
            )

            db.routineDao().upsertRoutineWithSteps(
                routine = RoutineEntity(
                    name = "Deep Study Block",
                    description = "Focused 50/10 sprint with math re-entry gate",
                    isEnabled = true,
                    scheduledHour = 9,
                    scheduledMinute = 0
                ),
                steps = listOf(
                    RoutineStepEntity(
                        routineId = 0,
                        orderIndex = 0,
                        title = "Phone Face-Down & Setup",
                        durationSeconds = 60
                    ),
                    RoutineStepEntity(
                        routineId = 0,
                        orderIndex = 1,
                        title = "Deep Work Sprint",
                        durationSeconds = 1500
                    ),
                    RoutineStepEntity(
                        routineId = 0,
                        orderIndex = 2,
                        title = "Active Recall Check",
                        durationSeconds = 300,
                        gateTaskType = TaskType.MATH,
                        gateMathDifficulty = MathDifficulty.EASY
                    )
                )
            )

            val now = System.currentTimeMillis()
            db.reminderDao().upsert(
                ReminderEntity(
                    title = "Take Creatine & Electrolytes",
                    notes = "Persistent nudge until confirmed",
                    triggerAtEpochMillis = now + 3_600_000L,
                    repeatFrequency = RepeatFrequency.DAILY,
                    priority = ReminderPriority.PERSISTENT_NUDGE,
                    maxNudges = 5,
                    nudgeIntervalMinutes = 3
                )
            )
            db.reminderDao().upsert(
                ReminderEntity(
                    title = "Review Evening Plan",
                    notes = "Prepare tomorrow's first block",
                    triggerAtEpochMillis = now + 7_200_000L,
                    repeatFrequency = RepeatFrequency.ONCE,
                    priority = ReminderPriority.STANDARD
                )
            )
        }
    }
}
