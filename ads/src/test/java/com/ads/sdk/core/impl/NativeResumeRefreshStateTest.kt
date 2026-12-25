package com.ads.sdk.core.impl

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeResumeRefreshStateTest {
    @Test fun initialResumeUsesInitialLoad() {
        assertFalse(NativeResumeRefreshState().onResume(false))
    }

    @Test fun normalReturnRefreshesOnce() {
        val state = NativeResumeRefreshState()
        state.onResume(false)
        state.onPause(false)
        assertTrue(state.onResume(false))
        assertFalse(state.onResume(false))
    }

    @Test fun appResumeAdDoesNotAddAnotherRefresh() {
        val state = NativeResumeRefreshState()
        state.onResume(false)
        state.onPause(false)
        assertTrue(state.onResume(false))
        state.onPause(true)
        assertFalse(state.onResume(false))
    }

    @Test fun fullscreenShownBeforeHostResumeDefersTheSingleRefresh() {
        val state = NativeResumeRefreshState()
        state.onResume(false)
        state.onPause(false)
        assertFalse(state.onResume(true))
        state.onPause(true)
        assertTrue(state.onResume(false))
        assertFalse(state.onResume(false))
    }

    @Test fun freshRequestResultSatisfiesPendingRefresh() {
        val state = NativeResumeRefreshState()
        state.onResume(false)
        state.onPause(false)
        state.onAdLoaded()
        assertFalse(state.onResume(false))
    }

    @Test fun placementsDoNotConsumeEachOthersRefresh() {
        val first = NativeResumeRefreshState()
        val second = NativeResumeRefreshState()
        first.onResume(false)
        second.onResume(false)
        first.onPause(false)
        second.onPause(false)
        assertTrue(first.onResume(false))
        assertTrue(second.onResume(false))
    }

    @Test fun newViewResetsPendingRefresh() {
        val state = NativeResumeRefreshState()
        state.onResume(false)
        state.onPause(false)
        state.reset()
        assertFalse(state.onResume(false))
    }
}
