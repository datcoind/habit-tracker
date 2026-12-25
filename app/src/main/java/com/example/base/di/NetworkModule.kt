package com.example.base.di

import com.example.base.firebase.RemoteConfigManager
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.gson.Gson
import org.koin.dsl.module

val networkModule = module {
    single {
        Gson()
    }

    single<FirebaseRemoteConfig> {
        RemoteConfigManager.remoteConfig
    }
}