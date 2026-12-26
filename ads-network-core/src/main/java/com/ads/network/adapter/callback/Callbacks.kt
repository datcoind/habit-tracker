package com.ads.network.adapter.callback

import com.ads.network.adapter.AdError
import com.ads.network.adapter.RewardItem

interface InitializationCompleteCallback {
    fun onInitializationSucceeded()

    fun onInitializationFailed(message: String)
}

interface MediationAdLoadCallback<A, C> {
    fun onSuccess(ad: A): C?

    fun onFailure(error: AdError)
}

interface MediationAdCallback {
    fun onAdClosed() {}

    fun onAdOpened() {}

    fun reportAdClicked() {}

    fun reportAdImpression() {}

    fun onPaidEvent(currencyCode: String, precisionType: Int, valueMicros: Long) {}
}

interface MediationInterstitialAdCallback : MediationAdCallback {
    fun onAdFailedToShow(error: AdError)

    fun onAdLeftApplication() {}
}

interface MediationAppOpenAdCallback : MediationAdCallback {
    fun onAdFailedToShow(error: AdError)
}

interface MediationBannerAdCallback : MediationAdCallback {
    fun onAdLeftApplication() {}
}

interface MediationNativeAdCallback : MediationAdCallback {
    fun onAdLeftApplication() {}

    fun onVideoComplete() {}

    fun onVideoMute() {}

    fun onVideoPause() {}

    fun onVideoPlay() {}

    fun onVideoUnmute() {}
}

interface MediationRewardedAdCallback : MediationAdCallback {
    fun onAdFailedToShow(error: AdError)

    fun onUserEarnedReward(item: RewardItem)

    fun onVideoComplete() {}

    fun onVideoStart() {}
}
