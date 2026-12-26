package com.ads.network.meta

import android.content.Context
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
import com.ads.network.adapter.config.MediationAdConfiguration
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
import com.facebook.ads.Ad
import com.facebook.ads.AdOptionsView
import com.facebook.ads.AdSettings
import com.facebook.ads.AdView
import com.facebook.ads.AudienceNetworkAds
import com.facebook.ads.InterstitialAd
import com.facebook.ads.InterstitialAdListener
import com.facebook.ads.MediaView
import com.facebook.ads.NativeAd
import com.facebook.ads.NativeAdLayout
import com.facebook.ads.NativeAdListener
import com.facebook.ads.RewardedVideoAd
import com.facebook.ads.RewardedVideoAdListener

/** Meta's auction result is request-scoped; never emulate bidding with a placement ID alone. */
class MetaAdapter : Adapter() {
    override fun initialize(
        context: Context,
        configuration: MediationConfiguration,
        callback: InitializationCompleteCallback,
    ) {
        val ids =
            configuration.serverParameters
                .getString("placementIds")
                ?.split(';')
                ?.map(String::trim)
                ?.filter(String::isNotEmpty)
        if (ids.isNullOrEmpty()) {
            callback.onInitializationFailed("Missing Meta placement IDs")
            return
        }
        AudienceNetworkAds.buildInitSettings(context.applicationContext)
            .withPlacementIds(ids)
            .withInitListener { result ->
                if (result.isSuccess) callback.onInitializationSucceeded()
                else callback.onInitializationFailed(result.message)
            }
            .initialize()
    }

    override fun updatePrivacy(context: Context, configuration: MediationConfiguration) {
        val p = configuration.serverParameters
        if (p.containsKey("doNotSell"))
            AdSettings.setDataProcessingOptions(
                if (p.getBoolean("doNotSell")) arrayOf("LDU") else emptyArray()
            )
    }

    private fun bid(configuration: MediationAdConfiguration): String =
        configuration.adRequest
            ?.networkExtras
            ?.get(javaClass.name)
            ?.getString("bidPayload")
            ?.takeIf(String::isNotBlank) ?: error("Meta auction payload missing")

    override fun loadInterstitialAd(
        configuration: MediationInterstitialAdConfiguration,
        callback: MediationAdLoadCallback<MediationInterstitialAd, MediationInterstitialAdCallback>,
    ) {
        val ad = InterstitialAd(configuration.context, configuration.adUnit)
        lateinit var slot: InterstitialSlot
        slot =
            InterstitialSlot(
                { if (!ad.show()) slot.events?.onAdFailedToShow(AdError("Meta display rejected")) },
                { ad.destroy() },
            )
        val listener =
            Listener(
                { slot.events = callback.onSuccess(slot) },
                callback::onFailure,
                { slot.events },
                { slot.events?.onAdFailedToShow(it) },
            )
        ad.loadAd(
            ad.buildLoadAdConfig().withAdListener(listener).withBid(bid(configuration)).build()
        )
    }

    override fun loadRewardedAd(
        configuration: MediationRewardedAdConfiguration,
        callback: MediationAdLoadCallback<MediationRewardedAd, MediationRewardedAdCallback>,
    ) {
        val ad = RewardedVideoAd(configuration.context, configuration.adUnit)
        lateinit var slot: RewardedSlot
        slot =
            RewardedSlot(
                { if (!ad.show()) slot.events?.onAdFailedToShow(AdError("Meta display rejected")) },
                { ad.destroy() },
            )
        val listener =
            Listener(
                { slot.events = callback.onSuccess(slot) },
                callback::onFailure,
                { slot.events },
                { slot.events?.onAdFailedToShow(it) },
                { slot.events?.onUserEarnedReward(reward(1, "reward")) },
            )
        ad.loadAd(
            ad.buildLoadAdConfig().withAdListener(listener).withBid(bid(configuration)).build()
        )
    }

    override fun loadBannerAd(
        configuration: MediationBannerAdConfiguration,
        callback: MediationAdLoadCallback<MediationBannerAd, MediationBannerAdCallback>,
    ) {
        val view =
            AdView(
                configuration.context,
                configuration.adUnit,
                com.facebook.ads.AdSize.BANNER_HEIGHT_50,
            )
        val slot = BannerSlot(view) { view.destroy() }
        val listener =
            Listener(
                { slot.events = callback.onSuccess(slot) },
                {
                    view.destroy()
                    callback.onFailure(it)
                },
                { slot.events },
            )
        view.loadAd(
            view.buildLoadAdConfig().withAdListener(listener).withBid(bid(configuration)).build()
        )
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
                    val root = NativeAdLayout(configuration.context)
                    root.addView(layout.mainView)
                    val media = MediaView(configuration.context)
                    layout.media(media)
                    val icon = MediaView(configuration.context)
                    layout.iconSlot.removeAllViews()
                    layout.iconSlot.addView(
                        icon,
                        android.widget.FrameLayout.LayoutParams(96, 96),
                    )
                    layout.headline.text = ad.adHeadline
                    layout.body.text = ad.adBodyText
                    layout.callToAction.text = ad.adCallToAction
                    layout.adChoices.addView(AdOptionsView(configuration.context, ad, root))
                    ad.registerViewForInteraction(
                        root,
                        media,
                        icon,
                        listOf(layout.callToAction, layout.headline),
                    )
                    root
                },
                release = {
                    ad.unregisterView()
                    ad.destroy()
                },
            )
        val listener =
            Listener(
                { slot.events = callback.onSuccess(slot) },
                callback::onFailure,
                { slot.events },
            )
        ad.loadAd(
            ad.buildLoadAdConfig().withAdListener(listener).withBid(bid(configuration)).build()
        )
    }

    private class Listener(
        val loaded: () -> Unit,
        val failed: (AdError) -> Unit,
        val events: () -> MediationAdCallback?,
        val showFailed: (AdError) -> Unit = {},
        val earned: () -> Unit = {},
    ) : InterstitialAdListener, RewardedVideoAdListener, NativeAdListener {
        private var loadedOnce = false
        private var shown = false

        override fun onAdLoaded(ad: Ad) = onAdsMain {
            if (!loadedOnce) {
                loadedOnce = true
                loaded()
            }
        }

        override fun onError(ad: Ad, error: com.facebook.ads.AdError) {
            if (loadedOnce) showFailed(AdError(error.errorMessage))
            else failed(AdError(error.errorMessage))
        }

        override fun onAdClicked(ad: Ad) {
            events()?.reportAdClicked()
        }

        override fun onLoggingImpression(ad: Ad) {
            if (!shown) {
                shown = true
                events()?.onAdOpened()
            }
            events()?.reportAdImpression()
        }

        override fun onInterstitialDisplayed(ad: Ad) {
            if (!shown) {
                shown = true
                events()?.onAdOpened()
            }
        }

        override fun onInterstitialDismissed(ad: Ad) {
            events()?.onAdClosed()
        }

        override fun onRewardedVideoCompleted() = earned()

        override fun onRewardedVideoClosed() {
            events()?.onAdClosed()
        }

        override fun onMediaDownloaded(ad: Ad) {}
    }
}
