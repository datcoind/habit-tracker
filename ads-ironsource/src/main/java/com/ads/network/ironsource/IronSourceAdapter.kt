package com.ads.network.ironsource

import android.app.Activity
import android.content.Context
import com.ads.network.adapter.AdError
import com.ads.network.adapter.Adapter
import com.ads.network.adapter.BannerSlot
import com.ads.network.adapter.InterstitialSlot
import com.ads.network.adapter.RewardedSlot
import com.ads.network.adapter.callback.InitializationCompleteCallback
import com.ads.network.adapter.callback.MediationAdLoadCallback
import com.ads.network.adapter.callback.MediationBannerAdCallback
import com.ads.network.adapter.callback.MediationInterstitialAdCallback
import com.ads.network.adapter.callback.MediationRewardedAdCallback
import com.ads.network.adapter.config.MediationBannerAdConfiguration
import com.ads.network.adapter.config.MediationConfiguration
import com.ads.network.adapter.config.MediationInterstitialAdConfiguration
import com.ads.network.adapter.config.MediationRewardedAdConfiguration
import com.ads.network.adapter.format.MediationBannerAd
import com.ads.network.adapter.format.MediationInterstitialAd
import com.ads.network.adapter.format.MediationRewardedAd
import com.ads.network.adapter.onAdsMain
import com.ads.network.adapter.reward
import com.unity3d.mediation.LevelPlay
import com.unity3d.mediation.LevelPlayAdError
import com.unity3d.mediation.LevelPlayAdInfo
import com.unity3d.mediation.LevelPlayAdSize
import com.unity3d.mediation.LevelPlayConfiguration
import com.unity3d.mediation.LevelPlayInitError
import com.unity3d.mediation.LevelPlayInitListener
import com.unity3d.mediation.LevelPlayInitRequest

class IronSourceAdapter : Adapter() {
    override fun initialize(
        context: Context,
        configuration: MediationConfiguration,
        callback: InitializationCompleteCallback,
    ) {
        val key = configuration.serverParameters.getString("appKey")
        if (key.isNullOrBlank()) {
            callback.onInitializationFailed("Missing LevelPlay app key")
            return
        }
        LevelPlay.init(
            context.applicationContext,
            LevelPlayInitRequest.Builder(key).build(),
            object : LevelPlayInitListener {
                override fun onInitSuccess(configuration: LevelPlayConfiguration) {
                    callback.onInitializationSucceeded()
                }

                override fun onInitFailed(error: LevelPlayInitError) {
                    callback.onInitializationFailed(error.errorMessage)
                }
            },
        )
    }

    override fun updatePrivacy(context: Context, configuration: MediationConfiguration) {
        val p = configuration.serverParameters
        if (p.containsKey("hasConsent")) LevelPlay.setConsent(p.getBoolean("hasConsent"))
        if (p.containsKey("doNotSell"))
            LevelPlay.setMetaData(
                "do_not_sell",
                p.getBoolean("doNotSell").toString(),
            )
        if (p.containsKey("ageRestricted"))
            LevelPlay.setMetaData(
                "is_child_directed",
                p.getBoolean("ageRestricted").toString(),
            )
    }

    override fun loadInterstitialAd(
        configuration: MediationInterstitialAdConfiguration,
        callback: MediationAdLoadCallback<MediationInterstitialAd, MediationInterstitialAdCallback>,
    ) {
        val ad = com.unity3d.mediation.interstitial.LevelPlayInterstitialAd(configuration.adUnit)
        lateinit var slot: InterstitialSlot
        slot =
            InterstitialSlot(
                { context ->
                    if (ad.isAdReady()) ad.showAd(context as Activity)
                    else slot.events?.onAdFailedToShow(AdError("LevelPlay ad is not ready"))
                },
                { ad.setListener(null) },
            )
        ad.setListener(
            object : com.unity3d.mediation.interstitial.LevelPlayInterstitialAdListener {
                override fun onAdLoaded(info: LevelPlayAdInfo) = onAdsMain {
                    slot.events = callback.onSuccess(slot)
                }

                override fun onAdLoadFailed(error: LevelPlayAdError) {
                    callback.onFailure(AdError(error.errorMessage))
                }

                override fun onAdDisplayed(info: LevelPlayAdInfo) {
                    slot.events?.onAdOpened()
                    slot.events?.reportAdImpression()
                }

                override fun onAdDisplayFailed(error: LevelPlayAdError, info: LevelPlayAdInfo) {
                    slot.events?.onAdFailedToShow(AdError(error.errorMessage))
                }

                override fun onAdClicked(info: LevelPlayAdInfo) {
                    slot.events?.reportAdClicked()
                }

                override fun onAdClosed(info: LevelPlayAdInfo) {
                    slot.events?.onAdClosed()
                }
            }
        )
        ad.loadAd()
    }

    override fun loadRewardedAd(
        configuration: MediationRewardedAdConfiguration,
        callback: MediationAdLoadCallback<MediationRewardedAd, MediationRewardedAdCallback>,
    ) {
        val ad = com.unity3d.mediation.rewarded.LevelPlayRewardedAd(configuration.adUnit)
        lateinit var slot: RewardedSlot
        slot =
            RewardedSlot(
                { context ->
                    if (ad.isAdReady()) ad.showAd(context as Activity)
                    else slot.events?.onAdFailedToShow(AdError("LevelPlay ad is not ready"))
                },
                { ad.setListener(null) },
            )
        ad.setListener(
            object : com.unity3d.mediation.rewarded.LevelPlayRewardedAdListener {
                override fun onAdLoaded(info: LevelPlayAdInfo) = onAdsMain {
                    slot.events = callback.onSuccess(slot)
                }

                override fun onAdLoadFailed(error: LevelPlayAdError) {
                    callback.onFailure(AdError(error.errorMessage))
                }

                override fun onAdDisplayed(info: LevelPlayAdInfo) {
                    slot.events?.onAdOpened()
                    slot.events?.reportAdImpression()
                }

                override fun onAdDisplayFailed(error: LevelPlayAdError, info: LevelPlayAdInfo) {
                    slot.events?.onAdFailedToShow(AdError(error.errorMessage))
                }

                override fun onAdClicked(info: LevelPlayAdInfo) {
                    slot.events?.reportAdClicked()
                }

                override fun onAdClosed(info: LevelPlayAdInfo) {
                    slot.events?.onAdClosed()
                }

                override fun onAdRewarded(
                    item: com.unity3d.mediation.rewarded.LevelPlayReward,
                    info: LevelPlayAdInfo,
                ) {
                    slot.events?.onUserEarnedReward(reward(item.amount, item.name))
                }
            }
        )
        ad.loadAd()
    }

    override fun loadBannerAd(
        configuration: MediationBannerAdConfiguration,
        callback: MediationAdLoadCallback<MediationBannerAd, MediationBannerAdCallback>,
    ) {
        val config =
            com.unity3d.mediation.banner.LevelPlayBannerAdView.Config.Builder()
                .setAdSize(LevelPlayAdSize.BANNER)
                .build()
        val view =
            com.unity3d.mediation.banner.LevelPlayBannerAdView(
                configuration.context,
                configuration.adUnit,
                config,
            )
        val slot = BannerSlot(view) { view.destroy() }
        view.setBannerListener(
            object : com.unity3d.mediation.banner.LevelPlayBannerAdViewListener {
                override fun onAdLoaded(info: LevelPlayAdInfo) = onAdsMain {
                    slot.events = callback.onSuccess(slot)
                }

                override fun onAdLoadFailed(error: LevelPlayAdError) {
                    view.destroy()
                    callback.onFailure(AdError(error.errorMessage))
                }

                override fun onAdClicked(info: LevelPlayAdInfo) {
                    slot.events?.reportAdClicked()
                }

                override fun onAdDisplayed(info: LevelPlayAdInfo) {
                    slot.events?.reportAdImpression()
                }
            }
        )
        view.loadAd()
    }
}
