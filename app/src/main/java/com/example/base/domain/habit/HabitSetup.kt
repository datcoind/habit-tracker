package com.example.base.domain.habit

import java.time.LocalDate

/** The reference keeps selection order and uses the first selected target for suggestions. */
fun normalizeHabitTargets(targets: List<Int>, fallback: Int = 0): List<Int> =
    targets.filter { it in 0..5 }.distinct().ifEmpty { listOf(fallback.coerceIn(0, 5)) }

fun toggleHabitTarget(targets: List<Int>, target: Int): List<Int> {
    val selected = normalizeHabitTargets(targets)
    if (target !in 0..5 || selected == listOf(target)) return selected
    return if (target in selected) selected - target else selected + target
}

/** Creates only the chosen habit; the progress animation never writes achievements or check-ins. */
class BuildFirstHabitUseCase {
    operator fun invoke(
        profile: HabitProfile,
        template: Habit?,
        id: String,
        today: LocalDate
    ): Habit? {
        val name = profile.firstHabit.trim()
        if (name.isEmpty()) return null
        val base = template ?: Habit(id, name, created = today.toString(), icon = 39)
        val timed = profile.goal > 0
        return base.copy(
            id = id,
            name = name,
            created = today.toString(),
            goalType = if (timed) HabitGoal.DURATION else if (base.goalType == HabitGoal.DURATION) HabitGoal.OFF else base.goalType,
            goal = if (timed) profile.goal else if (base.goalType == HabitGoal.DURATION) 1 else base.goal,
            minutes = if (timed) profile.goal.coerceAtMost(240) else if (base.goalType == HabitGoal.DURATION) 0 else base.minutes,
            completedDates = emptySet(),
            skippedDates = emptySet(),
            progress = emptyMap(),
            lastProgress = emptyMap(),
            notes = emptyMap(),
            scheduleHistory = emptyList(),
            archivedAt = null
        ).validated()
    }
}

/** A deliberate restart discards this habit's records and effective schedule history only. */
fun Habit.restartedOn(today: LocalDate): Habit = copy(
    created = today.toString(),
    completedDates = emptySet(),
    skippedDates = emptySet(),
    progress = emptyMap(),
    lastProgress = emptyMap(),
    notes = emptyMap(),
    scheduleHistory = emptyList(),
    endDate = endDate?.takeUnless { LocalDate.parse(it).isBefore(today) }
).validated()
