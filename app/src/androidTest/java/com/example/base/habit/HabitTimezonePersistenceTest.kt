package com.example.base.habit

import androidx.test.platform.app.InstrumentationRegistry
import com.example.base.data.habit.LocalHabitRepository
import com.example.base.domain.habit.*
import com.example.base.ui.fragments.habit.shared.state.HabitViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class HabitTimezonePersistenceTest {
    private class TravelTime(var zone: ZoneId) : HabitTimeSource {
        var instant = Instant.parse("2026-12-25T10:00:00Z")

        override fun now() = HabitMoment(instant, zone)

        override val changes
            get() = flow { emit(now()) }
    }

    @Test
    fun westboundFlightRetainsSavedDatesAndRepeatedCheckInDoesNotEarnAnotherDay(): Unit =
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val key = "tz_west_${UUID.randomUUID()}"
            val time = TravelTime(ZoneId.of("Pacific/Kiritimati")) // Dec 26, 00:00
            try {
                val repo = LocalHabitRepository(context, key, time = time)
                repo.saveHabit(Habit("a", "Read", created = "2026-12-20"))
                repo.recordProgress("a", "2026-12-26", 1)
                time.zone = ZoneId.of("Etc/GMT+12") // Dec 24, 22:00: repeats earlier local dates.
                val restored = LocalHabitRepository(context, key, time = time)
                assertTrue("2026-12-26" in restored.habits.value.single().completedDates)
                restored.recordProgress("a", "2026-12-24", 1)
                restored.recordProgress("a", "2026-12-24", 1)
                assertEquals(
                    setOf("2026-12-24", "2026-12-26"),
                    restored.habits.value.single().completedDates,
                )
                assertEquals(
                    2,
                    CalculateHistoryUseCase()(restored.habits.value, time.now().date).completions,
                )
                try {
                    restored.recordProgress("a", "2026-12-27", 1)
                    fail("Future check-in accepted")
                } catch (_: IllegalArgumentException) {}
            } finally {
                context.getSharedPreferences(key, 0).edit().clear().commit()
            }
        }

    @Test
    fun eastboundDateLineJumpDoesNotFabricateCompletionOnTheMissingDate(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val key = "tz_east_${UUID.randomUUID()}"
        val time = TravelTime(ZoneId.of("Etc/GMT+12"))
        try {
            val repo = LocalHabitRepository(context, key, time = time)
            repo.saveHabit(Habit("a", "Read", created = "2026-12-20"))
            repo.recordProgress("a", "2026-12-24", 1)
            time.zone = ZoneId.of("Pacific/Kiritimati")
            val h = repo.habits.value.single()
            assertEquals(LocalDate.parse("2026-12-26"), time.now().date)
            assertEquals(
                HabitItemStatus.MISSED,
                h.itemStatus(LocalDate.parse("2026-12-25"), time.now().date),
            )
            assertEquals(0, CalculateHistoryUseCase()(listOf(h), time.now().date).currentStreak)
            assertFalse("2026-12-25" in h.completedDates)
            repo.recordProgress("a", "2026-12-26", 1)
            assertEquals(
                1,
                CalculateHistoryUseCase()(repo.habits.value, time.now().date).currentStreak,
            )
        } finally {
            context.getSharedPreferences(key, 0).edit().clear().commit()
        }
    }

    @Test
    fun viewModelUsesTheCurrentConfiguredWeekBoundary(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val key = "tz_week_${UUID.randomUUID()}"
        val time = TravelTime(ZoneId.of("UTC"))
        time.instant = Instant.parse("2026-12-21T12:00:00Z")
        try {
            val repo = LocalHabitRepository(context, key, time = time)
            repo.saveHabit(
                Habit("a", "Read", created = "2026-12-20", period = HabitPeriod.WEEK, frequency = 1)
            )
            repo.recordProgress("a", "2026-12-20", 1)
            var firstDay = 7
            val model = HabitViewModel(repo, CalculateHistoryUseCase(), time) { firstDay }
            assertEquals(1, model.history().scheduledCount)
            firstDay = 1
            assertEquals(2, model.history().scheduledCount)
        } finally {
            context.getSharedPreferences(key, 0).edit().clear().commit()
        }
    }
}
