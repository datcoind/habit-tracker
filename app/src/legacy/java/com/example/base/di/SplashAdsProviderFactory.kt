package com.example.base.di

import com.example.base.ads.startup.SplashAds
import com.example.base.ads.startup.SplashAdsProvider
import org.koin.core.scope.Scope

internal object SplashAdsProviderFactory {
    fun create(scope: Scope): SplashAds = SplashAdsProvider()
    fun createHabit(scope: Scope): com.example.base.ads.habit.HabitAdGateway =
        com.example.base.ads.habit.HabitAdsProvider(scope.get<android.content.Context>().applicationContext, scope.get())
}
