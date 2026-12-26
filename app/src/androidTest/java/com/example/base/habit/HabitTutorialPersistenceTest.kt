package com.example.base.habit

import androidx.test.platform.app.InstrumentationRegistry
import com.example.base.data.habit.LocalHabitTutorialRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class HabitTutorialPersistenceTest {
    @Test
    fun tutorialResumesAndStaysDismissedAfterSkip(): Unit = runBlocking {
        val c = InstrumentationRegistry.getInstrumentation().targetContext
        val key = "tutorial_test_${System.nanoTime()}"
        try {
            val r = LocalHabitTutorialRepository(c, key)
            assertEquals(-1, r.step.value)
            r.begin()
            r.advance()
            assertEquals(1, LocalHabitTutorialRepository(c, key).step.value)
            r.finish()
            assertEquals(-1, LocalHabitTutorialRepository(c, key).step.value)
            r.begin()
            repeat(4) { r.advance() }
            assertEquals(-1, r.step.value)
        } finally {
            c.getSharedPreferences(key, 0).edit().clear().commit()
        }
    }
}
