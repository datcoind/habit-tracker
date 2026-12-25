package com.example.base.habit

import android.widget.TextView
import android.os.Bundle
import androidx.navigation.fragment.NavHostFragment
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import com.example.base.R
import com.example.base.ui.activities.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.TimeZone

/** Changes only this test process's default zone; the phone's time/zone settings are untouched. */
class HabitTimezoneUiTest {
    @Test fun todayFollowsNewLocalDateWhenReturningFromBackground() {
        val original=TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Etc/GMT+12"))
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.moveToState(Lifecycle.State.CREATED)
                TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"))
                scenario.moveToState(Lifecycle.State.RESUMED)
                val expected=LocalDate.now(ZoneId.of("Pacific/Kiritimati")).format(DateTimeFormatter.ofPattern("d MMM",Locale.getDefault()))
                scenario.onActivity { activity -> assertEquals(expected,activity.findViewById<TextView>(R.id.date).text.toString()) }
            }
        } finally {TimeZone.setDefault(original)}
    }
    @Test fun explicitlySelectedHistoryDateDoesNotJumpToTodayAfterTravel() {
        val original=TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Etc/GMT+12"))
            val selected=LocalDate.now().minusDays(10)
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { activity ->
                    val host=activity.supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                    host.navController.navigate(R.id.habitHomeFragment,Bundle().apply{putString("selectedDate",selected.toString())})
                }
                scenario.moveToState(Lifecycle.State.CREATED)
                TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"))
                scenario.moveToState(Lifecycle.State.RESUMED)
                val expected=selected.format(DateTimeFormatter.ofPattern("d MMM",Locale.getDefault()))
                scenario.onActivity{activity->assertEquals(expected,activity.findViewById<TextView>(R.id.date).text.toString())}
            }
        } finally {TimeZone.setDefault(original)}
    }

}
