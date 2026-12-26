package com.example.base.ads

import android.os.SystemClock
import android.view.View
import android.widget.FrameLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.ads.network.adapter.ui.UnifiedNativeAdViewBinder
import com.ads.network.switching.AdEvents
import com.ads.network.switching.AdFailure
import com.ads.network.switching.AdFormat
import com.ads.network.switching.AdLoadListener
import com.ads.network.switching.AdRevenue
import com.ads.network.switching.EarnedReward
import com.ads.network.switching.LoadedAd
import com.example.base.ads.network.AppNetworkAds
import com.facebook.shimmer.ShimmerFrameLayout
import org.koin.core.context.GlobalContext

private fun service() = GlobalContext.get().get<AppNetworkAds>()

private val cached = mutableMapOf<String, LoadedAd>()
private val pending = mutableSetOf<String>()
private val nativeWaiters = mutableMapOf<String, (LoadedAd?) -> Unit>()
private val callbacks = mutableMapOf<String, PlacementEvents>()
private var lastInterstitial = 0L

private class PlacementEvents(var target: AdEvents = object : AdEvents {}) : AdEvents {
    override fun onOpened() = target.onOpened()

    override fun onClosed() = target.onClosed()

    override fun onClicked() = target.onClicked()

    override fun onImpression() = target.onImpression()

    override fun onPaid(revenue: AdRevenue) = target.onPaid(revenue)

    override fun onReward(reward: EarnedReward) = target.onReward(reward)

    override fun onShowFailed(failure: AdFailure) = target.onShowFailed(failure)
}

private fun eligible() = AdsEligibility.enabled && service().selection.value.enabled

private fun request(activity: FragmentActivity, unit: AdUnit, format: AdFormat, ids: List<String>) {
    if (!eligible() || cached.containsKey(unit.unitName) || !pending.add(unit.unitName)) return
    val relay = PlacementEvents()
    callbacks[unit.unitName] = relay
    service()
        .load(
            activity,
            activity,
            service().placement(unit.unitName, format, ids),
            relay,
            object : AdLoadListener {
                override fun onLoaded(ad: LoadedAd) {
                    pending.remove(unit.unitName)
                    val waiter = nativeWaiters.remove(unit.unitName)
                    if (waiter != null) waiter(ad)
                    else cached.put(unit.unitName, ad)?.close()
                }

                override fun onFailure(failure: AdFailure) {
                    pending.remove(unit.unitName)
                    callbacks.remove(unit.unitName)
                    nativeWaiters.remove(unit.unitName)?.invoke(null)
                }
            },
        )
}

fun Fragment.loadInter(adUnit: AdUnit) {
    val config = AdsConfigManager.getInterstitial(adUnit)
    if (config.isShow)
        activity?.let {
            request(
                it,
                adUnit,
                AdFormat.INTERSTITIAL,
                config.adIds,
            )
        }
}

fun Fragment.loadReward(adUnit: AdUnit) {
    val config = AdsConfigManager.getReward(adUnit)
    if (config.isShow)
        activity?.let {
            request(
                it,
                adUnit,
                AdFormat.REWARDED,
                config.adIds,
            )
        }
}

fun Fragment.showInter(adUnit: AdUnit, onNext: () -> Unit) {
    val host = activity ?: return onNext()
    host.showInter(adUnit, viewLifecycleOwner, onNext)
}

fun FragmentActivity.showInter(adUnit: AdUnit, owner: LifecycleOwner = this, onNext: () -> Unit) {
    var completed = false
    fun next() {
        if (!completed && owner.lifecycle.currentState != Lifecycle.State.DESTROYED) {
            completed = true
            onNext()
        }
    }

    val config = AdsConfigManager.getInterstitial(adUnit)
    if (
        !eligible() ||
        !config.isShow ||
        SystemClock.elapsedRealtime() - lastInterstitial < config.intervalBetweenInterstitial
    ) {
        next()
        return
    }
    val ad =
        cached.remove(adUnit.unitName)
            ?: run {
                next()
                return
            }
    callbacks[adUnit.unitName]?.target =
        object : AdEvents {
            override fun onOpened() {
                lastInterstitial = SystemClock.elapsedRealtime()
            }

            override fun onClosed() = next()

            override fun onShowFailed(failure: AdFailure) = next()
        }
    if (!ad.show(this)) next()
}

fun Fragment.showReward(
    adUnit: AdUnit,
    onRewardEarned: () -> Unit,
    onUnavailable: () -> Unit = {},
    onClosed: () -> Unit = {},
) {
    val host = activity ?: return onUnavailable()
    val ad = cached.remove(adUnit.unitName) ?: return onUnavailable()
    callbacks[adUnit.unitName]?.target =
        object : AdEvents {
            override fun onReward(reward: EarnedReward) = onRewardEarned()

            override fun onClosed() = onClosed.invoke()

            override fun onShowFailed(failure: AdFailure) = onUnavailable()
        }
    if (!eligible() || !ad.show(host)) onUnavailable()
}

fun Fragment.preloadNative(adUnit: AdUnit, idLayout: Int) {
    val c = AdsConfigManager.getNative(adUnit)
    if (c.isShow)
        activity?.let {
            request(
                it,
                adUnit,
                AdFormat.NATIVE,
                c.adIds,
            )
        }
}

fun Fragment.showNative(adUnit: AdUnit, container: FrameLayout, idLayout: Int) =
    loadAndShowNative(adUnit, idLayout, container)

fun Fragment.loadAndShowNative(
    adUnit: AdUnit,
    idLayout: Int,
    container: FrameLayout,
    shimmer: ShimmerFrameLayout? = null,
    onFailure: (() -> Unit)? = null,
) {
    val c = AdsConfigManager.getNative(adUnit)
    if (!eligible() || !c.isShow) {
        container.visibility = View.GONE
        onFailure?.invoke()
        return
    }
    val host = activity ?: return
    val owner = viewLifecycleOwner
    fun bind(ad: LoadedAd) {
        if (!eligible() || owner.lifecycle.currentState == Lifecycle.State.DESTROYED) {
            ad.close()
            return
        }
        val rendered = runCatching { ad.render(UnifiedNativeAdViewBinder(host)) }.getOrNull()
        shimmer?.stopShimmer()
        container.removeAllViews()
        if (rendered == null) {
            ad.close()
            container.visibility = View.GONE
            onFailure?.invoke()
            return
        }
        container.visibility = View.VISIBLE
        container.addView(rendered)
        owner.lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onDestroy(owner: LifecycleOwner) {
                    ad.close()
                }
            }
        )
    }
    cached.remove(adUnit.unitName)?.let {
        bind(it)
        return
    }
    if (adUnit.unitName in pending) {
        val waiter: (LoadedAd?) -> Unit = { ad ->
            if (ad != null) bind(ad)
            else if (owner.lifecycle.currentState != Lifecycle.State.DESTROYED) {
                shimmer?.stopShimmer()
                container.visibility = View.GONE
                onFailure?.invoke()
            }
        }
        nativeWaiters[adUnit.unitName] = waiter
        owner.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                if (nativeWaiters[adUnit.unitName] === waiter) nativeWaiters.remove(adUnit.unitName)
            }
        })
        return
    }
    service()
        .load(
            host,
            owner,
            service().placement(adUnit.unitName, AdFormat.NATIVE, c.adIds),
            object : AdEvents {},
            object : AdLoadListener {
                override fun onLoaded(ad: LoadedAd) = bind(ad)

                override fun onFailure(failure: AdFailure) {
                    if (owner.lifecycle.currentState != Lifecycle.State.DESTROYED) {
                        shimmer?.stopShimmer()
                        container.visibility = View.GONE
                        onFailure?.invoke()
                    }
                }
            },
        )
}

fun Fragment.loadAndShowBanner(adUnit: AdUnit, container: FrameLayout) {
    val c = AdsConfigManager.getBanner(adUnit)
    if (!eligible() || !c.isShow) {
        container.visibility = View.GONE
        return
    }
    val host = activity ?: return
    val owner = viewLifecycleOwner
    service()
        .load(
            host,
            owner,
            service().placement(adUnit.unitName, AdFormat.BANNER, c.adIds),
            object : AdEvents {},
            object : AdLoadListener {
                override fun onLoaded(ad: LoadedAd) {
                    if (owner.lifecycle.currentState == Lifecycle.State.DESTROYED) {
                        ad.close()
                        return
                    }
                    container.removeAllViews()
                    ad.bannerView()?.let { container.addView(it) }
                }

                override fun onFailure(failure: AdFailure) {
                    if (owner.lifecycle.currentState != Lifecycle.State.DESTROYED)
                        container.visibility = View.GONE
                }
            },
        )
}

/** Premium invalidates static helper handles as well as the router's SDK cache. */
fun clearPreloadedAdsForPremium() {
    cached.values.toList().forEach { it.close() }
    cached.clear()
    callbacks.clear()
}
