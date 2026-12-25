package com.example.base.ui.fragments.language

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.base.databinding.FragmentLanguageBinding
import com.example.base.ui.base.extension.goneView
import com.example.base.ui.base.extension.visibleView
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.language.viewmodel.LanguageSettingViewModel
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

class LanguageSettingFragment : BaseFragment<FragmentLanguageBinding>() {

    private val viewModel: LanguageSettingViewModel by viewModel()
    private val adapter by lazy {
        LanguageAdapter(
            isLanguageDup = false,
            isLanguageSetting = true
        ) { item, _ ->
            viewModel.selectLanguage(item)
        }
    }

    override fun getViewBinding(): FragmentLanguageBinding {
        return FragmentLanguageBinding.inflate(layoutInflater)
    }

    override fun initView() {
        super.initView()
        hasScrolledToSelected = false
        enableBackPressed = true

        binding.flContainerAd.goneView()
        binding.ivBack.visibleView()
        binding.rvLanguage.apply {
            setHasFixedSize(true)
            adapter = this@LanguageSettingFragment.adapter
        }
    }

    private var hasScrolledToSelected = false

    override fun addObservers() {
        super.addObservers()
        val currentBinding = binding
        val currentOwner = viewLifecycleOwner
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.languageItems.collect { list ->
                    adapter.submitList(list) {
                        if (view !== currentBinding.root || !currentOwner.lifecycle.currentState.isAtLeast(
                                Lifecycle.State.STARTED
                            ) || hasScrolledToSelected
                        ) return@submitList
                        val selectedPos = list.indexOfFirst { it.isSelected }
                        if (selectedPos >= 0) {
                            hasScrolledToSelected = true
                            currentBinding.rvLanguage.scrollToPosition(selectedPos)
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        binding.rvLanguage.adapter = null
        super.onDestroyView()
    }

    override fun addEvent() {
        super.addEvent()
        binding.ivBack.setOnClickListener {
            onBackPressed()
        }
        binding.ivDone.setOnClickListener {
            viewModel.saveLanguage()
            viewModel.getSelectedLanguage()?.let { language ->
                val languageTag =
                    if (language.countryLanguage.isBlank()) {
                        language.isoLanguage
                    } else {
                        "${language.isoLanguage}-${language.countryLanguage}"
                    }
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageTag))
            }
            onBackPressed()
        }
    }
}