package com.example.base.domain.habit

import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class JourneyTask(val title: String, val description: String, val icon: String)
data class Journey(
    val id: Int,
    val title: String,
    val description: String,
    val image: String,
    val tasks: List<JourneyTask>,
    val days: Int = 30,
    val keyResults: List<String> = emptyList(),
    val expectations: List<String> = emptyList()
)

data class JourneyProgress(
    val journeyId: Int,
    val started: String,
    val completed: Set<String> = emptySet()
) {
    fun currentDay(today: LocalDate): Int =
        (ChronoUnit.DAYS.between(LocalDate.parse(started), today).toInt() + 1).coerceIn(1, 30)

    fun isDone(day: Int, task: Int) = "$day:$task" in completed
}

interface JourneyRepository {
    val progress: StateFlow<List<JourneyProgress>>
    suspend fun catalog(): List<Journey>
    suspend fun join(id: Int)
    suspend fun restart(id: Int)
    suspend fun quit(id: Int)
    suspend fun toggle(id: Int, day: Int, task: Int)
}

/** Local recommendations, stable across launches; no remote API or tracking. */
class RecommendJourneysUseCase {
    operator fun invoke(catalog: List<Journey>, target: Int): List<Journey> {
        val ids = when (target) {
            1 -> listOf(12, 7, 2)
            2 -> listOf(11, 9, 1)
            3 -> listOf(10, 5, 4)
            4 -> listOf(11, 9, 12)
            5 -> listOf(2, 1, 7)
            else -> listOf(3, 1, 4)
        }
        return ids.mapNotNull { id -> catalog.find { it.id == id } }
    }
}
