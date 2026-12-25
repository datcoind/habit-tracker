package com.ads.sdk.core.callback

import com.ads.sdk.core.api.model.ContentAd

interface InterstitialCallback : AdCallback<ContentAd> {
    fun onAdClose()
    fun onInterstitialShow()
}