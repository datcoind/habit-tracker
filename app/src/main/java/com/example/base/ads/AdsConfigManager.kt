package com.example.base.ads

import kotlinx.serialization.json.Json

object AdsConfigManager {
    private var configIdAds: ConfigIdAds? = null
    private var configAds: ConfigAds? = null

    private val DEFAULT_CONFIG_ID_ADS = ConfigIdAds(
        bannerAds = emptyMap(),
        interstitialAds = emptyMap(),
        nativeAds = emptyMap(),
        appOpenAds = emptyMap(),
        rewardAds = emptyMap()
    )

    private val DEFAULT_CONFIG_ADS = ConfigAds(
        configNative = emptyList(),
        configScreenLanguage = ScreenLanguageConfig(),
        configScreenOnboarding = ScreenOnboardingConfig()
    )

    private val DEFAULT_NATIVE_CONFIG = NativeRemoteConfig(
        isShow = false,
        adIds = emptyList(),
        isCollapse = false,
        autoRefreshInterval = false,
        autoRefreshResume = false,
        timeRefreshInterval = 15000L
    )


    private val DEFAULT_INTER_CONFIG = InterstitialRemoteConfig(
        isShow = false,
        adIds = emptyList(),
        intervalBetweenInterstitial = 15000L
    )

    private val DEFAULT_BANNER_CONFIG = BannerRemoteConfig(
        isShow = false,
        adIds = emptyList(),
        bannerType = "normal",
        bannerInlineStyle = 0,
        collapsibleGravity = "bottom"
    )

    private val DEFAULT_APP_OPEN_CONFIG = AppOpenRemoteConfig(
        isShow = false,
        adIds = emptyList()
    )

    private val DEFAULT_REWARD_CONFIG = RewardRemoteConfig(
        isShow = false,
        adIds = emptyList()
    )

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parse(jsonString: String): ConfigIdAds {
        return json.decodeFromString(jsonString)
    }

    fun parseConfigAds(jsonString: String): ConfigAds {
        return json.decodeFromString(jsonString)
    }

    fun setConfig(config: ConfigIdAds) {
        configIdAds = config
    }

    fun setConfigAds(config: ConfigAds) {
        configAds = config
    }

    fun getConfigAds(): ConfigAds {
        return configAds ?: DEFAULT_CONFIG_ADS
    }

    private fun getConfigIdAds(): ConfigIdAds {
        return configIdAds ?: DEFAULT_CONFIG_ID_ADS
    }

    fun getBanner(unit: AdUnit): BannerRemoteConfig {
        return getConfigIdAds().bannerAds[unit.unitName] ?: DEFAULT_BANNER_CONFIG
    }

    fun getNative(unit: AdUnit): NativeRemoteConfig {
        return getConfigIdAds().nativeAds[unit.unitName] ?: DEFAULT_NATIVE_CONFIG
    }

    fun getInterstitial(unit: AdUnit): InterstitialRemoteConfig {
        return getConfigIdAds().interstitialAds[unit.unitName] ?: DEFAULT_INTER_CONFIG
    }

    fun getReward(unit: AdUnit): RewardRemoteConfig {
        return getConfigIdAds().rewardAds[unit.unitName] ?: DEFAULT_REWARD_CONFIG
    }

    fun getAppOpenAds(unit: AdUnit): AppOpenRemoteConfig {
        return getConfigIdAds().appOpenAds[unit.unitName] ?: DEFAULT_APP_OPEN_CONFIG
    }
}