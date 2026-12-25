package com.ads.sdk.core.api.config

class RewardConfig(
    override val adIds: List<String> = emptyList(),
    override val isShow: Boolean = true
) : IAdsConfig