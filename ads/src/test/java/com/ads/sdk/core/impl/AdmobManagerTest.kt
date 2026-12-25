package com.ads.sdk.core.impl

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AdmobManagerTest {
    @Before fun prepare() { AdmobManager.reset() }
    @After fun cleanup() { AdmobManager.reset() }

    @Test fun nativeFullscreenBlocksOtherAdsWithoutBlockingItsOwnNative() {
        AdmobManager.setFullscreenNativeVisible(true)
        assertTrue(AdmobManager.isShowingFullscreenAd())
        assertFalse(AdmobManager.isShowingFullscreenOverlayAd())
    }

    @Test fun sdkFullscreenBlocksNativeRendering() {
        AdmobManager.onFullscreenAdShow()
        assertTrue(AdmobManager.isShowingFullscreenAd())
        assertTrue(AdmobManager.isShowingFullscreenOverlayAd())
    }

    @Test fun dismissingSdkAdPreservesVisibleNativePage() {
        AdmobManager.setFullscreenNativeVisible(true)
        AdmobManager.onFullscreenAdShow()
        AdmobManager.onFullscreenAdDismiss()
        assertTrue(AdmobManager.isShowingFullscreenAd())
        assertFalse(AdmobManager.isShowingFullscreenOverlayAd())
    }

    @Test fun leavingNativePagePreservesRealFullscreenAdState() {
        AdmobManager.setFullscreenNativeVisible(true)
        AdmobManager.onFullscreenAdShow()
        AdmobManager.setFullscreenNativeVisible(false)
        assertTrue(AdmobManager.isShowingFullscreenAd())
        assertTrue(AdmobManager.isShowingFullscreenOverlayAd())
    }

    @Test fun resetClearsBothFullscreenStates() {
        AdmobManager.setFullscreenNativeVisible(true)
        AdmobManager.onFullscreenAdShow()
        AdmobManager.reset()
        assertFalse(AdmobManager.isShowingFullscreenAd())
        assertFalse(AdmobManager.isShowingFullscreenOverlayAd())
    }
}
