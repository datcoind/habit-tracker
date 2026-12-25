package com.example.base.ui.fragments.onboarding

import com.bumptech.glide.Glide
import com.example.base.R
import com.example.base.ads.AdUnit
import com.example.base.ads.showNative
import com.example.base.databinding.FragmentOnboardingChildBinding
import com.example.base.ui.base.extension.goneView
import com.example.base.ui.base.extension.setTextById
import com.example.base.ui.base.extension.visibleView
import com.example.base.ui.base.ui.BaseFragment


class Onboarding3Fragment : BaseFragment<FragmentOnboardingChildBinding>() {
    private var firstResume = true

    override fun getViewBinding(): FragmentOnboardingChildBinding {
        return FragmentOnboardingChildBinding.inflate(layoutInflater)
    }

    override fun initView() {
        super.initView()
        firstResume = true
        (parentFragment as? OnboardingFragment)?.configButtonNext(binding.tvNext)

        Glide.with(this).load(R.mipmap.ic_launcher).into(binding.ivThumb)
        binding.tvTitle.setTextById(R.string.text_title_onboarding_3)
        binding.tvContent.setTextById(R.string.text_des_onboarding_3)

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
        showNative(AdUnit.NATIVE_OB_3, binding.flContainerAd, R.layout.layout_native_medium)
    }
}