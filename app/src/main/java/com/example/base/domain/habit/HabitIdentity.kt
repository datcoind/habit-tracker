package com.example.base.domain.habit

import java.util.Locale

/** The reference catalogue identifies existing habits by name. Share the rule with every writer. */
fun String.habitNameKey(): String = trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)

fun Iterable<Habit>.existingHabit(name: String, excludingId: String? = null): Habit? {
    val key = name.habitNameKey()
    return firstOrNull { it.id != excludingId && it.archivedAt == null && it.name.habitNameKey() == key }
}

class DuplicateHabitException(val existingId: String) :
    IllegalArgumentException("Habit already exists")
