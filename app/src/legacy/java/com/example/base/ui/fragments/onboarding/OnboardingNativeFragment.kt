package com.example.base.ui.fragments.onboarding

import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import com.ads.sdk.core.api.NativeAdControl
import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.NativeCallback
import com.example.base.R
import com.example.base.ads.AdUnit
import com.example.base.ads.loadAndShowNative
import com.example.base.databinding.FragmentOnboardingNativeBinding
import com.example.base.ui.base.ui.BaseFragment
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.LoadAdError
import kotlinx.coroutines.launch

class OnboardingNativeFragment : BaseFragment<FragmentOnboardingNativeBinding>() {
    private var session = NativeFullSession()
    private var firstResume = true

    override fun getViewBinding() = FragmentOnboardingNativeBinding.inflate(layoutInflater)

    override fun initView() {
        session = NativeFullSession()
        firstResume = true
    }

    override fun addEvent() {
        binding.tvClose.setOnClickListener { finishPage() }
    }

    override fun onResume() {
        super.onResume()
        if (!firstResume) return
        firstResume = false
        loadAndShowNative(
            AdUnit.NATIVE_OB_23_FULL, R.layout.layout_native_full,
            binding.flContainerAdFullscreen,
            binding.flContainerAdFullscreen.getChildAt(0) as? com.facebook.shimmer.ShimmerFrameLayout,
            object : NativeCallback {
                override fun populateNativeAd() = Unit

                override fun onAdLoaded(data: ContentAd) = Unit
                override fun onAdFailedToLoad(loadAdError: LoadAdError) = finishPage()
                override fun onAdFailedToShow(adError: AdError) = finishPage()
                override fun onAdClicked() = Unit
                override fun onAdImpression() = Unit
            }
        )
    }

    private fun finishPage() {
        if (session.finish()) leave()
    }

    private fun leave() {
        NativeAdControl.getInstance(AdUnit.NATIVE_OB_23_FULL.unitName).release()
        val owner = viewLifecycleOwnerLiveData.value ?: return
        owner.lifecycleScope.launch {
            // A late failure while this pager page is offscreen must not skip OB3.
            owner.lifecycle.withResumed {
                (parentFragment as? OnboardingFragment)?.openMain()
            }
        }
    }

    override fun onDestroyView() {
        session.finish()
        super.onDestroyView()
    }
}
