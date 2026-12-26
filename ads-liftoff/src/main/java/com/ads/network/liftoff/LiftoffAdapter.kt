package com.ads.network.liftoff

import android.content.Context
import android.widget.FrameLayout
import com.ads.network.adapter.AdError
import com.ads.network.adapter.Adapter
import com.ads.network.adapter.BannerSlot
import com.ads.network.adapter.InterstitialSlot
import com.ads.network.adapter.NativeSlot
import com.ads.network.adapter.RewardedSlot
import com.ads.network.adapter.callback.InitializationCompleteCallback
import com.ads.network.adapter.callback.MediationAdCallback
import com.ads.network.adapter.callback.MediationAdLoadCallback
import com.ads.network.adapter.callback.MediationBannerAdCallback
import com.ads.network.adapter.callback.MediationInterstitialAdCallback
import com.ads.network.adapter.callback.MediationNativeAdCallback
import com.ads.network.adapter.callback.MediationRewardedAdCallback
import com.ads.network.adapter.config.MediationBannerAdConfiguration
import com.ads.network.adapter.config.MediationConfiguration
import com.ads.network.adapter.config.MediationInterstitialAdConfiguration
import com.ads.network.adapter.config.MediationNativeAdConfiguration
import com.ads.network.adapter.config.MediationRewardedAdConfiguration
import com.ads.network.adapter.format.MediationBannerAd
import com.ads.network.adapter.format.MediationInterstitialAd
import com.ads.network.adapter.format.MediationRewardedAd
import com.ads.network.adapter.format.UnifiedNativeAdRender
import com.ads.network.adapter.onAdsMain
import com.ads.network.adapter.reward
import com.vungle.ads.AdConfig
import com.vungle.ads.BannerAdListener
import com.vungle.ads.BaseAd
import com.vungle.ads.InitializationListener
import com.vungle.ads.InterstitialAd
import com.vungle.ads.InterstitialAdListener
import com.vungle.ads.NativeAd
import com.vungle.ads.NativeAdListener
import com.vungle.ads.RewardedAd
import com.vungle.ads.RewardedAdListener
import com.vungle.ads.VungleAdSize
import com.vungle.ads.VungleAds
import com.vungle.ads.VungleBannerView
import com.vungle.ads.VungleError
import com.vungle.ads.VunglePrivacySettings

class LiftoffAdapter : Adapter() {
    override fun initialize(
        context: Context,
        configuration: MediationConfiguration,
        callback: InitializationCompleteCallback,
    ) {
        val id = configuration.serverParameters.getString("appId")
        if (id.isNullOrBlank()) {
            callback.onInitializationFailed("Missing Liftoff app ID")
            return
        }
        VungleAds.init(
            context.applicationContext,
            id,
            object : InitializationListener {
                override fun onSuccess() {
                    callback.onInitializationSucceeded()
                }

                override fun onError(error: VungleError) {
                    callback.onInitializationFailed(error.message ?: "Liftoff operation failed")
                }
            },
        )
    }

    override fun updatePrivacy(context: Context, configuration: MediationConfiguration) {
        val p = configuration.serverParameters
        if (p.containsKey("hasConsent"))
            VunglePrivacySettings.setGDPRStatus(
                p.getBoolean("hasConsent"),
                "publisher-cmp",
            )
        if (p.containsKey("doNotSell"))
            VunglePrivacySettings.setCCPAStatus(!p.getBoolean("doNotSell"))
        if (p.containsKey("ageRestricted"))
            VunglePrivacySettings.setCOPPAStatus(p.getBoolean("ageRestricted"))
    }

    override fun loadInterstitialAd(
        configuration: MediationInterstitialAdConfiguration,
        callback: MediationAdLoadCallback<MediationInterstitialAd, MediationInterstitialAdCallback>,
    ) {
        val ad = InterstitialAd(configuration.context, configuration.adUnit, AdConfig())
        lateinit var slot: InterstitialSlot
        slot =
            InterstitialSlot(
                {
                    if (ad.canPlayAd() == true) ad.play(it)
                    else slot.events?.onAdFailedToShow(AdError("Liftoff ad not ready"))
                },
                { ad.adListener = null },
            )
        ad.adListener =
            Listener(
                { slot.events = callback.onSuccess(slot) },
                callback::onFailure,
                { slot.events },
                { slot.events?.onAdFailedToShow(it) },
            )
        ad.load(null)
    }

    override fun loadRewardedAd(
        configuration: MediationRewardedAdConfiguration,
        callback: MediationAdLoadCallback<MediationRewardedAd, MediationRewardedAdCallback>,
    ) {
        val ad = RewardedAd(configuration.context, configuration.adUnit, AdConfig())
        lateinit var slot: RewardedSlot
        slot =
            RewardedSlot(
                {
                    if (ad.canPlayAd() == true) ad.play(it)
                    else slot.events?.onAdFailedToShow(AdError("Liftoff ad not ready"))
                },
                { ad.adListener = null },
            )
        ad.adListener =
            Listener(
                { slot.events = callback.onSuccess(slot) },
                callback::onFailure,
                { slot.events },
                { slot.events?.onAdFailedToShow(it) },
                { slot.events?.onUserEarnedReward(reward(1, "reward")) },
            )
        ad.load(null)
    }

    override fun loadBannerAd(
        configuration: MediationBannerAdConfiguration,
        callback: MediationAdLoadCallback<MediationBannerAd, MediationBannerAdCallback>,
    ) {
        val view =
            VungleBannerView(configuration.context, configuration.adUnit, VungleAdSize.BANNER)
        val slot = BannerSlot(view) { view.finishAd() }
        view.adListener =
            Listener(
                { slot.events = callback.onSuccess(slot) },
                {
                    view.finishAd()
                    callback.onFailure(it)
                },
                { slot.events },
            )
        view.load(null)
    }

    override fun loadNativeAd(
        configuration: MediationNativeAdConfiguration,
        callback: MediationAdLoadCallback<UnifiedNativeAdRender, MediationNativeAdCallback>,
    ) {
        val ad = NativeAd(configuration.context, configuration.adUnit)
        val slot =
            NativeSlot(
                bind = { layout ->
                    layout.detach()
                    com.bumptech.glide.Glide.with(configuration.context)
                        .load(ad.getAppIcon())
                        .into(layout.icon)
                    layout.headline.text = ad.getAdTitle()
                    layout.body.text = ad.getAdBodyText()
                    layout.callToAction.text = ad.getAdCallToActionText()
                    val media = com.vungle.ads.internal.ui.view.MediaView(configuration.context)
                    layout.media(media)
                    FrameLayout(configuration.context).also { root ->
                        root.addView(layout.mainView)
                        ad.registerViewForInteraction(
                            root,
                            media,
                            layout.icon,
                            listOf(layout.callToAction, layout.headline),
                        )
                    }
                },
                release = {
                    ad.unregisterView()
                    ad.adListener = null
                },
            )
        ad.adListener =
            Listener(
                { slot.events = callback.onSuccess(slot) },
                callback::onFailure,
                { slot.events },
            )
        ad.load(null)
    }

    private class Listener(
        val loaded: () -> Unit,
        val failed: (AdError) -> Unit,
        val events: () -> MediationAdCallback?,
        val showFailed: (AdError) -> Unit = {},
        val earned: () -> Unit = {},
    ) : InterstitialAdListener, RewardedAdListener, BannerAdListener, NativeAdListener {
        override fun onAdLoaded(ad: BaseAd) = onAdsMain(loaded)

        override fun onAdFailedToLoad(ad: BaseAd, error: VungleError) {
            failed(AdError(error.message ?: "Liftoff operation failed"))
        }

        override fun onAdFailedToPlay(ad: BaseAd, error: VungleError) {
            showFailed(AdError(error.message ?: "Liftoff operation failed"))
        }

        override fun onAdStart(ad: BaseAd) {
            events()?.onAdOpened()
        }

        override fun onAdEnd(ad: BaseAd) {
            events()?.onAdClosed()
        }

        override fun onAdImpression(ad: BaseAd) {
            events()?.reportAdImpression()
        }

        override fun onAdClicked(ad: BaseAd) {
            events()?.reportAdClicked()
        }

        override fun onAdLeftApplication(ad: BaseAd) {}

        override fun onAdRewarded(ad: BaseAd) = earned()
    }
}
