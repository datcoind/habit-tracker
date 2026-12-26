package com.example.base.ui.fragments.splash

import androidx.lifecycle.lifecycleScope
import com.ads.network.switching.AdEvents
import com.ads.network.switching.AdFailure
import com.ads.network.switching.AdFormat
import com.ads.network.switching.AdLoadListener
import com.ads.network.switching.AdRequestCancellation
import com.ads.network.switching.LoadedAd
import com.example.base.MyApplication
import com.example.base.R
import com.example.base.ads.AdUnit
import com.example.base.ads.AdsConfigManager
import com.example.base.ads.AdsEligibility
import com.example.base.ads.loadAndShowBanner
import com.example.base.ads.network.AppNetworkAds
import com.example.base.ads.preloadNative
import com.example.base.databinding.FragmentSplashBinding
import com.example.base.firebase.RemoteConfigCache
import com.example.base.firebase.RemoteConfigManager
import com.example.base.firebase.RemoteConfigState
import com.example.base.ui.base.storage.AppPrefers
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.navigation.navigateHome
import com.example.base.ui.navigation.navigateTo
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.android.ext.android.inject

class SplashFragment : BaseFragment<FragmentSplashBinding>() {
    private val ads: AppNetworkAds by inject()

    private var completed = false

    override fun getViewBinding() = FragmentSplashBinding.inflate(layoutInflater)

    override fun initView() {
        enableBackPressed = true
        completed = false
        binding.tvName.startGradientFade()
    }

    override fun onBackPressed() = Unit

    override fun addObservers() {
        RemoteConfigManager.init(requireContext().applicationContext)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val allowed = coroutineScope {
                    val remote = async {
                        withTimeoutOrNull(15_000) {
                            RemoteConfigManager.observe().first { it !is RemoteConfigState.Loading }
                        }
                    }
                    val consent = async {
                        withTimeoutOrNull(35_000) {
                            suspendCancellableCoroutine<Boolean> { c ->
                                ads.gatherConsent(requireActivity()) {
                                    if (c.isActive) c.resume(it)
                                }
                            }
                        } ?: false
                    }
                    remote.await()
                    consent.await()
                }
                AdsEligibility.setConsentAllowed(allowed)
                if (!allowed || !AdsEligibility.enabled || !ads.selection.value.enabled) {
                    next()
                    return@launch
                }
                preloadNative(AdUnit.NATIVE_LANGUAGE, R.layout.layout_native_large)
                loadAndShowBanner(AdUnit.BANNER_SPLASH, binding.flContainerAd)
                val inter = RemoteConfigCache.isShowInterSplash
                val unit = if (inter) AdUnit.INTER_SPLASH else AdUnit.APP_OPEN
                val ids =
                    if (inter) AdsConfigManager.getInterstitial(unit).adIds
                    else AdsConfigManager.getAppOpenAds(unit).adIds
                val enabled =
                    if (inter) AdsConfigManager.getInterstitial(unit).isShow
                    else AdsConfigManager.getAppOpenAds(unit).isShow
                if (!enabled) {
                    next()
                    return@launch
                }
                var request: AdRequestCancellation? = null
                val watchdog = launch {
                    delay(RemoteConfigCache.timeoutSplash)
                    request?.cancel()
                    next()
                }
                request =
                    ads.load(
                        requireActivity(),
                        viewLifecycleOwner,
                        ads.placement(
                            unit.unitName,
                            if (inter) AdFormat.INTERSTITIAL else AdFormat.APP_OPEN,
                            ids,
                        ),
                        object : AdEvents {
                            override fun onOpened() {
                                watchdog.cancel()
                            }

                            override fun onClosed() = next()

                            override fun onShowFailed(failure: AdFailure) = next()
                        },
                        object : AdLoadListener {
                            override fun onLoaded(ad: LoadedAd) {
                                if (!ad.show(requireActivity())) next()
                            }

                            override fun onFailure(failure: AdFailure) = next()
                        },
                    )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                next()
            }
        }
    }

    private fun next() {
        if (completed || !isBindingActive) return
        completed = true
        MyApplication.instance.startupInitialized = true
        if (AppPrefers.firstOpen || RemoteConfigCache.isShowLanguageScreenReopen)
            navigateTo(
                R.id.languageFragment,
                replaceCurrent = true,
            )
        else navigateHome()
    }
}
