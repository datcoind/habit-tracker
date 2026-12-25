package com.ads.sdk.tracking

import android.content.Context
import com.google.android.gms.ads.AdValue
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.rewarded.RewardedAd

object TrackingUtils {

    const val EVENT_AD_IMPRESSION = "paid_ad_impression"

    fun logEventImpressionBanner(
        context: Context,
        adValue: AdValue,
        idAds: String,
        adView: AdView
    ) {
        val responseInfo = adView.responseInfo

        AdjustTracking.logEventRevenue(context, adValue, responseInfo)
        FirebaseTracking.logEventImpression(context, idAds, AdType.BANNER, adValue, responseInfo)
        MetaTracking.logEventImpression(context, idAds, AdType.BANNER, adValue, responseInfo)
    }

    fun logEventImpressionInter(
        context: Context,
        adValue: AdValue,
        idAds: String,
        adView: InterstitialAd
    ) {
        val responseInfo = adView.responseInfo

        AdjustTracking.logEventRevenue(context, adValue, responseInfo)
        FirebaseTracking.logEventImpression(
            context,
            idAds,
            AdType.INTERSTITIAL,
            adValue,
            responseInfo
        )
        MetaTracking.logEventImpression(context, idAds, AdType.INTERSTITIAL, adValue, responseInfo)
    }

    fun logEventImpressionNative(
        context: Context,
        adValue: AdValue,
        idAds: String,
        adView: NativeAd
    ) {
        val responseInfo = adView.responseInfo

        AdjustTracking.logEventRevenue(context, adValue, responseInfo)
        FirebaseTracking.logEventImpression(context, idAds, AdType.NATIVE, adValue, responseInfo)
        MetaTracking.logEventImpression(context, idAds, AdType.NATIVE, adValue, responseInfo)
    }

    fun logEventImpressionAppOpen(
        context: Context,
        adValue: AdValue,
        idAds: String,
        adView: AppOpenAd
    ) {
        val responseInfo = adView.responseInfo

        AdjustTracking.logEventRevenue(context, adValue, responseInfo)
        FirebaseTracking.logEventImpression(context, idAds, AdType.OPEN_ADS, adValue, responseInfo)
        MetaTracking.logEventImpression(context, idAds, AdType.OPEN_ADS, adValue, responseInfo)
    }

    fun logEventImpressionAppResume(
        context: Context,
        adValue: AdValue,
        idAds: String,
        adView: AppOpenAd
    ) {
        val responseInfo = adView.responseInfo

        AdjustTracking.logEventRevenue(context, adValue, responseInfo)
        FirebaseTracking.logEventImpression(
            context,
            idAds,
            AdType.RESUME_ADS,
            adValue,
            responseInfo
        )
        MetaTracking.logEventImpression(context, idAds, AdType.RESUME_ADS, adValue, responseInfo)
    }

    fun logEventImpressionReward(
        context: Context,
        adValue: AdValue,
        idAds: String,
        adView: RewardedAd
    ) {
        val responseInfo = adView.responseInfo

        AdjustTracking.logEventRevenue(context, adValue, responseInfo)
        FirebaseTracking.logEventImpression(context, idAds, AdType.REWARD, adValue, responseInfo)
        MetaTracking.logEventImpression(context, idAds, AdType.REWARD, adValue, responseInfo)
    }
}