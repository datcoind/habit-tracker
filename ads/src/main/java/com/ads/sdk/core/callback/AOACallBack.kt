package com.ads.sdk.core.callback

import com.ads.sdk.core.api.model.ContentAd

interface AOACallBack : AdCallback<ContentAd> {
    fun onAppOpenAdShow()
    fun onAppOpenAdClose()
}