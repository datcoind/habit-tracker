package com.ads.sdk.core.api.config

import com.ads.sdk.core.BannerCollapsibleGravity
import com.ads.sdk.core.BannerInlineStyle
import com.ads.sdk.core.api.model.BannerType

data class BannerConfig(
    override val adIds: List<String> = emptyList(),
    override val isShow: Boolean = true,
    val bannerType: BannerType = BannerType.Normal,
    val bannerInlineStyle: Int = BannerInlineStyle.SMALL_STYLE,
    val collapsibleGravity: String = BannerCollapsibleGravity.BOTTOM
) : IAdsConfig