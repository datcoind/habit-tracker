package com.ads.network.adapter.config

import android.content.Context
import android.os.Bundle
import com.ads.network.adapter.AdRequest
import com.ads.network.adapter.AdSize

class MediationConfiguration(val serverParameters: Bundle)
open class MediationAdConfiguration(
    val context: Context,
    val adUnit: String,
    val adRequest: AdRequest? = null
)

class MediationInterstitialAdConfiguration(
    context: Context,
    adUnit: String,
    adRequest: AdRequest? = null
) : MediationAdConfiguration(context, adUnit, adRequest)

class MediationRewardedAdConfiguration(
    context: Context,
    adUnit: String,
    adRequest: AdRequest? = null
) : MediationAdConfiguration(context, adUnit, adRequest)

class MediationNativeAdConfiguration(
    context: Context,
    adUnit: String,
    adRequest: AdRequest? = null
) : MediationAdConfiguration(context, adUnit, adRequest)

class MediationAppOpenAdConfiguration(
    context: Context,
    adUnit: String,
    adRequest: AdRequest? = null
) : MediationAdConfiguration(context, adUnit, adRequest)

class MediationBannerAdConfiguration(
    context: Context,
    adUnit: String,
    adRequest: AdRequest? = null,
    val adSize: AdSize
) : MediationAdConfiguration(context, adUnit, adRequest)
