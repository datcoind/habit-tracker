package com.example.base.domain.habit

import kotlinx.coroutines.flow.StateFlow

data class ReminderPreference(
    val enabled: Boolean = false,
    val minute: Int = 480,
    val days: Int = 127
)

data class HabitSettings(
    val firstDay: Int = 7,
    val afternoon: Int = 720,
    val evening: Int = 1080,
    val language: String = "en",
    val reminders: List<ReminderPreference> = listOf(
        ReminderPreference(minute = 1350),
        ReminderPreference(minute = 500),
        ReminderPreference(minute = 860),
        ReminderPreference(minute = 1160)
    )
)

interface HabitSettingsRepository {
    val settings: StateFlow<HabitSettings>
    suspend fun save(settings: HabitSettings)
    suspend fun saveFeedback(text: String)
    suspend fun exportBackup(): String
    suspend fun restoreBackup(json: String)
    suspend fun writeBackup(destination: String)
    suspend fun readBackup(source: String): String
    suspend fun clearAll()
}
