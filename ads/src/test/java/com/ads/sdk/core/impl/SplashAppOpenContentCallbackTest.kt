package com.ads.sdk.core.impl

import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.SplashAdCallback
import com.ads.sdk.core.callback.SplashAppOpenContentCallback
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.LoadAdError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SplashAppOpenContentCallbackTest {
    private class Events : SplashAdCallback {
        var shows = 0
        var impressions = 0
        var closes = 0
        var clicks = 0
        override fun onAdShowed() {
            shows++
        }

        override fun onAdImpression() {
            impressions++
        }

        override fun onAdClose() {
            closes++
        }

        override fun onAdClicked() {
            clicks++
        }

        override fun onAdLoaded(data: ContentAd) = Unit
        override fun onAdFailedToLoad(loadAdError: LoadAdError) = Unit
        override fun onAdFailedToShow(adError: AdError) = Unit
    }

    @Test
    fun showStartsSplashShowHandlingWithoutCountingAnImpression() {
        val events = Events()
        val callback = SplashAppOpenContentCallback(events)
        callback.onAdShowedFullScreenContent()
        assertEquals(1, events.shows)
        assertEquals(0, events.impressions)
        callback.onAdImpression()
        assertEquals(1, events.impressions)
    }

    @Test
    fun clickAndCloseReachTheSplashListener() {
        AdmobManager.reset()
        val events = Events()
        val callback = SplashAppOpenContentCallback(events)
        callback.onAdClicked()
        callback.onAdDismissedFullScreenContent()
        assertEquals(1, events.clicks)
        assertEquals(1, events.closes)
        assertTrue(AdmobManager.isAdClicked())
        AdmobManager.reset()
    }
}
