package com.ads.sdk.core.api

import android.app.Activity
import android.content.Context
import android.util.Log
import android.view.View
import android.widget.FrameLayout
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.ads.sdk.core.api.config.NativeConfig
import com.ads.sdk.core.api.model.AdState
import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.NativeCallback
import com.ads.sdk.core.impl.AdSdkManager
import com.ads.sdk.core.impl.AdmobManager
import com.ads.sdk.core.impl.NativeResumeRefreshState
import com.facebook.shimmer.ShimmerFrameLayout
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.LoadAdError
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import kotlin.time.Duration.Companion.milliseconds


class NativeAdControl private constructor(
    private val adPlacement: String
) : DefaultLifecycleObserver {

    companion object {
        private const val TAG = "NativeAdControl"
        private val instances = mutableMapOf<String, NativeAdControl>()

        @Synchronized
        fun getInstance(adPlacement: String): NativeAdControl {
            return instances.getOrPut(adPlacement) {
                NativeAdControl(adPlacement)
            }
        }
    }

    private var nativeConfig = NativeConfig(layoutId = 0)
    private var configuredAdIds: List<String> = emptyList()

    private var nativeAd: ContentAd.ApNativeAd? = null

    private var adState: AdState = AdState.None

    private var refreshJob: Job? = null

    private var lifecycleOwner: LifecycleOwner? = null

    private var activityRef: WeakReference<Activity>? = null
    private var containerRef: WeakReference<FrameLayout>? = null
    private var shimmerRef: WeakReference<ShimmerFrameLayout>? = null

    private var callback: NativeCallback? = null

    private var isPurchased = false
    private var requestGeneration = 0L
    private var renderedContainerRef: WeakReference<FrameLayout>? = null
    private val resumeRefreshState = NativeResumeRefreshState()

    // =========================================================
    // CONFIG
    // =========================================================

    fun setNativeConfig(config: NativeConfig) {
        val ids = config.adIds.map(String::trim).filter(String::isNotEmpty).distinct()
        val invalidate = configuredAdIds != ids || nativeConfig.isShow != config.isShow
        val layoutChanged = nativeConfig.layoutId != config.layoutId || nativeConfig.isCollapse != config.isCollapse
        nativeConfig = config
        configuredAdIds = ids
        if (invalidate) invalidateRequestCache()
        else if (layoutChanged) renderedContainerRef = null
        if (!config.autoRefreshInterval || config.timeRefreshInterval <= 0L) stopRefreshTimer()
    }

    fun cancelRequestAndShowAllAds(purchased: Boolean) {
        isPurchased = purchased
        if (purchased) {
            clear()
        }
    }

    // =========================================================
    // PRELOAD
    // =========================================================

    fun preload(context: Context) {

        if (!canRequestAds()) {
            invalidateRequestCache()
            return
        }

        if (nativeAd != null) return

        if (adState is AdState.Loading) return

        requestWaterfall(context = context, callback = callback)
    }

    // =========================================================
    // SHOW ONLY
    // =========================================================

    fun show(
        activity: Activity,
        lifecycleOwner: LifecycleOwner,
        container: FrameLayout,
        shimmer: ShimmerFrameLayout? = null,
        callback: NativeCallback? = null
    ) {
        if (!canRequestAds()) {
            invalidateRequestCache()
            shimmer?.apply { stopShimmer(); visibility = View.GONE }
            container.visibility = View.GONE
            return
        }

        bind(activity, lifecycleOwner, container, shimmer, callback)

        // Không request quảng cáo tại đây.
        val ad = nativeAd ?: return

        populateNative(ad)
    }

    // =========================================================
    // LOAD & SHOW
    // =========================================================

    fun loadAndShow(
        activity: Activity,
        lifecycleOwner: LifecycleOwner,
        container: FrameLayout,
        shimmer: ShimmerFrameLayout? = null,
        callback: NativeCallback? = null
    ) {
        if (!canRequestAds()) {
            invalidateRequestCache()
            shimmer?.apply { stopShimmer(); visibility = View.GONE }
            container.visibility = View.GONE
            return
        }

        bind(
            activity,
            lifecycleOwner,
            container,
            shimmer,
            callback
        )

        nativeAd?.let {
            populateNative(it)
            return
        }

        if (adState is AdState.Loading) {
            return
        }

        requestWaterfall(context = activity, callback = callback)
    }

    // =========================================================
    // LIFECYCLE
    // =========================================================

    override fun onStart(owner: LifecycleOwner) {
        if (owner != lifecycleOwner) {
            return
        }

        // A request can complete while the screen is stopped. Render that cached ad on return.
        if (adState is AdState.Loaded || adState == AdState.Showed) {
            nativeAd?.let(::populateNative)
        }
    }

    override fun onResume(owner: LifecycleOwner) {
        if (owner !== lifecycleOwner) return
        val overlay = AdmobManager.isShowingFullscreenOverlayAd()
        val refreshOnResume = resumeRefreshState.onResume(overlay)
        if (overlay) return
        if (nativeConfig.autoRefreshResume && refreshOnResume && refreshNative("resume")) return
        nativeAd?.let(::populateNative)
        startRefreshTimer()
    }

    override fun onPause(owner: LifecycleOwner) {
        if (owner !== lifecycleOwner) return
        stopRefreshTimer()
        resumeRefreshState.onPause(AdmobManager.isShowingFullscreenOverlayAd())
    }

    override fun onStop(owner: LifecycleOwner) {
        if (owner != lifecycleOwner) {
            return
        }
        stopRefreshTimer()
    }

    override fun onDestroy(owner: LifecycleOwner) {
        if (owner != lifecycleOwner) {
            return
        }

        clear()

        instances.remove(adPlacement)
    }

    // =========================================================
    // BIND
    // =========================================================

    private fun bind(
        activity: Activity,
        lifecycleOwner: LifecycleOwner,
        container: FrameLayout,
        shimmer: ShimmerFrameLayout?,
        callback: NativeCallback?
    ) {

        if (this.lifecycleOwner !== lifecycleOwner) resumeRefreshState.reset()
        this.lifecycleOwner?.lifecycle?.removeObserver(this)
        this.lifecycleOwner = lifecycleOwner

        activityRef = WeakReference(activity)
        containerRef = WeakReference(container)
        shimmerRef = WeakReference(shimmer)

        this.callback = callback
        // addObserver immediately replays onStart for an already-started owner.
        lifecycleOwner.lifecycle.addObserver(this)
    }

    // =========================================================
    // REQUEST
    // =========================================================

    private fun requestWaterfall(
        context: Context,
        callback: NativeCallback?
    ) {

        val generation = ++requestGeneration
        adState = AdState.Loading

        requestSequentially(
            context = context,
            index = 0,
            callback = callback,
            generation = generation
        )
    }

    private fun requestSequentially(
        context: Context,
        index: Int,
        callback: NativeCallback?,
        generation: Long
    ) {
        if (generation != requestGeneration) return
        if (!canRequestAds()) {
            invalidateRequestCache()
            return
        }
        if (index >= configuredAdIds.size) {
            adState = AdState.Fail
            hidePlaceholder()

            (this.callback ?: callback)?.onAdFailedToLoad(
                LoadAdError(
                    99,
                    "All native failed",
                    "NATIVE",
                    null,
                    null
                )
            )
            startRefreshTimer()
            return
        }

        val adId = configuredAdIds[index]

        requestNativeAds(
            context = context,
            adId = adId,
            generation = generation,
            onLoaded = { ad ->
                if (generation != requestGeneration) {
                    ad.nativeAd.destroy()
                    return@requestNativeAds
                }
                if (!canRequestAds()) {
                    ad.nativeAd.destroy()
                    invalidateRequestCache()
                    return@requestNativeAds
                }
                Log.d(TAG, "requestSequentially onLoaded: $adPlacement")
                nativeAd = ad
                adState = AdState.Loaded(ad)
                // A result that just finished also satisfies a pending resume refresh.
                resumeRefreshState.onAdLoaded()
                (this.callback ?: callback)?.onAdLoaded(ad)

                if (generation == requestGeneration && nativeAd === ad && canPopulate()) {
                    populateNative(ad)
                }
            },

            onFailed = {
                if (generation != requestGeneration) return@requestNativeAds
                if (!canRequestAds()) {
                    invalidateRequestCache()
                    return@requestNativeAds
                }
                Log.d(TAG, "requestSequentially onFailed: $adPlacement")
                requestSequentially(
                    context = context,
                    index = index + 1,
                    callback = callback,
                    generation = generation
                )
            }
        )
    }

    // =========================================================
    // POPULATE
    // =========================================================

    private fun populateNative(ad: ContentAd.ApNativeAd) {
        if (!canPopulate() || !canRequestAds()) return
        val activity = activityRef?.get() ?: return
        if (activity.isFinishing || activity.isDestroyed) return
        val container = containerRef?.get() ?: return
        if (adState == AdState.Showed && renderedContainerRef?.get() === container) {
            startRefreshTimer()
            return
        }
        Log.d(TAG, "populateNative attempt: $adPlacement layout=${nativeConfig.layoutId}")
        AdSdkManager.INSTANCE.populateNativeAdView(
            context = activity,
            nativeAd = ad,
            layoutId = nativeConfig.layoutId,
            adPlaceHolder = container,
            containerShimmerLoading = shimmerRef?.get(),
            isCollapse = nativeConfig.isCollapse,
            adCallback = object : NativeCallback {
                override fun populateNativeAd() {
                    adState = AdState.Showed
                    renderedContainerRef = WeakReference(container)
                    Log.d(TAG, "populateNative success: $adPlacement")
                    startRefreshTimer()
                    callback?.populateNativeAd()
                }

                override fun onAdFailedToShow(adError: AdError) {
                    adState = AdState.ShowFail
                    stopRefreshTimer()
                    hidePlaceholder()
                    Log.e(
                        TAG,
                        "populateNative failed: $adPlacement layout=${nativeConfig.layoutId} error=$adError"
                    )
                    callback?.onAdFailedToShow(adError)
                }

                override fun onAdLoaded(data: ContentAd) {
                    callback?.onAdLoaded(data)
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    callback?.onAdFailedToLoad(loadAdError)
                }

                override fun onAdClicked() {
                    callback?.onAdClicked()
                }

                override fun onAdImpression() {
                    callback?.onAdImpression()
                }
            }
        )
    }

    private fun hidePlaceholder() {
        shimmerRef?.get()?.apply { stopShimmer(); visibility = View.GONE }
        containerRef?.get()?.visibility = View.GONE
    }

    private fun canPopulate(): Boolean {
        val owner = lifecycleOwner ?: return false
        return owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) &&
                !AdmobManager.isShowingFullscreenOverlayAd()
    }

    // =========================================================
    // REFRESH
    // =========================================================

    private fun refreshNative(reason: String): Boolean {
        val owner = lifecycleOwner ?: return false
        val activity = activityRef?.get() ?: return false
        if (!canRequestAds() || activity.isFinishing || activity.isDestroyed ||
            !owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) ||
            AdmobManager.isShowingFullscreenOverlayAd() || adState == AdState.Loading
        ) return false
        stopRefreshTimer()
        Log.d(TAG, "refresh native: $adPlacement reason=$reason")
        destroyNative()
        renderedContainerRef = null
        requestWaterfall(context = activity, callback = callback)
        return true
    }

    private fun startRefreshTimer() {
        stopRefreshTimer()
        val owner = lifecycleOwner ?: return
        if (!nativeConfig.autoRefreshInterval || nativeConfig.timeRefreshInterval <= 0L ||
            (adState != AdState.Showed && adState != AdState.Fail) || !canRequestAds() ||
            !owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) ||
            AdmobManager.isShowingFullscreenOverlayAd()
        ) return
        refreshJob = owner.lifecycleScope.launch {
            delay(nativeConfig.timeRefreshInterval.milliseconds)
            refreshJob = null
            refreshNative("interval")
        }
    }

    private fun stopRefreshTimer() {
        refreshJob?.cancel()
        refreshJob = null
    }

    // =========================================================
    // CLEAR
    // =========================================================

    /** Invalidate data/request epochs without detaching the current screen's lifecycle. */
    private fun invalidateRequestCache() {
        requestGeneration++
        stopRefreshTimer()
        destroyNative()
        renderedContainerRef?.clear()
        renderedContainerRef = null
        resumeRefreshState.onAdLoaded()
        hidePlaceholder()
        containerRef?.get()?.removeAllViews()
    }

    fun clear() {
        requestGeneration++
        stopRefreshTimer()
        lifecycleOwner?.lifecycle?.removeObserver(this)

        hidePlaceholder()
        containerRef?.get()?.removeAllViews()
        destroyNative()

        activityRef?.clear()
        renderedContainerRef?.clear()
        containerRef?.clear()
        shimmerRef?.clear()

        activityRef = null
        renderedContainerRef = null
        containerRef = null
        shimmerRef = null

        callback = null
        lifecycleOwner = null
        resumeRefreshState.reset()

        adState = AdState.None
    }

    fun release() {
        clear()
        instances.remove(adPlacement)
    }

    // =========================================================
    // DESTROY AD
    // =========================================================

    private fun destroyNative() {
        nativeAd?.nativeAd?.destroy()
        nativeAd = null
        adState = AdState.None
    }

    // =========================================================
    // SDK REQUEST
    // =========================================================

    private fun requestNativeAds(
        context: Context,
        adId: String,
        generation: Long,
        onLoaded: (ContentAd.ApNativeAd) -> Unit,
        onFailed: (LoadAdError) -> Unit
    ) {

        AdSdkManager.INSTANCE.requestNativeAd(
            context,
            adId,
            object : NativeCallback {
                override fun onAdLoaded(data: ContentAd) {
                    if (data is ContentAd.ApNativeAd) {
                        onLoaded(data)
                    }
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    onFailed(loadAdError)
                }

                override fun onAdClicked() {
                    if (generation == requestGeneration) callback?.onAdClicked()
                }

                override fun onAdImpression() {
                    if (generation == requestGeneration) callback?.onAdImpression()
                }

                override fun onAdFailedToShow(adError: AdError) {
                    if (generation == requestGeneration) callback?.onAdFailedToShow(adError)
                }

                override fun populateNativeAd() {}
            }
        )
    }

    // =========================================================
    // UTIL
    // =========================================================

    private fun canRequestAds(): Boolean {
        return !isPurchased && nativeConfig.isShow && AdmobManager.enableAds
    }
}