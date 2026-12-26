package com.example.base.ui.fragments.habit.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.base.domain.habit.CalculateHistoryUseCase
import com.example.base.domain.habit.HabitRepository
import com.example.base.domain.habit.HabitSettingsRepository
import com.example.base.domain.habit.HabitTimeSource
import com.example.base.domain.startup.SplashAdPolicy
import com.example.base.domain.startup.SplashConfigRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SplashStage { PREPARING, LOADING_AD, AD_READY, REQUESTING_SHOW, SHOWING_AD, COMPLETE }

data class SplashUiState(
    val stage: SplashStage = SplashStage.PREPARING,
    val remoteReady: Boolean = false,
    val consentReady: Boolean = false,
    val attempt: Int = 0,
    val streak: Int = 0,
    val weekCheckIns: Int = 0
)

class HabitSplashViewModel(
    private val config: SplashConfigRepository,
    private val habits: HabitRepository,
    private val settings: HabitSettingsRepository,
    private val time: HabitTimeSource,
    private val history: CalculateHistoryUseCase,
    private val calculationDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    private val mutableState = MutableStateFlow(SplashUiState())
    val state = mutableState.asStateFlow()
    private var policy = SplashAdPolicy()
    private var consentAllowed = false
    private var consentStarted = false
    private var watchdog: Job? = null
    val onboardingFinished get() = habits.profile.value.finished

    init {
        viewModelScope.launch {
            policy = try {
                config.prepare()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                SplashAdPolicy()
            }
            mutableState.value = state.value.copy(remoteReady = true)
            advance()
        }
        viewModelScope.launch {
            val summary = withContext(calculationDispatcher) {
                history(habits.habits.value, time.now().date, settings.settings.value.firstDay)
            }
            mutableState.value =
                state.value.copy(streak = summary.currentStreak, weekCheckIns = summary.thisWeek)
        }
    }

    fun beginConsent(): Boolean {
        if (consentStarted) return false
        consentStarted = true
        return true
    }

    fun onConsentResult(allowed: Boolean) {
        if (state.value.consentReady) return
        consentAllowed = allowed
        mutableState.value = state.value.copy(consentReady = true)
        advance()
    }

    private fun advance() {
        val current = state.value
        if (current.stage != SplashStage.PREPARING || !current.remoteReady || !current.consentReady) return
        if (!policy.enabled || !consentAllowed) {
            mutableState.value = current.copy(stage = SplashStage.COMPLETE)
        } else {
            startAdAttempt()
        }
    }

    private fun startAdAttempt() {
        watchdog?.cancel()
        val attempt = state.value.attempt + 1
        mutableState.value = state.value.copy(stage = SplashStage.LOADING_AD, attempt = attempt)
        watchdog = viewModelScope.launch {
            delay(policy.timeoutMillis.coerceIn(1, 90_000))
            onFailure(attempt)
        }
    }

    fun onLoaded(attempt: Int): Boolean {
        if (!matches(attempt, SplashStage.LOADING_AD)) return false
        mutableState.value = state.value.copy(stage = SplashStage.AD_READY)
        return true
    }

    fun claimShow(attempt: Int): Boolean {
        if (!matches(attempt, SplashStage.AD_READY)) return false
        // Once handed to the SDK, only its close/failure callback may advance startup.
        watchdog?.cancel()
        mutableState.value = state.value.copy(stage = SplashStage.REQUESTING_SHOW)
        return true
    }

    fun onOpened(attempt: Int) {
        if (!matches(attempt, SplashStage.REQUESTING_SHOW)) return
        watchdog?.cancel()
        mutableState.value = state.value.copy(stage = SplashStage.SHOWING_AD)
    }

    fun onClosed(attempt: Int) {
        if (state.value.attempt != attempt || state.value.stage !in setOf(
                SplashStage.REQUESTING_SHOW,
                SplashStage.SHOWING_AD
            )
        ) return
        complete()
    }

    fun onFailure(attempt: Int) {
        if (state.value.attempt != attempt || state.value.stage !in setOf(
                SplashStage.LOADING_AD,
                SplashStage.AD_READY,
                SplashStage.REQUESTING_SHOW
            )
        ) return
        complete()
    }

    fun detachAdAttempt(attempt: Int) {
        if (state.value.attempt != attempt) return
        // Once show() is handed to the SDK, including its opening transition, that ad
        // keeps ownership until a terminal callback. Recreating the host must not load twice.
        if (state.value.stage in setOf(
                SplashStage.LOADING_AD,
                SplashStage.AD_READY
            )
        ) startAdAttempt()
    }

    private fun complete() {
        watchdog?.cancel()
        mutableState.value = state.value.copy(stage = SplashStage.COMPLETE)
    }

    private fun matches(attempt: Int, stage: SplashStage) =
        state.value.attempt == attempt && state.value.stage == stage
}
