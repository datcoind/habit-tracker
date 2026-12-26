package com.example.base.ui.fragments.language

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.navigation.fragment.findNavController
import com.example.base.R
import com.example.base.ads.AdUnit
import com.example.base.ads.preloadNative
import com.example.base.ads.showNative
import com.example.base.databinding.FragmentLanguageBinding
import com.example.base.domain.habit.HabitRepository
import com.example.base.firebase.RemoteConfigCache
import com.example.base.firebase.TrackEvent
import com.example.base.ui.activities.MainActivity
import com.example.base.ui.base.extension.setColorById
import com.example.base.ui.base.extension.visibleView
import com.example.base.ui.base.storage.AppPrefers
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.language.viewmodel.LanguageViewModel
import com.example.base.ui.navigation.navigateHome
import com.example.base.ui.navigation.navigateTo
import com.example.base.utils.LanguageUtils
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class LanguageDupFragment : BaseFragment<FragmentLanguageBinding>() {

    private val habits: HabitRepository by inject()
    private val isHabitFlow get() = findNavController().graph.id == R.id.habit_graph

    private val viewModel: LanguageViewModel by activityViewModel()

    private val adapter by lazy {
        LanguageAdapter(
            isLanguageDup = true,
            isLanguageSetting = false
        ) { item, pos ->
            viewModel.selectLanguage(item, pos, 0)
        }
    }
    private var hasScrolledToSelected = false

    override fun onBackPressed() = Unit

    override fun getViewBinding(): FragmentLanguageBinding {
        return FragmentLanguageBinding.inflate(layoutInflater)
    }

    override fun initView() {
        super.initView()
        enableBackPressed = true
        TrackEvent.logViewEventOncePerSession(
            TrackEvent.Event.LANGUAGE_2_VIEW,
            TrackEvent.Event.LANGUAGE_2_SS_VIEW,
            isSession2 = !AppPrefers.firstOpen
        )

        initAds()

        binding.ivDone.visibleView()
        binding.ivDone.setColorById(requireContext(), R.color.color_text_title)
        binding.rvLanguage.apply {
            setHasFixedSize(true)
            adapter = this@LanguageDupFragment.adapter
        }
    }

    override fun addObservers() {
        super.addObservers()
        val currentBinding = binding
        val currentOwner = viewLifecycleOwner
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.languageItems.collect { list ->
                    adapter.submitList(list) {
                        if (view !== currentBinding.root ||
                            !currentOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
                        ) {
                            return@submitList
                        }
                        if (!hasScrolledToSelected) {
                            val selectedPos = list.indexOfFirst { it.isSelected }
                            if (selectedPos >= 0) {
                                hasScrolledToSelected = true
                                (currentBinding.rvLanguage.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(
                                    selectedPos,
                                    viewModel.offset.value
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun addEvent() {
        super.addEvent()
        binding.ivDone.setOnClickListener {
            TrackEvent.logEventOncePerSession(TrackEvent.Event.LANGUAGE_2_CLICK_NEXT)
            val selected = viewModel.selectedLanguage.value
            viewModel.saveLanguage()
            val host = requireActivity()
            val languageTag = selected?.let {
                listOf(it.isoLanguage, it.countryLanguage).filter(String::isNotBlank)
                    .joinToString("-")
            } ?: "en"
            val applyLocale = {
                LanguageUtils.setLocale(host)
                val appLocale = LocaleListCompat.forLanguageTags(languageTag)
                if (AppCompatDelegate.getApplicationLocales() != appLocale) {
                    AppCompatDelegate.setApplicationLocales(appLocale)
                } else {
                    host.recreate()
                }
            }
            if (isHabitFlow) {
                navigateTo(
                    if (habits.profile.value.finished) R.id.habitHomeFragment else R.id.introFragment,
                    replaceCurrent = true,
                    onNavigated = applyLocale
                )
            } else if (RemoteConfigCache.isShowOnboardScreen) {
                navigateTo(
                    R.id.onBoardingFragment,
                    replaceCurrent = true,
                    onNavigated = applyLocale
                )
            } else {
                navigateHome(onNavigated = applyLocale)
            }
        }
    }

    private fun initAds() {
        showNative(AdUnit.NATIVE_LANGUAGE_DUP, binding.flContainerAd, R.layout.layout_native_large)

        if (isHabitFlow) {
            (activity as? MainActivity)?.preloadIntroNative(firstOpen = !habits.profile.value.finished)
        } else if (RemoteConfigCache.isShowOnboardScreen) {
            preloadNative(AdUnit.NATIVE_OB_1, R.layout.layout_native_medium)
        }
    }

    override fun onDestroyView() {
        binding.rvLanguage.adapter = null
        hasScrolledToSelected = false
        super.onDestroyView()
    }

}