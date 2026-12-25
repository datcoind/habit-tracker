package com.ads.sdk.core.impl

import android.app.Activity
import com.ads.sdk.core.BannerInlineStyle
import com.ads.sdk.core.api.model.BannerType
import com.ads.sdk.core.callback.BannerCallBack

interface AdmobBannerFactory {

    fun requestBannerAd(
        activity: Activity,
        adId: String,
        bannerType: BannerType = BannerType.Normal,
        bannerInlineStyle: Int = BannerInlineStyle.SMALL_STYLE,
        adCallback: BannerCallBack
    )

    companion object {
        @Volatile
        private var instance: AdmobBannerFactory? = null

        @JvmStatic
        fun getInstance(): AdmobBannerFactory {
            return instance ?: synchronized(this) {
                instance ?: AdmobBannerFactoryImpl().also {
                    instance = it
                }
            }
        }
    }
}