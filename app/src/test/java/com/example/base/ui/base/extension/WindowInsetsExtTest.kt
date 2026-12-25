package com.example.base.ui.base.extension

import androidx.core.graphics.Insets
import org.junit.Assert.assertEquals
import org.junit.Test

class WindowInsetsExtTest {
    private val original = Insets.of(12, 8, 16, 20)
    private val safe = Insets.of(4, 24, 0, 32)

    @Test fun normalScreenPreservesLayoutPaddingAndAvoidsBars() {
        assertEquals(Insets.of(16, 32, 16, 52), original.withWindowInsets(safe, 0, false))
    }

    @Test fun keyboardReplacesNavigationAreaInsteadOfAddingItAgain() {
        assertEquals(Insets.of(16, 32, 16, 320), original.withWindowInsets(safe, 300, false))
    }

    @Test fun hidingKeyboardRestoresOriginalSafeArea() {
        original.withWindowInsets(safe, 300, false)
        assertEquals(Insets.of(16, 32, 16, 52), original.withWindowInsets(safe, 0, false))
    }

    @Test fun fullBleedMediaDoesNotShrinkForSystemBarsOrKeyboard() {
        assertEquals(original, original.withWindowInsets(safe, 300, true))
    }

    @Test fun leavingPreviewRestoresNormalScreenInsets() {
        original.withWindowInsets(safe, 0, true)
        assertEquals(Insets.of(16, 32, 16, 52), original.withWindowInsets(safe, 0, false))
    }

    @Test fun cutoutOnEitherSideKeepsControlsInsideSafeArea() {
        assertEquals(Insets.of(52, 32, 56, 52),
            original.withWindowInsets(Insets.of(40, 24, 40, 32), 0, false))
    }

    @Test fun redispatchDoesNotAccumulatePadding() {
        val first = original.withWindowInsets(safe, 0, false)
        repeat(10) { assertEquals(first, original.withWindowInsets(safe, 0, false)) }
    }

    @Test fun noSystemBarsPreservesXmlPadding() {
        assertEquals(original, original.withWindowInsets(Insets.NONE, 0, false))
    }
}
