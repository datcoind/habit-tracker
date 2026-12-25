package com.ads.sdk.core.callback

import com.ads.sdk.core.api.model.ContentAd

interface SplashAdCallback : AdCallback<ContentAd> {
    fun onAdClose()
    fun onAdShowed()
}