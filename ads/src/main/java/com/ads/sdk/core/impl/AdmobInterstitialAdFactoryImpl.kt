package com.ads.sdk.core.impl

import android.app.Activity
import android.util.Log
import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.InterstitialCallback
import com.ads.sdk.core.callback.SplashAdCallback
import com.ads.sdk.core.getAdRequest
import com.ads.sdk.tracking.TrackingUtils
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback


private const val TAG = "AdmobInterAdFactoryImpl"

class AdmobInterstitialAdFactoryImpl : AdmobInterstitialAdFactory {
    override fun requestInterstitialAd(
        activity: Activity,
        adId: String,
        adCallback: InterstitialCallback
    ) {
        try {
            InterstitialAd.load(
                activity,
                adId,
                getAdRequest(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(interstitialAd: InterstitialAd) {
                        Log.d(TAG, "Interstitial loaded: $adId")
                        interstitialAd.setOnPaidEventListener { adValue ->
                            TrackingUtils.logEventImpressionInter(
                                activity, adValue, adId, interstitialAd
                            )
                        }
                        adCallback.onAdLoaded(ContentAd.ApInterstitialAd(interstitialAd))
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        Log.e(TAG, "Interstitial failed: ${loadAdError.message}")
                        adCallback.onAdFailedToLoad(loadAdError)
                    }
                }
            )

        } catch (ex: Exception) {
            Log.e(TAG, "requestInterstitialAd Exception", ex)
            adCallback.onAdFailedToLoad(
                LoadAdError(
                    1991,
                    ex.message ?: "Unknown error",
                    "",
                    null,
                    null
                )
            )
        }
    }

    override fun showInterstitial(
        activity: Activity,
        interstitialAd: InterstitialAd,
        adCallback: InterstitialCallback
    ) {
        try {
            interstitialAd.fullScreenContentCallback =
                object : FullScreenContentCallback() {
                    override fun onAdShowedFullScreenContent() {
                        Log.d(TAG, "Interstitial showed")
                        adCallback.onInterstitialShow()
                    }

                    override fun onAdDismissedFullScreenContent() {
                        Log.d(TAG, "Interstitial dismissed")
                        interstitialAd.fullScreenContentCallback = null
                        adCallback.onAdClose()
                    }

                    override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                        Log.e(TAG, "Interstitial failed show: ${adError.message}")
                        interstitialAd.fullScreenContentCallback = null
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

            interstitialAd.show(activity)
        } catch (ex: Exception) {
            Log.e(TAG, "showInterstitial Exception", ex)
            adCallback.onAdFailedToShow(
                AdError(
                    1992,
                    ex.message ?: "Unknown error",
                    "SHOW_INTERSTITIAL_EXCEPTION"
                )
            )
        }
    }

    override fun requestInterstitialAdSplash(
        activity: Activity,
        adId: String,
        adCallback: SplashAdCallback
    ) {
        try {
            InterstitialAd.load(
                activity,
                adId,
                getAdRequest(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(interstitialAd: InterstitialAd) {
                        Log.d(TAG, "Interstitial loaded: $adId")
                        interstitialAd.setOnPaidEventListener { adValue ->
                            TrackingUtils.logEventImpressionInter(
                                activity, adValue, adId, interstitialAd
                            )
                        }
                        adCallback.onAdLoaded(ContentAd.ApInterstitialAd(interstitialAd))
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        Log.e(TAG, "Interstitial failed: ${loadAdError.message}")
                        adCallback.onAdFailedToLoad(loadAdError)
                    }
                }
            )

        } catch (ex: Exception) {
            Log.e(TAG, "requestInterstitialAd Exception", ex)
            adCallback.onAdFailedToLoad(
                LoadAdError(
                    1991,
                    ex.message ?: "Unknown error",
                    "",
                    null,
                    null
                )
            )
        }
    }

    override fun showInterstitialSplash(
        activity: Activity,
        interstitialAd: InterstitialAd,
        adCallback: SplashAdCallback
    ) {
        try {
            interstitialAd.fullScreenContentCallback =
                object : FullScreenContentCallback() {
                    override fun onAdShowedFullScreenContent() {
                        Log.d(TAG, "Interstitial showed")
                        adCallback.onAdShowed()
                    }

                    override fun onAdDismissedFullScreenContent() {
                        Log.d(TAG, "Interstitial dismissed")
                        interstitialAd.fullScreenContentCallback = null
                        adCallback.onAdClose()
                    }

                    override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                        Log.e(TAG, "Interstitial failed show: ${adError.message}")
                        interstitialAd.fullScreenContentCallback = null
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

            interstitialAd.show(activity)
        } catch (ex: Exception) {
            Log.e(TAG, "showInterstitial Exception", ex)
            adCallback.onAdFailedToShow(
                AdError(
                    1992,
                    ex.message ?: "Unknown error",
                    "SHOW_INTERSTITIAL_EXCEPTION"
                )
            )
        }
    }
}