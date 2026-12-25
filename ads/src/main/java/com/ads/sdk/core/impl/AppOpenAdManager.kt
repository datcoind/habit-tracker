package com.ads.sdk.core.impl

import android.app.Activity
import android.content.Context
import android.util.Log
import com.ads.sdk.core.api.config.AOAConfig
import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.AOACallBack
import com.ads.sdk.tracking.TrackingUtils
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.appopen.AppOpenAd

class AppOpenAdManager(
    private val admobAppOpenFactory: AdmobAppOpenFactory = AdmobAppOpenFactory.getInstance(),
    private val config: AOAConfig
) {

    companion object {
        private const val TAG = "AppOpenAdManager"
        private const val EXPIRE_TIME_HOURS = 4L
    }

    private var appOpenAd: AppOpenAd? = null
    private var aoaCallBack: AOACallBack? = null

    private var loadTime: Long = 0L
    private var requestGeneration = 0L

    var isLoadingAd: Boolean = false
        private set

    var isShowingAd: Boolean = false
        private set

    fun registerListener(callback: AOACallBack) {
        this.aoaCallBack = callback
    }

    fun loadAd(context: Context) {
        if (!canRequestAd()) return
        isLoadingAd = true
        val generation = ++requestGeneration
        val ids = config.adIds.map(String::trim).filter(String::isNotEmpty).distinct()
        loadByPriority(context.applicationContext, ids, 0, generation, null)
    }

    private fun loadByPriority(
        context: Context,
        ids: List<String>,
        index: Int,
        generation: Long,
        lastError: LoadAdError?
    ) {
        if (generation != requestGeneration) return
        if (!config.isShow || !AdmobManager.enableAds) {
            isLoadingAd = false
            return
        }
        if (index >= ids.size) {
            isLoadingAd = false
            aoaCallBack?.onAdFailedToLoad(
                lastError ?: LoadAdError(99, "No valid app open ad IDs", "APP_OPEN", null, null)
            )
            return
        }
        val adId = ids[index]
        admobAppOpenFactory.requestAppOpenAd(context, adId, object : AOACallBack {
            override fun onAdLoaded(data: ContentAd) {
                if (generation != requestGeneration) return
                if (!config.isShow || !AdmobManager.enableAds) {
                    isLoadingAd = false
                    return
                }
                val ad = (data as? ContentAd.ApAppOpenAd)?.appOpenAd
                if (ad == null) {
                    onAdFailedToLoad(LoadAdError(99, "Invalid app open ad", "APP_OPEN", null, null))
                    return
                }
                ad.setOnPaidEventListener { value ->
                    TrackingUtils.logEventImpressionAppResume(context, value, adId, ad)
                }
                appOpenAd = ad
                loadTime = System.currentTimeMillis()
                isLoadingAd = false
                aoaCallBack?.onAdLoaded(data)
            }

            override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                if (generation != requestGeneration) return
                Log.d(TAG, "App open ID index=$index failed: ${loadAdError.message}")
                loadByPriority(context, ids, index + 1, generation, loadAdError)
            }

            override fun onAdClicked() = Unit
            override fun onAdImpression() = Unit
            override fun onAdFailedToShow(adError: AdError) = Unit
            override fun onAppOpenAdShow() = Unit
            override fun onAppOpenAdClose() = Unit
        })
    }

    /** True only when a valid ad was passed to the SDK; callers must dismiss loading otherwise. */
    fun showAdIfAvailable(activity: Activity, adCallback: AOACallBack): Boolean {
        if (isShowingAd) {
            Log.d(TAG, "App open ad is already showing")
            return false
        }
        if (activity.isFinishing || activity.isDestroyed || !config.isShow || !AdmobManager.enableAds ||
            AdmobManager.isShowingFullscreenAd()
        ) return false
        val ad = appOpenAd
        if (ad == null || !isAdAvailable()) {
            Log.d(TAG, "App open ad is not available")
            loadAd(activity)
            return false
        }

        val generation = requestGeneration
        setupFullscreenCallback(activity, ad, adCallback, generation)
        isShowingAd = true
        AdmobManager.onFullscreenAdShow()

        return runCatching {
            ad.show(activity)
            true
        }.getOrElse { throwable ->
            isShowingAd = false
            appOpenAd = null
            AdmobManager.onFullscreenAdDismiss()
            if (generation == requestGeneration) adCallback.onAdFailedToShow(
                AdError(
                    99,
                    throwable.message ?: "Show app open ad failed",
                    "APP_OPEN"
                )
            )

            if (generation == requestGeneration) loadAd(activity)
            false
        }
    }

    fun isAdAvailable(): Boolean {
        return appOpenAd != null && wasLoadTimeValid()
    }

    fun clearData() {
        requestGeneration++
        appOpenAd = null
        isLoadingAd = false
        // A displayed SDK ad keeps its reservation until its terminal callback.
        loadTime = 0L
    }

    private fun canRequestAd(): Boolean {
        return !isLoadingAd && !isShowingAd && !isAdAvailable() && config.isShow && config.adIds.isNotEmpty() && AdmobManager.enableAds
    }

    private fun wasLoadTimeValid(): Boolean {
        val currentTime = System.currentTimeMillis()
        val diff = currentTime - loadTime
        return diff < EXPIRE_TIME_HOURS * 60 * 60 * 1000
    }

    private fun setupFullscreenCallback(
        activity: Activity,
        ad: AppOpenAd,
        adCallback: AOACallBack,
        generation: Long
    ) {
        var completed = false
        ad.fullScreenContentCallback =
            object : FullScreenContentCallback() {
                override fun onAdShowedFullScreenContent() {
                    super.onAdShowedFullScreenContent()
                    if (completed || generation != requestGeneration) return
                    AdmobManager.onFullscreenAdShow()
                    adCallback.onAppOpenAdShow()
                    Log.d(TAG, "App open ad showed")
                }

                override fun onAdDismissedFullScreenContent() {
                    super.onAdDismissedFullScreenContent()
                    if (completed) return
                    completed = true
                    AdmobManager.onFullscreenAdDismiss()
                    isShowingAd = false
                    appOpenAd = null
                    if (generation == requestGeneration) {
                        adCallback.onAppOpenAdClose()
                        // Client callbacks may clear the manager or start a replacement request.
                        if (generation == requestGeneration) loadAd(activity)
                    }
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    super.onAdFailedToShowFullScreenContent(adError)
                    if (completed) return
                    completed = true
                    isShowingAd = false
                    appOpenAd = null
                    AdmobManager.onFullscreenAdDismiss()
                    if (generation == requestGeneration) {
                        adCallback.onAdFailedToShow(adError)
                        if (generation == requestGeneration) loadAd(activity)
                    }
                }

                override fun onAdClicked() {
                    super.onAdClicked()
                    if (!completed && generation == requestGeneration) {
                        AdmobManager.onAdClicked()
                        adCallback.onAdClicked()
                    }
                }

                override fun onAdImpression() {
                    super.onAdImpression()
                    if (!completed && generation == requestGeneration) adCallback.onAdImpression()
                }
            }
    }
}