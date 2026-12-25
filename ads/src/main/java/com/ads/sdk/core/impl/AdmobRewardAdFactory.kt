package com.ads.sdk.core.impl

import android.app.Activity
import android.content.Context
import com.ads.sdk.core.callback.RewardCallBack
import com.google.android.gms.ads.rewarded.RewardedAd

interface AdmobRewardAdFactory {

    fun requestRewardAd(
        context: Context,
        adId: String,
        adCallback: RewardCallBack
    )

    fun showRewardAd(
        activity: Activity,
        rewardedAd: RewardedAd,
        adCallback: RewardCallBack
    )

    companion object {
        @Volatile
        private var instance: AdmobRewardAdFactory? = null

        @JvmStatic
        fun getInstance(): AdmobRewardAdFactory {
            return instance ?: synchronized(this) {
                instance ?: AdmobRewardAdFactoryImpl().also {
                    instance = it
                }
            }
        }
    }
}