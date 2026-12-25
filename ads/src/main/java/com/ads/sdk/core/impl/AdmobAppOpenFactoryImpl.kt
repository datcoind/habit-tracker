package com.ads.sdk.core.impl

import android.app.Activity
import android.content.Context
import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.AOACallBack
import com.ads.sdk.core.getAdRequest
import com.ads.sdk.tracking.TrackingUtils
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.appopen.AppOpenAd

class AdmobAppOpenFactoryImpl : AdmobAppOpenFactory {

    override fun requestAppOpenAd(
        context: Context,
        adId: String,
        adCallback: AOACallBack
    ) {

        AppOpenAd.load(
            context,
            adId,
            getAdRequest(),
            object : AppOpenAd.AppOpenAdLoadCallback() {

                override fun onAdLoaded(appOpenAd: AppOpenAd) {
                    super.onAdLoaded(appOpenAd)

                    appOpenAd.setOnPaidEventListener { adValue ->
                        TrackingUtils.logEventImpressionAppOpen(
                            context, adValue, adId, appOpenAd
                        )
                    }
                    adCallback.onAdLoaded(ContentAd.ApAppOpenAd(appOpenAd))
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    super.onAdFailedToLoad(loadAdError)
                    adCallback.onAdFailedToLoad(loadAdError)
                }
            }
        )
    }

    override fun showAppOpenAd(
        activity: Activity,
        appOpenAd: AppOpenAd,
        adCallback: AOACallBack
    ) {
        setupFullscreenCallback(appOpenAd = appOpenAd, adCallback = adCallback)
        runCatching {
            appOpenAd.show(activity)
        }.onFailure { throwable ->
            adCallback.onAdFailedToShow(
                AdError(
                    99,
                    throwable.message ?: "Show app open ad failed",
                    "APP_OPEN"
                )
            )
        }
    }

    private fun setupFullscreenCallback(appOpenAd: AppOpenAd, adCallback: AOACallBack) {
        appOpenAd.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                super.onAdShowedFullScreenContent()
                adCallback.onAppOpenAdShow()
            }

            override fun onAdDismissedFullScreenContent() {
                super.onAdDismissedFullScreenContent()
                adCallback.onAppOpenAdClose()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                super.onAdFailedToShowFullScreenContent(adError)
                adCallback.onAdFailedToShow(adError)
            }

            override fun onAdClicked() {
                super.onAdClicked()
                AdmobManager.onAdClicked()
                adCallback.onAdClicked()
            }

            override fun onAdImpression() {
                super.onAdImpression()
                adCallback.onAdImpression()
            }
        }
    }
}