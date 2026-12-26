package com.ads.network.applovin

import android.app.Activity
import android.content.Context
import com.ads.network.adapter.AdError
import com.ads.network.adapter.Adapter
import com.ads.network.adapter.AppOpenSlot
import com.ads.network.adapter.BannerSlot
import com.ads.network.adapter.InterstitialSlot
import com.ads.network.adapter.NativeSlot
import com.ads.network.adapter.RewardedSlot
import com.ads.network.adapter.callback.InitializationCompleteCallback
import com.ads.network.adapter.callback.MediationAdCallback
import com.ads.network.adapter.callback.MediationAdLoadCallback
import com.ads.network.adapter.callback.MediationAppOpenAdCallback
import com.ads.network.adapter.callback.MediationBannerAdCallback
import com.ads.network.adapter.callback.MediationInterstitialAdCallback
import com.ads.network.adapter.callback.MediationNativeAdCallback
import com.ads.network.adapter.callback.MediationRewardedAdCallback
import com.ads.network.adapter.config.MediationAppOpenAdConfiguration
import com.ads.network.adapter.config.MediationBannerAdConfiguration
import com.ads.network.adapter.config.MediationConfiguration
import com.ads.network.adapter.config.MediationInterstitialAdConfiguration
import com.ads.network.adapter.config.MediationNativeAdConfiguration
import com.ads.network.adapter.config.MediationRewardedAdConfiguration
import com.ads.network.adapter.format.MediationAppOpenAd
import com.ads.network.adapter.format.MediationBannerAd
import com.ads.network.adapter.format.MediationInterstitialAd
import com.ads.network.adapter.format.MediationRewardedAd
import com.ads.network.adapter.format.UnifiedNativeAdRender
import com.ads.network.adapter.onAdsMain
import com.ads.network.adapter.reward
import com.applovin.mediation.MaxAd
import com.applovin.mediation.MaxAdFormat
import com.applovin.mediation.MaxAdViewAdListener
import com.applovin.mediation.MaxError
import com.applovin.mediation.MaxReward
import com.applovin.mediation.MaxRewardedAdListener
import com.applovin.mediation.ads.MaxAdView
import com.applovin.mediation.ads.MaxAppOpenAd
import com.applovin.mediation.ads.MaxInterstitialAd
import com.applovin.mediation.ads.MaxRewardedAd
import com.applovin.mediation.nativeAds.MaxNativeAdListener
import com.applovin.mediation.nativeAds.MaxNativeAdLoader
import com.applovin.mediation.nativeAds.MaxNativeAdView
import com.applovin.mediation.nativeAds.MaxNativeAdViewBinder
import com.applovin.sdk.AppLovinMediationProvider
import com.applovin.sdk.AppLovinPrivacySettings
import com.applovin.sdk.AppLovinSdk
import com.applovin.sdk.AppLovinSdkInitializationConfiguration

/** Direct MAX provider. No singleton ad shared across placement requests. */
class AppLovinAdapter : Adapter() {
    private lateinit var sdk: AppLovinSdk

    override fun initialize(
        context: Context,
        configuration: MediationConfiguration,
        callback: InitializationCompleteCallback,
    ) {
        val key = configuration.serverParameters.getString("sdkKey")
        if (key.isNullOrBlank()) {
            callback.onInitializationFailed("Missing MAX SDK key")
            return
        }
        sdk = AppLovinSdk.getInstance(context.applicationContext)
        sdk.initialize(
            AppLovinSdkInitializationConfiguration.builder(key)
                .setMediationProvider(AppLovinMediationProvider.MAX)
                .build()
        ) {
            onAdsMain { callback.onInitializationSucceeded() }
        }
    }

    override fun updatePrivacy(context: Context, configuration: MediationConfiguration) {
        val p = configuration.serverParameters
        check(!p.getBoolean("ageRestricted", false)) { "MAX is disabled for age-restricted users" }
        if (p.containsKey("hasConsent"))
            AppLovinPrivacySettings.setHasUserConsent(
                p.getBoolean("hasConsent"),
                context,
            )
        if (p.containsKey("doNotSell"))
            AppLovinPrivacySettings.setDoNotSell(
                p.getBoolean("doNotSell"),
                context,
            )
    }

    override fun loadInterstitialAd(
        configuration: MediationInterstitialAdConfiguration,
        callback: MediationAdLoadCallback<MediationInterstitialAd, MediationInterstitialAdCallback>,
    ) {
        val ad = MaxInterstitialAd(configuration.adUnit, sdk, configuration.context)
        val slot = InterstitialSlot({ ad.showAd(it as Activity) }, { ad.destroy() })
        ad.setListener(
            Listener(
                loaded = { slot.events = callback.onSuccess(slot) },
                failed = { callback.onFailure(it) },
                events = { slot.events },
                displayFailed = { slot.events?.onAdFailedToShow(it) },
            )
        )
        ad.setRevenueListener { paid(it, slot.events) }
        ad.loadAd()
    }

    override fun loadRewardedAd(
        configuration: MediationRewardedAdConfiguration,
        callback: MediationAdLoadCallback<MediationRewardedAd, MediationRewardedAdCallback>,
    ) {
        val ad = MaxRewardedAd.getInstance(configuration.adUnit, sdk, configuration.context)
        val slot = RewardedSlot({ ad.showAd(it as Activity) }, { ad.destroy() })
        ad.setListener(
            Listener(
                loaded = { slot.events = callback.onSuccess(slot) },
                failed = { callback.onFailure(it) },
                events = { slot.events },
                displayFailed = { slot.events?.onAdFailedToShow(it) },
                earned = { slot.events?.onUserEarnedReward(reward(it.amount, it.label)) },
            )
        )
        ad.setRevenueListener { paid(it, slot.events) }
        ad.loadAd()
    }

    override fun loadAppOpenAd(
        configuration: MediationAppOpenAdConfiguration,
        callback: MediationAdLoadCallback<MediationAppOpenAd, MediationAppOpenAdCallback>,
    ) {
        val ad = MaxAppOpenAd(configuration.adUnit, sdk)
        val slot = AppOpenSlot({ ad.showAd() }, { ad.destroy() })
        ad.setListener(
            Listener(
                loaded = { slot.events = callback.onSuccess(slot) },
                failed = { callback.onFailure(it) },
                events = { slot.events },
                displayFailed = { slot.events?.onAdFailedToShow(it) },
            )
        )
        ad.setRevenueListener { paid(it, slot.events) }
        ad.loadAd()
    }

    override fun loadBannerAd(
        configuration: MediationBannerAdConfiguration,
        callback: MediationAdLoadCallback<MediationBannerAd, MediationBannerAdCallback>,
    ) {
        val view = MaxAdView(configuration.adUnit, MaxAdFormat.BANNER, sdk, configuration.context)
        val slot = BannerSlot(view) { view.destroy() }
        adSize(view, configuration)
        view.setListener(
            Listener(
                loaded = { slot.events = callback.onSuccess(slot) },
                failed = {
                    view.destroy()
                    callback.onFailure(it)
                },
                events = { slot.events },
            )
        )
        view.setRevenueListener { paid(it, slot.events) }
        view.loadAd()
    }

    private fun adSize(view: MaxAdView, config: MediationBannerAdConfiguration) {
        val d = config.context.resources.displayMetrics.density
        view.layoutParams =
            android.view.ViewGroup.LayoutParams(
                (config.adSize.getWidth(config.context) * d).toInt(),
                (config.adSize.getHeight(config.context) * d).toInt(),
            )
    }

    override fun loadNativeAd(
        configuration: MediationNativeAdConfiguration,
        callback: MediationAdLoadCallback<UnifiedNativeAdRender, MediationNativeAdCallback>,
    ) {
        val loader = MaxNativeAdLoader(configuration.adUnit, sdk, configuration.context)
        var current: NativeSlot? = null
        loader.setNativeAdListener(
            object : MaxNativeAdListener() {
                override fun onNativeAdLoaded(view: MaxNativeAdView?, ad: MaxAd) = onAdsMain {
                    val slot =
                        NativeSlot(
                            bind = { layout ->
                                layout.detach()
                                val binder =
                                    MaxNativeAdViewBinder.Builder(layout.mainView)
                                        .setTitleTextViewId(layout.headline.id)
                                        .setBodyTextViewId(layout.body.id)
                                        .setIconImageViewId(layout.icon.id)
                                        .setMediaContentViewGroupId(layout.mediaContent.id)
                                        .setCallToActionButtonId(layout.callToAction.id)
                                        .setOptionsContentViewGroupId(layout.adChoices.id)
                                        .build()
                                MaxNativeAdView(binder, configuration.context).also {
                                    loader.render(it, ad)
                                }
                            },
                            release = { loader.destroy(ad) },
                        )
                    current = slot
                    slot.events = callback.onSuccess(slot)
                }

                override fun onNativeAdLoadFailed(adUnitId: String, error: MaxError) {
                    callback.onFailure(AdError(error.message))
                }

                override fun onNativeAdClicked(ad: MaxAd) {
                    current?.events?.reportAdClicked()
                }
            }
        )
        loader.setRevenueListener { paid(it, current?.events) }
        loader.loadAd()
    }

    private fun paid(ad: MaxAd, events: MediationAdCallback?) {
        if (ad.revenue.isFinite() && ad.revenue >= 0)
            events?.onPaidEvent(
                "USD",
                when (ad.revenuePrecision) {
                    "exact" -> 3
                    "estimated" -> 1
                    "publisher_defined" -> 2
                    else -> 0
                },
                kotlin.math.round(ad.revenue * 1_000_000).toLong(),
            )
    }

    private class Listener(
        val loaded: () -> Unit,
        val failed: (AdError) -> Unit,
        val events: () -> MediationAdCallback?,
        val displayFailed: (AdError) -> Unit = {},
        val earned: (MaxReward) -> Unit = {},
    ) : MaxRewardedAdListener, MaxAdViewAdListener {
        override fun onAdLoaded(ad: MaxAd) = onAdsMain(loaded)

        override fun onAdLoadFailed(id: String, error: MaxError) {
            failed(AdError(error.message))
        }

        override fun onAdDisplayed(ad: MaxAd) {
            events()?.onAdOpened()
            events()?.reportAdImpression()
        }

        override fun onAdHidden(ad: MaxAd) {
            events()?.onAdClosed()
        }

        override fun onAdClicked(ad: MaxAd) {
            events()?.reportAdClicked()
        }

        override fun onAdDisplayFailed(ad: MaxAd, error: MaxError) {
            displayFailed(AdError(error.message))
        }

        override fun onUserRewarded(ad: MaxAd, reward: MaxReward) = earned(reward)

        override fun onAdExpanded(ad: MaxAd) {
            events()?.onAdOpened()
        }

        override fun onAdCollapsed(ad: MaxAd) {
            events()?.onAdClosed()
        }
    }
}
