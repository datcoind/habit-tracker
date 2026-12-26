package com.example.base.ui.fragments.main

import com.example.base.R
import com.example.base.ads.AdUnit
import com.example.base.ads.loadAndShowBanner
import com.example.base.ads.loadInter
import com.example.base.ads.network.AppNetworkAds
import com.example.base.ads.showNative
import com.example.base.databinding.FragmentMainBinding
import com.example.base.firebase.TrackEvent
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.navigation.navigateTo
import org.koin.android.ext.android.inject

class MainFragment : BaseFragment<FragmentMainBinding>() {
    private val ads: AppNetworkAds by inject()

    override fun getViewBinding() = FragmentMainBinding.inflate(layoutInflater)

    override fun initView() {
        TrackEvent.logEventOncePerSession(TrackEvent.Event.MAIN_VIEW)
        loadInter(AdUnit.INTER_IN_APP)
        loadAndShowBanner(AdUnit.BANNER_HOME, binding.flBanner)
        showNative(AdUnit.NATIVE_HOME, binding.flNative, R.layout.layout_native_medium)
    }

    override fun addEvent() {
        binding.btnLanguage.setOnClickListener { navigateTo(R.id.languageSettingFragment) }
        binding.btnPrivacy.setOnClickListener {
            ads.privacyOptions(requireActivity()) {}
        }
    }
}
