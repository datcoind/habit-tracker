package com.example.base.habit

import android.os.Bundle
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import com.example.base.R
import com.example.base.ui.activities.MainActivity
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

/** Changes only this test process's default zone; the phone's time/zone settings are untouched. */
class HabitTimezoneUiTest {
    private fun launch(): ActivityScenario<MainActivity> {
        val i = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
        i.uiAutomation
            .executeShellCommand(
                "am start -n com.example.base/com.example.base.ui.activities.MainActivity"
            )
            .use { android.os.ParcelFileDescriptor.AutoCloseInputStream(it).readBytes() }
        Thread.sleep(500)
        return ActivityScenario.launch(MainActivity::class.java)
    }

    @Test
    fun todayFollowsNewLocalDateWhenReturningFromBackground() {
        val original = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Etc/GMT+12"))
            launch().use { scenario ->
                scenario.moveToState(Lifecycle.State.CREATED)
                TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"))
                scenario.moveToState(Lifecycle.State.RESUMED)
                val expected =
                    LocalDate.now(ZoneId.of("Pacific/Kiritimati"))
                        .format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
                scenario.onActivity { activity ->
                    assertEquals(
                        expected,
                        activity.findViewById<TextView>(R.id.date).text.toString(),
                    )
                }
            }
        } finally {
            TimeZone.setDefault(original)
        }
    }

    @Test
    fun explicitlySelectedHistoryDateDoesNotJumpToTodayAfterTravel() {
        val original = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Etc/GMT+12"))
            val selected = LocalDate.now().minusDays(10)
            launch().use { scenario ->
                scenario.onActivity { activity ->
                    val host =
                        activity.supportFragmentManager.findFragmentById(R.id.nav_host_fragment)
                            as NavHostFragment
                    host.navController.navigate(
                        R.id.habitHomeFragment,
                        Bundle().apply { putString("selectedDate", selected.toString()) },
                    )
                }
                scenario.moveToState(Lifecycle.State.CREATED)
                TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"))
                scenario.moveToState(Lifecycle.State.RESUMED)
                val expected =
                    selected.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
                scenario.onActivity { activity ->
                    assertEquals(
                        expected,
                        activity.findViewById<TextView>(R.id.date).text.toString(),
                    )
                }
            }
        } finally {
            TimeZone.setDefault(original)
        }
    }

    @Test
    fun dateLineTravelRefreshesFollowingTodayAfterRecreation() {
        val original = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Etc/GMT+12"))
            launch().use { scenario ->
                scenario.onActivity { activity ->
                    val host =
                        activity.supportFragmentManager.findFragmentById(R.id.nav_host_fragment)
                            as NavHostFragment
                    host.navController.navigate(R.id.habitHomeFragment)
                }
                TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"))
                scenario.recreate()
                val expected =
                    LocalDate.now(ZoneId.of("Pacific/Kiritimati"))
                        .format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
                scenario.onActivity { activity ->
                    assertEquals(
                        expected,
                        activity.findViewById<TextView>(R.id.date).text.toString(),
                    )
                }
            }
        } finally {
            TimeZone.setDefault(original)
        }
    }
}
