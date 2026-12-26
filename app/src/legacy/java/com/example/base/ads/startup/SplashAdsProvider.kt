package com.example.base.ads.startup

import android.app.Activity
import androidx.lifecycle.LifecycleOwner
import com.ads.sdk.tracking.TrackingUtils
import com.example.base.ads.AdUnit
import com.example.base.ads.AdsConfigManager
import com.example.base.ads.AdsEligibility
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

/** Legacy-only bridge. No change to the original ads library or the Next-Gen router. */
class SplashAdsProvider : SplashAds {
    override fun gatherConsent(activity: Activity, result: (Boolean) -> Unit) {
        AdsEligibility.setConsentAllowed(false)
        val info = UserMessagingPlatform.getConsentInformation(activity.applicationContext)
        fun finish() {
            val allowed = info.canRequestAds()
            AdsEligibility.setConsentAllowed(allowed)
            result(allowed)
        }
        info.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                if (activity.isDestroyed || activity.isFinishing) result(false)
                else UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { finish() }
            },
            { finish() },
        )
    }

    override fun loadInterstitial(
        activity: Activity,
        owner: LifecycleOwner,
        events: SplashAds.Events,
    ): AutoCloseable {
        var cancelled = false
        val ids =
            AdsConfigManager.getInterstitial(AdUnit.INTER_SPLASH).adIds.filter(String::isNotBlank)
        fun eligible() =
            AdsEligibility.enabled &&
                !cancelled &&
                !activity.isDestroyed &&
                !activity.isFinishing &&
                UserMessagingPlatform.getConsentInformation(activity).canRequestAds()
        fun load(index: Int) {
            if (!eligible()) return
            if (index >= ids.size) {
                events.onFailure()
                return
            }
            InterstitialAd.load(
                activity,
                ids[index],
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdFailedToLoad(error: LoadAdError) = load(index + 1)

                    override fun onAdLoaded(ad: InterstitialAd) {
                        if (!eligible()) return
                        ad.fullScreenContentCallback =
                            object : FullScreenContentCallback() {
                                override fun onAdShowedFullScreenContent() = events.onOpened()

                                override fun onAdDismissedFullScreenContent() = events.onClosed()

                                override fun onAdFailedToShowFullScreenContent(error: AdError) =
                                    events.onFailure()
                            }
                        ad.setOnPaidEventListener { value ->
                            TrackingUtils.logEventImpressionInter(
                                activity.applicationContext,
                                value,
                                ids[index],
                                ad,
                            )
                        }
                        events.onLoaded(
                            object : SplashAds.Interstitial {
                                private var consumed = false

                                override fun show(activity: Activity): Boolean {
                                    if (consumed || !eligible()) return false
                                    consumed = true
                                    ad.show(activity)
                                    return true
                                }

                                override fun close() {
                                    if (!consumed) ad.fullScreenContentCallback = null
                                }
                            }
                        )
                    }
                },
            )
        }
        if (!eligible() || ids.isEmpty()) events.onFailure()
        else
            MobileAds.initialize(activity.applicationContext) { activity.runOnUiThread { load(0) } }
        return AutoCloseable { cancelled = true }
    }
}
