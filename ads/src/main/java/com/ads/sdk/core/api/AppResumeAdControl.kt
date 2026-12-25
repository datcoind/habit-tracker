package com.ads.sdk.core.api

import android.app.Activity
import android.app.Application
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.os.PowerManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.ads.sdk.core.api.config.AOAConfig
import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.AOACallBack
import com.ads.sdk.core.impl.AdmobManager
import com.ads.sdk.core.impl.AppOpenAdManager
import com.ads.sdk.views.LoadingAdsDialog
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.LoadAdError
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class AppResumeAdControl(
    private val application: Application,
    private val lifecycleOwner: LifecycleOwner,
    private val config: AOAConfig,
    private val appOpenAdManager: AppOpenAdManager = AppOpenAdManager(config = config),
    private val adCallback: AOACallBack
) : DefaultLifecycleObserver, Application.ActivityLifecycleCallbacks {

    companion object {
        private const val TAG = "AppResumeAdControl"
        private const val DELAY_SHOW_AD = 500L
    }

    private var loadingDialog: LoadingAdsDialog? = null
    private var showJob: Job? = null
    private var showGeneration = 0L
    private var isCleared = false
    private var resumedActivity: Activity? = null
    private var isProcessForeground = false
    private var pendingResumeAd = false
    private var isAppInBackground = false
    private var skipNextResumeAd = false
    private var isFirstLaunch = true

    // An Activity can be resumed behind keyguard. Retry when the device actually unlocks.
    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_USER_PRESENT) tryShowPendingResumeAd()
        }
    }

    init {
        appOpenAdManager.registerListener(createAdCallback())
        ContextCompat.registerReceiver(
            application, unlockReceiver, IntentFilter(Intent.ACTION_USER_PRESENT),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        application.registerActivityLifecycleCallbacks(this)
        lifecycleOwner.lifecycle.addObserver(this)
    }

    /** Call before opening a browser, store or another external app. */
    fun notifyExternalNavigation() {
        skipNextResumeAd = true
        pendingResumeAd = false
        cancelPendingShow()
    }

    fun onClearData() {
        if (isCleared) return
        isCleared = true
        pendingResumeAd = false
        resumedActivity = null
        cancelPendingShow()
        appOpenAdManager.clearData()
        application.unregisterReceiver(unlockReceiver)
        application.unregisterActivityLifecycleCallbacks(this)
        lifecycleOwner.lifecycle.removeObserver(this)
    }

    override fun onStart(owner: LifecycleOwner) {
        if (isCleared) return
        isProcessForeground = true
        if (isFirstLaunch) {
            isFirstLaunch = false
            return
        }
        if (!isAppInBackground) return
        isAppInBackground = false
        if (skipNextResumeAd || AdmobManager.isAdClicked()) {
            skipNextResumeAd = false
            AdmobManager.resetAdClicked()
            pendingResumeAd = false
            return
        }
        // Process ON_START may precede Activity.onResume. Keep this opportunity pending.
        pendingResumeAd = true
        tryShowPendingResumeAd()
    }

    override fun onStop(owner: LifecycleOwner) {
        if (isCleared) return
        isProcessForeground = false
        pendingResumeAd = false
        isAppInBackground = true
        cancelPendingShow()
        appOpenAdManager.loadAd(application)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityResumed(activity: Activity) {
        if (isCleared) return
        resumedActivity = activity
        tryShowPendingResumeAd()
    }

    override fun onActivityPaused(activity: Activity) {
        if (resumedActivity === activity) {
            resumedActivity = null
            // SDK ad Activities pause the host after the ad has been handed over.
            if (!appOpenAdManager.isShowingAd) cancelPendingShow()
        }
    }

    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) {
        if (resumedActivity === activity) {
            resumedActivity = null
            cancelPendingShow()
        }
    }

    private fun isDeviceReady(): Boolean {
        val power = application.getSystemService(PowerManager::class.java)
        val keyguard = application.getSystemService(KeyguardManager::class.java)
        return power?.isInteractive != false && keyguard?.isKeyguardLocked != true
    }

    private fun tryShowPendingResumeAd() {
        if (isCleared || !pendingResumeAd || !isProcessForeground || showJob?.isActive == true) return
        val activity = resumedActivity ?: return
        if (!isDeviceReady()) {
            Log.d(TAG, "Wait for screen unlock before showing resume ad")
            return
        }
        if (!canShowAppResume(activity)) {
            pendingResumeAd = false
            return
        }
        if (!appOpenAdManager.isAdAvailable()) {
            // Do not block the app or show an ad later, after the user has resumed using it.
            pendingResumeAd = false
            appOpenAdManager.loadAd(application)
            Log.d(TAG, "Skip resume: no cached ad; preload for the next return")
            return
        }
        showAppResumeAd(activity)
    }

    private fun canShowAppResume(activity: Activity): Boolean {
        return !isCleared && config.isShow && AdmobManager.enableAds &&
                isProcessForeground && resumedActivity === activity && isDeviceReady() &&
                !activity.isFinishing && !activity.isDestroyed &&
                !AdmobManager.isShowingFullscreenAd() &&
                config.listClassInValid.none { it.isInstance(activity) }
    }

    private fun showAppResumeAd(activity: Activity) {
        val generation = ++showGeneration
        showJob = lifecycleOwner.lifecycleScope.launch {
            var handedToSdk = false
            try {
                if (!canShowAppResume(activity) || !showLoading(activity)) return@launch
                delay(DELAY_SHOW_AD.milliseconds)
                if (!canShowAppResume(activity) ||
                    !lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
                ) return@launch
                pendingResumeAd = false
                handedToSdk = appOpenAdManager.showAdIfAvailable(activity, createAdCallback())
                if (!handedToSdk) Log.d(TAG, "Resume ad was not handed to SDK; dismiss loading")
            } finally {
                if (generation == showGeneration) {
                    if (!handedToSdk) dismissLoading()
                    showJob = null
                }
            }
        }
    }

    private fun createAdCallback(): AOACallBack = object : AOACallBack {
        override fun onAppOpenAdShow() {
            if (isCleared) return
            pendingResumeAd = false
            dismissLoading()
            AdmobManager.onFullscreenAdShow()
            adCallback.onAppOpenAdShow()
        }

        override fun onAppOpenAdClose() {
            if (isCleared) return
            AdmobManager.markSkipNextResumeRefresh()
            AdmobManager.onFullscreenAdDismiss()
            dismissLoading()
            adCallback.onAppOpenAdClose()
        }

        override fun onAdLoaded(data: ContentAd) {
            if (!isCleared) adCallback.onAdLoaded(data)
        }

        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
            if (isCleared) return
            dismissLoading()
            adCallback.onAdFailedToLoad(loadAdError)
        }

        override fun onAdClicked() {
            if (isCleared) return
            skipNextResumeAd = true
            adCallback.onAdClicked()
        }

        override fun onAdImpression() {
            if (!isCleared) adCallback.onAdImpression()
        }

        override fun onAdFailedToShow(adError: AdError) {
            if (isCleared) return
            dismissLoading()
            Log.e(TAG, "Resume ad failed to show: ${adError.code} ${adError.message}")
            adCallback.onAdFailedToShow(adError)
        }
    }

    private fun showLoading(activity: Activity): Boolean {
        return try {
            if (loadingDialog?.isShowing != true) {
                loadingDialog = LoadingAdsDialog(activity)
                loadingDialog?.show()
            }
            true
        } catch (error: Exception) {
            Log.e(TAG, "Cannot show resume loading: ${error.message}")
            dismissLoading()
            false
        }
    }

    private fun cancelPendingShow() {
        showGeneration++
        showJob?.cancel()
        showJob = null
        dismissLoading()
    }

    private fun dismissLoading() {
        runCatching { loadingDialog?.dismiss() }
        loadingDialog = null
    }
}
