package com.ads.sdk.core.api

import android.app.Activity
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.ads.sdk.core.api.config.RewardConfig
import com.ads.sdk.core.api.model.AdState
import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.RewardCallBack
import com.ads.sdk.core.impl.AdSdkManager
import com.ads.sdk.core.impl.AdmobManager
import com.ads.sdk.views.LoadingAdsDialog
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class RewardAdControl private constructor(
    private val adPlacement: String,
    private var config: RewardConfig
) {
    companion object {
        private const val DELAY_SHOW_AD = 500L
        private val instances = mutableMapOf<String, RewardAdControl>()

        @Synchronized
        fun getInstance(adPlacement: String, config: RewardConfig): RewardAdControl {
            return instances.getOrPut(adPlacement) { RewardAdControl(adPlacement, config) }
                .apply { updateConfig(config) }
        }
    }

    private var adState: AdState = AdState.None
    private var rewardAd: ContentAd? = null
    private var requestGeneration = 0L
    private val pendingLoadCallbacks = mutableListOf<RewardCallBack>()
    private var loadingDialog: LoadingAdsDialog? = null
    private var showJob: Job? = null
    private var showGeneration = 0L
    private var isShowingAd = false
    private var handedToSdk = false
    private var showOwner: LifecycleOwner? = null
    private var showObserver: DefaultLifecycleObserver? = null

    private fun updateConfig(newConfig: RewardConfig) {
        val changed = config.adIds != newConfig.adIds || config.isShow != newConfig.isShow
        config = newConfig
        if (changed) clearRequest()
    }

    fun requestRewardAds(activity: Activity, adCallBack: RewardCallBack) {
        if (!canRequestAds() || activity.isFinishing || activity.isDestroyed) {
            adCallBack.onAdFailedToLoad(loadError("Reward ads disabled or Activity unavailable"))
            return
        }
        if (isShowingAd) {
            adCallBack.onAdFailedToLoad(loadError("Reward ad is showing"))
            return
        }
        rewardAd?.let { ad ->
            if (adState is AdState.Loaded) {
                adCallBack.onAdLoaded(ad)
                return
            }
        }
        pendingLoadCallbacks.add(adCallBack)
        if (adState == AdState.Loading) return
        val generation = ++requestGeneration
        adState = AdState.Loading
        val ids = config.adIds.map(String::trim).filter(String::isNotEmpty).distinct()
        requestSequentially(activity, ids, 0, generation)
    }

    private fun requestSequentially(
        activity: Activity,
        ids: List<String>,
        index: Int,
        generation: Long
    ) {
        if (generation != requestGeneration) return
        if (!canRequestAds() || activity.isFinishing || activity.isDestroyed || index >= ids.size) {
            adState = AdState.Fail
            val callbacks = pendingLoadCallbacks.toList()
            pendingLoadCallbacks.clear()
            val error = loadError("All reward ads failed or request is no longer eligible")
            callbacks.forEach { it.onAdFailedToLoad(error) }
            return
        }
        Log.d("RewardAdControl", "Request reward: $adPlacement index=$index")
        AdSdkManager.INSTANCE.requestRewardAd(activity, ids[index], object : RewardCallBack {
            override fun onAdLoaded(data: ContentAd) {
                if (generation != requestGeneration) return
                if (!canRequestAds() || activity.isFinishing || activity.isDestroyed) {
                    clearRequest()
                    return
                }
                rewardAd = data
                adState = AdState.Loaded(data)
                val callbacks = pendingLoadCallbacks.toList()
                pendingLoadCallbacks.clear()
                callbacks.forEach { it.onAdLoaded(data) }
            }

            override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                if (generation == requestGeneration) requestSequentially(
                    activity,
                    ids,
                    index + 1,
                    generation
                )
            }

            override fun onRewardShow() = Unit
            override fun onAdImpression() = Unit
            override fun onAdClose() = Unit
            override fun onAdClicked() = Unit
            override fun onUserEarnedReward(rewardItem: RewardItem?) = Unit
            override fun onAdFailedToShow(adError: AdError) = Unit
        })
    }

    fun forceShowRewardAd(
        activity: Activity,
        lifecycleOwner: LifecycleOwner,
        adCallBack: RewardCallBack
    ) {
        // Reserve synchronously so repeated calls cannot consume the same SDK ad.
        if (isShowingAd || AdmobManager.isShowingFullscreenAd()) return
        if (!isHostResumed(activity, lifecycleOwner)) return
        if (!canRequestAds()) {
            notifyShowFail(adCallBack, "Reward ads disabled")
            return
        }
        val ad = rewardAd
        if (ad == null || adState !is AdState.Loaded) {
            notifyShowFail(adCallBack, "Reward ad unavailable")
            return
        }
        val generation = ++showGeneration
        isShowingAd = true
        handedToSdk = false
        rewardAd = null
        adState = AdState.Showed
        AdmobManager.onFullscreenAdShow()
        showOwner = lifecycleOwner
        showObserver = object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                if (generation == showGeneration) dismissLoading()
            }
        }.also { lifecycleOwner.lifecycle.addObserver(it) }
        val operation = lifecycleOwner.lifecycleScope.launch(Dispatchers.Main.immediate) {
            try {
                showLoading(activity)
                delay(DELAY_SHOW_AD.milliseconds)
                if (!isHostResumed(activity, lifecycleOwner) || !canRequestAds()) return@launch
                handedToSdk = true
                showRewardAd(activity, lifecycleOwner, ad, adCallBack, generation)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (finishShow(generation) && isHostResumed(activity, lifecycleOwner)) {
                    notifyShowFail(adCallBack, error.message ?: "Show reward failed")
                }
            } finally {
                if (generation == showGeneration) {
                    if (!handedToSdk) finishShow(generation)
                    showJob = null
                }
            }
        }
        if (generation == showGeneration) showJob = operation.takeIf { it.isActive }
    }

    private fun showRewardAd(
        activity: Activity,
        owner: LifecycleOwner,
        ad: ContentAd,
        callback: RewardCallBack,
        generation: Long
    ) {
        var completed = false
        var earned = false
        fun active() = generation == showGeneration && !completed
        fun canNotify() = owner.lifecycle.currentState != Lifecycle.State.DESTROYED &&
                !activity.isFinishing && !activity.isDestroyed

        fun complete(): Boolean {
            if (!active()) return false
            completed = true
            return finishShow(generation)
        }
        AdSdkManager.INSTANCE.showRewardAd(activity, ad, object : RewardCallBack {
            override fun onRewardShow() {
                if (!active()) return
                dismissLoading()
                if (canNotify()) callback.onRewardShow()
            }

            override fun onAdImpression() {
                if (active() && canNotify()) callback.onAdImpression()
            }

            override fun onAdClose() {
                if (complete() && canNotify()) callback.onAdClose()
            }

            override fun onAdFailedToShow(adError: AdError) {
                if (complete() && canNotify()) callback.onAdFailedToShow(adError)
            }

            override fun onUserEarnedReward(rewardItem: RewardItem?) {
                // Earned rewards must survive a view recreation, and must be delivered once.
                if (!earned) {
                    earned = true
                    callback.onUserEarnedReward(rewardItem)
                }
            }

            override fun onAdClicked() {
                if (active() && canNotify()) callback.onAdClicked()
            }

            override fun onAdLoaded(data: ContentAd) = Unit
            override fun onAdFailedToLoad(loadAdError: LoadAdError) = Unit
        })
    }

    fun clearRequest() {
        requestGeneration++
        pendingLoadCallbacks.clear()
        rewardAd = null
        // A displayed SDK ad still owns its fullscreen reservation until close/failure.
        if (!handedToSdk) {
            val generation = showGeneration
            showJob?.cancel()
            showJob = null
            finishShow(generation)
        }
        if (!isShowingAd) adState = AdState.None
    }

    private fun finishShow(generation: Long): Boolean {
        if (generation != showGeneration || !isShowingAd) return false
        dismissLoading()
        showObserver?.let { showOwner?.lifecycle?.removeObserver(it) }
        showObserver = null
        showOwner = null
        isShowingAd = false
        handedToSdk = false
        adState = AdState.None
        AdmobManager.onFullscreenAdDismiss()
        return true
    }

    private fun canRequestAds() = config.isShow && AdmobManager.enableAds

    private fun isHostResumed(activity: Activity, owner: LifecycleOwner) =
        !activity.isFinishing && !activity.isDestroyed &&
                owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

    private fun loadError(message: String) = LoadAdError(99, message, "REWARD", null, null)

    private fun notifyShowFail(callback: RewardCallBack, message: String) {
        // Rejection never releases another placement's fullscreen reservation.
        callback.onAdFailedToShow(AdError(1999, message, "REWARD"))
    }

    private fun showLoading(activity: Activity) {
        dismissLoading()
        loadingDialog = LoadingAdsDialog(activity).also { it.setOwnerActivity(activity); it.show() }
    }

    private fun dismissLoading() {
        runCatching { loadingDialog?.dismiss() }
        loadingDialog = null
    }
}
