package com.example.base.ui.fragments.habit.splash

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.base.MyApplication
import com.example.base.R
import com.example.base.ads.AdUnit
import com.example.base.ads.preloadNative
import com.example.base.ads.startup.SplashAds
import com.example.base.databinding.FragmentHabitSplashBinding
import com.example.base.firebase.RemoteConfigCache
import com.example.base.firebase.TrackEvent
import com.example.base.ui.activities.MainActivity
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.navigation.navigateTo
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class HabitSplashFragment : BaseFragment<FragmentHabitSplashBinding>() {
    private val model: HabitSplashViewModel by viewModel()
    private val ads: SplashAds by inject()
    private var request: AutoCloseable? = null
    private var interstitial: SplashAds.Interstitial? = null
    private var activeAttempt = -1
    private var navigating = false
    private var nativePreloadStarted = false

    override fun getViewBinding() = FragmentHabitSplashBinding.inflate(layoutInflater)

    override fun initView() {
        enableBackPressed = true
        navigating = false
        nativePreloadStarted = false
        TrackEvent.logViewEventOncePerSession(
            TrackEvent.Event.SPLASH_VIEW, TrackEvent.Event.SPLASH_SS_VIEW,
            isSession2 = model.onboardingFinished
        )
    }

    override fun onBackPressed() = Unit

    override fun onResume() {
        super.onResume()
        if (model.beginConsent()) {
            try {
                ads.gatherConsent(requireActivity(), model::onConsentResult)
            } catch (_: Exception) {
                model.onConsentResult(false)
            }
        }
    }

    override fun addObservers() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                model.state.collect(::render)
            }
        }
    }

    private fun render(state: SplashUiState) {
        if (state.remoteReady && state.consentReady && !nativePreloadStarted) {
            nativePreloadStarted = true
            val showLanguage = if (model.onboardingFinished) {
                RemoteConfigCache.isShowLanguageScreenReopen
            } else {
                RemoteConfigCache.isShowLanguageScreen
            }
            if (showLanguage) {
                preloadNative(AdUnit.NATIVE_LANGUAGE, R.layout.layout_native_large)
            } else if (!model.onboardingFinished) {
                (activity as? MainActivity)?.preloadIntroNative(firstOpen = true)
            }
        }
        binding.streak.text = if (state.streak > 0) resources.getQuantityString(
            R.plurals.splash_streak, state.streak, state.streak
        ) else getString(R.string.splash_build_habits)
        binding.weekSummary.text = resources.getQuantityString(
            R.plurals.splash_week_check_ins, state.weekCheckIns, state.weekCheckIns
        )
        binding.loading.contentDescription = getString(
            when (state.stage) {
                SplashStage.PREPARING -> R.string.splash_preparing
                SplashStage.LOADING_AD, SplashStage.AD_READY, SplashStage.REQUESTING_SHOW -> R.string.splash_loading_ad
                else -> R.string.splash_preparing
            }
        )
        when (state.stage) {
            SplashStage.LOADING_AD -> load(state.attempt)
            SplashStage.AD_READY -> if (model.claimShow(state.attempt)) {
                try {
                    if (interstitial?.show(requireActivity()) != true) model.onFailure(state.attempt)
                } catch (_: Exception) {
                    model.onFailure(state.attempt)
                }
            }

            SplashStage.COMPLETE -> next()
            else -> Unit
        }
    }

    private fun load(attempt: Int) {
        if (activeAttempt == attempt) return
        activeAttempt = attempt
        releaseAd()
        val retainedModel = model
        try {
            val pending = ads.loadInterstitial(
                requireActivity(),
                viewLifecycleOwner,
                object : SplashAds.Events {
                    override fun onLoaded(ad: SplashAds.Interstitial) {
                        if (!isBindingActive || retainedModel.state.value.attempt != attempt ||
                            retainedModel.state.value.stage != SplashStage.LOADING_AD
                        ) {
                            ad.close()
                            return
                        }
                        interstitial = ad
                        if (!retainedModel.onLoaded(attempt)) {
                            interstitial = null
                            ad.close()
                        }
                    }

                    override fun onOpened() {
                        retainedModel.onOpened(attempt)
                        TrackEvent.logEventOncePerSession(TrackEvent.Event.INTER_SPLASH_VIEW)
                    }

                    override fun onClosed() = retainedModel.onClosed(attempt)
                    override fun onFailure() = retainedModel.onFailure(attempt)
                })
            if (retainedModel.state.value.stage == SplashStage.COMPLETE) pending.close()
            else request = pending
        } catch (_: Exception) {
            retainedModel.onFailure(attempt)
        }
    }

    private fun next() {
        if (navigating) return
        releaseAd()
        if (!model.onboardingFinished) {
            if (RemoteConfigCache.isShowLanguageScreen) {
                navigateTo(R.id.languageFragment, replaceCurrent = true) {
                    navigating = true
                    MyApplication.instance.startupInitialized = true
                }
            } else {
                navigateTo(R.id.introFragment, replaceCurrent = true) {
                    navigating = true
                    MyApplication.instance.startupInitialized = true
                }
            }
        } else {
            if (RemoteConfigCache.isShowLanguageScreenReopen) {
                navigateTo(R.id.languageFragment, replaceCurrent = true) {
                    navigating = true
                    MyApplication.instance.startupInitialized = true
                }
            } else {
                navigateTo(R.id.habitHomeFragment, replaceCurrent = true) {
                    navigating = true
                    MyApplication.instance.startupInitialized = true
                }
            }
        }
    }

    private fun releaseAd() {
        request?.close()
        request = null
        interstitial?.close()
        interstitial = null
    }

    override fun onDestroyView() {
        model.detachAdAttempt(activeAttempt)
        releaseAd()
        activeAttempt = -1
        super.onDestroyView()
    }
}
