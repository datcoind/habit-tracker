package com.example.base.ads

import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.*
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.base.BuildConfig
import com.example.base.R
import com.example.base.ads.network.AppNetworkAds
import com.example.base.domain.ads.AdNetworkSelection
import com.example.base.ui.activities.MainActivity
import org.hamcrest.CoreMatchers.`is`
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

/** No request/SDK initialization: exercise selection/persistence and the disabled consent gate. */
@RunWith(AndroidJUnit4::class)
class AdNetworkIntegrationUiTest {
    private var scenario: ActivityScenario<MainActivity>? = null
    private var previous: AdNetworkSelection? = null

    @Before
    fun open() {
        Assume.assumeTrue(BuildConfig.FLAVOR == "nextgen")
        scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario!!.onActivity { activity ->
            val ads = GlobalContext.get().get<AppNetworkAds>()
            previous = ads.selection.value
            ads.setEnabled(false)
            ads.select("nextgen")
            val nav =
                (activity.supportFragmentManager.findFragmentById(R.id.nav_host_fragment)
                        as NavHostFragment)
                    .navController
            nav.navigate(R.id.adNetworkFragment)
        }
    }

    @After
    fun restore() {
        previous?.let { old ->
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                GlobalContext.get().get<AppNetworkAds>().apply {
                    select(old.selected)
                    setEnabled(old.enabled)
                }
            }
        }
        scenario?.close()
    }

    @Test
    fun changingNetworkSurvivesActivityRecreation() {
        onView(withId(R.id.networkSelector)).perform(click())
        onData(`is`("unity")).perform(click())
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            assertEquals("unity", GlobalContext.get().get<AppNetworkAds>().selection.value.selected)
        }
        scenario!!.recreate()
        onView(withId(R.id.networkSelector)).check(matches(withSpinnerText("unity")))
    }

    @Test
    fun disabledLoadDoesNotStartConsentOrSdk() {
        onView(withId(R.id.loadAdButton)).perform(click())
        onView(withId(R.id.networkStatus)).check(matches(withText(R.string.ads_disabled)))
    }
}
