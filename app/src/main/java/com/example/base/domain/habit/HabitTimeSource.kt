package com.example.base.domain.habit

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class HabitMoment(val instant: Instant, val zone: ZoneId) {
    val date: LocalDate get() = instant.atZone(zone).toLocalDate()
}

interface HabitTimeSource {
    fun now(): HabitMoment
    val changes: Flow<HabitMoment>
}

/** Resolve the device zone on every read, rather than caching Clock.systemDefaultZone(). */
class SystemHabitTimeSource(
    private val clock: Clock = Clock.systemUTC(),
    private val zone: () -> ZoneId = { ZoneId.systemDefault() }
) : HabitTimeSource {
    override fun now() = HabitMoment(clock.instant(), zone())
    override val changes: Flow<HabitMoment> get() = flow { emit(now()) }
}
