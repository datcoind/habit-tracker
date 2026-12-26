package com.example.base.ui.activities

import android.os.Bundle
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.fragment.NavHostFragment
import com.example.base.MyApplication
import com.example.base.R
import com.example.base.ads.habit.HabitAdGateway
import com.example.base.ads.habit.IntroNativeAds
import com.example.base.databinding.ActivityMainBinding
import com.example.base.domain.habit.HabitRepository
import com.example.base.domain.premium.PremiumRepository
import com.example.base.ui.base.ui.BaseActivity
import com.example.base.ui.navigation.HabitAdDestinations
import com.example.base.ui.navigation.HabitAdsController
import com.example.base.ui.navigation.HabitFragmentFactory
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

class MainActivity : BaseActivity<ActivityMainBinding>() {
    private val adGateway: HabitAdGateway by inject()
    val introNativeAds by lazy { IntroNativeAds(this, adGateway) }
    private val habits: HabitRepository by inject()
    private val premium: PremiumRepository by inject()
    private lateinit var habitAds: HabitAdsController
    private var homeEntered = false

    override fun onCreate(savedInstanceState: Bundle?) {
        supportFragmentManager.fragmentFactory = HabitFragmentFactory()
        // Fresh process: establish config/consent before restoring ad-bearing destinations.
        // Ordinary configuration recreation keeps the current screen and ViewModels.
        val application = MyApplication.instance
        val canRestore = application.startupInitialized || application.mainActivityCreatedInProcess
        application.mainActivityCreatedInProcess = true
        super.onCreate(savedInstanceState.takeIf { canRestore })
    }

    override fun createBinding() = ActivityMainBinding.inflate(layoutInflater)

    override fun initView() {
        val nav =
            (supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment)
                .navController
        // System Back must use the same ad gate as toolbar Back. Screen-specific
        // callbacks (e.g. unsaved edits) keep priority and may show their own dialog first.
        (nav as NavHostController).enableOnBackPressed(false)
        homeEntered = MyApplication.instance.startupInitialized && habits.profile.value.finished
        habitAds = HabitAdsController(this, adGateway)
        lifecycleScope.launch {
            premium.active.collect { active ->
                if (active) {
                    introNativeAds.finish()
                    habitAds.removeAds()
                }
            }
        }
        val listener = NavController.OnDestinationChangedListener { controller, destination, _ ->
            if (destination.id == R.id.habitHomeFragment) homeEntered = true
            if (habits.profile.value.finished && destination.id !in HabitAdDestinations.intro)
                introNativeAds.finish()
            binding.root.post {
                if (
                    !isDestroyed &&
                        MyApplication.instance.startupInitialized &&
                        !premium.active.value
                ) {
                    if (
                        controller.currentDestination?.id in HabitAdDestinations.intro &&
                            !habits.profile.value.finished
                    ) {
                        introNativeAds.preload(firstOpen = true)
                    } else if (
                        homeEntered &&
                            controller.currentDestination
                                ?.id
                                ?.let(HabitAdDestinations::isFeature) == true
                    ) {
                        habitAds.preloadInterstitial()
                    }
                }
            }
        }
        nav.addOnDestinationChangedListener(listener)
        lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onDestroy(owner: LifecycleOwner) {
                    nav.removeOnDestinationChangedListener(listener)
                }
            }
        )
    }

    fun preloadIntroNative(firstOpen: Boolean) {
        if (firstOpen && !premium.active.value) introNativeAds.preload(firstOpen = true)
    }

    fun navigateHabitWithAd(controller: NavController, action: () -> Unit) {
        val id = controller.currentDestination?.id
        if (
            !premium.active.value &&
                ::habitAds.isInitialized &&
                homeEntered &&
                id != null &&
                HabitAdDestinations.isFeature(id)
        ) {
            habitAds.navigate(controller, action)
        } else action()
    }

    override fun handleOnBackPressed() {
        val controller =
            (supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment)
                .navController
        if (controller.previousBackStackEntry == null) finish()
        else navigateHabitWithAd(controller) { controller.popBackStack() }
    }
}
