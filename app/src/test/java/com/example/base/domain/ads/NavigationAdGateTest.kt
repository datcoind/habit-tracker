package com.example.base.domain.ads

import org.junit.Assert.*
import org.junit.Test

class NavigationAdGateTest {
    @Test
    fun doubleTapKeepsOnlyTheOriginalNavigation() {
        val gate = NavigationAdGate()
        assertNotNull(gate.begin())
        assertNull(gate.begin())
    }

    @Test
    fun adCanOnlyShowOnceAndCloseCanOnlyContinueOnce() {
        val gate = NavigationAdGate()
        val ticket = gate.begin()!!
        assertTrue(gate.claimShow(ticket))
        assertFalse(gate.claimShow(ticket))
        gate.opened(ticket)
        assertTrue(gate.finish(ticket))
        assertFalse(gate.finish(ticket))
        assertNull(gate.begin())
        gate.release(ticket)
        assertNotNull(gate.begin())
    }

    @Test
    fun loadTimeoutContinuesAndRejectsLateLoad() {
        val gate = NavigationAdGate()
        val ticket = gate.begin()!!
        assertTrue(gate.finish(ticket, timeout = true))
        assertFalse(gate.claimShow(ticket))
        gate.release(ticket)
        assertFalse(gate.claimShow(ticket))
    }

    @Test
    fun timerCannotAdvanceAnOpeningOrShowingAd() {
        val gate = NavigationAdGate()
        val ticket = gate.begin()!!
        gate.claimShow(ticket)
        assertFalse(gate.finish(ticket, timeout = true))
        gate.opened(ticket)
        assertFalse(gate.finish(ticket, timeout = true))
        assertTrue(gate.finish(ticket))
    }

    @Test
    fun destroyedHostInvalidatesAllItsCallbacks() {
        val gate = NavigationAdGate()
        val old = gate.begin()!!
        gate.cancel()
        val current = gate.begin()!!
        assertFalse(gate.finish(old))
        assertFalse(gate.claimShow(old))
        assertTrue(gate.claimShow(current))
    }

    @Test
    fun aSecondNavigationAfterDismissalHasNoFrequencyThrottle() {
        val gate = NavigationAdGate()
        val first = gate.begin()!!
        gate.claimShow(first)
        gate.opened(first)
        gate.finish(first)
        gate.release(first)
        val second = gate.begin()!!
        assertTrue(second > first)
        assertTrue(gate.claimShow(second))
    }

    @Test
    fun nativeIsRequestedOnlyOnceForAnEligibleFirstOpen() {
        val gate = IntroNativeGate()
        assertFalse(gate.begin(firstOpen = false, eligible = true))
        assertFalse(gate.begin(firstOpen = true, eligible = false))
        assertTrue(gate.begin(firstOpen = true, eligible = true))
        assertFalse(gate.begin(firstOpen = true, eligible = true))
        assertFalse(gate.begin(firstOpen = false, eligible = true))
    }
}
