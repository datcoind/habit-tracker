package com.example.base.ui.fragments.onboarding

import com.bumptech.glide.Glide
import com.example.base.R
import com.example.base.ads.AdUnit
import com.example.base.ads.AdsConfigManager
import com.example.base.ads.preloadNative
import com.example.base.databinding.FragmentOnboardingChildBinding
import com.example.base.firebase.RemoteConfigCache
import com.example.base.ui.base.extension.goneView
import com.example.base.ui.base.extension.invisibleView
import com.example.base.ui.base.extension.setTextById
import com.example.base.ui.base.ui.BaseFragment


class Onboarding2Fragment : BaseFragment<FragmentOnboardingChildBinding>() {
    private var firstResume = true

    override fun getViewBinding(): FragmentOnboardingChildBinding {
        return FragmentOnboardingChildBinding.inflate(layoutInflater)
    }

    override fun initView() {
        super.initView()
        firstResume = true
        (parentFragment as? OnboardingFragment)?.configButtonNext(binding.tvNext)

        Glide.with(this).load(R.mipmap.ic_launcher).into(binding.ivThumb)
        binding.tvTitle.setTextById(R.string.text_title_onboarding_2)
        binding.tvContent.setTextById(R.string.text_des_onboarding_2)

        if (RemoteConfigCache.enableAds && com.ads.sdk.core.impl.AdmobManager.enableAds) {
            binding.flContainerAd.invisibleView()
        } else {
            binding.flContainerAd.goneView()
        }
    }

    override fun addEvent() {
        super.addEvent()
        binding.tvNext.setOnClickListener {
            (parentFragment as? OnboardingFragment)?.onNextPage()
        }
    }

    override fun onResume() {
        super.onResume()
        if (firstResume) {
            initAds()
            firstResume = false
            return
        }
    }

    private fun initAds() {
        // load native onboarding fullscreen
        val config = AdsConfigManager.getConfigAds().configScreenOnboarding.pagerOnboard
        if (config.onboardNativeFull) {
            preloadNative(AdUnit.NATIVE_OB_23_FULL, R.layout.layout_native_full)
        }
    }
}