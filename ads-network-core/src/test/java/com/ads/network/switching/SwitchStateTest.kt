package com.ads.network.switching

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SwitchStateTest {
    @Test
    fun aliasesAndUnknownRemoteValuesAreExplicit() {
        assertEquals(AdNetwork.IRONSOURCE, AdNetwork.fromKey("levelplay"))
        assertEquals(AdNetwork.LIFTOFF, AdNetwork.fromKey(" VUNGLE "))
        assertEquals(AdNetwork.META, AdNetwork.fromKey("META"))
        assertNull(AdNetwork.fromKey("not-installed-network"))
    }

    @Test
    fun staleCallbackCannotReleaseAnotherAdsReservation() {
        val state = SwitchState()
        val first = Any()
        val second = Any()
        assertTrue(state.reserve(first))
        state.release(first)
        assertTrue(state.reserve(second))
        state.release(first)
        assertFalse(state.select(AdNetwork.UNITY))
        state.release(second)
        assertTrue(state.select(AdNetwork.UNITY))
    }

    @Test
    fun switchingInvalidatesRequestGeneration() {
        val state = SwitchState()
        state.select(AdNetwork.APPLOVIN)
        val generation = state.generation
        state.select(AdNetwork.META)
        assertFalse(state.accepts(generation))
    }

    @Test
    fun unsupportedAppOpenIsNotDisguisedAsInterstitial() {
        listOf(
            AdNetwork.UNITY,
            AdNetwork.INMOBI,
            AdNetwork.IRONSOURCE,
            AdNetwork.META,
            AdNetwork.LIFTOFF
        ).forEach {
            assertFalse(AdFormat.APP_OPEN in it.formats)
        }
    }
}
