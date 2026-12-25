package com.example.base.ads

import kotlinx.serialization.Serializable

@Serializable
data class ConfigIdAds(
    val bannerAds: Map<String, BannerRemoteConfig> = emptyMap(),
    val interstitialAds: Map<String, InterstitialRemoteConfig> = emptyMap(),
    val nativeAds: Map<String, NativeRemoteConfig> = emptyMap(),
    val appOpenAds: Map<String, AppOpenRemoteConfig> = emptyMap(),
    val rewardAds: Map<String, RewardRemoteConfig> = emptyMap()
)

@Serializable
data class BannerRemoteConfig(
    val adIds: List<String> = emptyList(),
    val isShow: Boolean = true,
    val bannerType: String = "normal",
    val bannerInlineStyle: Int = 0,
    val collapsibleGravity: String = "bottom"
)

@Serializable
data class InterstitialRemoteConfig(
    val adIds: List<String> = emptyList(),
    val isShow: Boolean = true,
    val intervalBetweenInterstitial: Long = 15000L
)

@Serializable
data class NativeRemoteConfig(
    val adIds: List<String> = emptyList(),
    val isShow: Boolean = true,
    val isCollapse: Boolean = false,
    val autoRefreshInterval: Boolean = false,
    val timeRefreshInterval: Long = 15000L,
    val autoRefreshResume: Boolean = false
)

@Serializable
data class AppOpenRemoteConfig(
    val adIds: List<String> = emptyList(),
    val isShow: Boolean = true
)

@Serializable
data class RewardRemoteConfig(
    val adIds: List<String> = emptyList(),
    val isShow: Boolean = true
)