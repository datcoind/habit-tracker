package com.example.base.domain.habit

import kotlinx.coroutines.flow.StateFlow

data class Habit(
    val id: String,
    val name: String,
    val minutes: Int = 0,
    val created: String,
    val completedDates: Set<String> = emptySet(),
    val archivedAt: String? = null,
    val type: HabitType = HabitType.REGULAR,
    val icon: Int = 73,
    val color: Int = 0,
    val days: Int = 127,
    val period: HabitPeriod = HabitPeriod.DAYS,
    val frequency: Int = 1,
    val dayPart: Int = 0,
    val goalType: HabitGoal = HabitGoal.OFF,
    val goal: Int = 1,
    val endDate: String? = null,
    val encouragement: String = "",
    val reminder: Int? = null,
    val progress: Map<String, Int> = emptyMap(),
    val skippedDates: Set<String> = emptySet(),
    val notes: Map<String, HabitNote> = emptyMap(),
    val scheduleHistory: List<HabitScheduleVersion> = emptyList(),
    val lastProgress: Map<String, Int> = emptyMap(),
)

enum class HabitType {
    REGULAR,
    NEGATIVE,
    ONE_TIME,
}

enum class HabitPeriod {
    DAYS,
    WEEK,
    MONTH,
    YEAR,
}

enum class HabitGoal {
    OFF,
    REPETITIONS,
    DURATION,
}

data class HabitNote(val text: String = "", val mood: Int = -1)

/** Calendar rules shared by Today, reminders and history. Existing records remain daily. */
fun Habit.isScheduledOn(date: java.time.LocalDate): Boolean {
    if (scheduleHistory.isNotEmpty())
        return forDate(date).copy(scheduleHistory = emptyList()).isScheduledOn(date)
    if (date.isBefore(java.time.LocalDate.parse(created))) return false
    if (type == HabitType.ONE_TIME) {
        if (date.isBefore(java.time.LocalDate.parse(endDate ?: created))) return false
    } else if (endDate != null && date.isAfter(java.time.LocalDate.parse(endDate))) return false
    if (archivedAt != null && date.isAfter(java.time.LocalDate.parse(archivedAt))) return false
    if (
        type == HabitType.ONE_TIME &&
            completedDates.any {
                java.time.LocalDate.parse(it).isBefore(date)
            }
    )
        return false
    return period != HabitPeriod.DAYS || days and (1 shl (date.dayOfWeek.value - 1)) != 0
}

fun Habit.validated(): Habit {
    require(name.isNotBlank() && name.length <= 80)
    require(icon in 1..205 && color in 0..19 && days in 1..127 && dayPart in 0..3)
    require(
        frequency in
            1..when (period) {
                    HabitPeriod.DAYS -> 7
                    HabitPeriod.WEEK -> 7
                    HabitPeriod.MONTH -> 31
                    HabitPeriod.YEAR -> 366
                }
    )
    require(goal in 1..1440 && minutes in 0..240 && encouragement.length <= 500)
    require(reminder == null || reminder in 0..1439)
    val start = java.time.LocalDate.parse(created)
    require(endDate == null || !java.time.LocalDate.parse(endDate).isBefore(start))
    progress.forEach { (date, value) ->
        java.time.LocalDate.parse(date)
        require(value in 0..1440)
    }
    lastProgress.forEach { (date, value) ->
        java.time.LocalDate.parse(date)
        require(value in 0..1440)
    }
    (completedDates + skippedDates + notes.keys).forEach { java.time.LocalDate.parse(it) }
    require(notes.values.all { it.text.length <= 4000 && it.mood in -1..4 })
    require(
        scheduleHistory.map { it.effective } ==
            scheduleHistory.map { it.effective }.distinct().sorted()
    )
    scheduleHistory.forEach { version ->
        require(!java.time.LocalDate.parse(version.effective).isBefore(start))
        copy(
                type = version.type,
                days = version.days,
                period = version.period,
                frequency = version.frequency,
                dayPart = version.dayPart,
                goalType = version.goalType,
                goal = version.goal,
                endDate = version.endDate,
                scheduleHistory = emptyList(),
            )
            .validated()
    }
    return this
}

data class HabitProfile(
    val wake: Int = 420,
    val sleep: Int = 1380,
    val target: Int = 0,
    val firstHabit: String = "",
    val goal: Int = 10,
    val finished: Boolean = false,
    val targets: List<Int> = listOf(target),
    val firstHabitPresetId: Int? = null,
) {
    val selectedTargets: List<Int>
        get() =
            normalizeHabitTargets(
                    targets,
                    target,
                )
                .let { if (it.first() == target) it else listOf(target.coerceIn(0, 5)) }
}

interface HabitRepository {
    val habits: StateFlow<List<Habit>>
    val profile: StateFlow<HabitProfile>

    suspend fun updateProfile(profile: HabitProfile)

    suspend fun finishSetup(name: String, minutes: Int)

    suspend fun addHabit(name: String, minutes: Int)

    suspend fun resetHabit(id: String)

    suspend fun deleteHabit(id: String)

    suspend fun setArchived(id: String, archived: Boolean)

    suspend fun toggle(id: String, date: String)

    suspend fun saveHabit(habit: Habit)

    suspend fun recordProgress(id: String, date: String, value: Int)

    suspend fun skip(id: String, date: String)

    suspend fun saveNote(id: String, date: String, note: HabitNote)
}

fun Habit.periodCompletions(date: java.time.LocalDate): Int {
    val start =
        when (period) {
            HabitPeriod.DAYS -> date
            HabitPeriod.WEEK -> date.minusDays((date.dayOfWeek.value - 1).toLong())
            HabitPeriod.MONTH -> date.withDayOfMonth(1)
            HabitPeriod.YEAR -> date.withDayOfYear(1)
        }
    val end =
        when (period) {
            HabitPeriod.DAYS -> date
            HabitPeriod.WEEK -> start.plusDays(6)
            HabitPeriod.MONTH -> start.plusMonths(1).minusDays(1)
            HabitPeriod.YEAR -> start.plusYears(1).minusDays(1)
        }
    return completedDates.count {
        val d = java.time.LocalDate.parse(it)
        !d.isBefore(start) && !d.isAfter(end)
    }
}
