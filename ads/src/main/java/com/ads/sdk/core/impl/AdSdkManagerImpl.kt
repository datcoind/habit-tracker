package com.ads.sdk.core.impl

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Build
import android.util.Log
import android.webkit.WebView
import android.widget.FrameLayout
import com.ads.sdk.core.api.model.BannerType
import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.BannerCallBack
import com.ads.sdk.core.callback.InterstitialCallback
import com.ads.sdk.core.callback.NativeCallback
import com.ads.sdk.core.callback.RewardCallBack
import com.ads.sdk.core.callback.SplashAdCallback
import com.ads.sdk.core.callback.SplashAppOpenContentCallback
import com.ads.sdk.tracking.TrackingUtils
import com.facebook.shimmer.ShimmerFrameLayout
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.initialization.InitializationStatus
import com.google.android.gms.ads.rewarded.RewardItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "AdSdkManagerImpl"

class AdSdkManagerImpl : AdSdkManager {

    override fun initAdmob(context: Context) {
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            setupWebViewProcess(context)
            setupRequestConfiguration()
            withContext(Dispatchers.Main) {
                MobileAds.initialize(context) { initializationStatus: InitializationStatus ->
                    try {
                        val statusMap = initializationStatus.adapterStatusMap
                        for (adapterClass in statusMap.keys) {
                            val status = statusMap[adapterClass]
                            Log.d(
                                TAG, String.format(
                                    "Adapter name: %s, Description: %s, Latency: %d",
                                    adapterClass, status?.description, status?.latency
                                )
                            )
                        }
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }

    private fun setupRequestConfiguration() {
        val configuration = RequestConfiguration.Builder()
            .setTestDeviceIds(listOf())
            .setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_UNSPECIFIED)
            .setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_UNSPECIFIED)
            .build()
        MobileAds.setRequestConfiguration(configuration)
    }

    private fun setupWebViewProcess(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val processName = Application.getProcessName()
                val packageName = context.packageName
                if (packageName != processName) {
                    WebView.setDataDirectorySuffix(processName)
                    Log.d(TAG, "WebView process suffix: $processName")
                }
            }

        } catch (e: Exception) {
            Log.e(TAG, "WebView setup error", e)
        }
    }

    override fun requestInterSplash(
        activity: Activity,
        adId: String,
        adCallback: SplashAdCallback
    ) {
        AdmobInterstitialAdFactory.getInstance().requestInterstitialAdSplash(
            activity,
            adId,
            object : SplashAdCallback {
                override fun onAdClose() {
                    adCallback.onAdClose()
                }

                override fun onAdShowed() {
                    adCallback.onAdShowed()
                }

                override fun onAdLoaded(data: ContentAd) {
                    adCallback.onAdLoaded(data)
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    adCallback.onAdFailedToLoad(loadAdError)
                }

                override fun onAdClicked() {
                    adCallback.onAdClicked()
                }

                override fun onAdImpression() {
                    adCallback.onAdImpression()
                }

                override fun onAdFailedToShow(adError: AdError) {
                    adCallback.onAdFailedToShow(adError)
                }

            }
        )
    }

    override fun showInterSplash(
        activity: Activity,
        contentAd: ContentAd?,
        adCallback: SplashAdCallback
    ) {
        when (contentAd) {
            is ContentAd.ApInterstitialAd -> {
                AdmobInterstitialAdFactory.getInstance().showInterstitialSplash(
                    activity,
                    contentAd.interstitialAd,
                    object : SplashAdCallback {
                        override fun onAdClose() {
                            adCallback.onAdClose()
                        }

                        override fun onAdShowed() {
                            adCallback.onAdShowed()
                        }

                        override fun onAdLoaded(data: ContentAd) {
                            adCallback.onAdLoaded(data)
                        }

                        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                            adCallback.onAdFailedToLoad(loadAdError)
                        }

                        override fun onAdClicked() {
                            adCallback.onAdClicked()
                        }

                        override fun onAdImpression() {
                            adCallback.onAdImpression()
                        }

                        override fun onAdFailedToShow(adError: AdError) {
                            adCallback.onAdFailedToShow(adError)
                        }
                    }
                )
            }

            else -> {
                adCallback.onAdFailedToShow(AdError(1999, "Ad Not support", ""))
            }
        }

    }

    override fun requestBannerAd(
        activity: Activity,
        adId: String,
        bannerType: BannerType,
        bannerInlineStyle: Int,
        collapsibleGravity: String,
        adCallback: BannerCallBack
    ) {
        AdmobBannerFactory.getInstance().requestBannerAd(
            activity,
            adId,
            bannerType,
            bannerInlineStyle,
            object : BannerCallBack {
                override fun onAdLoaded(data: ContentAd) {
                    adCallback.onAdLoaded(data)
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    adCallback.onAdFailedToLoad(loadAdError)
                }

                override fun onAdClicked() {
                    adCallback.onAdClicked()
                }

                override fun onAdImpression() {
                    adCallback.onAdImpression()
                }

                override fun onAdFailedToShow(adError: AdError) {
                    adCallback.onAdFailedToShow(adError)
                }
            }
        )
    }

    override fun requestNativeAd(
        context: Context,
        adId: String,
        adCallback: NativeCallback
    ) {
        AdmobNativeFactory.getInstance().requestNativeAd(
            context,
            adId,
            object : NativeCallback {
                override fun populateNativeAd() {
                    adCallback.populateNativeAd()
                }

                override fun onAdLoaded(data: ContentAd) {
                    adCallback.onAdLoaded(data)
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    adCallback.onAdFailedToLoad(loadAdError)
                }

                override fun onAdClicked() {
                    adCallback.onAdClicked()
                }

                override fun onAdImpression() {
                    adCallback.onAdImpression()
                }

                override fun onAdFailedToShow(adError: AdError) {
                    adCallback.onAdFailedToShow(adError)
                }

            })
    }

    override fun populateNativeAdView(
        context: Context,
        nativeAd: ContentAd,
        layoutId: Int,
        adPlaceHolder: FrameLayout,
        containerShimmerLoading: ShimmerFrameLayout?,
        isCollapse: Boolean,
        adCallback: NativeCallback?
    ) {
        when (nativeAd) {
            is ContentAd.ApNativeAd -> {
                AdmobNativeFactory.getInstance().populateNativeAdView(
                    context,
                    nativeAd.nativeAd,
                    layoutId,
                    adPlaceHolder,
                    containerShimmerLoading,
                    isCollapse,
                    adCallback
                )
            }

            else -> {
                adCallback?.onAdFailedToShow(AdError(1999, "Ad Not support", ""))
            }
        }

    }

    override fun requestInterstitialAds(
        activity: Activity,
        adId: String,
        adCallback: InterstitialCallback
    ) {
        AdmobInterstitialAdFactory.getInstance().requestInterstitialAd(
            activity,
            adId,
            object : InterstitialCallback {

                override fun onAdClose() {
                    adCallback.onAdClose()
                }

                override fun onInterstitialShow() {
                    adCallback.onInterstitialShow()
                }

                override fun onAdLoaded(data: ContentAd) {
                    if (data is ContentAd.ApInterstitialAd) {
                        adCallback.onAdLoaded(data)
                    }
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    adCallback.onAdFailedToLoad(loadAdError)
                }

                override fun onAdClicked() {
                    adCallback.onAdClicked()
                }

                override fun onAdImpression() {
                    adCallback.onAdImpression()

                }

                override fun onAdFailedToShow(adError: AdError) {
                    adCallback.onAdFailedToShow(adError)
                }

            })
    }

    override fun showInterstitialAds(
        activity: Activity,
        interstitialAd: ContentAd?,
        adCallback: InterstitialCallback
    ) {
        when (interstitialAd) {
            is ContentAd.ApInterstitialAd -> {
                AdmobInterstitialAdFactory.getInstance().showInterstitial(
                    activity,
                    interstitialAd.interstitialAd,
                    object : InterstitialCallback {

                        override fun onAdClose() {
                            adCallback.onAdClose()
                        }

                        override fun onInterstitialShow() {
                            adCallback.onInterstitialShow()
                        }

                        override fun onAdLoaded(data: ContentAd) {
                            adCallback.onAdLoaded(data)
                        }

                        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                            adCallback.onAdFailedToLoad(loadAdError)
                        }

                        override fun onAdClicked() {
                            adCallback.onAdClicked()
                        }

                        override fun onAdImpression() {
                            adCallback.onAdImpression()
                        }

                        override fun onAdFailedToShow(adError: AdError) {
                            adCallback.onAdFailedToShow(adError)
                        }

                    })
            }

            else -> {
                adCallback.onAdFailedToShow(AdError(1999, "Ad Not support", ""))
            }
        }
    }

    override fun requestRewardAd(
        activity: Activity,
        adId: String,
        adCallback: RewardCallBack
    ) {
        AdmobRewardAdFactory.getInstance().requestRewardAd(activity, adId, object : RewardCallBack {
            override fun onAdClose() {
                adCallback.onAdClose()
            }

            override fun onUserEarnedReward(rewardItem: RewardItem?) {
                adCallback.onUserEarnedReward(rewardItem)
            }

            override fun onRewardShow() {
                adCallback.onRewardShow()
            }

            override fun onAdLoaded(data: ContentAd) {
                adCallback.onAdLoaded(data)
            }

            override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                adCallback.onAdFailedToLoad(loadAdError)
            }

            override fun onAdClicked() {
                adCallback.onAdClicked()
            }

            override fun onAdImpression() {
                adCallback.onAdImpression()
            }

            override fun onAdFailedToShow(adError: AdError) {
                adCallback.onAdFailedToShow(adError)
            }
        })
    }

    override fun showRewardAd(
        activity: Activity,
        rewardedAd: ContentAd,
        adCallback: RewardCallBack
    ) {
        when (rewardedAd) {
            is ContentAd.ApRewardAd -> {
                AdmobRewardAdFactory.getInstance()
                    .showRewardAd(activity, rewardedAd.rewardAd, object : RewardCallBack {
                        override fun onAdClose() {
                            adCallback.onAdClose()
                        }

                        override fun onUserEarnedReward(rewardItem: RewardItem?) {
                            adCallback.onUserEarnedReward(rewardItem)
                        }

                        override fun onRewardShow() {
                            adCallback.onRewardShow()
                        }

                        override fun onAdLoaded(data: ContentAd) {
                            adCallback.onAdLoaded(data)
                        }

                        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                            adCallback.onAdFailedToLoad(loadAdError)
                        }

                        override fun onAdClicked() {
                            adCallback.onAdClicked()
                        }

                        override fun onAdImpression() {
                            adCallback.onAdImpression()
                        }

                        override fun onAdFailedToShow(adError: AdError) {
                            adCallback.onAdFailedToShow(adError)
                        }
                    })

            }

            else -> {
                adCallback.onAdFailedToShow(AdError(1999, "Ad Not support", ""))
            }
        }
    }

    override fun requestAppOpenAd(
        activity: Activity,
        adId: String,
        adCallback: SplashAdCallback
    ) {
        val request = AdRequest.Builder().build()
        AppOpenAd.load(
            activity,
            adId,
            request,
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    ad.setOnPaidEventListener { adValue ->
                        TrackingUtils.logEventImpressionAppOpen(activity, adValue, adId, ad)
                    }
                    adCallback.onAdLoaded(ContentAd.ApAppOpenAd(ad))
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    adCallback.onAdFailedToLoad(loadAdError)
                }
            }
        )
    }

    override fun showAppOpenAd(
        activity: Activity,
        contentAd: ContentAd?,
        adCallback: SplashAdCallback
    ) {
        when (contentAd) {
            is ContentAd.ApAppOpenAd -> {
                contentAd.appOpenAd.fullScreenContentCallback =
                    SplashAppOpenContentCallback(adCallback)
                runCatching { contentAd.appOpenAd.show(activity) }.onFailure { error ->
                    adCallback.onAdFailedToShow(
                        AdError(99, error.message ?: "Show app open ad failed", "APP_OPEN")
                    )
                }
            }

            else -> {
                adCallback.onAdFailedToShow(AdError(99, "Ad not support", ""))
            }
        }
    }
}