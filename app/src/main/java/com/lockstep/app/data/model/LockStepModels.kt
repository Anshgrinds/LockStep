package com.lockstep.app.data.model

import java.time.DayOfWeek

enum class TaskType(
    val displayName: String,
    val description: String
) {
    MATH("Math Solver", "Solve arithmetic problems before dismissal"),
    PHRASE("Phrase Typing", "Type an exact anti-autopilot phrase"),
    SHAKE("Shake Counter", "Physically shake the phone to wake up"),
    PUSHUPS("Push-Up Counter", "Use proximity sensor or camera reps"),
    QR_PHOTO("QR / Photo Gate", "Scan a target QR code or verify photo")
}

enum class MathDifficulty(val displayName: String, val problemCount: Int) {
    EASY("Easy", 2),
    MEDIUM("Medium", 3),
    HARD("Hard", 4)
}

enum class ReminderPriority(val displayName: String, val description: String) {
    STANDARD("Standard", "Single clean notification at scheduled time"),
    PERSISTENT_NUDGE("Persistent Nudge", "Escalates with repeated nudges until confirmed")
}

enum class RepeatFrequency(val displayName: String) {
    ONCE("One-off"),
    DAILY("Daily"),
    WEEKLY("Weekly")
}

data class TaskConfig(
    val taskType: TaskType,
    val mathDifficulty: MathDifficulty = MathDifficulty.MEDIUM,
    val targetCount: Int = 15,
    val customPhrase: String = "I am awake and ready to execute",
    val expectedQrValue: String = "LOCKSTEP_WAKE"
)

fun Set<DayOfWeek>.toShortSummary(): String {
    if (isEmpty()) return "Once"
    if (size == 7) return "Every day"
    val weekdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY
    )
    if (this == weekdays) return "Weekdays"
    val weekend = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
    if (this == weekend) return "Weekends"
    return sortedBy { it.value }.joinToString(" ") {
        it.name.take(3).lowercase().replaceFirstChar { ch -> ch.uppercase() }
    }
}
