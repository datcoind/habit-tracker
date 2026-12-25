package com.ads.sdk.core.api.config

class NativeConfig(
    override val adIds: List<String> = emptyList(),
    override val isShow: Boolean = true,
    val layoutId: Int,
    val isCollapse: Boolean = false,
    /** Periodic refresh while the bound screen is RESUMED. */
    val autoRefreshInterval: Boolean = false,
    val timeRefreshInterval: Long = 15000L,
    /** One refresh on return; closing an SDK fullscreen ad does not count as a second return. */
    val autoRefreshResume: Boolean = false,
) : IAdsConfig