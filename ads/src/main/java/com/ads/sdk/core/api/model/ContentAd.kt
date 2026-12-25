package com.ads.sdk.core.api.model

import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd

sealed class ContentAd {
    data class ApNativeAd(val nativeAd: NativeAd) : ContentAd()
    data class ApRewardAd(val rewardAd: RewardedAd) : ContentAd()
    data class ApRewardInterAd(val rewardedInterstitialAd: RewardedInterstitialAd) : ContentAd()
    data class ApInterstitialAd(val interstitialAd: InterstitialAd) : ContentAd()
    data class ApAppOpenAd(val appOpenAd: AppOpenAd) : ContentAd()
    data class ApAppResumeAd(val appOpenAd: AppOpenAd) : ContentAd()
    data class ApBannerAd(val adView: AdView) : ContentAd()
}