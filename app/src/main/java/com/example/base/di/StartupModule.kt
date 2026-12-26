package com.example.base.di

import com.example.base.ads.habit.HabitAdGateway
import com.example.base.ads.startup.SplashAds
import com.example.base.data.startup.FirebaseSplashConfigRepository
import com.example.base.domain.startup.SplashConfigRepository
import com.example.base.ui.fragments.habit.splash.HabitSplashViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val startupModule = module {
    single<SplashConfigRepository> { FirebaseSplashConfigRepository(androidContext(), get(), get()) }
    factory<SplashAds> { SplashAdsProviderFactory.create(this) }
    factory<HabitAdGateway> { SplashAdsProviderFactory.createHabit(this) }
    viewModel { HabitSplashViewModel(get(), get(), get(), get(), get()) }
}
