package com.example.base.ui.fragments.onboarding

import com.example.base.ads.PagerOnboardConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class PagerOnboardTest {
    @Test fun nativeFullFollowsThirdContentPage() {
        assertEquals(listOf(PagerOnboard.ONBOARD_1, PagerOnboard.ONBOARD_2,
            PagerOnboard.ONBOARD_3, PagerOnboard.ONBOARD_NATIVE_FULL), PagerOnboardConfig().toPagerOnboard())
    }
    @Test fun disablingNativeKeepsAllContentPages() {
        assertEquals(listOf(PagerOnboard.ONBOARD_1, PagerOnboard.ONBOARD_2, PagerOnboard.ONBOARD_3),
            PagerOnboardConfig(onboardNativeFull = false).toPagerOnboard())
    }
}
