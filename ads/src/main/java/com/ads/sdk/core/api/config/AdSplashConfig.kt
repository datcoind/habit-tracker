package com.ads.sdk.core.api.config

class AdSplashConfig(
    override val adIds: List<String> = emptyList(),
    override val isShow: Boolean = true,
    val adOpenIds: List<String> = emptyList(),
    val timeout: Long = 90000L,
    val isShowInter: Boolean = true,
) : IAdsConfig