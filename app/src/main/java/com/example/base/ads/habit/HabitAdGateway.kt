package com.example.base.ads.habit

import android.app.Activity
import android.widget.FrameLayout
import androidx.lifecycle.LifecycleOwner
import com.example.base.ads.startup.SplashAds

/** All callbacks are delivered on the main thread. Neither method gathers consent itself. */
interface HabitAdGateway {
    val cacheKey: String get() = "default"
    val nativeEnabled: Boolean
    val interstitialEnabled: Boolean

    fun loadIntroNative(
        activity: Activity,
        owner: LifecycleOwner,
        result: (Native?) -> Unit
    ): AutoCloseable

    fun loadInterstitial(
        activity: Activity,
        owner: LifecycleOwner,
        events: SplashAds.Events
    ): AutoCloseable

    fun loadHomeBanner(
        activity: Activity,
        owner: LifecycleOwner,
        container: FrameLayout,
    ): AutoCloseable = AutoCloseable {}

    interface Native : AutoCloseable {
        fun render(activity: Activity, container: FrameLayout): Boolean
    }
}
