package com.example.base.domain.habit

import kotlinx.coroutines.flow.StateFlow

interface HabitTutorialRepository {
    val step: StateFlow<Int>
    suspend fun begin()
    suspend fun advance()
    suspend fun finish()
}
