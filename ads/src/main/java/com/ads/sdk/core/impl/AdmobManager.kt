package com.ads.sdk.core.impl

object AdmobManager {
    // config time interval interstitial
    private var lastShowTime = 0L

    fun canShow(interval: Long): Boolean {
        return System.currentTimeMillis() - lastShowTime >= interval
    }

    fun markShowed() {
        lastShowTime = System.currentTimeMillis()
    }

    // config skip refresh native onResume
    private var skipNextResumeRefresh = false

    fun markSkipNextResumeRefresh() {
        skipNextResumeRefresh = true
    }

    fun consumeSkipNextResumeRefresh(): Boolean {
        val result = skipNextResumeRefresh
        skipNextResumeRefresh = false
        return result
    }

    // config ads click + show fullscreen ad
    @Volatile
    private var isShowingFullscreenAd: Boolean = false

    @Volatile
    private var fullscreenNativeVisible: Boolean = false

    @Volatile
    private var isAdClicked: Boolean = false

    @Volatile
    var enableAds: Boolean = false

    /** Prevent another fullscreen ad over an SDK overlay or a visible native fullscreen page. */
    fun isShowingFullscreenAd() = isShowingFullscreenAd || fullscreenNativeVisible

    /** Native rendering/refresh is blocked only by actual SDK overlays. */
    fun isShowingFullscreenOverlayAd() = isShowingFullscreenAd

    fun setFullscreenNativeVisible(visible: Boolean) {
        fullscreenNativeVisible = visible
    }

    fun isAdClicked() = isAdClicked

    fun onAdClicked() {
        isAdClicked = true
    }

    fun resetAdClicked() {
        isAdClicked = false
    }

    fun onFullscreenAdShow() {
        isShowingFullscreenAd = true
    }

    fun onFullscreenAdDismiss() {
        isShowingFullscreenAd = false
    }

    fun reset() {
        isShowingFullscreenAd = false
        fullscreenNativeVisible = false
        isAdClicked = false
    }
}