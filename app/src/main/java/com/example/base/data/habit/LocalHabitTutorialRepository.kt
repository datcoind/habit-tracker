package com.example.base.data.habit

import android.content.Context
import com.example.base.domain.habit.HabitTutorialRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class LocalHabitTutorialRepository(context: Context, storageName: String = "habit_tutorial_v1") :
    HabitTutorialRepository {
    private val prefs = context.getSharedPreferences(storageName, 0)
    private val current = MutableStateFlow(prefs.getInt("step", -1))
    override val step = current.asStateFlow()

    private suspend fun save(value: Int) =
        withContext(Dispatchers.IO) {
            check(prefs.edit().putInt("step", value).commit())
            current.value = value
        }

    override suspend fun begin() = save(0)

    override suspend fun advance() = save(if (current.value in 0..2) current.value + 1 else -1)

    override suspend fun finish() = save(-1)
}
