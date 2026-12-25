package com.ads.sdk.core.api.model

import com.ads.sdk.core.BannerCollapsibleGravity

sealed class BannerType {
    data object Normal : BannerType()
    data object Adaptive: BannerType()
    data object InlineAdaptive : BannerType()
    data class Collapsible(val gravity: String = BannerCollapsibleGravity.BOTTOM) : BannerType()
}