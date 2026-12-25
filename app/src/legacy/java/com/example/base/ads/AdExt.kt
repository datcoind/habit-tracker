package com.example.base.ads

import android.widget.FrameLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.ads.sdk.core.api.BannerAdControl
import com.ads.sdk.core.api.InterstitialAdControl
import com.ads.sdk.core.api.NativeAdControl
import com.ads.sdk.core.api.RewardAdControl
import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.BannerCallBack
import com.ads.sdk.core.callback.InterstitialCallback
import com.ads.sdk.core.callback.NativeCallback
import com.ads.sdk.core.callback.RewardCallBack
import com.facebook.shimmer.ShimmerFrameLayout
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardItem

fun Fragment.loadInter(adUnit: AdUnit) {
    val activity = activity ?: return
    val owner = viewLifecycleOwnerLiveData.value ?: return

    val interConfig = AdsConfigManager.getInterstitial(adUnit).toInterstitialConfig()
    InterstitialAdControl.getInstance(adUnit.unitName).apply {
        setInterConfig(interConfig)
        requestInterAds(
            activity = activity,
            lifecycleOwner = owner,
            adCallback = null
        )
    }

}

fun Fragment.showInter(adUnit: AdUnit, onNext: () -> Unit) {
    val activity = activity ?: return onNext()
    val owner = viewLifecycleOwnerLiveData.value ?: return onNext()

    activity.showInter(adUnit, owner, onNext)
}

fun Fragment.loadReward(adUnit: AdUnit) {
    val activity = activity ?: return
    if (!isAdded) return

    val rewardConfig = AdsConfigManager.getReward(adUnit).toRewardConfig()
    RewardAdControl.getInstance(adUnit.unitName, rewardConfig).requestRewardAds(
        activity = activity,
        adCallBack = object : RewardCallBack {
            override fun onAdLoaded(data: ContentAd) = Unit
            override fun onAdFailedToLoad(loadAdError: LoadAdError) = Unit
            override fun onAdClose() = Unit
            override fun onUserEarnedReward(rewardItem: RewardItem?) = Unit
            override fun onRewardShow() = Unit
            override fun onAdClicked() = Unit
            override fun onAdImpression() = Unit
            override fun onAdFailedToShow(adError: AdError) = Unit
        }
    )
}

fun Fragment.showReward(
    adUnit: AdUnit,
    onRewardEarned: () -> Unit,
    onUnavailable: () -> Unit = {},
    onClosed: () -> Unit = {}
) {
    val activity = activity ?: return onUnavailable()
    val owner = viewLifecycleOwnerLiveData.value ?: return onUnavailable()
    if (!isAdded) return onUnavailable()

    val rewardConfig = AdsConfigManager.getReward(adUnit).toRewardConfig()
    RewardAdControl.getInstance(adUnit.unitName, rewardConfig).forceShowRewardAd(
        activity = activity,
        lifecycleOwner = owner,
        adCallBack = object : RewardCallBack {
            override fun onAdLoaded(data: ContentAd) = Unit
            override fun onAdFailedToLoad(loadAdError: LoadAdError) = onUnavailable()
            override fun onAdClose() = onClosed()
            override fun onUserEarnedReward(rewardItem: RewardItem?) = onRewardEarned()
            override fun onRewardShow() = Unit
            override fun onAdClicked() = Unit
            override fun onAdImpression() = Unit
            override fun onAdFailedToShow(adError: AdError) = onUnavailable()
        }
    )
}

fun FragmentActivity.showInter(
    adUnit: AdUnit,
    owner: LifecycleOwner = this,
    onNext: () -> Unit
) {
    var hasContinued = false

    fun continueNext() {
        if (hasContinued || owner.lifecycle.currentState == Lifecycle.State.DESTROYED) return
        hasContinued = true
        onNext()
    }

    InterstitialAdControl.getInstance(adUnit.unitName).forceShowInterstitial(
        this,
        owner,
        object : InterstitialCallback {
            override fun onAdClose() = continueNext()
            override fun onInterstitialShow() = Unit
            override fun onAdLoaded(data: ContentAd) = Unit
            override fun onAdFailedToLoad(loadAdError: LoadAdError) = continueNext()
            override fun onAdClicked() = Unit
            override fun onAdImpression() = Unit
            override fun onAdFailedToShow(adError: AdError) = continueNext()
        }
    )
}

fun Fragment.loadAndShowBanner(
    adUnit: AdUnit,
    container: FrameLayout,
    callback: BannerCallBack? = null
) {
    val activity = activity ?: return
    val owner = viewLifecycleOwnerLiveData.value ?: return
    if (!isAdded) return

    val bannerConfig = AdsConfigManager.getBanner(adUnit).toBannerConfig()

    BannerAdControl(
        activity,
        owner,
        bannerConfig,
        callback
    ).apply {
        setContainer(container)
        requestAds()
    }
}

/** Use preload when available; recover after recreation or an earlier preload failure. */
fun Fragment.showNative(adUnit: AdUnit, container: FrameLayout, idLayout: Int) {
    val activity = activity ?: return
    val owner = viewLifecycleOwnerLiveData.value ?: return
    if (!isAdded) return

    val nativeConfig = AdsConfigManager.getNative(adUnit).toNativeConfig(idLayout)
    NativeAdControl.getInstance(adUnit.unitName).apply {
        setNativeConfig(nativeConfig)
        loadAndShow(
            activity, owner, container,
            shimmer = container.getChildAt(0) as? ShimmerFrameLayout
        )
    }
}

fun Fragment.preloadNative(adUnit: AdUnit, idLayout: Int) {
    val activity = activity ?: return
    if (!isAdded) return

    val nativeConfig = AdsConfigManager.getNative(adUnit).toNativeConfig(idLayout)
    NativeAdControl.getInstance(adUnit.unitName).apply {
        setNativeConfig(nativeConfig)
        preload(activity)
    }
}

fun Fragment.loadAndShowNative(
    adUnit: AdUnit,
    idLayout: Int,
    container: FrameLayout,
    shimmer: ShimmerFrameLayout? = null,
    callback: NativeCallback? = null
) {
    val activity = activity ?: return
    val owner = viewLifecycleOwnerLiveData.value ?: return
    if (!isAdded) return

    val nativeConfig = AdsConfigManager.getNative(adUnit).toNativeConfig(idLayout)
    NativeAdControl.getInstance(adUnit.unitName).apply {
        setNativeConfig(nativeConfig)
        loadAndShow(
            activity = activity,
            lifecycleOwner = owner,
            container = container,
            shimmer = shimmer,
            callback = callback
        )
    }
}
