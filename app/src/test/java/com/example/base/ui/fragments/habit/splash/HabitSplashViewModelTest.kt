package com.example.base.ui.fragments.habit.splash

import com.example.base.domain.habit.*
import com.example.base.domain.startup.*
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HabitSplashViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val remote = CompletableDeferred<SplashAdPolicy>()
    private val habits = ReadOnlyHabits()
    private val settings = ReadOnlySettings()

    private fun model() =
        HabitSplashViewModel(
            object : SplashConfigRepository {
                override suspend fun prepare() = remote.await()
            },
            habits,
            settings,
            SystemHabitTimeSource(
                Clock.fixed(Instant.parse("2026-12-26T12:00:00Z"), ZoneOffset.UTC)
            ) {
                ZoneOffset.UTC
            },
            CalculateHistoryUseCase(),
            dispatcher,
        )

    @Before
    fun mainDispatcher() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun resetDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun consentFirstCannotLoadUntilRemoteFinishes() =
        runTest(dispatcher) {
            val model = model()
            model.onConsentResult(true)
            runCurrent()
            assertEquals(SplashStage.PREPARING, model.state.value.stage)
            remote.complete(SplashAdPolicy(true))
            runCurrent()
            assertEquals(SplashStage.LOADING_AD, model.state.value.stage)
            model.onFailure(model.state.value.attempt)
        }

    @Test
    fun remoteFirstCannotLoadUntilConsentFinishes() =
        runTest(dispatcher) {
            val model = model()
            remote.complete(SplashAdPolicy(true))
            runCurrent()
            assertEquals(SplashStage.PREPARING, model.state.value.stage)
            model.onConsentResult(true)
            assertEquals(SplashStage.LOADING_AD, model.state.value.stage)
            model.onFailure(model.state.value.attempt)
        }

    @Test
    fun disabledPlacementStillWaitsForBothTasksAndSkipsTheAd() =
        runTest(dispatcher) {
            val model = model()
            remote.complete(SplashAdPolicy(false))
            runCurrent()
            assertEquals(SplashStage.PREPARING, model.state.value.stage)
            model.onConsentResult(true)
            assertEquals(SplashStage.COMPLETE, model.state.value.stage)
            assertEquals(0, model.state.value.attempt)
        }

    @Test
    fun deniedConsentNeverRequestsAds() =
        runTest(dispatcher) {
            val model = model()
            model.onConsentResult(false)
            remote.complete(SplashAdPolicy(true))
            runCurrent()
            assertEquals(SplashStage.COMPLETE, model.state.value.stage)
            assertEquals(0, model.state.value.attempt)
        }

    @Test
    fun duplicateConsentCallbackCannotOverrideFirstResult() =
        runTest(dispatcher) {
            val model = model()
            model.onConsentResult(false)
            model.onConsentResult(true)
            remote.complete(SplashAdPolicy(true))
            runCurrent()
            assertEquals(SplashStage.COMPLETE, model.state.value.stage)
        }

    @Test
    fun missingConsentCallbackDoesNotTimeOutAnOpenConsentForm() =
        runTest(dispatcher) {
            val model = model()
            remote.complete(SplashAdPolicy(true))
            runCurrent()
            advanceTimeBy(180_000)
            runCurrent()
            assertEquals(SplashStage.PREPARING, model.state.value.stage)
            assertFalse(model.state.value.consentReady)
        }

    @Test
    fun consentStartsOnlyOnceAcrossRecreation() =
        runTest(dispatcher) {
            val model = model()
            assertTrue(model.beginConsent())
            assertFalse(model.beginConsent())
            remote.complete(SplashAdPolicy())
            model.onConsentResult(false)
            runCurrent()
            assertFalse(model.beginConsent())
        }

    @Test
    fun aLoadedAdDoesNotNavigateUntilItIsShownAndClosed() =
        runTest(dispatcher) {
            val model = model()
            remote.complete(SplashAdPolicy(true))
            model.onConsentResult(true)
            runCurrent()
            val attempt = model.state.value.attempt
            assertTrue(model.onLoaded(attempt))
            assertEquals(SplashStage.AD_READY, model.state.value.stage)
            assertTrue(model.claimShow(attempt))
            model.onOpened(attempt)
            assertEquals(SplashStage.SHOWING_AD, model.state.value.stage)
            advanceTimeBy(180_000)
            runCurrent()
            assertEquals(SplashStage.SHOWING_AD, model.state.value.stage)
            model.onClosed(attempt)
            assertEquals(SplashStage.COMPLETE, model.state.value.stage)
        }

    @Test
    fun watchdogCannotAdvanceWhileSdkIsOpeningTheAd() =
        runTest(dispatcher) {
            val model = model()
            remote.complete(SplashAdPolicy(true))
            model.onConsentResult(true)
            runCurrent()
            val attempt = model.state.value.attempt
            model.onLoaded(attempt)
            model.claimShow(attempt)
            advanceTimeBy(180_000)
            runCurrent()
            assertEquals(SplashStage.REQUESTING_SHOW, model.state.value.stage)
            model.onClosed(attempt)
            assertEquals(SplashStage.COMPLETE, model.state.value.stage)
        }

    @Test
    fun timeoutSkipsAndRejectsLateLoadResults() =
        runTest(dispatcher) {
            val model = model()
            remote.complete(SplashAdPolicy(true, 1_000))
            model.onConsentResult(true)
            runCurrent()
            val attempt = model.state.value.attempt
            advanceTimeBy(1_000)
            runCurrent()
            assertEquals(SplashStage.COMPLETE, model.state.value.stage)
            assertFalse(model.onLoaded(attempt))
            assertFalse(model.claimShow(attempt))
        }

    @Test
    fun timeoutIsCappedAtNinetySeconds() =
        runTest(dispatcher) {
            val model = model()
            remote.complete(SplashAdPolicy(true, Long.MAX_VALUE))
            model.onConsentResult(true)
            runCurrent()
            advanceTimeBy(90_000)
            runCurrent()
            assertEquals(SplashStage.COMPLETE, model.state.value.stage)
        }

    @Test
    fun duplicateLoadedAndCloseCallbacksCannotShowOrNavigateTwice() =
        runTest(dispatcher) {
            val model = model()
            remote.complete(SplashAdPolicy(true))
            model.onConsentResult(true)
            runCurrent()
            val attempt = model.state.value.attempt
            assertTrue(model.onLoaded(attempt))
            assertFalse(model.onLoaded(attempt))
            assertTrue(model.claimShow(attempt))
            assertFalse(model.claimShow(attempt))
            model.onOpened(attempt)
            model.onClosed(attempt)
            model.onClosed(attempt)
            model.onFailure(attempt)
            model.onOpened(attempt)
            assertEquals(SplashStage.COMPLETE, model.state.value.stage)
        }

    @Test
    fun showFailureAllowsStartupToContinue() =
        runTest(dispatcher) {
            val model = model()
            remote.complete(SplashAdPolicy(true))
            model.onConsentResult(true)
            runCurrent()
            val attempt = model.state.value.attempt
            model.onLoaded(attempt)
            model.claimShow(attempt)
            model.onFailure(attempt)
            assertEquals(SplashStage.COMPLETE, model.state.value.stage)
        }

    @Test
    fun recreationInvalidatesAnUnshownAdAndItsCallbacks() =
        runTest(dispatcher) {
            val model = model()
            remote.complete(SplashAdPolicy(true))
            model.onConsentResult(true)
            runCurrent()
            val old = model.state.value.attempt
            model.onLoaded(old)
            model.detachAdAttempt(old)
            val current = model.state.value.attempt
            assertTrue(current > old)
            model.onFailure(old)
            model.onClosed(old)
            assertFalse(model.onLoaded(old))
            assertEquals(SplashStage.LOADING_AD, model.state.value.stage)
            assertTrue(model.onLoaded(current))
            model.onFailure(current)
        }

    @Test
    fun recreationDuringFullscreenDoesNotLoadAnotherAd() =
        runTest(dispatcher) {
            val model = model()
            remote.complete(SplashAdPolicy(true))
            model.onConsentResult(true)
            runCurrent()
            val attempt = model.state.value.attempt
            model.onLoaded(attempt)
            model.claimShow(attempt)
            model.onOpened(attempt)
            model.detachAdAttempt(attempt)
            assertEquals(attempt, model.state.value.attempt)
            assertEquals(SplashStage.SHOWING_AD, model.state.value.stage)
            model.onClosed(attempt)
            assertEquals(SplashStage.COMPLETE, model.state.value.stage)
        }

    @Test
    fun recreationWhileSdkIsOpeningRetainsTheOriginalAttempt() =
        runTest(dispatcher) {
            val model = model()
            remote.complete(SplashAdPolicy(true))
            model.onConsentResult(true)
            runCurrent()
            val attempt = model.state.value.attempt
            model.onLoaded(attempt)
            model.claimShow(attempt)
            model.detachAdAttempt(attempt)
            assertEquals(attempt, model.state.value.attempt)
            assertEquals(SplashStage.REQUESTING_SHOW, model.state.value.stage)
            model.onOpened(attempt)
            model.onClosed(attempt)
            assertEquals(SplashStage.COMPLETE, model.state.value.stage)
        }

    @Test
    fun remoteFailureWaitsForConsentThenContinuesWithoutAds() =
        runTest(dispatcher) {
            val model = model()
            remote.completeExceptionally(IllegalStateException("Offline"))
            runCurrent()
            assertEquals(SplashStage.PREPARING, model.state.value.stage)
            model.onConsentResult(true)
            assertEquals(SplashStage.COMPLETE, model.state.value.stage)
        }

    @Test
    fun nextScreenUsesHabitProfileInsteadOfLegacyFirstOpenPreference() =
        runTest(dispatcher) {
            val model = model()
            assertFalse(model.onboardingFinished)
            habits.profile.value = HabitProfile(finished = true)
            assertTrue(model.onboardingFinished)
            remote.complete(SplashAdPolicy())
            model.onConsentResult(false)
            runCurrent()
        }

    @Test
    fun splashHighlightsUseActualHabitRecords() =
        runTest(dispatcher) {
            habits.habits.value =
                listOf(
                    Habit(
                        "h",
                        "Read",
                        created = "2026-12-25",
                        completedDates = setOf("2026-12-25", "2026-12-26"),
                    )
                )
            val model = model()
            remote.complete(SplashAdPolicy())
            model.onConsentResult(false)
            advanceUntilIdle()
            assertEquals(2, model.state.value.streak)
            assertEquals(2, model.state.value.weekCheckIns)
        }

    private class ReadOnlyHabits : HabitRepository {
        override val habits = MutableStateFlow(emptyList<Habit>())
        override val profile = MutableStateFlow(HabitProfile())

        override suspend fun updateProfile(profile: HabitProfile): Unit =
            error("Splash must not write user data")

        override suspend fun finishSetup(name: String, minutes: Int): Unit = error("read only")

        override suspend fun addHabit(name: String, minutes: Int): Unit = error("read only")

        override suspend fun resetHabit(id: String): Unit = error("read only")

        override suspend fun deleteHabit(id: String): Unit = error("read only")

        override suspend fun setArchived(id: String, archived: Boolean): Unit = error("read only")

        override suspend fun toggle(id: String, date: String): Unit = error("read only")

        override suspend fun saveHabit(habit: Habit): Unit = error("read only")

        override suspend fun recordProgress(id: String, date: String, value: Int): Unit =
            error("read only")

        override suspend fun skip(id: String, date: String): Unit = error("read only")

        override suspend fun saveNote(id: String, date: String, note: HabitNote): Unit =
            error("read only")
    }

    private class ReadOnlySettings : HabitSettingsRepository {
        override val settings = MutableStateFlow(HabitSettings())

        override suspend fun save(settings: HabitSettings): Unit = error("read only")

        override suspend fun saveFeedback(text: String): Unit = error("read only")

        override suspend fun exportBackup(): String = error("read only")

        override suspend fun restoreBackup(json: String): Unit = error("read only")

        override suspend fun writeBackup(destination: String): Unit = error("read only")

        override suspend fun readBackup(source: String): String = error("read only")

        override suspend fun clearAll(): Unit = error("read only")
    }
}
