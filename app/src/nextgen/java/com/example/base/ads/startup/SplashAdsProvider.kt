package com.example.base.ads.startup

import android.app.Activity
import androidx.lifecycle.LifecycleOwner
import com.ads.network.switching.AdEvents
import com.ads.network.switching.AdFailure
import com.ads.network.switching.AdFormat
import com.ads.network.switching.AdLoadListener
import com.ads.network.switching.LoadedAd
import com.example.base.ads.AdUnit
import com.example.base.ads.AdsConfigManager
import com.example.base.ads.AdsEligibility
import com.example.base.ads.network.AppNetworkAds

class SplashAdsProvider(private val ads: AppNetworkAds) : SplashAds {
    override fun gatherConsent(activity: Activity, result: (Boolean) -> Unit) {
        AdsEligibility.setConsentAllowed(false)
        ads.gatherConsent(activity) { allowed ->
            AdsEligibility.setConsentAllowed(allowed)
            result(allowed)
        }
    }

    override fun loadInterstitial(
        activity: Activity,
        owner: LifecycleOwner,
        events: SplashAds.Events
    ): AutoCloseable {
        val request = ads.load(
            activity, owner,
            ads.placement(
                AdUnit.INTER_SPLASH.unitName, AdFormat.INTERSTITIAL,
                AdsConfigManager.getInterstitial(AdUnit.INTER_SPLASH).adIds
            ),
            object : AdEvents {
                override fun onOpened() = events.onOpened()
                override fun onClosed() = events.onClosed()
                override fun onShowFailed(failure: AdFailure) = events.onFailure()
            },
            object : AdLoadListener {
                override fun onLoaded(ad: LoadedAd) =
                    events.onLoaded(object : SplashAds.Interstitial {
                        override fun show(activity: Activity) = ad.show(activity)
                        override fun close() = ad.close()
                    })

                override fun onFailure(failure: AdFailure) = events.onFailure()
            }
        )
        return AutoCloseable { request.cancel() }
    }
}
