package com.ads.sdk.core.impl

import android.app.Activity
import android.os.Bundle
import android.util.Log
import android.view.View
import com.ads.sdk.core.BannerInlineStyle
import com.ads.sdk.core.api.model.BannerType
import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.BannerCallBack
import com.ads.sdk.tracking.TrackingUtils
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError


class AdmobBannerFactoryImpl : AdmobBannerFactory {
    companion object {
        private const val TAG = "AdmobBannerFactory"
    }

    override fun requestBannerAd(
        activity: Activity,
        adId: String,
        bannerType: BannerType,
        bannerInlineStyle: Int,
        adCallback: BannerCallBack
    ) {
        var pendingView: AdView? = null
        try {
            Log.d(TAG, "requestBannerAd: $adId")
            val adView = AdView(activity)
            pendingView = adView
            adView.setOnPaidEventListener { adValue ->
                TrackingUtils.logEventImpressionBanner(activity, adValue, adId, adView)
            }
            adView.adUnitId = adId
            adView.setLayerType(View.LAYER_TYPE_SOFTWARE, null)

            adView.setAdSize(
                getBannerAdSize(
                    activity = activity,
                    bannerType = bannerType,
                    bannerInlineStyle = bannerInlineStyle
                )
            )

            adView.adListener = object : AdListener() {
                override fun onAdLoaded() {
                    adCallback.onAdLoaded(ContentAd.ApBannerAd(adView))
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    adView.adListener = object : AdListener() {}
                    adView.destroy()
                    adCallback.onAdFailedToLoad(loadAdError)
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
            adView.loadAd(buildAdRequest(bannerType = bannerType))
        } catch (ex: Exception) {
            pendingView?.adListener = object : AdListener() {}
            pendingView?.destroy()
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

    private fun buildAdRequest(bannerType: BannerType): AdRequest {
        val builder = AdRequest.Builder()
        if (bannerType is BannerType.Collapsible) {
            val extras = Bundle().apply {
                putString("collapsible", bannerType.gravity)
            }
            builder.addNetworkExtrasBundle(AdMobAdapter::class.java, extras)
            Log.d(TAG, "Using collapsible banner: ${bannerType.gravity}")
        }
        return builder.build()
    }

    private fun getBannerAdSize(
        activity: Activity,
        bannerType: BannerType,
        bannerInlineStyle: Int
    ): AdSize {
        return when (bannerType) {
            BannerType.Normal -> {
                AdSize.BANNER
            }

            BannerType.Adaptive -> {
                val adWidth = getAdWidth(activity)
                AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, adWidth)
            }

            BannerType.InlineAdaptive -> {
                when (bannerInlineStyle) {
                    BannerInlineStyle.LARGE_STYLE -> {
                        AdSize.LARGE_BANNER
                    }

                    BannerInlineStyle.MEDIUM_RECTANGLE_STYLE -> {
                        AdSize.MEDIUM_RECTANGLE
                    }

                    else -> {
                        val adWidth = getAdWidth(activity)
                        AdSize.getCurrentOrientationInlineAdaptiveBannerAdSize(activity, adWidth)
                    }
                }

            }

            is BannerType.Collapsible -> {
                val adWidth = getAdWidth(activity)
                AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, adWidth)
            }
        }
    }

    private fun getAdWidth(activity: Activity): Int {
        val displayMetrics = activity.resources.displayMetrics
        val density = displayMetrics.density
        return (displayMetrics.widthPixels / density).toInt()
    }
}