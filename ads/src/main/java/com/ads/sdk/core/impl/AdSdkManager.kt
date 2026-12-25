package com.ads.sdk.core.impl

import android.app.Activity
import android.content.Context
import android.widget.FrameLayout
import com.ads.sdk.core.BannerCollapsibleGravity
import com.ads.sdk.core.BannerInlineStyle
import com.ads.sdk.core.api.model.BannerType
import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.BannerCallBack
import com.ads.sdk.core.callback.InterstitialCallback
import com.ads.sdk.core.callback.NativeCallback
import com.ads.sdk.core.callback.RewardCallBack
import com.ads.sdk.core.callback.SplashAdCallback
import com.facebook.shimmer.ShimmerFrameLayout

interface AdSdkManager {
    fun initAdmob(context: Context)

    fun requestInterSplash(activity: Activity, adId: String, adCallback: SplashAdCallback)

    fun showInterSplash(activity: Activity, contentAd: ContentAd?, adCallback: SplashAdCallback)

    fun requestAppOpenAd(activity: Activity, adId: String, adCallback: SplashAdCallback)

    fun showAppOpenAd(activity: Activity, contentAd: ContentAd?, adCallback: SplashAdCallback)

    fun requestBannerAd(
        activity: Activity,
        adId: String,
        bannerType: BannerType = BannerType.Normal,
        bannerInlineStyle: Int = BannerInlineStyle.SMALL_STYLE,
        collapsibleGravity: String = BannerCollapsibleGravity.BOTTOM,
        adCallback: BannerCallBack
    )

    fun requestInterstitialAds(activity: Activity, adId: String, adCallback: InterstitialCallback)

    fun showInterstitialAds(
        activity: Activity,
        interstitialAd: ContentAd?,
        adCallback: InterstitialCallback
    )

    fun requestRewardAd(activity: Activity, adId: String, adCallback: RewardCallBack)

    fun showRewardAd(
        activity: Activity,
        rewardedAd: ContentAd,
        adCallback: RewardCallBack
    )

    fun requestNativeAd(context: Context, adId: String, adCallback: NativeCallback)

    fun populateNativeAdView(
        context: Context,
        nativeAd: ContentAd,
        layoutId: Int,
        adPlaceHolder: FrameLayout,
        containerShimmerLoading: ShimmerFrameLayout?,
        isCollapse: Boolean,
        adCallback: NativeCallback?
    )

    companion object {
        val INSTANCE: AdSdkManager by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { AdSdkManagerImpl() }
    }
}