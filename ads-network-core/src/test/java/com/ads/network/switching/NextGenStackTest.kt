package com.ads.network.switching

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NextGenStackTest {
    @Test
    fun googleSelectionIsNextGenAndLegacyIsNotRoutable() {
        assertEquals(AdNetwork.GMA_NEXTGEN, AdNetwork.fromKey("nextgen"))
        assertNull(AdNetwork.fromKey("admob"))
        assertEquals(7, AdNetwork.entries.size)
    }

    @Test
    fun nextGenExposesActualSupportedFormats() {
        assertEquals(AdFormat.entries.toSet(), AdNetwork.GMA_NEXTGEN.formats)
    }
}
