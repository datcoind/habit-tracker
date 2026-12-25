package com.ads.sdk.tracking

import android.app.Application
import android.content.Context
import android.os.Bundle
import com.ads.sdk.R
import com.facebook.FacebookSdk
import com.facebook.appevents.AppEventsConstants
import com.facebook.appevents.AppEventsLogger
import com.google.android.gms.ads.AdValue
import com.google.android.gms.ads.ResponseInfo
import java.math.BigDecimal
import java.util.Currency

object MetaTracking {

    fun init(application: Application) {
        if (application.getString(R.string.facebook_app_id).isBlank()) return
        try {
            FacebookSdk.setApplicationId(
                application.getString(R.string.facebook_app_id)
            )
            FacebookSdk.setClientToken(
                application.getString(R.string.facebook_client_token)
            )
            if (!FacebookSdk.isInitialized()) {
                FacebookSdk.fullyInitialize()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun logEventPurchase(
        context: Context,
        adUnitId: String,
        adType: AdType,
        adValue: AdValue,
        responseInfo: ResponseInfo
    ) {
        if (!FacebookSdk.isInitialized()) return
        val mediationProvider = "Admob"
        val micros = adValue.valueMicros.toDouble()
        val precisionType = adValue.precisionType
        val network = responseInfo.mediationAdapterClassName

        val sourceName = responseInfo.loadedAdapterResponseInfo
            ?.adSourceName.orEmpty()

        val bundle = Bundle().apply {
            putDouble("micros", micros)
            putString("currency_code", adValue.currencyCode)
            putString("currency", "USD")
            putInt("precision", precisionType)
            putString("ad_unit_id", adUnitId)
            putString("network", network)
            putString("ad_platform", mediationProvider)
            putString("ad_format", adType.toString())
            putString("ad_source", sourceName)
            putString(AppEventsConstants.EVENT_PARAM_CURRENCY, "USD")
        }

        val decimal = BigDecimal.valueOf(micros / 1_000_000)
        val currency = Currency.getInstance(adValue.currencyCode)

        AppEventsLogger.newLogger(context).logPurchase(decimal, currency, bundle)
    }

    fun logEventImpression(
        context: Context,
        adUnitId: String,
        adType: AdType,
        adValue: AdValue,
        responseInfo: ResponseInfo?
    ) {
        if (!FacebookSdk.isInitialized()) return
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
            putString("currency", "USD")
            putInt("precision", precisionType)
            putString("ad_unit_id", adUnitId)
            putString("network", network)
            putString("ad_platform", mediationProvider)
            putString("ad_format", adType.toString())
            putString("ad_source", sourceName)
            putDouble("display_value", micros / 1_000_000)
            putString(AppEventsConstants.EVENT_PARAM_CURRENCY, "USD")
        }

        AppEventsLogger.newLogger(context).logEvent(
            AppEventsConstants.EVENT_NAME_AD_IMPRESSION,
            micros / 1_000_000,
            bundle
        )
    }
}