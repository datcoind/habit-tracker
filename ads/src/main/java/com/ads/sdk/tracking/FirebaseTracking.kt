package com.ads.sdk.tracking

import android.content.Context
import android.os.Bundle
import com.google.android.gms.ads.AdValue
import com.google.android.gms.ads.ResponseInfo
import com.google.firebase.analytics.FirebaseAnalytics

object FirebaseTracking {

    fun logEvent(
        context: Context,
        nameEvent: String,
        bundle: Bundle?
    ) {
        val firebaseAnalytics = FirebaseAnalytics.getInstance(context)
        firebaseAnalytics.logEvent(nameEvent, bundle)
    }

    fun logEventImpression(
        context: Context,
        adUnitId: String,
        adType: AdType,
        adValue: AdValue,
        responseInfo: ResponseInfo?
    ) {
        val mediationProvider = "Admob"
        val micros = adValue.valueMicros.toDouble()
        val precisionType = adValue.precisionType

        val network = responseInfo?.mediationAdapterClassName.orEmpty()
        val sourceName = responseInfo
            ?.loadedAdapterResponseInfo
            ?.adSourceName.orEmpty()

        val bundle = Bundle().apply {
            putDouble("micros", micros)
            putString("currency_code", adValue.currencyCode)
            putInt("precision", precisionType)
            putString("ad_unit_id", adUnitId)
            putString("network", network)
            putString(
                FirebaseAnalytics.Param.AD_PLATFORM,
                mediationProvider
            )
            putString(
                FirebaseAnalytics.Param.AD_FORMAT,
                adType.toString()
            )
            putString(
                FirebaseAnalytics.Param.AD_SOURCE,
                sourceName
            )
            putString(FirebaseAnalytics.Param.CURRENCY, "USD")
            putDouble("display_value", micros / 1_000_000)
        }

        logEvent(
            context,
            TrackingUtils.EVENT_AD_IMPRESSION,
            bundle
        )
    }
}