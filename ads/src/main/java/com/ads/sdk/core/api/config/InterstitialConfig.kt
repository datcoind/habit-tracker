package com.ads.sdk.core.api.config


class InterstitialConfig(
    override val adIds: List<String> = emptyList(),
    override val isShow: Boolean = true,
    val intervalBetweenInterstitial: Long = 15000L,
) : IAdsConfig