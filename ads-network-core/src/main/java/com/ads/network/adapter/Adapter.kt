package com.ads.network.adapter

import android.content.Context
import com.ads.network.adapter.callback.InitializationCompleteCallback
import com.ads.network.adapter.callback.MediationAdLoadCallback
import com.ads.network.adapter.callback.MediationAppOpenAdCallback
import com.ads.network.adapter.callback.MediationBannerAdCallback
import com.ads.network.adapter.callback.MediationInterstitialAdCallback
import com.ads.network.adapter.callback.MediationNativeAdCallback
import com.ads.network.adapter.callback.MediationRewardedAdCallback
import com.ads.network.adapter.config.MediationAppOpenAdConfiguration
import com.ads.network.adapter.config.MediationBannerAdConfiguration
import com.ads.network.adapter.config.MediationConfiguration
import com.ads.network.adapter.config.MediationInterstitialAdConfiguration
import com.ads.network.adapter.config.MediationNativeAdConfiguration
import com.ads.network.adapter.config.MediationRewardedAdConfiguration
import com.ads.network.adapter.format.MediationAppOpenAd
import com.ads.network.adapter.format.MediationBannerAd
import com.ads.network.adapter.format.MediationInterstitialAd
import com.ads.network.adapter.format.MediationRewardedAd
import com.ads.network.adapter.format.UnifiedNativeAdRender

/** Network boundary only. Implementations own their actual vendor SDK objects. */
abstract class Adapter {
    abstract fun initialize(
        context: Context,
        configuration: MediationConfiguration,
        callback: InitializationCompleteCallback
    )

    open fun updatePrivacy(context: Context, configuration: MediationConfiguration) {}
    open fun loadBannerAd(
        configuration: MediationBannerAdConfiguration,
        callback: MediationAdLoadCallback<MediationBannerAd, MediationBannerAdCallback>
    ) {
        callback.onFailure(AdError("Banner unsupported"))
    }

    open fun loadInterstitialAd(
        configuration: MediationInterstitialAdConfiguration,
        callback: MediationAdLoadCallback<MediationInterstitialAd, MediationInterstitialAdCallback>
    ) {
        callback.onFailure(AdError("Interstitial unsupported"))
    }

    open fun loadRewardedAd(
        configuration: MediationRewardedAdConfiguration,
        callback: MediationAdLoadCallback<MediationRewardedAd, MediationRewardedAdCallback>
    ) {
        callback.onFailure(AdError("Rewarded unsupported"))
    }

    open fun loadNativeAd(
        configuration: MediationNativeAdConfiguration,
        callback: MediationAdLoadCallback<UnifiedNativeAdRender, MediationNativeAdCallback>
    ) {
        callback.onFailure(AdError("Native unsupported"))
    }

    open fun loadAppOpenAd(
        configuration: MediationAppOpenAdConfiguration,
        callback: MediationAdLoadCallback<MediationAppOpenAd, MediationAppOpenAdCallback>
    ) {
        callback.onFailure(AdError("App Open unsupported"))
    }
}
