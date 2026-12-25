package com.example.base.ads

import com.ads.sdk.core.BannerCollapsibleGravity
import com.ads.sdk.core.api.config.AOAConfig
import com.ads.sdk.core.api.config.AdSplashConfig
import com.ads.sdk.core.api.config.BannerConfig
import com.ads.sdk.core.api.config.InterstitialConfig
import com.ads.sdk.core.api.config.NativeConfig
import com.ads.sdk.core.api.config.RewardConfig
import com.ads.sdk.core.api.model.BannerType

fun String.toBannerType(
    gravity: String = BannerCollapsibleGravity.BOTTOM
): BannerType {
    return when (lowercase()) {
        "normal" -> BannerType.Normal
        "adaptive" -> BannerType.Adaptive
        "inline_adaptive" -> BannerType.InlineAdaptive
        "collapsible" -> BannerType.Collapsible(gravity)
        else -> BannerType.Normal
    }
}

fun BannerRemoteConfig.toBannerConfig(): BannerConfig {
    return BannerConfig(
        adIds = adIds,
        isShow = isShow,
        bannerType = bannerType.toBannerType(collapsibleGravity),
        bannerInlineStyle = bannerInlineStyle,
        collapsibleGravity = collapsibleGravity
    )
}

fun InterstitialRemoteConfig.toInterstitialConfig(): InterstitialConfig {
    return InterstitialConfig(
        adIds = adIds,
        isShow = isShow,
        intervalBetweenInterstitial = intervalBetweenInterstitial
    )
}

fun NativeRemoteConfig.toNativeConfig(
    layoutId: Int
): NativeConfig {
    return NativeConfig(
        adIds = adIds,
        isShow = isShow,
        layoutId = layoutId,
        isCollapse = isCollapse,
        autoRefreshInterval = autoRefreshInterval,
        timeRefreshInterval = timeRefreshInterval,
        autoRefreshResume = autoRefreshResume
    )
}

fun RewardRemoteConfig.toRewardConfig(): RewardConfig {
    return RewardConfig(
        adIds = adIds,
        isShow = isShow
    )
}

fun AppOpenRemoteConfig.toAppOpenConfig(
    listClassInValid: MutableList<Class<*>>
): AOAConfig {
    return AOAConfig(
        adIds = adIds,
        isShow = isShow,
        listClassInValid = listClassInValid
    )
}

fun InterstitialRemoteConfig.toSplashConfig(
    appOpenConfig: AppOpenRemoteConfig,
    timeout: Long,
    isShowInter: Boolean
): AdSplashConfig = AdSplashConfig(
    adIds = adIds,
    adOpenIds = appOpenConfig.adIds,
    isShow = if (isShowInter) isShow else appOpenConfig.isShow,
    timeout = timeout,
    isShowInter = isShowInter
)
