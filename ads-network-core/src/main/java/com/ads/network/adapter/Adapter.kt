package com.ads.network.adapter

import android.content.Context
import com.ads.network.adapter.callback.*
import com.ads.network.adapter.config.*
import com.ads.network.adapter.format.*

/** Network boundary only. Implementations own their actual vendor SDK objects. */
abstract class Adapter {
    abstract fun initialize(context: Context, configuration: MediationConfiguration, callback: InitializationCompleteCallback)
    open fun updatePrivacy(context: Context, configuration: MediationConfiguration) {}
    open fun loadBannerAd(configuration: MediationBannerAdConfiguration, callback: MediationAdLoadCallback<MediationBannerAd, MediationBannerAdCallback>) { callback.onFailure(AdError("Banner unsupported")) }
    open fun loadInterstitialAd(configuration: MediationInterstitialAdConfiguration, callback: MediationAdLoadCallback<MediationInterstitialAd, MediationInterstitialAdCallback>) { callback.onFailure(AdError("Interstitial unsupported")) }
    open fun loadRewardedAd(configuration: MediationRewardedAdConfiguration, callback: MediationAdLoadCallback<MediationRewardedAd, MediationRewardedAdCallback>) { callback.onFailure(AdError("Rewarded unsupported")) }
    open fun loadNativeAd(configuration: MediationNativeAdConfiguration, callback: MediationAdLoadCallback<UnifiedNativeAdRender, MediationNativeAdCallback>) { callback.onFailure(AdError("Native unsupported")) }
    open fun loadAppOpenAd(configuration: MediationAppOpenAdConfiguration, callback: MediationAdLoadCallback<MediationAppOpenAd, MediationAppOpenAdCallback>) { callback.onFailure(AdError("App Open unsupported")) }
}
