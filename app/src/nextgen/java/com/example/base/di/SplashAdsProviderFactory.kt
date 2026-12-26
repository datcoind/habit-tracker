package com.example.base.di

import com.example.base.ads.habit.HabitAdGateway
import com.example.base.ads.habit.HabitAdsProvider
import com.example.base.ads.startup.SplashAds
import com.example.base.ads.startup.SplashAdsProvider
import org.koin.core.scope.Scope

internal object SplashAdsProviderFactory {
    fun create(scope: Scope): SplashAds = SplashAdsProvider(scope.get())
    fun createHabit(scope: Scope): HabitAdGateway =
        HabitAdsProvider(scope.get())
}
