package com.example.base.di

import com.example.base.ads.premium.PremiumAdsObserver
import com.example.base.data.premium.LocalPremiumRepository
import com.example.base.domain.premium.PremiumRepository
import com.example.base.ui.fragments.habit.premium.PremiumViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val premiumModule = module {
    single<PremiumRepository> { LocalPremiumRepository(androidContext()) }
    single { PremiumAdsObserver(get(), get()) }
    viewModelOf(::PremiumViewModel)
}
