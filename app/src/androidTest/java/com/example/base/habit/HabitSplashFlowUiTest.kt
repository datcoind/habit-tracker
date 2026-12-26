package com.example.base.habit

import android.app.Activity
import androidx.lifecycle.LifecycleOwner
import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.base.MyApplication
import com.example.base.R
import com.example.base.ads.habit.HabitAdGateway
import com.example.base.ads.startup.SplashAds
import com.example.base.di.startupModule
import com.example.base.domain.habit.HabitRepository
import com.example.base.domain.startup.SplashAdPolicy
import com.example.base.domain.startup.SplashConfigRepository
import com.example.base.ui.activities.MainActivity
import kotlinx.coroutines.CompletableDeferred
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.loadKoinModules
import org.koin.core.context.unloadKoinModules
import org.koin.dsl.module

/** Deterministic startup flow checks: no real consent form, SDK initialization or ad requests. */
@RunWith(AndroidJUnit4::class)
class HabitSplashFlowUiTest {
    private val instrumentation
        get() = InstrumentationRegistry.getInstrumentation()

    private val remote = CompletableDeferred<SplashAdPolicy>()
    private val ads = FakeAds()
    private val overrides = module {
        factory<HabitAdGateway> {
            object : HabitAdGateway {
                override val nativeEnabled = false
                override val interstitialEnabled = false

                override fun loadIntroNative(
                    activity: Activity,
                    owner: LifecycleOwner,
                    result: (HabitAdGateway.Native?) -> Unit,
                ): AutoCloseable = error("Disabled")

                override fun loadInterstitial(
                    activity: Activity,
                    owner: LifecycleOwner,
                    events: SplashAds.Events,
                ): AutoCloseable = error("Disabled")
            }
        }
        single<SplashConfigRepository> {
            object : SplashConfigRepository {
                override suspend fun prepare() = remote.await()
            }
        }
        factory<SplashAds> { ads }
    }
    private var scenario: ActivityScenario<MainActivity>? = null
    private var originalInitialized = false
    private val repository
        get() = GlobalContext.get().get<HabitRepository>()

    private var originalProfile: com.example.base.domain.habit.HabitProfile? = null
    private var originalHabits: List<com.example.base.domain.habit.Habit>? = null
    private val expectedNext
        get() =
            if (repository.profile.value.finished) R.id.habitHomeFragment else R.id.introFragment

    @Before
    fun open() {
        originalProfile = repository.profile.value
        originalHabits = repository.habits.value
        main {
            originalInitialized = MyApplication.instance.startupInitialized
            MyApplication.instance.startupInitialized = false
            loadKoinModules(overrides)
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario!!.onActivity {
            it.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        instrumentation.waitForIdleSync()
        assertDestination(R.id.habitSplashFragment)
    }

    @After
    fun restore() {
        scenario?.close()
        main {
            unloadKoinModules(overrides)
            loadKoinModules(startupModule)
            MyApplication.instance.startupInitialized = originalInitialized
        }
        assertEquals(originalProfile, repository.profile.value)
        assertEquals(originalHabits, repository.habits.value)
    }

    @Test
    fun remoteFirstWaitsForConsentAndClosingAdAdvancesOnlyOnce() {
        main { remote.complete(SplashAdPolicy(true)) }
        idle()
        assertEquals(0, ads.loadCount)
        assertDestination(R.id.habitSplashFragment)
        val screenshot = instrumentation.uiAutomation.takeScreenshot()
        val directory =
            java.io
                .File(instrumentation.targetContext.getExternalFilesDir(null), "startup-review")
                .apply { mkdirs() }
        java.io.File(directory, "splash.png").outputStream().use {
            screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
        screenshot.recycle()
        main { ads.consent!!.invoke(true) }
        idle()
        assertEquals(1, ads.loadCount)
        main { ads.loaded() }
        idle()
        assertEquals(1, ads.showCount)
        assertDestination(R.id.habitSplashFragment)
        main { ads.events!!.onClosed() }
        idle()
        assertDestination(expectedNext)
        val firstEntry = currentEntry()
        main {
            ads.events!!.onClosed()
            ads.events!!.onFailure()
        }
        idle()
        assertEquals(firstEntry, currentEntry())
        scenario!!.onActivity { activity -> assertFalse(nav(activity).popBackStack()) }
    }

    @Test
    fun consentFirstCannotLoadBeforeRemoteConfig() {
        main { ads.consent!!.invoke(true) }
        idle()
        assertEquals(0, ads.loadCount)
        main { remote.complete(SplashAdPolicy(true)) }
        idle()
        assertEquals(1, ads.loadCount)
        main { ads.events!!.onFailure() }
        idle()
        assertDestination(expectedNext)
    }

    @Test
    fun deniedConsentSkipsAdsAfterRemoteIsReady() {
        main { ads.consent!!.invoke(false) }
        idle()
        assertDestination(R.id.habitSplashFragment)
        main { remote.complete(SplashAdPolicy(true)) }
        idle()
        assertEquals(0, ads.loadCount)
        assertDestination(expectedNext)
    }

    @Test
    fun disabledAdsStillWaitForConsentCompletion() {
        main { remote.complete(SplashAdPolicy(false)) }
        idle()
        assertDestination(R.id.habitSplashFragment)
        main { ads.consent!!.invoke(true) }
        idle()
        assertEquals(0, ads.loadCount)
        assertDestination(expectedNext)
    }

    @Test
    fun loadTimeoutIgnoresLateLoadedAd() {
        main {
            remote.complete(SplashAdPolicy(true, 250))
            ads.consent!!.invoke(true)
        }
        idle()
        assertEquals(1, ads.loadCount)
        val deadline = System.nanoTime() + 5_000_000_000L
        while (destination() == R.id.habitSplashFragment && System.nanoTime() < deadline) {
            Thread.sleep(50)
            idle()
        }
        assertDestination(expectedNext)
        main { ads.loaded() }
        idle()
        assertEquals(0, ads.showCount)
        assertTrue(ads.handleClosed)
    }

    @Test
    fun activityRecreationDuringConsentDoesNotRestartConsent() {
        main { remote.complete(SplashAdPolicy(true)) }
        idle()
        scenario!!.recreate()
        idle()
        assertEquals(1, ads.consentCount)
        assertEquals(0, ads.loadCount)
        assertDestination(R.id.habitSplashFragment)
        main { ads.consent!!.invoke(true) }
        idle()
        assertEquals(1, ads.loadCount)
        main { ads.events!!.onFailure() }
        idle()
        assertDestination(expectedNext)
    }

    @Test
    fun activityRecreationWhileAdIsShowingWaitsForClose() {
        main {
            remote.complete(SplashAdPolicy(true))
            ads.consent!!.invoke(true)
        }
        idle()
        main { ads.loaded() }
        idle()
        scenario!!.recreate()
        idle()
        assertEquals(1, ads.loadCount)
        assertEquals(1, ads.showCount)
        assertDestination(R.id.habitSplashFragment)
        main { ads.events!!.onClosed() }
        idle()
        assertDestination(expectedNext)
    }

    @Test
    fun activityRecreationWhileSdkIsOpeningDoesNotLoadAgain() {
        ads.reportOpenedOnShow = false
        main {
            remote.complete(SplashAdPolicy(true))
            ads.consent!!.invoke(true)
        }
        idle()
        main { ads.loaded() }
        idle()
        scenario!!.recreate()
        idle()
        assertEquals(1, ads.loadCount)
        assertEquals(1, ads.showCount)
        assertDestination(R.id.habitSplashFragment)
        main {
            ads.events!!.onOpened()
            ads.events!!.onClosed()
        }
        idle()
        assertDestination(expectedNext)
    }

    @Test
    fun backgroundLoadAndDismissalWaitForTheSplashToResume() {
        main {
            remote.complete(SplashAdPolicy(true))
            ads.consent!!.invoke(true)
        }
        idle()
        scenario!!.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
        main { ads.loaded() }
        idle()
        assertEquals(0, ads.showCount)
        assertDestination(R.id.habitSplashFragment)
        scenario!!.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        idle()
        assertEquals(1, ads.showCount)
        scenario!!.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
        main { ads.events!!.onClosed() }
        idle()
        assertDestination(R.id.habitSplashFragment)
        scenario!!.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        idle()
        assertDestination(expectedNext)
        assertEquals(1, ads.loadCount)
        assertEquals(1, ads.consentCount)
    }

    private fun main(action: () -> Unit) = instrumentation.runOnMainSync(action)

    private fun idle() = instrumentation.waitForIdleSync()

    private fun nav(activity: MainActivity) =
        (activity.supportFragmentManager.findFragmentById(R.id.nav_host_fragment)
                as NavHostFragment)
            .navController

    private fun destination(): Int? {
        var id: Int? = null
        scenario!!.onActivity { id = nav(it).currentDestination?.id }
        return id
    }

    private fun currentEntry(): String? {
        var id: String? = null
        scenario!!.onActivity { id = nav(it).currentBackStackEntry?.id }
        return id
    }

    private fun assertDestination(id: Int) = assertEquals(id, destination())

    private class FakeAds : SplashAds {
        var consent: ((Boolean) -> Unit)? = null
        var events: SplashAds.Events? = null
        var consentCount = 0
        var loadCount = 0
        var showCount = 0
        var handleClosed = false
        var reportOpenedOnShow = true

        override fun gatherConsent(activity: Activity, result: (Boolean) -> Unit) {
            consentCount++
            consent = result
        }

        override fun loadInterstitial(
            activity: Activity,
            owner: LifecycleOwner,
            events: SplashAds.Events,
        ): AutoCloseable {
            loadCount++
            this.events = events
            return AutoCloseable {}
        }

        fun loaded() =
            events!!.onLoaded(
                object : SplashAds.Interstitial {
                    override fun show(activity: Activity): Boolean {
                        showCount++
                        if (reportOpenedOnShow) events!!.onOpened()
                        return true
                    }

                    override fun close() {
                        handleClosed = true
                    }
                }
            )
    }
}
