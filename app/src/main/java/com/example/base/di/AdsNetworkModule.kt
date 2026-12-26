package com.example.base.di

import com.example.base.ads.network.AppNetworkAds
import com.example.base.domain.ads.AdNetworkRepository
import com.example.base.ui.fragments.ads.AdNetworkViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val adsNetworkModule = module {
    single { AppNetworkAds(androidContext(), get()) }
    single<AdNetworkRepository> { get<AppNetworkAds>() }
    viewModel { AdNetworkViewModel(get()) }
}
