package com.example.base.domain.habit

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class HabitLocalTimeTest {
    @Test fun changingZonesUsesTheNewLocalDayWithoutRecreatingTheClock() {
        var zone=ZoneId.of("Asia/Ho_Chi_Minh")
        val source=SystemHabitTimeSource(Clock.fixed(Instant.parse("2026-12-25T00:00:00Z"),ZoneOffset.UTC)){zone}
        assertEquals(LocalDate.parse("2026-12-25"),source.now().date)
        zone=ZoneId.of("Pacific/Honolulu")
        assertEquals(LocalDate.parse("2026-12-24"),source.now().date)
    }
    @Test fun dstDaysRolloverAtLocalMidnightRatherThanAfter24Hours() {
        val zone=ZoneId.of("America/New_York")
        val fixtures=listOf(
            "2026-03-09T03:59:59Z" to "2026-03-08",
            "2026-03-09T04:00:00Z" to "2026-03-09",
            "2026-11-02T04:59:59Z" to "2026-11-01",
            "2026-11-02T05:00:00Z" to "2026-11-02"
        )
        fixtures.forEach{(instant,date)->
            val time=SystemHabitTimeSource(Clock.fixed(Instant.parse(instant),ZoneOffset.UTC)){zone}
            val h=Habit("a","Read",created="2026-01-01")
            assertEquals(LocalDate.parse(date),time.now().date)
            assertEquals(HabitItemStatus.PENDING,h.itemStatus(LocalDate.parse(date),time.now().date))
            assertEquals(HabitItemStatus.MISSED,h.itemStatus(LocalDate.parse(date).minusDays(1),time.now().date))
        }
    }
}
