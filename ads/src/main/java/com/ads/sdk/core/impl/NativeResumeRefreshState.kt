package com.ads.sdk.core.impl

/** One pending refresh per placement; SDK fullscreen callbacks are part of the same return. */
internal class NativeResumeRefreshState {
    private var hasResumed = false
    private var pending = false

    fun onPause(fullscreenOverlay: Boolean) {
        if (hasResumed && !fullscreenOverlay) pending = true
    }

    fun onResume(fullscreenOverlay: Boolean): Boolean {
        hasResumed = true
        if (fullscreenOverlay) return false
        val refresh = pending
        pending = false
        return refresh
    }

    fun onAdLoaded() { pending = false }

    fun reset() {
        hasResumed = false
        pending = false
    }
}
