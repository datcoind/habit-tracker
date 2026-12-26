package com.ads.network.adapter

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import com.ads.network.adapter.callback.MediationAppOpenAdCallback
import com.ads.network.adapter.callback.MediationBannerAdCallback
import com.ads.network.adapter.callback.MediationInterstitialAdCallback
import com.ads.network.adapter.callback.MediationNativeAdCallback
import com.ads.network.adapter.callback.MediationRewardedAdCallback
import com.ads.network.adapter.format.MediationAppOpenAd
import com.ads.network.adapter.format.MediationBannerAd
import com.ads.network.adapter.format.MediationInterstitialAd
import com.ads.network.adapter.format.MediationRewardedAd
import com.ads.network.adapter.format.UnifiedNativeAdRender
import com.ads.network.adapter.ui.UnifiedNativeAdViewBinder

fun onAdsMain(action: () -> Unit) {
    if (Looper.myLooper() == Looper.getMainLooper()) action()
    else Handler(Looper.getMainLooper()).post(action)
}

class InterstitialSlot(private val show: (Context) -> Unit, private val release: () -> Unit = {}) :
    MediationInterstitialAd {
    var events: MediationInterstitialAdCallback? = null

    override fun setCallback(callback: MediationInterstitialAdCallback?) {
        events = callback
    }

    override fun showAd(context: Context) = show(context)

    override fun destroy() = release()
}

class RewardedSlot(private val show: (Context) -> Unit, private val release: () -> Unit = {}) :
    MediationRewardedAd {
    var events: MediationRewardedAdCallback? = null

    override fun setCallback(callback: MediationRewardedAdCallback?) {
        events = callback
    }

    override fun showAd(context: Context) = show(context)

    override fun destroy() = release()
}

class AppOpenSlot(private val show: (Context) -> Unit, private val release: () -> Unit = {}) :
    MediationAppOpenAd {
    var events: MediationAppOpenAdCallback? = null

    override fun setCallback(callback: MediationAppOpenAdCallback?) {
        events = callback
    }

    override fun showAd(context: Context) = show(context)

    override fun destroy() = release()
}

class BannerSlot(private val view: View, private val release: () -> Unit) : MediationBannerAd {
    var events: MediationBannerAdCallback? = null

    override fun setCallback(callback: MediationBannerAdCallback?) {
        events = callback
    }

    override fun getView() = view

    override fun destroy() {
        (view.parent as? ViewGroup)?.removeView(view)
        release()
    }
}

class NativeSlot(
    private val bind: (UnifiedNativeAdViewBinder) -> View,
    private val release: () -> Unit,
) : UnifiedNativeAdRender {
    var events: MediationNativeAdCallback? = null

    override fun setCallback(callback: MediationNativeAdCallback?) {
        events = callback
    }

    override fun render(binder: UnifiedNativeAdViewBinder) = bind(binder)

    override fun destroy() = release()
}

fun reward(amount: Int, type: String) =
    object : RewardItem() {
        override val amount = amount
        override val type = type
    }
