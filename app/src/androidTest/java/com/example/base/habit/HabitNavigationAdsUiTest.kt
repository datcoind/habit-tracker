package com.example.base.habit

import android.app.Activity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.*
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.base.MyApplication
import com.example.base.R
import com.example.base.ads.habit.HabitAdGateway
import com.example.base.ads.startup.SplashAds
import com.example.base.data.habit.LocalHabitRepository
import com.example.base.data.premium.LocalPremiumRepository
import com.example.base.di.startupModule
import com.example.base.domain.habit.*
import com.example.base.domain.premium.PremiumRepository
import com.example.base.domain.startup.*
import com.example.base.ui.activities.MainActivity
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.loadKoinModules
import org.koin.core.context.unloadKoinModules
import org.koin.dsl.module

/**
 * Isolated habit storage and controlled SDK callbacks: never requests a real ad or edits user data.
 */
@RunWith(AndroidJUnit4::class)
class HabitNavigationAdsUiTest {
    private val instrumentation
        get() = InstrumentationRegistry.getInstrumentation()

    private val context
        get() = instrumentation.targetContext

    private val gateway = FakeGateway()
    private val testStorage = "navigation_ads_test_${UUID.randomUUID()}"
    private lateinit var premium: LocalPremiumRepository
    private lateinit var originalPremium: PremiumRepository
    private var originalPremiumActive = false
    private val premiumStorage = "premium_test_${UUID.randomUUID()}"
    private lateinit var originalRepo: HabitRepository
    private lateinit var originalTutorial: HabitTutorialRepository
    private lateinit var repo: LocalHabitRepository
    private var originalProfile: HabitProfile? = null
    private var originalHabits: List<Habit>? = null
    private var originalInitialized = false
    private var scenario: ActivityScenario<MainActivity>? = null
    private val overrides = module {
        single<PremiumRepository> { premium }
        single<HabitRepository> { repo }
        single<HabitTutorialRepository> {
            object : HabitTutorialRepository {
                override val step = MutableStateFlow(-1)

                override suspend fun begin() = Unit

                override suspend fun advance() = Unit

                override suspend fun finish() = Unit
            }
        }
        factory<HabitAdGateway> { gateway }
        single<SplashConfigRepository> {
            object : SplashConfigRepository {
                override suspend fun prepare() = SplashAdPolicy(false)
            }
        }
        factory<SplashAds> {
            object : SplashAds {
                override fun gatherConsent(activity: Activity, result: (Boolean) -> Unit) =
                    result(true)

                override fun loadInterstitial(
                    activity: Activity,
                    owner: LifecycleOwner,
                    events: SplashAds.Events,
                ): AutoCloseable = error("Splash disabled in this test")
            }
        }
    }

    @Before
    fun isolateData() {
        originalPremium = GlobalContext.get().get()
        originalPremiumActive = originalPremium.active.value
        premium = LocalPremiumRepository(context, premiumStorage)
        originalRepo = GlobalContext.get().get()
        originalTutorial = GlobalContext.get().get()
        originalProfile = originalRepo.profile.value
        originalHabits = originalRepo.habits.value
        repo = LocalHabitRepository(context, storageName = testStorage)
        main {
            originalInitialized = MyApplication.instance.startupInitialized
            MyApplication.instance.startupInitialized = false
            loadKoinModules(overrides)
        }
    }

    @After
    fun restore() {
        scenario?.close()
        main {
            unloadKoinModules(overrides)
            loadKoinModules(startupModule)
            loadKoinModules(
                module {
                    single<PremiumRepository> { originalPremium }
                    single<HabitRepository> { originalRepo }
                    single<HabitTutorialRepository> { originalTutorial }
                }
            )
            MyApplication.instance.startupInitialized = originalInitialized
        }
        assertEquals(originalProfile, originalRepo.profile.value)
        assertEquals(originalHabits, originalRepo.habits.value)
        assertEquals(originalPremiumActive, originalPremium.active.value)
        context.deleteSharedPreferences(premiumStorage)
        context.deleteSharedPreferences(testStorage)
    }

    private fun launch(finished: Boolean = true) {
        runBlocking { repo.updateProfile(repo.profile.value.copy(finished = finished)) }
        instrumentation.sendStatus(
            2,
            android.os.Bundle().apply { putString("habit_test_launch", "true") },
        )
        scenario = ActivityScenario.launch(MainActivity::class.java)
        instrumentation.sendStatus(
            2,
            android.os.Bundle().apply { putString("habit_test_ready", "true") },
        )
        scenario!!.onActivity {
            it.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        awaitDestination(if (finished) R.id.habitHomeFragment else R.id.introFragment)
        idle()
    }

    @Test
    fun nativePreloadsOnSplashOnceAndIsReusedAcrossIntroPages() {
        launch(finished = false)
        assertEquals(1, gateway.nativeLoads)
        assertEquals(R.id.habitSplashFragment, gateway.nativeLoadDestination)
        assertEquals(1, gateway.nativeRenders)
        onView(withId(R.id.introNativeAdContainer)).check(matches(isDisplayed()))
        onActivity { activity ->
            val host =
                activity.supportFragmentManager.findFragmentById(R.id.nav_host_fragment)
                    as NavHostFragment
            val intro = host.childFragmentManager.primaryNavigationFragment!!
            assertSame(
                activity.findViewById<View>(R.id.introNativeAdContainer),
                intro.requireView().findViewById<View>(R.id.introNativeAdContainer),
            )
            assertEquals(1, activity.findViewById<android.view.ViewGroup>(R.id.main).childCount)
        }
        onView(withId(R.id.next)).perform(click())
        awaitDestination(R.id.sleepFragment)
        assertEquals(1, gateway.nativeLoads)
        assertEquals(1, gateway.nativeRenders)
        assertEquals(0, gateway.shows)
        onView(withId(R.id.next)).perform(click())
        awaitDestination(R.id.targetFragment)
        onView(withId(R.id.next)).perform(click())
        awaitDestination(R.id.firstHabitFragment)
        onView(withId(R.id.custom)).perform(click(), typeText("Test habit"))
        idle()
        onView(withId(R.id.introNativeAdContainer))
            .check(matches(withEffectiveVisibility(Visibility.GONE)))
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        idle()
        onView(withId(R.id.introNativeAdContainer)).check(matches(isDisplayed()))
        assertEquals(1, gateway.nativeLoads)
        assertEquals(1, gateway.nativeRenders)
        scenario!!.close()
        scenario = null
        launch(finished = true)
        assertEquals(1, gateway.nativeLoads)
        onView(withId(R.id.introNativeAdContainer)).check(doesNotExist())
        assertTrue(gateway.nativeCloses > 0)
    }

    @Test
    fun returningUserDoesNotPreloadOrDisplayIntroNative() {
        launch()
        assertEquals(0, gateway.nativeLoads)
        onView(withId(R.id.introNativeAdContainer)).check(doesNotExist())
    }

    @Test
    fun forwardDoubleTapAndToolbarBackEachShowExactlyOneInter() {
        launch()
        onActivity { activity ->
            activity.findViewById<View>(R.id.add).performClick()
            activity.findViewById<View>(R.id.add).performClick()
        }
        awaitShows(1)
        assertEquals(1, gateway.shows)
        assertDestination(R.id.habitHomeFragment)
        main { gateway.dismiss() }
        awaitDestination(R.id.habitCreateFragment)
        onView(withId(R.id.createOwn)).perform(click())
        awaitShows(2)
        main { gateway.dismiss() }
        awaitDestination(R.id.habitEditFragment)
        onView(withId(R.id.back)).perform(click())
        awaitShows(3)
        assertEquals(3, gateway.shows)
        assertDestination(R.id.habitEditFragment)
        main { gateway.dismiss() }
        awaitDestination(R.id.habitCreateFragment)
    }

    @Test
    fun systemBackShowsInterAndWaitsForClose() {
        launch()
        openCreateAutomatically()
        gateway.autoDismiss = false
        gateway.shows = 0
        androidx.test.espresso.Espresso.pressBack()
        awaitShows(1)
        assertEquals(1, gateway.shows)
        assertDestination(R.id.habitCreateFragment)
        main { gateway.dismiss() }
        awaitDestination(R.id.habitHomeFragment)
    }

    @Test
    fun backDialogCancelNeverShowsInterButConfirmDoes() {
        launch()
        openCreateAutomatically()
        onView(withId(R.id.createOwn)).perform(click())
        awaitDestination(R.id.habitEditFragment)
        onActivity { activity ->
            activity.findViewById<android.widget.EditText>(R.id.name).apply {
                setText("Unsaved test habit")
                clearFocus()
            }
        }
        idle()
        gateway.autoDismiss = false
        gateway.shows = 0
        androidx.test.espresso.Espresso.pressBack()
        idle()
        onView(withId(R.id.cancel)).check(matches(isDisplayed()))
        assertEquals(0, gateway.shows)
        assertDestination(R.id.habitEditFragment)
        onView(withId(R.id.cancel)).perform(click())
        idle()
        assertEquals(0, gateway.shows)
        assertDestination(R.id.habitEditFragment)
        onView(withId(R.id.back)).perform(click())
        idle()
        onView(withId(R.id.confirm)).perform(click())
        awaitShows(1)
        assertEquals(1, gateway.shows)
        assertDestination(R.id.habitEditFragment)
        main { gateway.dismiss() }
        awaitDestination(R.id.habitCreateFragment)
        assertTrue(repo.habits.value.isEmpty())
    }

    @Test
    fun changingAFilterWithoutLeavingTheScreenDoesNotShowInter() {
        launch()
        openCreateAutomatically()
        gateway.autoDismiss = false
        gateway.shows = 0
        onView(withId(R.id.negative)).perform(click())
        idle()
        assertDestination(R.id.habitCreateFragment)
        assertEquals(0, gateway.shows)
    }

    @Test
    fun switchingTabsAlsoUsesTheGate() {
        launch()
        onView(withId(R.id.habit_tab_journey)).perform(click())
        awaitShows(1)
        assertEquals(1, gateway.shows)
        assertDestination(R.id.habitHomeFragment)
        main { gateway.dismiss() }
        awaitDestination(R.id.habitJourneyFragment)
        androidx.test.espresso.Espresso.pressBack()
        awaitShows(2)
        assertEquals(2, gateway.shows)
        assertDestination(R.id.habitJourneyFragment)
        main { gateway.dismiss() }
        awaitDestination(R.id.habitHomeFragment)
    }

    @Test
    fun pendingLoadBlocksRepeatedBackAndLateFailureContinuesOnce() {
        gateway.holdLoads = true
        launch()
        onView(withId(R.id.add)).perform(click())
        idle()
        onView(withId(R.id.adLoadingDialogRoot)).inRoot(isDialog()).check(matches(isDisplayed()))
        androidx.test.espresso.Espresso.pressBack()
        idle()
        assertDestination(R.id.habitHomeFragment)
        assertEquals(0, gateway.shows)
        val first = gateway.pending!!
        main { first.onFailure() }
        awaitDestination(R.id.habitCreateFragment)
        onView(withId(R.id.adLoadingDialogRoot)).check(doesNotExist())
        main {
            first.onFailure()
            first.onLoaded(gateway.handle(first))
        }
        idle()
        assertDestination(R.id.habitCreateFragment)
        assertEquals(0, gateway.shows)
        assertTrue(gateway.interCloses > 0)
    }

    @Test
    fun backgroundLoadAndCloseWaitForResume() {
        gateway.holdLoads = true
        launch()
        debugState("launched")
        onView(withId(R.id.add)).perform(click())
        idle()
        debugState("before background")
        scenario!!.moveToState(Lifecycle.State.CREATED)
        debugState("backgrounded")
        val events = gateway.pending!!
        main { events.onLoaded(gateway.handle(events)) }
        idle()
        debugState("loaded in background")
        assertEquals(0, gateway.shows)
        assertDestination(R.id.habitHomeFragment)
        scenario!!.moveToState(Lifecycle.State.RESUMED)
        awaitShows(1)
        assertEquals(1, gateway.shows)
        debugState("before background")
        scenario!!.moveToState(Lifecycle.State.CREATED)
        debugState("backgrounded")
        main { gateway.dismiss() }
        idle()
        debugState("closed in background")
        assertDestination(R.id.habitHomeFragment)
        scenario!!.moveToState(Lifecycle.State.RESUMED)
        awaitDestination(R.id.habitCreateFragment)
    }

    @Test
    fun changedNetworkDiscardsTheOldPreloadedAd() {
        launch()
        gateway.cacheKey = "another-network"
        onView(withId(R.id.add)).perform(click())
        awaitShows(1)
        assertEquals("another-network", gateway.shownKey)
        assertTrue(gateway.interCloses > 0)
        main { gateway.dismiss() }
        awaitDestination(R.id.habitCreateFragment)
    }

    @Test
    fun premiumPurchaseRemovesCachedAdsAndPersistsAcrossActivityRestart() {
        launch()
        gateway.autoDismiss = true
        onActivity { nav(it).navigate(R.id.habitProfileFragment) }
        onView(withText(R.string.premium_title)).perform(click())
        awaitDestination(R.id.premiumFragment)
        onView(withId(R.id.buy)).perform(scrollTo(), click())
        awaitDestination(R.id.habitProfileFragment)
        assertTrue(premium.active.value)
        assertTrue(LocalPremiumRepository(context, premiumStorage).active.value)
        val shows = gateway.shows
        onView(withText(R.string.premium_active)).perform(click())
        awaitDestination(R.id.premiumFragment)
        onView(withId(R.id.buy)).check(matches(isNotEnabled()))
        onView(withId(R.id.close)).perform(click())
        awaitDestination(R.id.habitProfileFragment)
        assertEquals(shows, gateway.shows)
        assertTrue(gateway.interCloses > 0)
        scenario!!.close()
        scenario = null
        launch()
        onView(withId(R.id.add)).perform(click())
        awaitDestination(R.id.habitCreateFragment)
        androidx.test.espresso.Espresso.pressBack()
        awaitDestination(R.id.habitHomeFragment)
        assertEquals(shows, gateway.shows)
    }

    @Test
    fun premiumSkipsIntroNativeEvenWhenGatewayOffersAds() {
        runBlocking { premium.purchaseSimulated() }
        launch(finished = false)
        assertEquals(0, gateway.nativeLoads)
        onView(withId(R.id.introNativeAdContainer))
            .check(matches(withEffectiveVisibility(Visibility.GONE)))
    }

    @Test
    fun premiumPreviewShowsBenefitsAndCapturesLayout() {
        launch()
        onActivity { nav(it).navigate(R.id.premiumFragment) }
        awaitDestination(R.id.premiumFragment)
        onView(withText(R.string.premium_habits)).check(matches(isDisplayed()))
        onView(withText(R.string.premium_journeys)).check(matches(isDisplayed()))
        onView(withText(R.string.premium_no_ads)).check(matches(isDisplayed()))
        onView(withId(R.id.buy)).perform(scrollTo()).check(matches(isEnabled()))
        idle()
        val screenshot = instrumentation.uiAutomation.takeScreenshot()
        assertNotNull(screenshot)
        java.io.File(context.cacheDir, "premium-preview.png").outputStream().use {
            screenshot!!.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
        screenshot!!.recycle()
        assertFalse(premium.active.value)
    }

    @Test
    fun premiumDisablesRealNetworkRouterIncludingRestoredEntitlement() {
        runBlocking { premium.purchaseSimulated() }
        main {
            val ads = com.example.base.ads.network.AppNetworkAds(context, premium)
            assertFalse(ads.router.enabled)
            ads.applyPremiumStatus()
            assertFalse(ads.router.enabled)
            ads.router.close()
            val restored = LocalPremiumRepository(context, premiumStorage)
            val freshAds = com.example.base.ads.network.AppNetworkAds(context, restored)
            assertFalse(freshAds.router.enabled)
            freshAds.router.close()
        }
    }

    @Test
    fun premiumCloseDoesNotActivatePurchase() {
        launch()
        gateway.autoDismiss = true
        onActivity { nav(it).navigate(R.id.premiumFragment) }
        onView(withId(R.id.close)).perform(click())
        awaitDestination(R.id.habitHomeFragment)
        assertFalse(premium.active.value)
    }

    private fun debugState(step: String) {
        instrumentation.sendStatus(
            2,
            android.os.Bundle().apply {
                putString("lifecycle_test_step", "$step: ${scenario!!.state}")
            },
        )
    }

    private fun openCreateAutomatically() {
        gateway.autoDismiss = true
        onView(withId(R.id.add)).perform(click())
        awaitDestination(R.id.habitCreateFragment)
    }

    private fun main(action: () -> Unit) = instrumentation.runOnMainSync(action)

    private fun onActivity(action: (MainActivity) -> Unit) = scenario!!.onActivity(action)

    private fun idle() = instrumentation.waitForIdleSync()

    private fun destination(): Int? {
        var value: Int? = null
        scenario!!.onActivity { value = nav(it).currentDestination?.id }
        return value
    }

    private fun nav(activity: MainActivity) =
        (activity.supportFragmentManager.findFragmentById(R.id.nav_host_fragment)
                as NavHostFragment)
            .navController

    private fun assertDestination(id: Int) = assertEquals(id, destination())

    private fun awaitShows(count: Int) {
        val deadline = System.nanoTime() + 5_000_000_000L
        while (gateway.shows < count && System.nanoTime() < deadline) {
            Thread.sleep(40)
            idle()
        }
        assertEquals(count, gateway.shows)
    }

    private fun awaitDestination(id: Int) {
        val deadline = System.nanoTime() + 8_000_000_000L
        while (destination() != id && System.nanoTime() < deadline) {
            Thread.sleep(40)
            idle()
        }
        assertDestination(id)
    }

    private class FakeGateway : HabitAdGateway {
        override var cacheKey = "initial-network"
        override val nativeEnabled = true
        override val interstitialEnabled = true
        var nativeLoads = 0
        var nativeRenders = 0
        var nativeCloses = 0
        var nativeLoadDestination: Int? = null
        var shows = 0
        var interCloses = 0
        var shownKey = ""
        var autoDismiss = false
        var holdLoads = false
        var pending: SplashAds.Events? = null
        private var visibleEvents: SplashAds.Events? = null

        override fun loadIntroNative(
            activity: Activity,
            owner: LifecycleOwner,
            result: (HabitAdGateway.Native?) -> Unit,
        ): AutoCloseable {
            nativeLoads++
            nativeLoadDestination =
                ((activity as MainActivity)
                        .supportFragmentManager
                        .findFragmentById(R.id.nav_host_fragment) as NavHostFragment)
                    .navController
                    .currentDestination
                    ?.id
            result(
                object : HabitAdGateway.Native {
                    private var rendered: TextView? = null

                    override fun render(activity: Activity, container: FrameLayout): Boolean {
                        val view =
                            rendered
                                ?: TextView(activity)
                                    .apply { text = "Native medium test" }
                                    .also {
                                        rendered = it
                                        nativeRenders++
                                    }
                        (view.parent as? android.view.ViewGroup)?.removeView(view)
                        container.removeAllViews()
                        container.addView(
                            view,
                            FrameLayout.LayoutParams(
                                -1,
                                (144 * activity.resources.displayMetrics.density).toInt(),
                            ),
                        )
                        return true
                    }

                    override fun close() {
                        nativeCloses++
                        (rendered?.parent as? android.view.ViewGroup)?.removeView(rendered)
                        rendered = null
                    }
                }
            )
            return AutoCloseable {}
        }

        override fun loadInterstitial(
            activity: Activity,
            owner: LifecycleOwner,
            events: SplashAds.Events,
        ): AutoCloseable {
            pending = events
            if (!holdLoads) events.onLoaded(handle(events))
            return AutoCloseable {}
        }

        fun handle(events: SplashAds.Events): SplashAds.Interstitial {
            val key = cacheKey
            return object : SplashAds.Interstitial {
                override fun show(activity: Activity): Boolean {
                    shows++
                    shownKey = key
                    visibleEvents = events
                    events.onOpened()
                    if (autoDismiss) dismiss()
                    return true
                }

                override fun close() {
                    interCloses++
                }
            }
        }

        fun dismiss() {
            val events = visibleEvents
            visibleEvents = null
            events?.onClosed()
        }
    }
}
