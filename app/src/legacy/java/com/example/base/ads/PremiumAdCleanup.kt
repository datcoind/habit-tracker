package com.example.base.ads

import com.ads.sdk.core.api.NativeAdControl
import com.example.base.ui.fragments.splash.SplashFragment

fun clearPreloadedAdsForPremium() {
    listOf(AdUnit.NATIVE_INTRO, AdUnit.NATIVE_LANGUAGE, AdUnit.NATIVE_LANGUAGE_DUP,
        AdUnit.NATIVE_OB_1, AdUnit.NATIVE_OB_3, AdUnit.NATIVE_OB_23_FULL,
        AdUnit.NATIVE_HOME, AdUnit.NATIVE_IN_APP).forEach { NativeAdControl.getInstance(it.unitName).clear() }
    SplashFragment.appResumeAdControl?.onClearData()
}
