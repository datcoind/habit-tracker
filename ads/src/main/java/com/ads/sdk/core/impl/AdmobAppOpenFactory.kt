package com.ads.sdk.core.impl

import android.app.Activity
import android.content.Context
import com.ads.sdk.core.callback.AOACallBack
import com.google.android.gms.ads.appopen.AppOpenAd

interface AdmobAppOpenFactory {

    fun requestAppOpenAd(
        context: Context,
        adId: String,
        adCallback: AOACallBack
    )

    fun showAppOpenAd(
        activity: Activity,
        appOpenAd: AppOpenAd,
        adCallback: AOACallBack
    )

    companion object {

        @Volatile
        private var instance: AdmobAppOpenFactory? = null

        @JvmStatic
        fun getInstance(): AdmobAppOpenFactory {
            return instance ?: synchronized(this) {
                instance ?: AdmobAppOpenFactoryImpl().also {
                    instance = it
                }
            }
        }
    }
}