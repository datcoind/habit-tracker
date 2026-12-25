package com.ads.sdk.core.api

import android.app.Activity
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.ads.sdk.core.api.config.BannerConfig
import com.ads.sdk.core.api.model.AdState
import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.BannerCallBack
import com.ads.sdk.core.impl.AdSdkManager
import com.ads.sdk.core.impl.AdmobManager
import com.ads.sdk.utils.isNetworkAvailable
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.LoadAdError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

class BannerAdControl(
    private val activity: Activity,
    private val lifecycleOwner: LifecycleOwner,
    private val config: BannerConfig,
    private val adCallback: BannerCallBack?
) : DefaultLifecycleObserver {
    private val bannerState = MutableStateFlow<AdState>(AdState.None)
    val _bannerState = bannerState.asStateFlow()
    private var bannerAd: ContentAd.ApBannerAd? = null
    private var containerRef: WeakReference<FrameLayout>? = null
    private val container get() = containerRef?.get()
    private var isDestroyed = false
    private var requestGeneration = 0L
    private var isLoading = false
    private var stateJob: Job? = null

    init {
        lifecycleOwner.lifecycle.addObserver(this)
        stateJob = bannerState.onEach { state ->
            when (state) {
                is AdState.Loaded -> renderBanner(state.adContent)
                is AdState.Fail, is AdState.Cancel -> container?.isGone = true
                else -> Unit
            }
        }.launchIn(lifecycleOwner.lifecycleScope)
    }

    override fun onResume(owner: LifecycleOwner) {
        bannerAd?.adView?.resume()
    }

    override fun onPause(owner: LifecycleOwner) {
        bannerAd?.adView?.pause()
    }

    override fun onDestroy(owner: LifecycleOwner) {
        destroy()
    }

    fun setContainer(container: FrameLayout) = apply { containerRef = WeakReference(container) }

    fun requestAds(banner: ContentAd.ApBannerAd? = null) {
        if (isDestroyed) return
        if (!canRequestAds()) {
            cancel()
            return
        }
        if (isLoading && banner == null) return
        val generation = ++requestGeneration
        isLoading = banner == null
        launchIfAlive {
            if (!isCurrent(generation)) return@launchIfAlive
            if (banner != null) {
                replaceBanner(banner)
                bannerState.value = AdState.Loaded(banner)
            } else {
                bannerState.value = AdState.Loading
                val ids = config.adIds.map(String::trim).filter(String::isNotEmpty).distinct()
                requestByPriority(ids, 0, generation)
            }
        }
    }

    private fun requestByPriority(ids: List<String>, index: Int, generation: Long) {
        if (!isCurrent(generation)) return
        if (!config.isShow || !AdmobManager.enableAds) {
            cancel()
            return
        }
        if (index >= ids.size) {
            isLoading = false
            bannerState.value = AdState.Fail
            adCallback?.onAdFailedToLoad(
                LoadAdError(
                    9999,
                    "All banner ads failed",
                    "BANNER",
                    null,
                    null
                )
            )
            return
        }
        AdSdkManager.INSTANCE.requestBannerAd(
            activity,
            ids[index],
            config.bannerType,
            config.bannerInlineStyle,
            config.collapsibleGravity,
            object : BannerCallBack {
                override fun onAdLoaded(data: ContentAd) {
                    val banner = data as? ContentAd.ApBannerAd
                    if (!isCurrent(generation)) {
                        banner?.adView?.destroy()
                        return
                    }
                    if (!config.isShow || !AdmobManager.enableAds) {
                        if (banner?.adView !== bannerAd?.adView) banner?.adView?.destroy()
                        cancel()
                        return
                    }
                    if (banner == null) {
                        onAdFailedToLoad(
                            LoadAdError(
                                9999,
                                "Invalid banner ad",
                                "BANNER",
                                null,
                                null
                            )
                        )
                        return
                    }
                    isLoading = false
                    replaceBanner(banner)
                    if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        banner.adView.pause()
                    }
                    bannerState.value = AdState.Loaded(banner)
                    adCallback?.onAdLoaded(banner)
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    if (isCurrent(generation)) requestByPriority(ids, index + 1, generation)
                }

                override fun onAdClicked() {
                    if (isCurrent(generation)) adCallback?.onAdClicked()
                }

                override fun onAdImpression() {
                    if (isCurrent(generation)) adCallback?.onAdImpression()
                }

                override fun onAdFailedToShow(adError: AdError) {
                    if (isCurrent(generation)) adCallback?.onAdFailedToShow(adError)
                }
            }
        )
    }

    private fun isCurrent(generation: Long) = !isDestroyed && generation == requestGeneration

    private fun replaceBanner(banner: ContentAd.ApBannerAd) {
        if (bannerAd?.adView !== banner.adView) releaseBanner()
        bannerAd = banner
    }

    private fun releaseBanner() {
        bannerAd?.adView?.let { view ->
            (view.parent as? ViewGroup)?.removeView(view)
            view.pause()
            view.destroy()
        }
        bannerAd = null
    }

    private fun renderBanner(ad: ContentAd) {
        if (isDestroyed) return
        val banner = ad as? ContentAd.ApBannerAd ?: return
        val container = container ?: return
        (banner.adView.parent as? ViewGroup)?.removeView(banner.adView)
        container.removeAllViews()
        container.addView(banner.adView)
        container.isVisible = true
    }

    fun cancel() {
        if (isDestroyed) return
        requestGeneration++
        isLoading = false
        releaseBanner()
        bannerState.value = AdState.Cancel
    }

    private fun launchIfAlive(block: suspend CoroutineScope.() -> Unit) {
        if (!isDestroyed && lifecycleOwner.lifecycle.currentState != Lifecycle.State.DESTROYED) {
            lifecycleOwner.lifecycleScope.launch(block = block)
        }
    }

    fun destroy() {
        if (isDestroyed) return
        isDestroyed = true
        requestGeneration++
        isLoading = false
        stateJob?.cancel()
        stateJob = null
        releaseBanner()
        container?.removeAllViews()
        containerRef?.clear()
        containerRef = null
        lifecycleOwner.lifecycle.removeObserver(this)
    }

    private fun canRequestAds() =
        config.isShow && activity.isNetworkAvailable() && AdmobManager.enableAds
}
