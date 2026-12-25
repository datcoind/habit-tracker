package com.example.base.ads.network

import android.content.Context
import android.os.Bundle
import com.ads.network.switching.AdPlacement
import com.ads.network.switching.AdRevenue
import com.google.firebase.analytics.FirebaseAnalytics

/** Preserve the paid event/key contract; only an SDK paid callback can reach this reporter. */
internal object AdRevenueReporter {
    fun record(
        context: Context,
        placement: AdPlacement,
        unit: String,
        provider: String,
        revenue: AdRevenue
    ) {
        runCatching {
            FirebaseAnalytics.getInstance(context).logEvent("paid_ad_impression", Bundle().apply {
                putDouble("micros", revenue.valueMicros.toDouble())
                putString("currency_code", revenue.currencyCode)
                putInt("precision", revenue.precisionType)
                putString("ad_unit_id", unit)
                putString("network", provider)
                putString(FirebaseAnalytics.Param.AD_PLATFORM, provider)
                putString(FirebaseAnalytics.Param.AD_FORMAT, placement.format.name)
                putString("placement", placement.key)
                putString(FirebaseAnalytics.Param.CURRENCY, revenue.currencyCode)
                putDouble("display_value", revenue.valueMicros / 1_000_000.0)
            })
        }
    }
}
