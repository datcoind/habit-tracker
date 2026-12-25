package com.example.base.ui.fragments.language

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.base.R
import com.example.base.ads.AdUnit
import com.example.base.ads.preloadNative
import com.example.base.ads.showNative
import com.example.base.databinding.FragmentLanguageBinding
import com.example.base.firebase.TrackEvent
import com.example.base.ui.base.extension.goneView
import com.example.base.ui.base.storage.AppPrefers
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.language.viewmodel.LanguageViewModel
import com.example.base.ui.navigation.navigateTo
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class LanguageFragment : BaseFragment<FragmentLanguageBinding>() {

    private val viewModel: LanguageViewModel by activityViewModel()
    private val adapter by lazy {
        LanguageAdapter(
            isLanguageDup = false,
            isLanguageSetting = false
        ) { item, position ->
            TrackEvent.logEventOncePerSession(TrackEvent.Event.LANGUAGE_1_CLICK_LANGUAGE)

            val llm = binding.rvLanguage.layoutManager as? LinearLayoutManager
            val view = llm?.findViewByPosition(position)
            val offset = view?.top ?: 0

            viewModel.selectLanguage(language = item, position = position, offset)
            navigateTo(R.id.languageDupFragment, replaceCurrent = true)
        }
    }

    override fun onBackPressed() = Unit

    override fun getViewBinding(): FragmentLanguageBinding {
        return FragmentLanguageBinding.inflate(layoutInflater)
    }

    override fun initView() {
        super.initView()
        enableBackPressed = true
        TrackEvent.logViewEventOncePerSession(
            TrackEvent.Event.LANGUAGE_1_VIEW,
            TrackEvent.Event.LANGUAGE_1_SS_VIEW,
            isSession2 = !AppPrefers.firstOpen
        )

        initAds()

        binding.ivDone.goneView()
        binding.rvLanguage.apply {
            setHasFixedSize(true)
            adapter = this@LanguageFragment.adapter
        }
    }

    override fun addObservers() {
        super.addObservers()
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.languageItems.collect {
                    adapter.submitList(it)
                }
            }
        }
    }

    override fun onDestroyView() {
        binding.rvLanguage.adapter = null
        super.onDestroyView()
    }

    private fun initAds() {
        showNative(AdUnit.NATIVE_LANGUAGE, binding.flContainerAd, R.layout.layout_native_large)

        // load native language dup
        preloadNative(AdUnit.NATIVE_LANGUAGE_DUP, R.layout.layout_native_large)
    }
}