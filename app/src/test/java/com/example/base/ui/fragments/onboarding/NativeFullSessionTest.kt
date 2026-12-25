package com.example.base.ui.fragments.onboarding

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeFullSessionTest {
    @Test fun repeatedFailureAndContinueCompleteOnlyOnce() {
        val state = NativeFullSession()
        assertTrue(state.finish())
        assertFalse(state.finish())
        assertFalse(state.finish())
    }

    @Test fun recreatedPageHasIndependentCompletion() {
        val previous = NativeFullSession()
        previous.finish()
        assertTrue(NativeFullSession().finish())
    }
}
