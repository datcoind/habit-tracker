package com.ads.sdk.core.impl

import com.ads.sdk.core.callback.SplashAdCallback
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.FullScreenContentCallback

/** Keep SDK show/impression events distinct so Splash can cancel its loading timeout. */
internal class SplashAppOpenContentCallback(private val callback: SplashAdCallback) :
    FullScreenContentCallback() {
    override fun onAdShowedFullScreenContent() {
        callback.onAdShowed()
    }

    override fun onAdImpression() {
        callback.onAdImpression()
    }

    override fun onAdDismissedFullScreenContent() {
        callback.onAdClose()
    }

    override fun onAdFailedToShowFullScreenContent(error: AdError) {
        callback.onAdFailedToShow(error)
    }

    override fun onAdClicked() {
        AdmobManager.onAdClicked()
        callback.onAdClicked()
    }
}
