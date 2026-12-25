package com.ads.sdk.tracking

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import com.adjust.sdk.Adjust
import com.adjust.sdk.AdjustAdRevenue
import com.adjust.sdk.AdjustConfig
import com.adjust.sdk.AdjustEvent
import com.adjust.sdk.LogLevel
import com.ads.sdk.BuildConfig
import com.ads.sdk.R
import com.google.android.gms.ads.AdValue
import com.google.android.gms.ads.ResponseInfo

object AdjustTracking {

    fun init(application: Application) {
        val keyAppToken = application.getString(R.string.adjust_token_id)

        if (keyAppToken.isBlank()) return

        val environment = if (BuildConfig.DEBUG) {
            AdjustConfig.ENVIRONMENT_SANDBOX
        } else {
            AdjustConfig.ENVIRONMENT_PRODUCTION
        }

        val config = AdjustConfig(
            application,
            keyAppToken,
            environment
        )

        config.setLogLevel(if (BuildConfig.DEBUG) LogLevel.VERBOSE else LogLevel.SUPPRESS)

        Adjust.initSdk(config)

        application.registerActivityLifecycleCallbacks(
            AdjustLifecycleCallbacks()
        )
    }

    fun logEventRevenue(
        context: Context,
        adValue: AdValue,
        responseInfo: ResponseInfo?
    ) {
        if (context.getString(R.string.adjust_token_id).isBlank()) return
        val revenue = adValue.valueMicros / 1_000_000.0
        val currency = adValue.currencyCode

        val sourceName = responseInfo
            ?.loadedAdapterResponseInfo
            ?.adSourceName.orEmpty()

        val event = AdjustAdRevenue("admob_sdk").apply {
            setRevenue(revenue, currency)
            setAdRevenueNetwork(sourceName)
        }

        Adjust.trackAdRevenue(event)

        logEvent(context, revenue, currency)
    }

    private fun logEvent(
        context: Context,
        value: Double,
        currency: String
    ) {
        val token = context.getString(R.string.adjust_token_revenue)

        if (token.isBlank()) return
        val event = AdjustEvent(token).apply {
            setRevenue(value, currency)
        }

        Adjust.trackEvent(event)
    }

    private class AdjustLifecycleCallbacks : Application.ActivityLifecycleCallbacks {

        override fun onActivityResumed(activity: Activity) {
            Adjust.onResume()
        }

        override fun onActivityPaused(activity: Activity) {
            Adjust.onPause()
        }

        override fun onActivityStopped(activity: Activity) = Unit

        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

        override fun onActivityDestroyed(activity: Activity) = Unit

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

        override fun onActivityStarted(activity: Activity) = Unit
    }
}