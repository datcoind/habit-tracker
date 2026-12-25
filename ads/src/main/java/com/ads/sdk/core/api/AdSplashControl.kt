package com.ads.sdk.core.api

import android.app.Activity
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.ads.sdk.core.api.config.AdSplashConfig
import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.SplashAdCallback
import com.ads.sdk.core.impl.AdSdkManager
import com.ads.sdk.core.impl.AdmobManager
import com.ads.sdk.utils.isNetworkAvailable
import com.ads.sdk.views.LoadingAdsDialog
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.LoadAdError
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class AdSplashControl(
    private val activity: Activity,
    private val lifecycleOwner: LifecycleOwner,
    private val config: AdSplashConfig,
    private val adCallback: SplashAdCallback
) : DefaultLifecycleObserver {

    companion object {
        private const val TAG = "AdSplashControl"
    }

    private val dialogLoading: LoadingAdsDialog by lazy {
        LoadingAdsDialog(activity).apply {
            setOwnerActivity(activity)
        }
    }

    @Volatile
    private var contentAd: ContentAd? = null

    @Volatile
    private var isTimeout = false

    @Volatile
    private var isCompleted = false

    @Volatile
    private var isAdShowing = false

    private var ownsFullscreenReservation = false
    private var hasRequested = false
    private var timeoutJob: Job? = null

    init {
        lifecycleOwner.lifecycle.addObserver(this)
    }

    // ---------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------

    override fun onResume(owner: LifecycleOwner) {
        super.onResume(owner)
        tryShowAd()
    }

    override fun onDestroy(owner: LifecycleOwner) {
        super.onDestroy(owner)
        isCompleted = true

        timeoutJob?.cancel()
        timeoutJob = null

        dismissLoading()
        contentAd = null

        lifecycleOwner.lifecycle.removeObserver(this)
    }

    // ---------------------------------------------------------
    // Public API
    // ---------------------------------------------------------

    /**
     * Chỉ gọi một lần sau khi Remote Config và UMP đã xử lý xong.
     */
    @Synchronized
    fun requestAds() {
        if (isCompleted || hasRequested) {
            Log.d(TAG, "requestAds ignored: completed=$isCompleted, requested=$hasRequested")
            return
        }

        hasRequested = true

        if (!canRequestAds()) {
            Log.d(
                TAG,
                "Cannot request ads: show=${config.isShow}, network=${activity.isNetworkAvailable()}, enabled=${AdmobManager.enableAds}"
            )
            finishSplash()
            return
        }

        startTimeout()

        if (config.isShowInter) {
            requestInterAds()
        } else {
            requestOpenAds()
        }
    }

    /**
     * Có thể được gọi từ callback load quảng cáo.
     */
    fun showAd(ad: ContentAd?) {
        if (isCompleted || isTimeout) {
            Log.d(TAG, "Ignore loaded ad: timeout=$isTimeout, completed=$isCompleted")
            return
        }

        if (ad == null) {
            Log.e(TAG, "showAd received null")
            finishSplash()
            return
        }

        contentAd = ad
        tryShowAd()
    }

    // ---------------------------------------------------------
    // Timeout
    // ---------------------------------------------------------

    private fun startTimeout() {
        timeoutJob?.cancel()

        timeoutJob = lifecycleOwner.lifecycleScope.launch {
            delay(config.timeout.milliseconds)

            if (isCompleted || isAdShowing) return@launch

            isTimeout = true
            Log.e(TAG, "Splash timeout after ${config.timeout} ms")

            // Không hiển thị quảng cáo load xong sau timeout.
            contentAd = null
            finishSplash()
        }
    }

    private fun cancelTimeout() {
        timeoutJob?.cancel()
        timeoutJob = null
    }

    // ---------------------------------------------------------
    // Interstitial request
    // ---------------------------------------------------------

    private fun requestInterAds() {
        val ids = config.adIds
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        Log.d(TAG, "Interstitial IDs: $ids, size=${ids.size}")

        if (ids.isEmpty()) {
            Log.e(TAG, "No valid Interstitial IDs")
            finishSplash()
            return
        }

        // Một ID cũng được request ngay tại index 0.
        requestInterByPriority(ids, index = 0)
    }

    private fun requestInterByPriority(
        adIds: List<String>,
        index: Int
    ) {
        if (isTimeout || isCompleted) return

        if (index >= adIds.size) {
            Log.e(TAG, "All Interstitial IDs failed")
            finishSplash()
            return
        }

        val adId = adIds[index]

        Log.d(TAG, "Request Interstitial: index=$index, id=$adId")

        AdSdkManager.INSTANCE.requestInterSplash(
            activity,
            adId,
            object : SplashAdCallback {

                override fun onAdLoaded(data: ContentAd) {
                    Log.d(TAG, "Interstitial loaded: id=$adId")

                    if (isTimeout || isCompleted) {
                        Log.d(TAG, "Interstitial loaded too late: id=$adId")
                        return
                    }

                    showAd(data)
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    Log.e(
                        TAG,
                        "Interstitial load failed: id=$adId, " +
                                "code=${loadAdError.code}, message=${loadAdError.message}"
                    )

                    if (isTimeout || isCompleted) return

                    // Thử ID tiếp theo; nếu chỉ có một ID,
                    // index sẽ vượt size và Splash kết thúc.
                    requestInterByPriority(
                        adIds = adIds,
                        index = index + 1
                    )
                }

                // Các callback này được xử lý trong showInterstitial().
                override fun onAdShowed() = Unit
                override fun onAdClose() = Unit
                override fun onAdClicked() = Unit
                override fun onAdImpression() = Unit

                override fun onAdFailedToShow(adError: AdError) {
                    Log.e(TAG, "Interstitial request callback show failure: $adError")

                    if (isCompleted) return

                    adCallback.onAdFailedToShow(adError)
                    finishSplash()
                }
            }
        )
    }

    // ---------------------------------------------------------
    // App Open request
    // ---------------------------------------------------------

    private fun requestOpenAds() {
        val ids = config.adOpenIds
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        Log.d(TAG, "App Open IDs: $ids, size=${ids.size}")

        if (ids.isEmpty()) {
            Log.e(TAG, "No valid App Open IDs")
            finishSplash()
            return
        }

        requestOpenByPriority(ids, index = 0)
    }

    private fun requestOpenByPriority(
        adIds: List<String>,
        index: Int
    ) {
        if (isTimeout || isCompleted) return

        if (index >= adIds.size) {
            Log.e(TAG, "All App Open IDs failed")
            finishSplash()
            return
        }

        val adId = adIds[index]

        Log.d(TAG, "Request App Open: index=$index, id=$adId")

        AdSdkManager.INSTANCE.requestAppOpenAd(
            activity,
            adId,
            object : SplashAdCallback {

                override fun onAdLoaded(data: ContentAd) {
                    Log.d(TAG, "App Open loaded: id=$adId")

                    if (isTimeout || isCompleted) return

                    showAd(data)
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    Log.e(
                        TAG,
                        "App Open load failed: id=$adId, " +
                                "code=${loadAdError.code}, message=${loadAdError.message}"
                    )

                    if (isTimeout || isCompleted) return

                    requestOpenByPriority(
                        adIds = adIds,
                        index = index + 1
                    )
                }

                override fun onAdShowed() = Unit
                override fun onAdClose() = Unit
                override fun onAdClicked() = Unit
                override fun onAdImpression() = Unit

                override fun onAdFailedToShow(adError: AdError) {
                    Log.e(TAG, "App Open request callback show failure: $adError")

                    if (isCompleted) return

                    adCallback.onAdFailedToShow(adError)
                    finishSplash()
                }
            }
        )
    }

    // ---------------------------------------------------------
    // Show loaded ad
    // ---------------------------------------------------------

    @Synchronized
    private fun tryShowAd() {
        if (isCompleted || isTimeout || isAdShowing) return

        val ad = contentAd ?: return

        if (activity.isFinishing || activity.isDestroyed) {
            Log.d(TAG, "Activity is finishing/destroyed")
            finishSplash()
            return
        }

        val isResumed = lifecycleOwner.lifecycle.currentState
            .isAtLeast(Lifecycle.State.RESUMED)

        if (!isResumed) {
            Log.d(TAG, "Activity is not RESUMED; keep loaded ad and wait")
            return
        }

        if (AdmobManager.isShowingFullscreenAd()) return
        // The load deadline ends at SDK handoff, not at its asynchronous show callback.
        cancelTimeout()
        ownsFullscreenReservation = true
        AdmobManager.onFullscreenAdShow()
        // Đặt cờ trước khi gọi SDK để tránh show hai lần.
        isAdShowing = true
        showLoading()

        try {
            when (ad) {
                is ContentAd.ApInterstitialAd -> showInterstitial(ad)
                is ContentAd.ApAppOpenAd -> showAppOpen(ad)

                else -> {
                    Log.e(TAG, "Unsupported ad type: ${ad::class.java.simpleName}")
                    finishSplash()
                }
            }
        } catch (error: Exception) {
            releaseFullscreenReservation()
            if (!isCompleted) {
                adCallback.onAdFailedToShow(AdError(1999, error.message ?: "Show failed", "SPLASH"))
                finishSplash()
            }
        }
    }

    private fun releaseFullscreenReservation() {
        if (!ownsFullscreenReservation) return
        ownsFullscreenReservation = false
        AdmobManager.onFullscreenAdDismiss()
    }

    private fun showInterstitial(ad: ContentAd.ApInterstitialAd) {
        Log.d(TAG, "Showing Interstitial")

        AdSdkManager.INSTANCE.showInterSplash(
            activity,
            ad,
            object : SplashAdCallback {

                override fun onAdLoaded(data: ContentAd) {
                    if (!isCompleted) adCallback.onAdLoaded(data)
                }

                override fun onAdShowed() {
                    if (isCompleted) return

                    Log.d(TAG, "Interstitial showed")
                    cancelTimeout()

                    adCallback.onAdShowed()
                }

                override fun onAdClose() {
                    releaseFullscreenReservation()
                    if (isCompleted) return

                    Log.d(TAG, "Interstitial closed")
                    finishSplash()
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    if (!isCompleted) {
                        adCallback.onAdFailedToLoad(loadAdError)
                    }
                }

                override fun onAdClicked() {
                    if (!isCompleted) adCallback.onAdClicked()
                }

                override fun onAdImpression() {
                    if (!isCompleted) adCallback.onAdImpression()
                }

                override fun onAdFailedToShow(adError: AdError) {
                    releaseFullscreenReservation()
                    if (isCompleted) return

                    Log.e(TAG, "Interstitial failed to show: $adError")
                    adCallback.onAdFailedToShow(adError)
                    finishSplash()
                }
            }
        )
    }

    private fun showAppOpen(ad: ContentAd.ApAppOpenAd) {
        Log.d(TAG, "Showing App Open")

        AdSdkManager.INSTANCE.showAppOpenAd(
            activity,
            ad,
            object : SplashAdCallback {

                override fun onAdLoaded(data: ContentAd) {
                    if (!isCompleted) adCallback.onAdLoaded(data)
                }

                override fun onAdShowed() {
                    if (isCompleted) return

                    Log.d(TAG, "App Open showed")
                    cancelTimeout()

                    adCallback.onAdShowed()
                }

                override fun onAdClose() {
                    releaseFullscreenReservation()
                    if (isCompleted) return

                    Log.d(TAG, "App Open closed")
                    AdmobManager.markSkipNextResumeRefresh()
                    finishSplash()
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    if (!isCompleted) {
                        adCallback.onAdFailedToLoad(loadAdError)
                    }
                }

                override fun onAdClicked() {
                    if (!isCompleted) adCallback.onAdClicked()
                }

                override fun onAdImpression() {
                    if (!isCompleted) adCallback.onAdImpression()
                }

                override fun onAdFailedToShow(adError: AdError) {
                    releaseFullscreenReservation()
                    if (isCompleted) return

                    Log.e(TAG, "App Open failed to show: $adError")
                    adCallback.onAdFailedToShow(adError)
                    finishSplash()
                }
            }
        )
    }

    // ---------------------------------------------------------
    // Finish
    // ---------------------------------------------------------

    @Synchronized
    private fun finishSplash() {
        if (isCompleted) return

        isCompleted = true
        releaseFullscreenReservation()

        cancelTimeout()
        contentAd = null

        dismissLoading()
        lifecycleOwner.lifecycle.removeObserver(this)

        Log.d(TAG, "Splash finished; timeout=$isTimeout")

        // Callback điều hướng chỉ được gọi một lần.
        adCallback.onAdClose()
    }

    // ---------------------------------------------------------
    // Loading dialog / request eligibility
    // ---------------------------------------------------------

    private fun showLoading() {
        try {
            if (activity.isFinishing || activity.isDestroyed) return

            if (!dialogLoading.isShowing) {
                dialogLoading.show()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Cannot show loading dialog", e)
        }
    }

    private fun dismissLoading() {
        try {
            if (dialogLoading.isShowing) {
                dialogLoading.dismiss()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Cannot dismiss loading dialog", e)
        }
    }

    private fun canRequestAds(): Boolean {
        return !activity.isFinishing &&
                !activity.isDestroyed &&
                config.isShow &&
                activity.isNetworkAvailable() &&
                AdmobManager.enableAds
    }
}