package com.example.base.ui.navigation

import android.os.SystemClock
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import com.example.base.ads.habit.HabitAdGateway
import com.example.base.ads.startup.SplashAds
import com.example.base.domain.ads.NavigationAdGate
import com.example.base.firebase.RemoteConfigCache
import com.example.base.ui.dialogs.AdLoadingDialog
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Activity-owned ad resources: no Activity/View/ad objects are retained by a ViewModel. */
class HabitAdsController(
    private val activity: FragmentActivity,
    private val gateway: HabitAdGateway,
    private val loadingTimeoutMillis: Long = 8_000,
    private val timeIntervalMillis: () -> Long = { RemoteConfigCache.interTimeInterval },
    private val elapsedRealtime: () -> Long = { SystemClock.elapsedRealtime() },
) : DefaultLifecycleObserver {
    private val transitionGate = NavigationAdGate()
    private var destroyed = false
    private var loadingDialog: AdLoadingDialog? = null
    private var cachedInter: SplashAds.Interstitial? = null
    private var showingInter: SplashAds.Interstitial? = null
    private var interRequest: AutoCloseable? = null
    private var interLoading = false
    private var interGeneration = 0L
    private var interCacheKey = gateway.cacheKey
    private var activeTicket: Long? = null
    private var continuation: (() -> Unit)? = null
    private var origin: NavBackStackEntry? = null
    private var controller: NavController? = null
    private var watchdog: Job? = null
    private var showJob: Job? = null
    private var blockedBack: OnBackPressedCallback? = null
    private var lastInterShownAtElapsedMs: Long = 0L

    init {
        activity.lifecycle.addObserver(this)
    }

    private fun refreshInterCache() {
        if (interCacheKey == gateway.cacheKey) return
        interCacheKey = gateway.cacheKey
        interGeneration++
        interRequest?.close()
        interRequest = null
        interLoading = false
        cachedInter?.close()
        cachedInter = null
    }

    fun preloadInterstitial() {
        refreshInterCache()
        if (
            destroyed ||
                interLoading ||
                cachedInter != null ||
                showingInter != null ||
                !gateway.interstitialEnabled
        )
            return
        interLoading = true
        val generation = ++interGeneration
        try {
            val request =
                gateway.loadInterstitial(
                    activity,
                    activity,
                    object : SplashAds.Events {
                        override fun onLoaded(ad: SplashAds.Interstitial) {
                            if (destroyed || generation != interGeneration) {
                                ad.close()
                                return
                            }
                            interLoading = false
                            cachedInter = ad
                            showPending()
                        }

                        override fun onOpened() {
                            if (generation != interGeneration || destroyed) return
                            activeTicket?.let(transitionGate::opened)
                            watchdog?.cancel()
                            hideLoading()
                        }

                        override fun onClosed() {
                            if (generation != interGeneration || destroyed) return
                            lastInterShownAtElapsedMs = elapsedRealtime()
                            showingInter?.close()
                            showingInter = null
                            finish()
                        }

                        override fun onFailure() {
                            if (generation != interGeneration || destroyed) return
                            interLoading = false
                            cachedInter?.close()
                            cachedInter = null
                            showingInter?.close()
                            showingInter = null
                            finish()
                        }
                    },
                )
            if (generation == interGeneration && !destroyed) interRequest = request
            else request.close()
        } catch (_: Exception) {
            interLoading = false
            finish()
        }
    }

    fun navigate(nav: NavController, action: () -> Unit) {
        if (destroyed || transitionGate.busy) return
        refreshInterCache()
        if (!gateway.interstitialEnabled || isWithinTimeInterval()) {
            action()
            return
        }
        val ticket = transitionGate.begin() ?: return
        activeTicket = ticket
        origin = nav.currentBackStackEntry
        controller = nav
        continuation = action
        showLoading()
        blockedBack =
            object : OnBackPressedCallback(true) {
                    override fun handleOnBackPressed() = Unit
                }
                .also { activity.onBackPressedDispatcher.addCallback(activity, it) }
        watchdog =
            activity.lifecycleScope.launch {
                delay(loadingTimeoutMillis)
                if (transitionGate.finish(ticket, timeout = true)) {
                    interGeneration++
                    interRequest?.close()
                    interRequest = null
                    interLoading = false
                    cachedInter?.close()
                    cachedInter = null
                    continueWhenResumed(ticket)
                }
            }
        if (cachedInter != null) showPending() else preloadInterstitial()
    }

    private fun showPending() {
        val ticket = activeTicket ?: return
        if (cachedInter == null || transitionGate.stage != NavigationAdGate.Stage.LOADING) return
        if (showJob?.isActive == true) return
        showJob =
            activity.lifecycleScope.launch {
                // Match InterstitialAdControl's loading-dialog handoff delay.
                delay(500)
                activity.lifecycle.withResumed {
                    if (destroyed || controller?.currentBackStackEntry !== origin) {
                        finish()
                        return@withResumed
                    }
                    val ad = cachedInter ?: return@withResumed
                    if (!transitionGate.claimShow(ticket)) return@withResumed
                    cachedInter = null
                    showingInter = ad
                    watchdog?.cancel()
                    hideLoading()
                    if (!runCatching { ad.show(activity) }.getOrDefault(false)) finish()
                }
            }
    }

    private fun finish() {
        val ticket = activeTicket ?: return
        if (transitionGate.finish(ticket)) continueWhenResumed(ticket)
    }

    fun removeAds() {
        cachedInter?.close()
        cachedInter = null
        if (
            transitionGate.stage == NavigationAdGate.Stage.OPENING ||
                transitionGate.stage == NavigationAdGate.Stage.SHOWING
        )
            return
        interGeneration++
        interRequest?.close()
        interRequest = null
        interLoading = false
        showJob?.cancel()
        showJob = null
        hideLoading()
        finish()
    }

    private fun continueWhenResumed(ticket: Long) {
        watchdog?.cancel()
        showJob?.cancel()
        showJob = null
        activity.lifecycleScope.launch {
            activity.lifecycle.withResumed {
                if (destroyed) return@withResumed
                val action = continuation.takeIf {
                    controller?.currentBackStackEntry === origin &&
                        !activity.supportFragmentManager.isStateSaved
                }
                continuation = null
                activeTicket = null
                origin = null
                controller = null
                hideLoading()
                blockedBack?.remove()
                blockedBack = null
                showingInter?.close()
                showingInter = null
                transitionGate.release(ticket)
                action?.invoke()
            }
        }
    }

    private fun isWithinTimeInterval(): Boolean {
        val interval = timeIntervalMillis()
        if (interval <= 0L || lastInterShownAtElapsedMs <= 0L) return false
        return (elapsedRealtime() - lastInterShownAtElapsedMs) < interval
    }

    private fun showLoading() {
        if (destroyed || activity.isFinishing || activity.isDestroyed) return
        if (loadingDialog?.isShowing == true) return
        loadingDialog =
            AdLoadingDialog(activity).also {
                it.setOwnerActivity(activity)
                it.show()
            }
    }

    private fun hideLoading() {
        runCatching { loadingDialog?.dismiss() }
        loadingDialog = null
    }

    override fun onDestroy(owner: LifecycleOwner) {
        destroyed = true
        transitionGate.cancel()
        watchdog?.cancel()
        showJob?.cancel()
        showJob = null
        continuation = null
        origin = null
        controller = null
        interGeneration++
        blockedBack?.remove()
        interRequest?.close()
        cachedInter?.close()
        showingInter?.close()
        hideLoading()
    }
}
