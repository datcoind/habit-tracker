package com.example.base

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.example.base.di.appModule
import com.example.base.di.networkModule
import com.example.base.di.vmModule
import com.example.base.ui.base.storage.AppPrefers
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class MyApplication : Application() {
    var startupInitialized = false
        internal set
    var mainActivityCreatedInProcess = false
        internal set


    companion object {
        lateinit var instance: MyApplication
            private set
    }

    override fun onCreate() {
        super.onCreate()

        instance = this
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        AppPrefers.init(this)

        startKoin {
            androidLogger()
            androidContext(this@MyApplication)
            modules(
                appModule,
                networkModule,
                vmModule,
                com.example.base.di.habitModule,
                com.example.base.di.adsNetworkModule,
                com.example.base.di.startupModule,
                com.example.base.di.premiumModule
            )
        }

        org.koin.core.context.GlobalContext.get().get<com.example.base.ads.premium.PremiumAdsObserver>().start()

        com.example.base.data.habit.ReminderScheduler.reschedule(this)
        // Splash owns Remote Config and consent; ad SDKs initialize only after both gates.
    }
}
