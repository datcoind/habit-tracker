package com.example.base.ui.fragments.habit.premium

import com.example.base.domain.premium.PremiumRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PremiumViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakePremium()

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun buyActivatesAndRepeatedTapsDoNotPurchaseAgain() =
        runTest(dispatcher) {
            val model = PremiumViewModel(repository)
            model.buy()
            model.buy()
            assertTrue(model.busy.value)
            runCurrent()
            assertTrue(model.active.value)
            assertFalse(model.busy.value)
            model.buy()
            runCurrent()
            assertEquals(1, repository.calls)
        }

    @Test
    fun pendingPurchaseCannotBeStartedTwice() =
        runTest(dispatcher) {
            repository.gate = CompletableDeferred()
            val model = PremiumViewModel(repository)
            model.buy()
            runCurrent()
            model.buy()
            runCurrent()
            assertEquals(1, repository.calls)
            assertFalse(model.active.value)
            repository.gate!!.complete(Unit)
            runCurrent()
            assertTrue(model.active.value)
        }

    @Test
    fun failedStorageCanBeRetriedWithoutActivatingPremium() =
        runTest(dispatcher) {
            repository.fail = true
            val model = PremiumViewModel(repository)
            model.buy()
            runCurrent()
            assertTrue(model.failed.value)
            assertFalse(model.active.value)
            assertFalse(model.busy.value)
            repository.fail = false
            model.buy()
            runCurrent()
            assertTrue(model.active.value)
            assertFalse(model.failed.value)
        }

    @Test
    fun existingPremiumDoesNotStartPurchase() =
        runTest(dispatcher) {
            repository.active.value = true
            PremiumViewModel(repository).buy()
            runCurrent()
            assertEquals(0, repository.calls)
        }

    private class FakePremium : PremiumRepository {
        override val active = MutableStateFlow(false)
        var calls = 0
        var fail = false
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun purchaseSimulated() {
            calls++
            gate?.await()
            if (fail) error("Storage unavailable")
            active.value = true
        }
    }
}
