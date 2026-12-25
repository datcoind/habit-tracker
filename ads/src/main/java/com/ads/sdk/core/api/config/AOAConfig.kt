package com.ads.sdk.core.api.config


class AOAConfig(
    override val adIds: List<String> = emptyList(),
    override val isShow: Boolean = true,
    val listClassInValid: MutableList<Class<*>> = arrayListOf(),
) : IAdsConfig