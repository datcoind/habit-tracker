package com.ads.network.adapter.format

import android.content.Context
import android.view.View
import com.ads.network.adapter.callback.MediationAdCallback
import com.ads.network.adapter.callback.MediationAppOpenAdCallback
import com.ads.network.adapter.callback.MediationBannerAdCallback
import com.ads.network.adapter.callback.MediationInterstitialAdCallback
import com.ads.network.adapter.callback.MediationNativeAdCallback
import com.ads.network.adapter.callback.MediationRewardedAdCallback
import com.ads.network.adapter.ui.UnifiedNativeAdViewBinder

interface MediationBaseAd<C : MediationAdCallback> {
    fun setCallback(callback: C?);
    fun destroy() {}
}

interface MediationInterstitialAd : MediationBaseAd<MediationInterstitialAdCallback> {
    fun showAd(context: Context)
}

interface MediationRewardedAd : MediationBaseAd<MediationRewardedAdCallback> {
    fun showAd(context: Context)
}

interface MediationAppOpenAd : MediationBaseAd<MediationAppOpenAdCallback> {
    fun showAd(context: Context)
}

interface MediationBannerAd : MediationBaseAd<MediationBannerAdCallback> {
    fun getView(): View
}

interface UnifiedNativeAdRender : MediationBaseAd<MediationNativeAdCallback> {
    fun render(binder: UnifiedNativeAdViewBinder): View
}
