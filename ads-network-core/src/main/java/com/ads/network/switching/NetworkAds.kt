package com.ads.network.switching

import android.app.Activity
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.ads.network.adapter.AdError
import com.ads.network.adapter.Adapter
import com.ads.network.adapter.RewardItem
import com.ads.network.adapter.callback.InitializationCompleteCallback
import com.ads.network.adapter.callback.MediationAdCallback
import com.ads.network.adapter.callback.MediationAdLoadCallback
import com.ads.network.adapter.callback.MediationAppOpenAdCallback
import com.ads.network.adapter.callback.MediationBannerAdCallback
import com.ads.network.adapter.callback.MediationInterstitialAdCallback
import com.ads.network.adapter.callback.MediationNativeAdCallback
import com.ads.network.adapter.callback.MediationRewardedAdCallback
import com.ads.network.adapter.config.MediationAppOpenAdConfiguration
import com.ads.network.adapter.config.MediationBannerAdConfiguration
import com.ads.network.adapter.config.MediationConfiguration
import com.ads.network.adapter.config.MediationInterstitialAdConfiguration
import com.ads.network.adapter.config.MediationNativeAdConfiguration
import com.ads.network.adapter.config.MediationRewardedAdConfiguration
import com.ads.network.adapter.format.MediationAppOpenAd
import com.ads.network.adapter.format.MediationBannerAd
import com.ads.network.adapter.format.MediationBaseAd
import com.ads.network.adapter.format.MediationInterstitialAd
import com.ads.network.adapter.format.MediationRewardedAd
import com.ads.network.adapter.format.UnifiedNativeAdRender

/** SDK-neutral router. Create one per process, call public methods from the main thread. */
class NetworkAds(
    private val consent: ConsentGate,
    private val adapters: AdapterFactory = AdapterFactory.INSTALLED,
    private val timeoutMs: Long = 30_000L,
) : AutoCloseable {
    private val handler = Handler(Looper.getMainLooper())
    private val state = SwitchState()
    private val settings = mutableMapOf<AdNetwork, NetworkSettings>()
    private val providers = mutableMapOf<AdNetwork, Adapter>()
    private val locked = mutableSetOf<AdNetwork>()
    private val initialized = mutableSetOf<AdNetwork>()
    private val initializing = mutableMapOf<AdNetwork, MutableList<(AdFailure?) -> Unit>>()
    private val initTimeouts = mutableMapOf<AdNetwork, Runnable>()
    private val requests = mutableSetOf<Pending>()
    private val loaded = mutableSetOf<LoadedAd>()
    private val overlays = mutableSetOf<LoadedAd>()
    var enabled = true
        private set

    val selectedNetwork
        get() = state.network

    init {
        require(timeoutMs > 0)
    }

    /** A network's application credentials are immutable once its SDK initialization starts. */
    fun configure(network: AdNetwork, configuration: NetworkSettings) {
        checkMain()
        check(network !in locked) { "Configure this network before initialization" }
        settings[network] = configuration
    }

    /**
     * Null means success. Missing SDK/config and a displayed fullscreen ad keep the current
     * selection.
     */
    fun select(network: AdNetwork): AdFailure? {
        checkMain()
        if (state.busy || overlays.isNotEmpty())
            return failure(
                FailureCode.BUSY,
                network,
                "An ad is being displayed",
            )
        if (network !in settings)
            return failure(
                FailureCode.NOT_CONFIGURED,
                network,
                "Network settings missing",
            )
        if (provider(network) == null)
            return failure(
                FailureCode.MISSING_ADAPTER,
                network,
                "Network module is not installed",
            )
        if (state.network == network) return null
        state.select(network)
        invalidate()
        return null
    }

    fun setEnabled(value: Boolean) {
        checkMain()
        enabled = value
        if (!value) {
            state.invalidate()
            invalidate()
        }
    }

    /** Update CMP signals without changing a network's application credentials. */
    fun updatePrivacy(
        context: android.content.Context,
        network: AdNetwork,
        privacy: PrivacySignals,
    ) {
        checkMain()
        val old = settings[network] ?: error("Configure network before updating privacy")
        settings[network] = NetworkSettings(old.parameters, privacy, old.testMode)
        consentChanged(context)
    }

    /** Call after privacy options change; cached ads and pending loads must not survive it. */
    fun consentChanged(context: android.content.Context) {
        checkMain()
        state.invalidate()
        invalidate()
        settings.forEach { (network, config) ->
            providers[network]?.updatePrivacy(
                context.applicationContext,
                MediationConfiguration(config.bundle()),
            )
        }
    }

    fun load(
        activity: Activity,
        owner: LifecycleOwner,
        placement: AdPlacement,
        events: AdEvents = object : AdEvents {},
        listener: AdLoadListener,
    ): AdRequestCancellation {
        checkMain()
        val request =
            Pending(activity, owner, placement, events, listener, state.network, state.generation)
        requests += request
        request.start()
        return AdRequestCancellation {
            main {
                request.fail(
                    FailureCode.CANCELLED,
                    "Request cancelled",
                )
            }
        }
    }

    internal fun isUsable(ad: LoadedAd): Boolean {
        checkMain()
        return !ad.disposed &&
            !ad.expired &&
            state.accepts(ad.generation) &&
            ad.network == state.network &&
            enabled &&
            consent.canRequestAds(ad.network) &&
            ad.owner?.lifecycle?.currentState != Lifecycle.State.DESTROYED
    }

    internal fun show(ad: LoadedAd, activity: Activity): Boolean {
        checkMain()
        val relay = relays[ad] ?: return false
        if (ad.showing || ad.consumed) return false
        if (ad.placement.format !in FULLSCREEN) {
            relay.showFailure(
                FailureCode.UNSUPPORTED_FORMAT,
                "Use bannerView/render for this format",
            )
            return false
        }
        if (
            !isUsable(ad) ||
                ad.consumed ||
                activity.isFinishing ||
                activity.isDestroyed ||
                ad.owner?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) != true
        ) {
            relay.showFailure(FailureCode.STALE, "Ad or host is no longer eligible")
            return false
        }
        if (overlays.isNotEmpty() || !state.reserve(ad)) {
            relay.showFailure(FailureCode.BUSY, "Another ad is being displayed")
            return false
        }
        ad.consumed = true
        ad.showing = true
        return try {
            when (val payload = ad.payload) {
                is MediationInterstitialAd -> payload.showAd(activity)
                is MediationRewardedAd -> payload.showAd(activity)
                is MediationAppOpenAd -> payload.showAd(activity)
            }
            true
        } catch (_: Exception) {
            relay.showFailure(FailureCode.SHOW_FAILED, "SDK could not display ad")
            false
        }
    }

    private val relays = mutableMapOf<LoadedAd, Events>()

    internal fun dispose(ad: LoadedAd) {
        checkMain()
        // Once displayed, the SDK terminal callback owns the fullscreen reservation.
        if (ad.disposed || ad.showing) return
        ad.disposed = true
        ad.observer?.let { ad.owner?.lifecycle?.removeObserver(it) }
        ad.observer = null
        ad.owner = null
        loaded -= ad
        overlays -= ad
        relays -= ad
        runCatching { ad.payload.destroy() }
    }

    override fun close() {
        checkMain()
        enabled = false
        state.invalidate()
        invalidate()
    }

    private fun invalidate() {
        requests.toList().forEach {
            it.fail(FailureCode.CANCELLED, "Network or eligibility changed")
        }
        loaded.toList().forEach(::dispose)
    }

    private fun provider(network: AdNetwork) =
        providers[network] ?: adapters.create(network)?.also { providers[network] = it }

    private fun initialize(
        activity: Activity,
        network: AdNetwork,
        completion: (AdFailure?) -> Unit,
    ) {
        if (network in initialized) {
            completion(null)
            return
        }
        initializing[network]?.let {
            it += completion
            return
        }
        val config = settings.getValue(network)
        val sdk = provider(network)!!
        locked += network
        val waiters = mutableListOf(completion)
        initializing[network] = waiters
        fun finish(error: AdFailure?) = main {
            if (initializing[network] !== waiters) return@main
            initializing.remove(network)
            initTimeouts.remove(network)?.let(handler::removeCallbacks)
            if (error == null) initialized += network
            waiters.toList().forEach { it(error) }
            waiters.clear()
        }

        val timeout = Runnable {
            finish(
                failure(
                    FailureCode.TIMEOUT,
                    network,
                    "SDK initialization timed out",
                )
            )
        }
        initTimeouts[network] = timeout
        handler.postDelayed(timeout, timeoutMs)
        try {
            sdk.updatePrivacy(activity, MediationConfiguration(config.bundle()))
            sdk.initialize(
                activity,
                MediationConfiguration(config.bundle()),
                object : InitializationCompleteCallback {
                    override fun onInitializationSucceeded() = finish(null)

                    override fun onInitializationFailed(message: String) =
                        finish(
                            failure(
                                FailureCode.INIT_FAILED,
                                network,
                                "SDK initialization failed",
                            )
                        )
                },
            )
        } catch (_: Exception) {
            finish(failure(FailureCode.INIT_FAILED, network, "SDK initialization failed"))
        }
    }

    private inner class Pending(
        val activity: Activity,
        val owner: LifecycleOwner,
        val placement: AdPlacement,
        val events: AdEvents,
        val listener: AdLoadListener,
        val network: AdNetwork?,
        val generation: Long,
    ) : DefaultLifecycleObserver {
        var finished = false
        var attempt = 0
        val timeout = Runnable { fail(FailureCode.TIMEOUT, "Ad request timed out") }
        val ids
            get() = placement.units[network].orEmpty()

        fun start() {
            val network = network
            when {
                !enabled -> fail(FailureCode.DISABLED, "Ads disabled")
                network == null -> fail(FailureCode.NOT_CONFIGURED, "Select a network first")
                !consent.canRequestAds(network) ->
                    fail(
                        FailureCode.CONSENT,
                        "Consent does not permit this network",
                    )

                placement.format !in network.formats ->
                    fail(
                        FailureCode.UNSUPPORTED_FORMAT,
                        "Format is not supported by selected network",
                    )

                ids.isEmpty() ->
                    fail(
                        FailureCode.INVALID_ID,
                        "No ad unit configured for this placement/network",
                    )

                network == AdNetwork.META && placement.bidPayload.isNullOrBlank() ->
                    fail(
                        FailureCode.INVALID_ID,
                        "Meta requires an auction bid payload",
                    )

                !hostAlive() -> fail(FailureCode.HOST_DESTROYED, "Ad host destroyed")
                else -> {
                    owner.lifecycle.addObserver(this)
                    handler.postDelayed(timeout, timeoutMs)
                    initialize(activity, network) { error ->
                        if (finished) return@initialize
                        if (error != null) fail(error.code, error.message) else loadNext()
                    }
                }
            }
        }

        fun hostAlive() =
            !activity.isFinishing &&
                !activity.isDestroyed &&
                owner.lifecycle.currentState != Lifecycle.State.DESTROYED

        fun eligible() =
            !finished &&
                enabled &&
                network != null &&
                consent.canRequestAds(network) &&
                state.accepts(generation) &&
                hostAlive()

        override fun onDestroy(owner: LifecycleOwner) =
            fail(FailureCode.HOST_DESTROYED, "Ad host destroyed")

        fun finish() {
            finished = true
            handler.removeCallbacks(timeout)
            owner.lifecycle.removeObserver(this)
            requests -= this
        }

        fun fail(code: FailureCode, message: String) {
            if (finished) return
            finish()
            listener.onFailure(failure(code, network, message))
        }

        fun loadNext() {
            if (!eligible()) {
                fail(FailureCode.CANCELLED, "Ad request no longer eligible")
                return
            }
            if (attempt >= ids.size) {
                fail(FailureCode.LOAD_FAILED, "All configured ad units failed")
                return
            }
            val id = ids[attempt++]
            val currentAttempt = attempt
            var responded = false
            fun failed() = main {
                if (!finished && !responded && currentAttempt == attempt) {
                    responded = true
                    loadNext()
                }
            }

            val relay = Events(events)
            fun success(payload: MediationBaseAd<*>) {
                main {
                    if (responded || currentAttempt != attempt || !eligible()) {
                        runCatching { payload.destroy() }
                        if (!finished) fail(FailureCode.CANCELLED, "Ad request no longer eligible")
                        return@main
                    }
                    responded = true
                    finish()
                    val ad =
                        LoadedAd(this@NetworkAds, network!!, placement, generation, id, payload)
                    ad.owner = owner
                    ad.observer =
                        object : DefaultLifecycleObserver {
                                override fun onDestroy(owner: LifecycleOwner) {
                                    dispose(ad)
                                }
                            }
                            .also { owner.lifecycle.addObserver(it) }
                    relay.ad = ad
                    relays[ad] = relay
                    loaded += ad
                    listener.onLoaded(ad)
                }
            }

            val sdk = provider(network!!)!!
            val request = placement.request
            // Meta's bid payload belongs to this request, never to global Remote Config.
            val bid = placement.bidPayload
            val effectiveRequest =
                if (network == AdNetwork.META) {
                    com.ads.network.adapter.AdRequest.Builder()
                        .addNetworkExtrasBundle(
                            sdk.javaClass,
                            android.os.Bundle().apply { putString("bidPayload", bid) },
                        )
                        .build()
                } else request
            try {
                when (placement.format) {
                    AdFormat.BANNER ->
                        sdk.loadBannerAd(
                            MediationBannerAdConfiguration(
                                activity,
                                id,
                                effectiveRequest,
                                placement.bannerSize,
                            ),
                            callback<MediationBannerAd, MediationBannerAdCallback>(
                                relay,
                                ::success,
                                ::failed,
                            ),
                        )

                    AdFormat.INTERSTITIAL ->
                        sdk.loadInterstitialAd(
                            MediationInterstitialAdConfiguration(activity, id, effectiveRequest),
                            callback<MediationInterstitialAd, MediationInterstitialAdCallback>(
                                relay,
                                ::success,
                                ::failed,
                            ),
                        )

                    AdFormat.REWARDED ->
                        sdk.loadRewardedAd(
                            MediationRewardedAdConfiguration(
                                activity,
                                id,
                                effectiveRequest,
                            ),
                            callback<MediationRewardedAd, MediationRewardedAdCallback>(
                                relay,
                                ::success,
                                ::failed,
                            ),
                        )

                    AdFormat.NATIVE ->
                        sdk.loadNativeAd(
                            MediationNativeAdConfiguration(
                                activity,
                                id,
                                effectiveRequest,
                            ),
                            callback<UnifiedNativeAdRender, MediationNativeAdCallback>(
                                relay,
                                ::success,
                                ::failed,
                            ),
                        )

                    AdFormat.APP_OPEN ->
                        sdk.loadAppOpenAd(
                            MediationAppOpenAdConfiguration(
                                activity,
                                id,
                                effectiveRequest,
                            ),
                            callback<MediationAppOpenAd, MediationAppOpenAdCallback>(
                                relay,
                                ::success,
                                ::failed,
                            ),
                        )
                }
            } catch (_: Exception) {
                failed()
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T : MediationBaseAd<*>, C : MediationAdCallback> callback(
        relay: Events,
        success: (T) -> Unit,
        failed: () -> Unit,
    ) =
        object : MediationAdLoadCallback<T, C> {
            override fun onSuccess(ad: T): C {
                handler.post { success(ad) }
                return relay as C
            }

            override fun onFailure(error: AdError) = failed()
        }

    private inner class Events(val events: AdEvents) :
        MediationInterstitialAdCallback,
        MediationRewardedAdCallback,
        MediationAppOpenAdCallback,
        MediationBannerAdCallback,
        MediationNativeAdCallback {
        var ad: LoadedAd? = null
        var terminal = false
        var rewarded = false

        fun alive() =
            ad?.let {
                !it.disposed &&
                    enabled &&
                    state.accepts(it.generation) &&
                    it.owner?.lifecycle?.currentState != Lifecycle.State.DESTROYED
            } == true

        override fun onAdOpened() = main {
            if (!terminal && alive()) {
                ad?.takeIf { it.placement.format == AdFormat.NATIVE }?.let(overlays::add)
                events.onOpened()
            }
        }

        override fun onAdClosed() = main {
            if (terminal) return@main
            val ad = ad ?: return@main
            if (ad.placement.format == AdFormat.NATIVE || ad.placement.format == AdFormat.BANNER) {
                overlays -= ad
                if (alive()) events.onClosed()
                return@main
            }
            terminal = true
            state.release(ad)
            ad.showing = false
            if (alive()) events.onClosed()
            dispose(ad)
        }

        override fun onAdFailedToShow(error: AdError) = main {
            showFailure(FailureCode.SHOW_FAILED, "SDK could not display ad")
        }

        fun showFailure(code: FailureCode, message: String) {
            val ad = ad ?: return
            if (terminal) return
            // Busy/invalid preflight must not consume or destroy an otherwise usable cached ad.
            if (code == FailureCode.BUSY || !ad.consumed) {
                events.onShowFailed(failure(code, ad.network, message))
                return
            }
            terminal = true
            state.release(ad)
            ad.showing = false
            if (alive()) events.onShowFailed(failure(code, ad.network, message))
            dispose(ad)
        }

        override fun reportAdClicked() = main { if (!terminal && alive()) events.onClicked() }

        override fun reportAdImpression() = main { if (!terminal && alive()) events.onImpression() }

        override fun onPaidEvent(currencyCode: String, precisionType: Int, valueMicros: Long) =
            main {
                events.onPaid(AdRevenue(currencyCode, precisionType, valueMicros))
            }

        override fun onUserEarnedReward(item: RewardItem) = main {
            // A real reward can arrive after dismissal; never award on close or load failure.
            if (!rewarded && ad?.consumed == true) {
                rewarded = true
                events.onReward(EarnedReward(item.amount, item.type))
            }
        }

        override fun onAdLeftApplication() = Unit

        override fun onVideoComplete() = Unit

        override fun onVideoStart() = Unit

        override fun onVideoMute() = Unit

        override fun onVideoPause() = Unit

        override fun onVideoPlay() = Unit

        override fun onVideoUnmute() = Unit
    }

    internal fun checkMain() {
        check(Looper.myLooper() == Looper.getMainLooper()) { "Call ads API on main thread" }
    }

    private fun main(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) action() else handler.post(action)
    }

    private fun failure(code: FailureCode, network: AdNetwork?, message: String) =
        AdFailure(code, network, message)

    private companion object {
        val FULLSCREEN = setOf(AdFormat.INTERSTITIAL, AdFormat.REWARDED, AdFormat.APP_OPEN)
    }
}
