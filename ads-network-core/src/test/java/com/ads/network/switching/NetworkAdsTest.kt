package com.ads.network.switching

import android.content.Context
import android.os.Looper
import androidx.fragment.app.FragmentActivity
import com.ads.network.adapter.AdError
import com.ads.network.adapter.Adapter
import com.ads.network.adapter.RewardItem
import com.ads.network.adapter.callback.InitializationCompleteCallback
import com.ads.network.adapter.callback.MediationAdLoadCallback
import com.ads.network.adapter.callback.MediationInterstitialAdCallback
import com.ads.network.adapter.callback.MediationRewardedAdCallback
import com.ads.network.adapter.config.MediationConfiguration
import com.ads.network.adapter.config.MediationInterstitialAdConfiguration
import com.ads.network.adapter.config.MediationRewardedAdConfiguration
import com.ads.network.adapter.format.MediationInterstitialAd
import com.ads.network.adapter.format.MediationRewardedAd
import java.time.Duration
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@LooperMode(LooperMode.Mode.PAUSED)
class NetworkAdsTest {
    class Host : FragmentActivity()

    private val hostController = Robolectric.buildActivity(Host::class.java)
    private lateinit var host: Host
    private lateinit var router: NetworkAds
    private val fake = FakeAdapter()
    private var allowed = true
    private val result = Result()
    private val events = Events()
    private val placement
        get() =
            AdPlacement(
                "inter_home",
                AdFormat.INTERSTITIAL,
                mapOf(
                    AdNetwork.APPLOVIN to listOf("max-id", "fallback-id"),
                    AdNetwork.UNITY to listOf("unity-id"),
                ),
            )

    @Before
    fun setup() {
        host = hostController.setup().get()
        router = NetworkAds(ConsentGate { allowed }, AdapterFactory { fake }, timeoutMs = 1_000)
        router.configure(AdNetwork.APPLOVIN, NetworkSettings(mapOf("sdkKey" to "test-key")))
        router.configure(AdNetwork.UNITY, NetworkSettings(mapOf("gameId" to "test-game")))
        assertNull(router.select(AdNetwork.APPLOVIN))
    }

    @After
    fun cleanup() {
        router.close()
        if (host.lifecycle.currentState != androidx.lifecycle.Lifecycle.State.DESTROYED)
            hostController.pause().stop().destroy()
    }

    private fun load(p: AdPlacement = placement, listener: Result = result) =
        router.load(host, host, p, events, listener)

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun complete(): FakeInterstitial {
        val ad = FakeInterstitial()
        ad.eventSink = fake.loads.last().onSuccess(ad)
        idle()
        return ad
    }

    @Test
    fun deniedConsentDoesNotInitializeOrLoad() {
        allowed = false
        load()
        assertEquals(FailureCode.CONSENT, result.errors.single().code)
        assertEquals(0, fake.initCalls)
        assertTrue(fake.ids.isEmpty())
    }

    @Test
    fun disabledAdsDoNotInitialize() {
        router.setEnabled(false)
        load()
        assertEquals(FailureCode.DISABLED, result.errors.single().code)
        assertEquals(0, fake.initCalls)
    }

    @Test
    fun missingModulePreservesCurrentSelection() {
        val isolated = NetworkAds(ConsentGate { true }, AdapterFactory { null })
        isolated.configure(AdNetwork.META, NetworkSettings(emptyMap()))
        assertEquals(FailureCode.MISSING_ADAPTER, isolated.select(AdNetwork.META)?.code)
        assertNull(isolated.selectedNetwork)
        isolated.close()
    }

    @Test
    fun unsupportedFormatFailsBeforeSdkInit() {
        router.select(AdNetwork.UNITY)
        load(AdPlacement("native", AdFormat.NATIVE, mapOf(AdNetwork.UNITY to listOf("id"))))
        assertEquals(FailureCode.UNSUPPORTED_FORMAT, result.errors.single().code)
        assertEquals(0, fake.initCalls)
    }

    @Test
    fun metaRequiresAnAuctionPayload() {
        router.configure(AdNetwork.META, NetworkSettings(mapOf("placementIds" to "meta")))
        router.select(AdNetwork.META)
        load(
            AdPlacement(
                "meta_inter",
                AdFormat.INTERSTITIAL,
                mapOf(AdNetwork.META to listOf("id")),
            )
        )
        assertEquals(FailureCode.INVALID_ID, result.errors.single().code)
        assertEquals(0, fake.initCalls)
    }

    @Test
    fun switchCancelsOldRequestAndDestroysLateAd() {
        load()
        router.select(AdNetwork.UNITY)
        val late = FakeInterstitial()
        fake.loads.single().onSuccess(late)
        idle()
        assertEquals(FailureCode.CANCELLED, result.errors.single().code)
        assertTrue(result.ads.isEmpty())
        assertEquals(1, late.destroyed)
        load(listener = Result())
        assertEquals(listOf("max-id", "unity-id"), fake.ids)
    }

    @Test
    fun loadedCacheCannotCrossNetworkBoundary() {
        load()
        val sdkAd = complete()
        router.select(AdNetwork.UNITY)
        assertEquals(1, sdkAd.destroyed)
        assertFalse(result.ads.single().show(host))
        assertEquals(0, sdkAd.shows)
    }

    @Test
    fun displayedFullscreenBlocksSwitchUntilTerminalCallback() {
        load()
        val sdkAd = complete()
        val ad = result.ads.single()
        assertTrue(ad.show(host))
        assertFalse(ad.show(host))
        assertEquals(FailureCode.BUSY, router.select(AdNetwork.UNITY)?.code)
        sdkAd.eventSink!!.onAdClosed()
        assertNull(router.select(AdNetwork.UNITY))
        assertEquals(1, sdkAd.shows)
        assertEquals(1, events.closed)
    }

    @Test
    fun failureFallsBackOnlyToNextUnitInSelectedNetwork() {
        load()
        fake.loads.first().onFailure(AdError("No fill"))
        assertEquals(listOf("max-id", "fallback-id"), fake.ids)
        fake.loads.last().onFailure(AdError("No fill"))
        assertEquals(FailureCode.LOAD_FAILED, result.errors.single().code)
    }

    @Test
    fun initializationIsSharedAndWaitedBeforeLoad() {
        fake.initImmediately = false
        load()
        load(listener = Result())
        assertEquals(1, fake.initCalls)
        assertTrue(fake.loads.isEmpty())
        fake.initializer!!.onInitializationSucceeded()
        assertEquals(2, fake.loads.size)
    }

    @Test
    fun initTimeoutDoesNotStartALateLoad() {
        fake.initImmediately = false
        load()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1_001))
        fake.initializer!!.onInitializationSucceeded()
        idle()
        assertEquals(FailureCode.TIMEOUT, result.errors.single().code)
        assertTrue(fake.loads.isEmpty())
    }

    @Test
    fun loadTimeoutIgnoresAndReleasesLateSuccess() {
        load()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1_001))
        val late = complete()
        assertEquals(FailureCode.TIMEOUT, result.errors.single().code)
        assertTrue(result.ads.isEmpty())
        assertEquals(1, late.destroyed)
    }

    @Test
    fun destroyingHostCancelsRequestAndReleasesLateSuccess() {
        load()
        hostController.pause().stop().destroy()
        val late = complete()
        assertEquals(FailureCode.HOST_DESTROYED, result.errors.single().code)
        assertEquals(1, late.destroyed)
    }

    @Test
    fun rewardIsDeliveredOnceEvenAfterClose() {
        load(
            AdPlacement(
                "reward",
                AdFormat.REWARDED,
                mapOf(AdNetwork.APPLOVIN to listOf("reward-id")),
            )
        )
        val sdkAd = FakeReward()
        sdkAd.eventSink = fake.reward!!.onSuccess(sdkAd)
        idle()
        assertTrue(result.ads.single().show(host))
        sdkAd.eventSink!!.onAdClosed()
        sdkAd.eventSink!!.onUserEarnedReward(RewardItem.DEFAULT_REWARD)
        sdkAd.eventSink!!.onUserEarnedReward(RewardItem.DEFAULT_REWARD)
        assertEquals(1, events.rewards)
        assertEquals(1, events.closed)
    }

    @Test
    fun backgroundSdkCallbacksReachListenerOnMainThread() {
        load()
        Thread { fake.loads.single().onSuccess(FakeInterstitial()) }
            .apply {
                start()
                join()
            }
        idle()
        assertEquals(Looper.getMainLooper(), result.callbackLooper)
        assertEquals(1, result.ads.size)
    }

    @Test
    fun consentWithdrawalInvalidatesCacheAndPendingLoads() {
        load()
        val sdkAd = complete()
        val pending = Result()
        load(listener = pending)
        allowed = false
        router.consentChanged(host)
        assertEquals(1, sdkAd.destroyed)
        assertEquals(FailureCode.CANCELLED, pending.errors.single().code)
        assertFalse(result.ads.single().show(host))
    }

    private class Result : AdLoadListener {
        val ads = mutableListOf<LoadedAd>()
        val errors = mutableListOf<AdFailure>()
        var callbackLooper: Looper? = null

        override fun onLoaded(ad: LoadedAd) {
            callbackLooper = Looper.myLooper()
            ads += ad
        }

        override fun onFailure(failure: AdFailure) {
            errors += failure
        }
    }

    private class Events : AdEvents {
        var closed = 0
        var rewards = 0

        override fun onClosed() {
            closed++
        }

        override fun onReward(reward: EarnedReward) {
            rewards++
        }
    }

    private class FakeInterstitial : MediationInterstitialAd {
        var eventSink: MediationInterstitialAdCallback? = null
        var shows = 0
        var destroyed = 0

        override fun setCallback(callback: MediationInterstitialAdCallback?) {
            this.eventSink = callback
        }

        override fun showAd(context: Context) {
            shows++
            eventSink?.onAdOpened()
        }

        override fun destroy() {
            destroyed++
        }
    }

    private class FakeReward : MediationRewardedAd {
        var eventSink: MediationRewardedAdCallback? = null

        override fun setCallback(callback: MediationRewardedAdCallback?) {
            this.eventSink = callback
        }

        override fun showAd(context: Context) {
            eventSink?.onAdOpened()
        }
    }

    private class FakeAdapter : Adapter() {
        var initCalls = 0
        var initImmediately = true
        var initializer: InitializationCompleteCallback? = null
        val ids = mutableListOf<String>()
        val loads =
            mutableListOf<
                MediationAdLoadCallback<MediationInterstitialAd, MediationInterstitialAdCallback>
            >()
        var reward: MediationAdLoadCallback<MediationRewardedAd, MediationRewardedAdCallback>? =
            null

        override fun initialize(
            context: Context,
            configuration: MediationConfiguration,
            callback: InitializationCompleteCallback,
        ) {
            initCalls++
            initializer = callback
            if (initImmediately) callback.onInitializationSucceeded()
        }

        override fun loadInterstitialAd(
            config: MediationInterstitialAdConfiguration,
            callback:
                MediationAdLoadCallback<MediationInterstitialAd, MediationInterstitialAdCallback>,
        ) {
            ids += config.adUnit
            loads += callback
        }

        override fun loadRewardedAd(
            config: MediationRewardedAdConfiguration,
            callback: MediationAdLoadCallback<MediationRewardedAd, MediationRewardedAdCallback>,
        ) {
            reward = callback
        }
    }
}
