package com.example.base.ui.fragments.onboarding


import com.bumptech.glide.Glide
import com.example.base.R
import com.example.base.ads.AdUnit
import com.example.base.ads.AdsConfigManager
import com.example.base.ads.preloadNative
import com.example.base.ads.showNative
import com.example.base.databinding.FragmentOnboardingChildBinding
import com.example.base.ui.base.extension.setTextById
import com.example.base.ui.base.extension.visibleView
import com.example.base.ui.base.ui.BaseFragment


class Onboarding1Fragment : BaseFragment<FragmentOnboardingChildBinding>() {
    private var firstResume = true

    override fun getViewBinding(): FragmentOnboardingChildBinding {
        return FragmentOnboardingChildBinding.inflate(layoutInflater)
    }

    override fun initView() {
        super.initView()
        firstResume = true
        (parentFragment as? OnboardingFragment)?.configButtonNext(binding.tvNext)

        Glide.with(this).load(R.mipmap.ic_launcher).into(binding.ivThumb)
        binding.tvTitle.setTextById(R.string.text_title_onboarding_1)
        binding.tvContent.setTextById(R.string.text_des_onboarding_1)

        binding.flContainerAd.visibleView()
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
        showNative(AdUnit.NATIVE_OB_1, binding.flContainerAd, R.layout.layout_native_medium)

        // load native onboarding 3
        val config = AdsConfigManager.getConfigAds().configScreenOnboarding.pagerOnboard
        if (config.onboard3) {
            preloadNative(AdUnit.NATIVE_OB_3, R.layout.layout_native_medium)
        }
    }
}