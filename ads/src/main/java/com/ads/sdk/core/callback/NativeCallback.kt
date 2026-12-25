package com.ads.sdk.core.callback

import com.ads.sdk.core.api.model.ContentAd

interface NativeCallback : AdCallback<ContentAd> {
    fun populateNativeAd()
}