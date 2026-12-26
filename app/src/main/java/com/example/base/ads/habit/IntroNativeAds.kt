package com.example.base.ads.habit

import android.widget.FrameLayout
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.example.base.domain.ads.IntroNativeGate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class IntroNativeState(val loading: Boolean = false, val available: Boolean = false)

/** Preload cache only. Each Intro Fragment owns its container, shimmer and view lifecycle. */
class IntroNativeAds(
    private val activity: FragmentActivity,
    private val gateway: HabitAdGateway,
) : DefaultLifecycleObserver {
    private val gate = IntroNativeGate()
    private val current = MutableStateFlow(IntroNativeState())
    val state = current.asStateFlow()
    private var request: AutoCloseable? = null
    private var ad: HabitAdGateway.Native? = null
    private var finished = false
    private var destroyed = false

    init {
        activity.lifecycle.addObserver(this)
    }

    fun preload(firstOpen: Boolean) {
        if (destroyed || finished || !gate.begin(firstOpen, gateway.nativeEnabled)) return
        current.value = IntroNativeState(loading = true)
        try {
            request =
                gateway.loadIntroNative(activity, activity) { loaded ->
                    if (destroyed || finished) {
                        loaded?.close()
                        return@loadIntroNative
                    }
                    ad = loaded
                    current.value = IntroNativeState(available = loaded != null)
                }
        } catch (_: Exception) {
            current.value = IntroNativeState()
        }
    }

    fun bind(container: FrameLayout): Boolean {
        if (destroyed || finished) return false
        val handle = ad ?: return false
        return runCatching { handle.render(activity, container) }
            .getOrDefault(false)
            .also { bound ->
                if (!bound) {
                    handle.close()
                    ad = null
                    current.value = IntroNativeState()
                }
            }
    }

    fun finish() {
        finished = true
        request?.close()
        request = null
        ad?.close()
        ad = null
        current.value = IntroNativeState()
    }

    override fun onDestroy(owner: LifecycleOwner) {
        destroyed = true
        finish()
    }
}
