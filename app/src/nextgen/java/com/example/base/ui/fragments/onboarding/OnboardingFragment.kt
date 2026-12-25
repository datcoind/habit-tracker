package com.example.base.ui.fragments.onboarding

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.TextView
import androidx.core.graphics.toColorInt
import androidx.viewpager2.widget.ViewPager2
import com.example.base.ads.AdsEligibility
import com.example.base.ads.network.AppNetworkAds
import org.koin.core.context.GlobalContext
import com.example.base.ads.AdUnit
import com.example.base.ads.AdsConfigManager
import com.example.base.ads.resolveColors
import com.example.base.databinding.FragmentOnboardingBinding
import com.example.base.firebase.RemoteConfigCache
import com.example.base.firebase.TrackEvent
import com.example.base.ui.base.storage.AppPrefers
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.navigation.navigateHome

class OnboardingFragment : BaseFragment<FragmentOnboardingBinding>() {
    private lateinit var onboardingAdapter: OnboardingPagerAdapter
    private var pageCallback: ViewPager2.OnPageChangeCallback? = null
    private var currentPage = 0
    private var openingMain = false

    override fun onBackPressed() = Unit

    override fun getViewBinding(): FragmentOnboardingBinding {
        return FragmentOnboardingBinding.inflate(layoutInflater)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        currentPage = savedInstanceState?.getInt("onboarding_page") ?: 0
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("onboarding_page", currentPage)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroyView() {
        currentPage = binding.vpOnboarding.currentItem
        pageCallback?.let(binding.vpOnboarding::unregisterOnPageChangeCallback)
        pageCallback = null
        binding.vpOnboarding.adapter = null
        GlobalContext.get().get<AppNetworkAds>().fullscreenNativeVisible = false
        super.onDestroyView()
    }

    override fun initView() {
        super.initView()
        enableBackPressed = true
        openingMain = false
        initPager()
    }

    private fun initPager() {
        val config = AdsConfigManager.getConfigAds().configScreenOnboarding.pagerOnboard

        val nativeFullConfig = AdsConfigManager.getNative(AdUnit.NATIVE_OB_23_FULL)
        val canShowNativeFull = RemoteConfigCache.enableAds && AdsEligibility.enabled &&
                nativeFullConfig.isShow && nativeFullConfig.adIds.any { it.isNotBlank() }
        val pages = config.toPagerOnboard().filter {
            it != PagerOnboard.ONBOARD_NATIVE_FULL || canShowNativeFull
        }

        // Fallback nếu config không có trang nào.
        val finalPages = pages.ifEmpty {
            listOf(PagerOnboard.ONBOARD_1, PagerOnboard.ONBOARD_2, PagerOnboard.ONBOARD_3)
        }

        onboardingAdapter =
            OnboardingPagerAdapter(finalPages, childFragmentManager, viewLifecycleOwner.lifecycle)

        binding.vpOnboarding.apply {
            orientation = ViewPager2.ORIENTATION_HORIZONTAL
            adapter = onboardingAdapter
            setCurrentItem(currentPage.coerceIn(0, finalPages.lastIndex), false)

            val callback = object : ViewPager2.OnPageChangeCallback() {

                override fun onPageSelected(position: Int) {
                    super.onPageSelected(position)

                    if (openingMain) return
                    val page = onboardingAdapter.getPageAt(position) ?: return

                    logOnboardingPageView(page)

                    currentPage = position

                    if (page == PagerOnboard.ONBOARD_NATIVE_FULL) {
                        GlobalContext.get().get<AppNetworkAds>().fullscreenNativeVisible = true
                    } else {
                        GlobalContext.get().get<AppNetworkAds>().fullscreenNativeVisible = false
                    }
                }
            }
            pageCallback = callback
            registerOnPageChangeCallback(callback)

            val pager = this
            post {
                if (this@OnboardingFragment.view == null || binding.vpOnboarding !== pager) return@post
                callback.onPageSelected(currentItem)
            }
        }
    }

    private fun logOnboardingPageView(page: PagerOnboard) {
        val isSession2 = !AppPrefers.firstOpen

        when (page) {
            PagerOnboard.ONBOARD_1 -> {
                TrackEvent.logViewEventOncePerSession(
                    TrackEvent.Event.OB1_VIEW,
                    TrackEvent.Event.OB1_SS_VIEW,
                    isSession2
                )
            }

            PagerOnboard.ONBOARD_2 -> {
                TrackEvent.logViewEventOncePerSession(
                    TrackEvent.Event.OB2_VIEW,
                    TrackEvent.Event.OB2_SS_VIEW,
                    isSession2
                )
            }

            PagerOnboard.ONBOARD_NATIVE_FULL -> {
                TrackEvent.logViewEventOncePerSession(
                    TrackEvent.Event.OB_FULLSCREEN_VIEW,
                    TrackEvent.Event.OB_FULLSCREEN_SS_VIEW,
                    isSession2
                )
            }

            PagerOnboard.ONBOARD_3 -> {
                TrackEvent.logViewEventOncePerSession(
                    TrackEvent.Event.OB3_VIEW,
                    TrackEvent.Event.OB3_SS_VIEW,
                    isSession2
                )
            }
        }
    }

    fun onNextPage() {
        onboardingAdapter.let {
            if (binding.vpOnboarding.currentItem + 1 < it.itemCount) {
                binding.vpOnboarding.currentItem += 1
            } else {
                openMain()
            }
        }
    }

    fun openMain() {
        if (openingMain) return
        openingMain = true
        GlobalContext.get().get<AppNetworkAds>().fullscreenNativeVisible = false
        navigateHome()
    }

    fun configButtonNext(textView: TextView) {
        val config = AdsConfigManager.getConfigAds().configScreenOnboarding.buttonNext
        val resolvedColors = config.resolveColors { it.toColorInt() }
        val colors = intArrayOf(resolvedColors.start, resolvedColors.end)
        val orientation = if (config.colorLeftToRight) {
            GradientDrawable.Orientation.LEFT_RIGHT
        } else {
            GradientDrawable.Orientation.TOP_BOTTOM
        }

        val gradient = GradientDrawable(orientation, colors)
        gradient.cornerRadius = config.cornerRadius.toFloat()
        if (config.isStroke) {
            gradient.setStroke(config.strokeSize, resolvedColors.stroke)
        }
        textView.background = gradient
        textView.setTextColor(resolvedColors.text)
    }
}