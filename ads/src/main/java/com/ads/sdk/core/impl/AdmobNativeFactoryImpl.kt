package com.ads.sdk.core.impl

import android.content.Context
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import com.ads.sdk.R
import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.NativeCallback
import com.ads.sdk.core.getAdRequest
import com.ads.sdk.tracking.TrackingUtils
import com.facebook.shimmer.ShimmerFrameLayout
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.VideoController
import com.google.android.gms.ads.VideoOptions
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView


class AdmobNativeFactoryImpl : AdmobNativeFactory {

    override fun requestNativeAd(
        context: Context,
        adId: String,
        adCallback: NativeCallback
    ) {
        Log.d("TAG", "requestNativeAd: $adId")
        val videoOptions = VideoOptions.Builder()
            .setStartMuted(true)
            .build()

        val nativeAdOptions = NativeAdOptions.Builder()
            .setVideoOptions(videoOptions)
            .build()

        val adLoader = AdLoader.Builder(context, adId)
            .forNativeAd { nativeAd ->
                Log.d("TAG", "requestNativeAd: onAdLoaded")
                nativeAd.setOnPaidEventListener { adValue ->
                    TrackingUtils.logEventImpressionNative(context, adValue, adId, nativeAd)
                }
                adCallback.onAdLoaded(ContentAd.ApNativeAd(nativeAd))
            }
            .withNativeAdOptions(nativeAdOptions)
            .withAdListener(
                object : AdListener() {

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        super.onAdFailedToLoad(error)
                        adCallback.onAdFailedToLoad(error)
                    }

                    override fun onAdImpression() {
                        super.onAdImpression()
                        adCallback.onAdImpression()
                    }

                    override fun onAdClicked() {
                        super.onAdClicked()
                        AdmobManager.onAdClicked()
                        adCallback.onAdClicked()
                    }
                }
            )
            .build()

        adLoader.loadAd(getAdRequest())
    }

    override fun populateNativeAdView(
        context: Context,
        nativeAd: NativeAd,
        layoutId: Int,
        adPlaceHolder: FrameLayout,
        containerShimmerLoading: ShimmerFrameLayout?,
        isCollapse: Boolean,
        adCallback: NativeCallback?
    ) {
        val result = runCatching {
            val adView = LayoutInflater.from(context)
                .inflate(layoutId, adPlaceHolder, false) as NativeAdView

            setupAdView(adView)
            bindAdData(adView, nativeAd)
            if (isCollapse) {
                setupCollapse(adPlaceHolder, adView)
            }
            setupVideoLifecycle(nativeAd)
            adView.setNativeAd(nativeAd)

            adPlaceHolder.apply {
                visibility = View.VISIBLE
                removeAllViews()
                addView(adView)
            }

            containerShimmerLoading?.apply { stopShimmer(); visibility = View.GONE }
        }.onFailure { throwable ->
            Log.e("AdmobNativeFactory", "Native render failed: layout=$layoutId", throwable)
            containerShimmerLoading?.apply { stopShimmer(); visibility = View.GONE }
            adPlaceHolder.visibility = View.GONE
            adCallback?.onAdFailedToShow(
                AdError(
                    99,
                    throwable.message ?: "Populate native ad failed",
                    "ADMOB_NATIVE"
                )
            )
        }
        if (result.isSuccess) adCallback?.populateNativeAd()
    }

    private fun setupAdView(adView: NativeAdView) {
        adView.mediaView = adView.findViewById(R.id.ad_media)

        adView.headlineView = adView.findViewById(R.id.ad_headline)
        adView.bodyView = adView.findViewById(R.id.ad_body)
        adView.callToActionView = adView.findViewById(R.id.ad_call_to_action)

        adView.iconView = adView.findViewById(R.id.ad_app_icon)

        adView.priceView = adView.findViewById(R.id.ad_price)
        adView.starRatingView = adView.findViewById(R.id.ad_stars)
        adView.advertiserView = adView.findViewById(R.id.ad_advertiser)
    }

    private fun bindAdData(adView: NativeAdView, nativeAd: NativeAd) {
        adView.mediaView?.mediaContent = nativeAd.mediaContent
        setText(adView.headlineView, nativeAd.headline, View.VISIBLE)
        setText(adView.bodyView, nativeAd.body)
        setText(adView.callToActionView, nativeAd.callToAction)
        setText(adView.priceView, nativeAd.price)
        setText(adView.advertiserView, nativeAd.advertiser)
        setIcon(adView.iconView, nativeAd.icon)
        setRating(adView.starRatingView, nativeAd.starRating)
    }

    private fun setupCollapse(adPlaceHolder: FrameLayout, adView: NativeAdView) {
        try {
            val ivCloseCollapse = adView.findViewById<ImageView>(R.id.iv_close_collapse)
            ivCloseCollapse.setOnClickListener {
                adPlaceHolder.visibility = View.GONE
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun setupVideoLifecycle(nativeAd: NativeAd) {
        val mediaContent = nativeAd.mediaContent ?: return
        if (!mediaContent.hasVideoContent()) return
        mediaContent.videoController.videoLifecycleCallbacks =
            object : VideoController.VideoLifecycleCallbacks() {
                override fun onVideoEnd() {
                    super.onVideoEnd()
                }
            }
    }

    private fun setText(
        view: View?,
        text: String?,
        visibleState: Int = View.VISIBLE,
        emptyState: Int = View.INVISIBLE
    ) {
        if (view !is TextView) return
        if (text.isNullOrEmpty()) {
            view.visibility = emptyState
            return
        }
        view.visibility = visibleState
        view.text = text
    }

    private fun setIcon(view: View?, icon: NativeAd.Image?) {
        if (view !is ImageView) return
        if (icon == null) {
            view.visibility = View.INVISIBLE
            return
        }
        view.visibility = View.VISIBLE
        view.setImageDrawable(icon.drawable)
    }

    private fun setRating(view: View?, rating: Double?) {
        if (view !is RatingBar) return
        if (rating == null) {
            view.visibility = View.INVISIBLE
            return
        }
        view.visibility = View.VISIBLE
        view.rating = rating.toFloat()
    }
}