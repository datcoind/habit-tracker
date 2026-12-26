package com.example.base.ads.startup

import android.app.Activity
import androidx.lifecycle.LifecycleOwner

/** Flavor-specific SDK integration; the Habit UI never imports a Google ads SDK. */
interface SplashAds {
    fun gatherConsent(activity: Activity, result: (Boolean) -> Unit)
    fun loadInterstitial(activity: Activity, owner: LifecycleOwner, events: Events): AutoCloseable

    interface Interstitial : AutoCloseable {
        fun show(activity: Activity): Boolean
    }

    interface Events {
        fun onLoaded(ad: Interstitial)
        fun onOpened()
        fun onClosed()
        fun onFailure()
    }
}
