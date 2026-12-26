package com.example.base.ads.habit

import android.app.Activity
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.lifecycle.LifecycleOwner
import com.ads.sdk.tracking.TrackingUtils
import com.example.base.R
import com.example.base.ads.AdUnit
import com.example.base.ads.AdsConfigManager
import com.example.base.ads.startup.SplashAds
import com.example.base.firebase.RemoteConfigCache
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAdView
import com.google.android.ump.UserMessagingPlatform

/** Legacy-only implementation; the original ads module and network router are unchanged. */
class HabitAdsProvider(
    private val context: Context,
    private val premium: com.example.base.domain.premium.PremiumRepository,
) : HabitAdGateway {
    private val eligible
        get() =
            !premium.active.value &&
                RemoteConfigCache.enableAds &&
                UserMessagingPlatform.getConsentInformation(context).canRequestAds()

    override val nativeEnabled
        get() = eligible && AdsConfigManager.getNative(AdUnit.NATIVE_INTRO).isShow

    override val interstitialEnabled
        get() = eligible && AdsConfigManager.getInterstitial(AdUnit.INTER_IN_APP).isShow

    override fun loadIntroNative(
        activity: Activity,
        owner: LifecycleOwner,
        result: (HabitAdGateway.Native?) -> Unit,
    ): AutoCloseable {
        if (!nativeEnabled) {
            result(null)
            return AutoCloseable {}
        }
        var cancelled = false
        val ids = AdsConfigManager.getNative(AdUnit.NATIVE_INTRO).adIds.filter(String::isNotBlank)
        fun load(index: Int) {
            if (cancelled || activity.isDestroyed) return
            if (index >= ids.size) {
                result(null)
                return
            }
            AdLoader.Builder(activity, ids[index])
                .forNativeAd { ad ->
                    if (cancelled || activity.isDestroyed || !nativeEnabled) {
                        ad.destroy()
                        return@forNativeAd
                    }
                    ad.setOnPaidEventListener {
                        TrackingUtils.logEventImpressionNative(context, it, ids[index], ad)
                    }
                    result(
                        object : HabitAdGateway.Native {
                            private var rendered: NativeAdView? = null

                            override fun render(
                                activity: Activity,
                                container: FrameLayout,
                            ): Boolean {
                                if (!nativeEnabled) return false
                                rendered?.let { root ->
                                    (root.parent as? ViewGroup)?.removeView(root)
                                    container.removeAllViews()
                                    container.addView(root)
                                    return true
                                }
                                val root =
                                    LayoutInflater.from(activity)
                                        .inflate(R.layout.layout_native_medium, container, false)
                                        as NativeAdView
                                val headline = root.findViewById<TextView>(R.id.ad_headline)
                                val body = root.findViewById<TextView>(R.id.ad_body)
                                val cta = root.findViewById<TextView>(R.id.ad_call_to_action)
                                headline.text = ad.headline
                                body.text = ad.body
                                body.visibility =
                                    if (ad.body.isNullOrBlank()) View.GONE else View.VISIBLE
                                cta.text = ad.callToAction
                                cta.visibility =
                                    if (ad.callToAction.isNullOrBlank()) View.GONE else View.VISIBLE
                                root.findViewById<TextView>(R.id.ad_advertiser).apply {
                                    text = ad.advertiser
                                    visibility =
                                        if (ad.advertiser.isNullOrBlank()) View.GONE
                                        else View.VISIBLE
                                }
                                root.headlineView = headline
                                root.bodyView = body
                                root.callToActionView = cta
                                root.advertiserView = root.findViewById(R.id.ad_advertiser)
                                root.mediaView = root.findViewById(R.id.ad_media)
                                root.mediaView?.mediaContent = ad.mediaContent
                                root.setNativeAd(ad)
                                rendered = root
                                container.removeAllViews()
                                container.addView(root)
                                return true
                            }

                            override fun close() {
                                (rendered?.parent as? ViewGroup)?.removeView(rendered)
                                rendered?.destroy()
                                rendered = null
                                ad.destroy()
                            }
                        }
                    )
                }
                .withAdListener(
                    object : AdListener() {
                        override fun onAdFailedToLoad(error: LoadAdError) = load(index + 1)
                    }
                )
                .build()
                .loadAd(AdRequest.Builder().build())
        }
        MobileAds.initialize(context) { activity.runOnUiThread { load(0) } }
        return AutoCloseable { cancelled = true }
    }

    override fun loadInterstitial(
        activity: Activity,
        owner: LifecycleOwner,
        events: SplashAds.Events,
    ): AutoCloseable {
        if (!interstitialEnabled) {
            events.onFailure()
            return AutoCloseable {}
        }
        var cancelled = false
        val ids =
            AdsConfigManager.getInterstitial(AdUnit.INTER_IN_APP).adIds.filter(String::isNotBlank)
        fun load(index: Int) {
            if (cancelled || activity.isDestroyed) return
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
                        if (cancelled || activity.isDestroyed) return
                        ad.fullScreenContentCallback =
                            object : FullScreenContentCallback() {
                                override fun onAdShowedFullScreenContent() = events.onOpened()

                                override fun onAdDismissedFullScreenContent() = events.onClosed()

                                override fun onAdFailedToShowFullScreenContent(error: AdError) =
                                    events.onFailure()
                            }
                        ad.setOnPaidEventListener {
                            TrackingUtils.logEventImpressionInter(context, it, ids[index], ad)
                        }
                        events.onLoaded(
                            object : SplashAds.Interstitial {
                                private var consumed = false

                                override fun show(activity: Activity): Boolean {
                                    if (
                                        consumed ||
                                            cancelled ||
                                            activity.isDestroyed ||
                                            !interstitialEnabled
                                    )
                                        return false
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
        MobileAds.initialize(context) { activity.runOnUiThread { load(0) } }
        return AutoCloseable { cancelled = true }
    }
}
