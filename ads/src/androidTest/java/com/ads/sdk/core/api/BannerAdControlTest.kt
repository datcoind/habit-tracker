package com.ads.sdk.core.api

import android.app.Activity
import android.view.View
import android.widget.FrameLayout
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ads.sdk.core.api.config.BannerConfig
import com.ads.sdk.core.api.model.AdState
import com.ads.sdk.core.api.model.ContentAd
import com.google.android.gms.ads.AdView
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BannerAdControlTest {
    private class Owner : LifecycleOwner {
        val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry
    }

    @Test
    fun disabledBannerHidesPlaceholderDuringOnViewCreated() = onMain {
        val owner = Owner()
        val container = placeholder()
        val controller = BannerAdControl(Activity(), owner, BannerConfig(isShow = false), null)
            .setContainer(container)
        try {
            controller.requestAds()
            assertEquals(AdState.Cancel, controller._bannerState.value)
            assertEquals(View.GONE, container.visibility)
        } finally {
            controller.destroy()
        }
    }

    @Test
    fun loadedBannerReplacesPlaceholderBeforeContainerAttaches() = onMain {
        val owner = Owner()
        owner.registry.currentState = Lifecycle.State.CREATED
        val container = placeholder()
        val controller = BannerAdControl(Activity(), owner, BannerConfig(), null).setContainer(container)
        val adView = AdView(container.context)
        try {
            // Inject the SDK result without a network request or a real ad impression.
            state(controller).value = AdState.Loaded(ContentAd.ApBannerAd(adView))
            assertEquals(1, container.childCount)
            assertSame(adView, container.getChildAt(0))
            assertEquals(View.VISIBLE, container.visibility)
        } finally {
            controller.destroy()
        }
    }

    @Test
    fun failedBannerHidesPlaceholder() = onMain {
        val owner = Owner()
        owner.registry.currentState = Lifecycle.State.CREATED
        val container = placeholder()
        val controller = BannerAdControl(Activity(), owner, BannerConfig(), null).setContainer(container)
        try {
            state(controller).value = AdState.Fail
            assertEquals(View.GONE, container.visibility)
        } finally {
            controller.destroy()
        }
    }

    private fun placeholder() = FrameLayout(
        InstrumentationRegistry.getInstrumentation().targetContext
    ).apply { addView(View(context)) }

    @Suppress("UNCHECKED_CAST")
    private fun state(controller: BannerAdControl): MutableStateFlow<AdState> =
        BannerAdControl::class.java.getDeclaredField("bannerState").run {
            isAccessible = true
            get(controller) as MutableStateFlow<AdState>
        }

    private fun onMain(block: () -> Unit) =
        InstrumentationRegistry.getInstrumentation().runOnMainSync(block)
}
