package com.example.base.ui.fragments.main

import com.example.base.R
import com.example.base.ads.AdUnit
import com.example.base.ads.loadAndShowBanner
import com.example.base.ads.loadInter
import com.example.base.ads.showNative
import com.example.base.databinding.FragmentMainBinding
import com.example.base.firebase.TrackEvent
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.navigation.navigateTo

class MainFragment : BaseFragment<FragmentMainBinding>() {
    override fun getViewBinding() = FragmentMainBinding.inflate(layoutInflater)

    override fun initView() {
        binding.btnPrivacy.visibility = if (
            com.ads.sdk.core.UmpManager.getInstance(requireActivity()).isPrivacyOptionsRequired()
        ) android.view.View.VISIBLE else android.view.View.GONE
        TrackEvent.logEventOncePerSession(TrackEvent.Event.MAIN_VIEW)
        loadInter(AdUnit.INTER_IN_APP)
        loadAndShowBanner(AdUnit.BANNER_HOME, binding.flBanner)
        showNative(AdUnit.NATIVE_HOME, binding.flNative, R.layout.layout_native_medium)
    }

    override fun addEvent() {
        binding.btnPrivacy.setOnClickListener {
            val host = requireActivity()
            com.ads.sdk.core.UmpManager.getInstance(host).showPrivacyOptionsForm {
                // Re-evaluate all placements/consent together after a privacy change.
                if (!host.isFinishing && !host.isDestroyed) {
                    com.example.base.ads.AdsEligibility.setConsentAllowed(false)
                    com.example.base.MyApplication.instance.startupInitialized = false
                    host.recreate()
                }
            }
        }
        binding.btnLanguage.setOnClickListener { navigateTo(R.id.languageSettingFragment) }
    }
}
