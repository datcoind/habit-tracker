package com.example.base.ui.fragments.splash

import android.annotation.SuppressLint
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.ads.sdk.core.UmpManager
import com.ads.sdk.core.api.AdSplashControl
import com.ads.sdk.core.api.AppResumeAdControl
import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.AOACallBack
import com.ads.sdk.core.callback.SplashAdCallback
import com.ads.sdk.core.impl.AdSdkManager
import com.example.base.MyApplication
import com.example.base.R
import com.example.base.ads.AdUnit
import com.example.base.ads.AdsConfigManager
import com.example.base.ads.AdsEligibility
import com.example.base.ads.loadAndShowBanner
import com.example.base.ads.preloadNative
import com.example.base.ads.toAppOpenConfig
import com.example.base.ads.toSplashConfig
import com.example.base.databinding.FragmentSplashBinding
import com.example.base.firebase.RemoteConfigCache
import com.example.base.firebase.RemoteConfigManager
import com.example.base.firebase.RemoteConfigState
import com.example.base.firebase.TrackEvent
import com.example.base.ui.base.storage.AppPrefers
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.navigation.navigateHome
import com.example.base.ui.navigation.navigateTo
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.LoadAdError
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.cancellation.CancellationException

class SplashFragment : BaseFragment<FragmentSplashBinding>() {
    private val isNextActivity = AtomicBoolean(false)
    private val isLoadNativeLanguage = AtomicBoolean(false)
    private var splashJob: Job? = null

    companion object {

        @SuppressLint("StaticFieldLeak")
        var appResumeAdControl: AppResumeAdControl? = null
    }

    override fun onBackPressed() = Unit

    override fun getViewBinding(): FragmentSplashBinding {
        return FragmentSplashBinding.inflate(layoutInflater)
    }

    override fun initView() {
        super.initView()
        enableBackPressed = true
        isNextActivity.set(false)
        isLoadNativeLanguage.set(false)
        binding.tvName.startGradientFade()
        TrackEvent.logViewEventOncePerSession(
            TrackEvent.Event.SPLASH_VIEW,
            TrackEvent.Event.SPLASH_SS_VIEW,
            isSession2 = !AppPrefers.firstOpen
        )
    }

    override fun addObservers() {
        super.addObservers()

        splashJob?.cancel()
        AdsEligibility.setConsentAllowed(false)
        splashJob = viewLifecycleOwner.lifecycleScope.launch {
            try {
                coroutineScope {
                    // Task 1: Chờ Remote Config hoàn tất
                    val remoteConfigDeferred = async {
                        RemoteConfigManager.observe().first { state ->
                            state !is RemoteConfigState.Loading
                        }
                    }

                    // Task 2: Chạy UMP song song với Remote Config
                    val umpDeferred = async {
                        awaitUmpConsent()
                    }

                    // Chờ cả hai tác vụ hoàn tất
                    remoteConfigDeferred.await()
                    val canRequestAds = umpDeferred.await()
                    AdsEligibility.setConsentAllowed(canRequestAds)

                    when {
                        canRequestAds -> {
                            initAds()
                        }

                        else -> {
                            nextActivity()
                        }
                    }
                }
            } catch (e: CancellationException) {
                // Fragment bị hủy hoặc coroutine bị cancel.
                throw e
            } catch (e: Exception) {
                nextActivity()
            }
        }
    }

    private suspend fun awaitUmpConsent(): Boolean = suspendCancellableCoroutine { continuation ->

        val completed = AtomicBoolean(false)

        fun complete(canRequestAds: Boolean) {
            if (!completed.compareAndSet(false, true)) return

            if (continuation.isActive) {
                continuation.resume(canRequestAds) { _, _, _ ->
                    // Coroutine bị cancel trong lúc bàn giao kết quả.
                }
            }
        }

        UmpManager.getInstance(requireActivity()).init(object : UmpManager.CallbackUmp {
            override fun onConsentGathered(canRequestAds: Boolean) {
                complete(canRequestAds)
            }

            override fun onConsentUpdateError(error: String, canRequestAds: Boolean) {
                complete(canRequestAds)
            }
        })
    }

    private fun initAds() {
        context?.let { ctx ->
            AdSdkManager.INSTANCE.initAdmob(ctx)
        }
        // Preload Native Language ngay khi đã đáp ứng
        initNativeLanguage()

        // Tiếp tục request quảng cáo Splash.
        initBanner()
        initInter()
        initAppOpenResume()

    }

    private fun initBanner() {
        loadAndShowBanner(AdUnit.BANNER_SPLASH, binding.flContainerAd)
    }

    private fun initInter() {
        activity?.let { act ->
            val interConfig = AdsConfigManager.getInterstitial(AdUnit.INTER_SPLASH)
            val aoaConfig = AdsConfigManager.getAppOpenAds(AdUnit.APP_OPEN)
            val adConfig = interConfig.toSplashConfig(
                appOpenConfig = aoaConfig,
                timeout = RemoteConfigCache.timeoutSplash,
                isShowInter = RemoteConfigCache.isShowInterSplash
            )
            val adSplashControl = AdSplashControl(
                activity = act,
                lifecycleOwner = viewLifecycleOwner,
                config = adConfig,
                adCallback = object : SplashAdCallback {
                    override fun onAdClose() {
                        nextActivity()
                    }

                    override fun onAdShowed() {
                        TrackEvent.logEventOncePerSession(TrackEvent.Event.INTER_SPLASH_VIEW)
                    }

                    override fun onAdLoaded(data: ContentAd) {}
                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {}
                    override fun onAdClicked() {}
                    override fun onAdImpression() {}

                    override fun onAdFailedToShow(adError: AdError) {
                        nextActivity()
                    }
                })
            adSplashControl.requestAds()
        }

    }

    private fun initNativeLanguage() {
        if (!AppPrefers.firstOpen && !RemoteConfigCache.isShowLanguageScreenReopen) {
            return
        }

        if (isLoadNativeLanguage.getAndSet(true)) {
            return
        }

        preloadNative(AdUnit.NATIVE_LANGUAGE, R.layout.layout_native_large)
    }

    private fun initAppOpenResume() {
        val appResumeConfig =
            AdsConfigManager.getAppOpenAds(AdUnit.APP_RESUME).toAppOpenConfig(mutableListOf())
        appResumeAdControl?.onClearData()
        appResumeAdControl = null
        appResumeAdControl = AppResumeAdControl(
            application = MyApplication.instance,
            lifecycleOwner = ProcessLifecycleOwner.get(),
            config = appResumeConfig,
            adCallback = object : AOACallBack {
                override fun onAppOpenAdShow() = Unit
                override fun onAppOpenAdClose() = Unit
                override fun onAdLoaded(data: ContentAd) = Unit
                override fun onAdFailedToLoad(loadAdError: LoadAdError) = Unit
                override fun onAdClicked() = Unit
                override fun onAdImpression() = Unit
                override fun onAdFailedToShow(adError: AdError) = Unit
            }
        )
    }

    private fun nextActivity() {
        if (!isNextActivity.compareAndSet(false, true)) {
            return
        }

        if (!isAdded || view == null) {
            return
        }

        MyApplication.instance.startupInitialized = true
        when {
            AppPrefers.firstOpen || RemoteConfigCache.isShowLanguageScreenReopen -> {
                navigateTo(R.id.languageFragment, replaceCurrent = true)
            }

            else -> {
                navigateHome()
            }
        }
    }

    override fun onDestroyView() {
        splashJob?.cancel()
        splashJob = null
        super.onDestroyView()
    }
}
