package com.ads.sdk.core.api

import android.app.Activity
import android.util.Log
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.ads.sdk.core.api.config.InterstitialConfig
import com.ads.sdk.core.api.model.AdState
import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.InterstitialCallback
import com.ads.sdk.core.impl.AdSdkManager
import com.ads.sdk.core.impl.AdmobManager
import com.ads.sdk.views.LoadingAdsDialog
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.LoadAdError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class InterstitialAdControl private constructor(private val adPlacement: String) {

    companion object {
        private const val TAG = "InterstitialAdControl"
        private const val DELAY_SHOW_AD = 500L
        private const val DELAY_DISMISS_LOADING = 1000L

        private val instances = mutableMapOf<String, InterstitialAdControl>()

        @Synchronized
        fun getInstance(adPlacement: String): InterstitialAdControl {
            return instances.getOrPut(adPlacement) {
                InterstitialAdControl(adPlacement)
            }
        }
    }

    private var adState: AdState = AdState.None
    private var interConfig = InterstitialConfig()
    private var interstitialAd: ContentAd? = null
    private var requestGeneration = 0L
    private var configuredAdIds: List<String> = emptyList()

    private var loadingDialog: LoadingAdsDialog? = null
    private var loadingJob: Job? = null
    private var isShowingAd = false
    private var showOwner: LifecycleOwner? = null
    private var showObserver: DefaultLifecycleObserver? = null

    fun setInterConfig(config: InterstitialConfig) {
        val ids = config.adIds.map(String::trim).filter(String::isNotEmpty).distinct()
        val changed = configuredAdIds != ids || interConfig.isShow != config.isShow
        interConfig = config
        configuredAdIds = ids
        if (changed) invalidateRequestCache()
    }

    private fun invalidateRequestCache() {
        requestGeneration++
        interstitialAd = null
        if (!isShowingAd) updateState(AdState.None)
    }

    fun requestInterAds(
        activity: Activity,
        lifecycleOwner: LifecycleOwner,
        adCallback: InterstitialCallback?
    ) {
        if (isShowingAd) return
        if (!canRequestAds()) {
            invalidateRequestCache()
            notifyRequestFail(adCallback, "Request invalid")
            return
        }

        if (!isRequestValid()) {
            Log.d(TAG, "Request ignored: $adPlacement")
            return
        }

        if (activity.isFinishing || activity.isDestroyed ||
            lifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED
        ) return
        val generation = ++requestGeneration
        updateState(AdState.Loading)
        // SDK loading is asynchronous; reserve Loading before returning to the caller.
        requestInterstitial(activity, adCallback, generation)
    }

    fun forceShowInterstitial(
        activity: Activity,
        lifecycleOwner: LifecycleOwner,
        adCallback: InterstitialCallback
    ) {
        // Ignore repeated clicks, without running their navigation callbacks.
        if (isShowingAd || AdmobManager.isShowingFullscreenAd()) return
        if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) ||
            activity.isFinishing || activity.isDestroyed
        ) return
        if (!canRequestAds() || !AdmobManager.canShow(interConfig.intervalBetweenInterstitial)) {
            notifyShowFail(adCallback, "Interstitial disabled or interval not reached")
            return
        }

        val ad = interstitialAd
        if (ad == null || adState !is AdState.Loaded) {
            notifyShowFail(adCallback, "Interstitial not available")
            return
        }

        // Reserve this ad synchronously, before the loading delay yields.
        val generation = requestGeneration
        isShowingAd = true
        interstitialAd = null
        updateState(AdState.Showed)
        AdmobManager.onFullscreenAdShow()
        showOwner = lifecycleOwner
        showObserver = object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                // SDK ownership ends at its terminal callback, but the host dialog ends now.
                dismissLoading()
                cancelLoadingJob()
            }
        }.also { lifecycleOwner.lifecycle.addObserver(it) }
        lifecycleOwner.lifecycleScope.launch(Dispatchers.Main.immediate) {
            var handedToSdk = false
            try {
                showLoading(activity)
                delay(DELAY_SHOW_AD.milliseconds)
                if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) ||
                    activity.isFinishing || activity.isDestroyed
                ) return@launch
                if (generation != requestGeneration || !canRequestAds()) {
                    finishShow()
                    notifyShowFail(adCallback, "Interstitial configuration changed")
                    return@launch
                }
                showInterstitialAd(activity, lifecycleOwner, ad, adCallback)
                handedToSdk = true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                finishShow()
                notifyShowFail(adCallback, error.message ?: "Show failed")
                if (!activity.isFinishing && !activity.isDestroyed) {
                    requestInterAds(activity, lifecycleOwner, null)
                }
            } finally {
                // A cancelled view must not leave the global fullscreen flag locked.
                if (!handedToSdk && isShowingAd) finishShow()
            }
        }
    }

    private fun finishShow() {
        dismissLoading()
        cancelLoadingJob()
        showObserver?.let { showOwner?.lifecycle?.removeObserver(it) }
        showObserver = null
        showOwner = null
        interstitialAd = null
        updateState(AdState.None)
        isShowingAd = false
        AdmobManager.onFullscreenAdDismiss()
    }

    private fun requestInterstitial(
        activity: Activity,
        callback: InterstitialCallback?,
        generation: Long
    ) {
        if (configuredAdIds.isEmpty()) {
            notifyRequestFail(callback, "Ad ids empty")
            return
        }

        requestSequentially(
            activity = activity,
            adIds = configuredAdIds,
            currentIndex = 0,
            generation = generation,
            callback = callback
        )
    }

    private fun requestSequentially(
        activity: Activity,
        adIds: List<String>,
        currentIndex: Int,
        generation: Long,
        callback: InterstitialCallback?
    ) {
        if (generation != requestGeneration) return
        if (!canRequestAds()) {
            invalidateRequestCache()
            return
        }
        if (currentIndex >= adIds.size) {
            updateState(AdState.Fail)
            callback?.onAdFailedToLoad(
                LoadAdError(
                    99,
                    "All ads failed",
                    "INTERSTITIAL",
                    null,
                    null
                )
            )
            return
        }

        val currentAdId = adIds[currentIndex]

        Log.d(TAG, "Request interstitial: index=$currentIndex")

        requestAd(
            activity = activity,
            adId = currentAdId,
            onLoaded = { ad ->
                if (generation != requestGeneration) return@requestAd
                if (!canRequestAds()) {
                    invalidateRequestCache()
                    return@requestAd
                }
                Log.d(TAG, "Interstitial loaded success: index=$currentIndex")
                handleAdLoaded(ad = ad, callback = callback)
            },

            onFailed = { error ->
                Log.e(TAG, "Interstitial failed: ${error.message}")
                requestSequentially(
                    activity = activity,
                    adIds = adIds,
                    currentIndex = currentIndex + 1,
                    generation = generation,
                    callback = callback
                )
            }
        )
    }

    private fun requestAd(
        activity: Activity,
        adId: String,
        onLoaded: (ContentAd) -> Unit,
        onFailed: (LoadAdError) -> Unit
    ) {
        AdSdkManager.INSTANCE.requestInterstitialAds(
            activity,
            adId,
            object : InterstitialCallback {
                override fun onAdLoaded(data: ContentAd) {
                    onLoaded(data)
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    onFailed(loadAdError)
                }

                override fun onInterstitialShow() = Unit
                override fun onAdClose() = Unit
                override fun onAdClicked() = Unit
                override fun onAdImpression() = Unit
                override fun onAdFailedToShow(adError: AdError) = Unit
            }
        )
    }

    private fun handleAdLoaded(ad: ContentAd, callback: InterstitialCallback?) {
        interstitialAd = ad
        updateState(AdState.Loaded(ad))
        callback?.onAdLoaded(ad)
    }

    private fun showInterstitialAd(
        activity: Activity,
        lifecycleOwner: LifecycleOwner,
        ad: ContentAd,
        adCallback: InterstitialCallback
    ) {
        var completed = false
        fun canNotify() = lifecycleOwner.lifecycle.currentState != Lifecycle.State.DESTROYED &&
                !activity.isFinishing && !activity.isDestroyed

        fun complete(): Boolean {
            if (completed) return false
            completed = true
            finishShow()
            return true
        }

        fun preloadNext() {
            if (!activity.isFinishing && !activity.isDestroyed) {
                requestInterAds(activity, lifecycleOwner, null)
            }
        }
        AdSdkManager.INSTANCE.showInterstitialAds(
            activity,
            ad,
            object : InterstitialCallback {
                override fun onInterstitialShow() {
                    if (completed) return
                    dismissLoading()
                    cancelLoadingJob()
                    if (canNotify()) adCallback.onInterstitialShow()
                }

                override fun onAdImpression() {
                    if (!completed && canNotify()) adCallback.onAdImpression()
                }

                override fun onAdClose() {
                    if (!complete()) return
                    AdmobManager.markShowed()
                    if (canNotify()) adCallback.onAdClose()
                    preloadNext()
                }

                override fun onAdFailedToShow(adError: AdError) {
                    if (!complete()) return
                    if (canNotify()) adCallback.onAdFailedToShow(adError)
                    preloadNext()
                }

                override fun onAdClicked() {
                    if (!completed && canNotify()) adCallback.onAdClicked()
                }

                override fun onAdLoaded(data: ContentAd) = Unit
                override fun onAdFailedToLoad(loadAdError: LoadAdError) = Unit
            }
        )
        if (!completed) {
            loadingJob = lifecycleOwner.lifecycleScope.launch(Dispatchers.Main.immediate) {
                delay(DELAY_DISMISS_LOADING.milliseconds)
                dismissLoading()
            }
        }
    }

    private fun isRequestValid(): Boolean {
        val isLoading = adState == AdState.Loading
        val isLoaded = adState is AdState.Loaded
        return (interstitialAd == null && !isLoading && !isLoaded) || adState == AdState.Showed
    }

    private fun canRequestAds(): Boolean {
        return interConfig.isShow && AdmobManager.enableAds
    }

    private fun updateState(state: AdState) {
        adState = state
    }

    private fun notifyRequestFail(adCallback: InterstitialCallback?, message: String) {
        updateState(AdState.Fail)
        adCallback?.onAdFailedToLoad(
            LoadAdError(
                99,
                message,
                "",
                null,
                null
            )
        )
    }

    private fun notifyShowFail(adCallback: InterstitialCallback, message: String) {
        adCallback.onAdFailedToShow(
            AdError(
                1999,
                message,
                "INTERSTITIAL"
            )
        )
    }

    private fun showLoading(activity: Activity) {
        runCatching {
            if (loadingDialog?.isShowing == true) {
                loadingDialog?.dismiss()
            }

            if (loadingDialog == null) {
                loadingDialog = LoadingAdsDialog(activity)
            }
            loadingDialog?.setOwnerActivity(activity)
            loadingDialog?.show()
        }
    }

    private fun dismissLoading() {
        runCatching {
            loadingDialog?.dismiss()
        }
        loadingDialog = null
    }

    private fun cancelLoadingJob() {
        loadingJob?.cancel()
        loadingJob = null
    }
}