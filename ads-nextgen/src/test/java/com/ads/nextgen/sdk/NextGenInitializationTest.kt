package com.ads.nextgen.sdk

import android.app.Application
import android.os.Bundle
import android.os.Looper
import com.ads.network.adapter.callback.InitializationCompleteCallback
import com.ads.network.adapter.config.MediationConfiguration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE, application = Application::class)
@LooperMode(LooperMode.Mode.PAUSED)
class NextGenInitializationTest {
    @Test
    fun sdkInitializationRunsOffMainButReadinessReturnsOnMain() {
        val called = CountDownLatch(1)
        var initializedOnMain = true
        var readyOnMain = false
        val provider =
            NextGenAdapter(
                NextGenInitializer { _, _, ready ->
                    initializedOnMain = Looper.myLooper() == Looper.getMainLooper()
                    ready()
                    called.countDown()
                }
            )
        provider.initialize(
            RuntimeEnvironment.getApplication(),
            MediationConfiguration(
                Bundle().apply { putString("appId", "ca-app-pub-3940256099942544~3347511713") }
            ),
            object : InitializationCompleteCallback {
                override fun onInitializationSucceeded() {
                    readyOnMain = Looper.myLooper() == Looper.getMainLooper()
                }

                override fun onInitializationFailed(message: String) {
                    fail(message)
                }
            },
        )
        assertTrue(called.await(5, TimeUnit.SECONDS))
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(initializedOnMain)
        assertTrue(readyOnMain)
    }

    @Test
    fun missingApplicationIdDoesNotInvokeSdk() {
        var invoked = false
        var failed = false
        val provider = NextGenAdapter(NextGenInitializer { _, _, _ -> invoked = true })
        provider.initialize(
            RuntimeEnvironment.getApplication(),
            MediationConfiguration(Bundle()),
            object : InitializationCompleteCallback {
                override fun onInitializationSucceeded() {
                    fail("Missing ID must not succeed")
                }

                override fun onInitializationFailed(message: String) {
                    failed = true
                }
            },
        )
        assertTrue(failed)
        assertFalse(invoked)
    }
}
