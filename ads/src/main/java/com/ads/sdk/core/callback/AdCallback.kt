package com.ads.sdk.core.callback

import com.ads.sdk.core.api.model.ContentAd
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.LoadAdError

interface AdCallback<T : ContentAd> {
    fun onAdLoaded(data: T)
    fun onAdFailedToLoad(loadAdError: LoadAdError)
    fun onAdClicked()
    fun onAdImpression()
    fun onAdFailedToShow(adError: AdError)
}