package com.ads.sdk.core.api

import android.app.Application
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ads.sdk.core.api.config.AOAConfig
import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.AOACallBack
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.LoadAdError
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppResumeCleanupTest {
    private class Owner : LifecycleOwner {
        val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry
    }
    private class ApplicationCallbacks : Application() {
        val active = mutableSetOf<ActivityLifecycleCallbacks>()
        var unregisterCount = 0
        override fun registerActivityLifecycleCallbacks(callback: ActivityLifecycleCallbacks) {
            active.add(callback)
        }
        override fun unregisterActivityLifecycleCallbacks(callback: ActivityLifecycleCallbacks) {
            active.remove(callback)
            unregisterCount++
        }
    }
    private val callback = object : AOACallBack {
        override fun onAppOpenAdShow() = Unit
        override fun onAppOpenAdClose() = Unit
        override fun onAdLoaded(data: ContentAd) = Unit
        override fun onAdFailedToLoad(loadAdError: LoadAdError) = Unit
        override fun onAdClicked() = Unit
        override fun onAdImpression() = Unit
        override fun onAdFailedToShow(adError: AdError) = Unit
    }

    @Test fun replacingControllerKeepsOneRegistrationAndCleanupIsIdempotent() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val owner = Owner()
            owner.registry.currentState = Lifecycle.State.CREATED
            val application = ApplicationCallbacks()
            val first = AppResumeAdControl(application, owner, AOAConfig(isShow = false), adCallback = callback)
            assertEquals(1, owner.registry.observerCount)
            assertEquals(1, application.active.size)
            first.onClearData()
            first.onClearData()
            assertEquals(0, owner.registry.observerCount)
            assertEquals(0, application.active.size)
            assertEquals(1, application.unregisterCount)

            val second = AppResumeAdControl(application, owner, AOAConfig(isShow = false), adCallback = callback)
            assertEquals(1, owner.registry.observerCount)
            assertEquals(1, application.active.size)
            second.onClearData()
            assertEquals(0, owner.registry.observerCount)
            assertEquals(0, application.active.size)
        }
    }
}
