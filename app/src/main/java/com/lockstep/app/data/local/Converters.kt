package com.lockstep.app.data.local

import androidx.room.TypeConverter
import com.lockstep.app.data.model.MathDifficulty
import com.lockstep.app.data.model.ReminderPriority
import com.lockstep.app.data.model.RepeatFrequency
import com.lockstep.app.data.model.TaskType
import java.time.DayOfWeek

class Converters {

    @TypeConverter
    fun fromDayOfWeekSet(days: Set<DayOfWeek>): String =
        days.sortedBy { it.value }.joinToString(",") { it.name }

    @TypeConverter
    fun toDayOfWeekSet(raw: String): Set<DayOfWeek> =
        if (raw.isBlank()) emptySet()
        else raw.split(",").mapNotNull { runCatching { DayOfWeek.valueOf(it.trim()) }.getOrNull() }.toSet()

    @TypeConverter
    fun fromTaskType(value: TaskType): String = value.name

    @TypeConverter
    fun toTaskType(raw: String): TaskType =
        runCatching { TaskType.valueOf(raw) }.getOrDefault(TaskType.MATH)

    @TypeConverter
    fun fromNullableTaskType(value: TaskType?): String? = value?.name

    @TypeConverter
    fun toNullableTaskType(raw: String?): TaskType? =
        raw?.let { runCatching { TaskType.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromMathDifficulty(value: MathDifficulty): String = value.name

    @TypeConverter
    fun toMathDifficulty(raw: String): MathDifficulty =
        runCatching { MathDifficulty.valueOf(raw) }.getOrDefault(MathDifficulty.MEDIUM)

    @TypeConverter
    fun fromReminderPriority(value: ReminderPriority): String = value.name

    @TypeConverter
    fun toReminderPriority(raw: String): ReminderPriority =
        runCatching { ReminderPriority.valueOf(raw) }.getOrDefault(ReminderPriority.STANDARD)

    @TypeConverter
    fun fromRepeatFrequency(value: RepeatFrequency): String = value.name

    @TypeConverter
    fun toRepeatFrequency(raw: String): RepeatFrequency =
        runCatching { RepeatFrequency.valueOf(raw) }.getOrDefault(RepeatFrequency.ONCE)
}
