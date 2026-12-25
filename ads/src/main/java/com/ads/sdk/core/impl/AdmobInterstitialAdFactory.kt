package com.ads.sdk.core.impl

import android.app.Activity
import android.content.Context
import com.ads.sdk.core.callback.InterstitialCallback
import com.ads.sdk.core.callback.SplashAdCallback
import com.google.android.gms.ads.interstitial.InterstitialAd


interface AdmobInterstitialAdFactory {

    fun requestInterstitialAd(
        activity: Activity,
        adId: String,
        adCallback: InterstitialCallback
    )

    fun showInterstitial(
        activity: Activity,
        interstitialAd: InterstitialAd,
        adCallback: InterstitialCallback
    )

    fun requestInterstitialAdSplash(
        activity: Activity,
        adId: String,
        adCallback: SplashAdCallback
    )

    fun showInterstitialSplash(
        activity: Activity,
        interstitialAd: InterstitialAd,
        adCallback: SplashAdCallback
    )

    companion object {
        @Volatile
        private var instance: AdmobInterstitialAdFactory? = null

        @JvmStatic
        fun getInstance(): AdmobInterstitialAdFactory {
            return instance ?: synchronized(this) {
                instance ?: AdmobInterstitialAdFactoryImpl().also {
                    instance = it
                }
            }
        }
    }
}