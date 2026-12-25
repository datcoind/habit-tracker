package com.example.base.ui.fragments.onboarding

import com.example.base.ads.PagerOnboardConfig

enum class PagerOnboard(val pageId: Long) {
    ONBOARD_1(1L),
    ONBOARD_2(2L),
    ONBOARD_3(3L),
    ONBOARD_NATIVE_FULL(4L)
}

fun PagerOnboardConfig.toPagerOnboard(): List<PagerOnboard> {
    return buildList {
        if (onboard1) add(PagerOnboard.ONBOARD_1)
        if (onboard2) add(PagerOnboard.ONBOARD_2)
        if (onboard3) add(PagerOnboard.ONBOARD_3)
        if (onboardNativeFull) add(PagerOnboard.ONBOARD_NATIVE_FULL)
    }
}