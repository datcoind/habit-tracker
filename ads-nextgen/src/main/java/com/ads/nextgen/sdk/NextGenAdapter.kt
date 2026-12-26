package com.ads.nextgen.sdk

import android.app.Activity
import android.content.Context
import com.ads.network.adapter.*
import com.ads.network.adapter.callback.*
import com.ads.network.adapter.config.*
import com.ads.network.adapter.format.*
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdValue
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.RequestConfiguration
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import kotlinx.coroutines.*

fun interface NextGenInitializer {
    fun initialize(context: Context, configuration: InitializationConfig, ready: () -> Unit)
}

/** Direct Next-Gen single-load integration, following Google's Kotlin NextGenExample. */
class NextGenAdapter
@JvmOverloads
constructor(
    private val initializer: NextGenInitializer =
        NextGenInitializer { context, configuration, ready ->
            MobileAds.initialize(context, configuration) { ready() }
        }
) : Adapter() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun initialize(
        context: Context,
        configuration: MediationConfiguration,
        callback: InitializationCompleteCallback,
    ) {
        val id = configuration.serverParameters.getString("appId")
        if (id.isNullOrBlank()) {
            callback.onInitializationFailed("Missing Google application ID")
            return
        }
        scope.launch {
            try {
                val config =
                    RequestConfiguration.Builder().setCoarseLocationCollectionEnabled(false).build()
                initializer.initialize(
                    context.applicationContext,
                    InitializationConfig.Builder(id).setRequestConfiguration(config).build(),
                ) {
                    onAdsMain { callback.onInitializationSucceeded() }
                }
            } catch (_: Exception) {
                onAdsMain { callback.onInitializationFailed("Next-Gen initialization failed") }
            }
        }
    }

    override fun loadInterstitialAd(
        configuration: MediationInterstitialAdConfiguration,
        callback: MediationAdLoadCallback<MediationInterstitialAd, MediationInterstitialAdCallback>,
    ) {
        com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd.load(
            AdRequest.Builder(configuration.adUnit).build(),
            object :
                AdLoadCallback<
                    com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
                > {
                override fun onAdLoaded(
                    ad: com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
                ) = onAdsMain {
                    lateinit var slot: InterstitialSlot
                    slot =
                        InterstitialSlot(
                            show = { context -> ad.show(context as Activity) },
                            release = { ad.destroy() },
                        )
                    ad.adEventCallback =
                        object :
                            com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback {
                            override fun onAdShowedFullScreenContent() {
                                slot.events?.onAdOpened()
                            }

                            override fun onAdDismissedFullScreenContent() {
                                slot.events?.onAdClosed()
                            }

                            override fun onAdFailedToShowFullScreenContent(
                                fullScreenContentError: FullScreenContentError
                            ) {
                                slot.events?.onAdFailedToShow(
                                    AdError(fullScreenContentError.message)
                                )
                            }

                            override fun onAdClicked() {
                                slot.events?.reportAdClicked()
                            }

                            override fun onAdImpression() {
                                slot.events?.reportAdImpression()
                            }

                            override fun onAdPaid(value: AdValue) {
                                slot.events?.onPaidEvent(
                                    value.currencyCode,
                                    value.precisionType.ordinal,
                                    value.valueMicros,
                                )
                            }
                        }
                    slot.events = callback.onSuccess(slot)
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    callback.onFailure(AdError(adError.message))
                }
            },
        )
    }

    override fun loadRewardedAd(
        configuration: MediationRewardedAdConfiguration,
        callback: MediationAdLoadCallback<MediationRewardedAd, MediationRewardedAdCallback>,
    ) {
        com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd.load(
            AdRequest.Builder(configuration.adUnit).build(),
            object :
                AdLoadCallback<com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd> {
                override fun onAdLoaded(
                    ad: com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd
                ) = onAdsMain {
                    lateinit var slot: RewardedSlot
                    var handedToSdk = false
                    slot =
                        RewardedSlot(
                            show = { context ->
                                handedToSdk = true
                                ad.show(context as Activity) { item ->
                                    slot.events?.onUserEarnedReward(reward(item.amount, item.type))
                                }
                            },
                            release = {
                                // A shown rewarded ad can still deliver its earned callback after
                                // dismissal.
                                if (!handedToSdk) ad.destroy()
                            },
                        )
                    ad.adEventCallback =
                        object :
                            com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback {
                            override fun onAdShowedFullScreenContent() {
                                slot.events?.onAdOpened()
                            }

                            override fun onAdDismissedFullScreenContent() {
                                slot.events?.onAdClosed()
                            }

                            override fun onAdFailedToShowFullScreenContent(
                                fullScreenContentError: FullScreenContentError
                            ) {
                                slot.events?.onAdFailedToShow(
                                    AdError(fullScreenContentError.message)
                                )
                            }

                            override fun onAdClicked() {
                                slot.events?.reportAdClicked()
                            }

                            override fun onAdImpression() {
                                slot.events?.reportAdImpression()
                            }

                            override fun onAdPaid(value: AdValue) {
                                slot.events?.onPaidEvent(
                                    value.currencyCode,
                                    value.precisionType.ordinal,
                                    value.valueMicros,
                                )
                            }
                        }
                    slot.events = callback.onSuccess(slot)
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    callback.onFailure(AdError(adError.message))
                }
            },
        )
    }

    override fun loadAppOpenAd(
        configuration: MediationAppOpenAdConfiguration,
        callback: MediationAdLoadCallback<MediationAppOpenAd, MediationAppOpenAdCallback>,
    ) {
        com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAd.load(
            AdRequest.Builder(configuration.adUnit).build(),
            object : AdLoadCallback<com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAd> {
                override fun onAdLoaded(
                    ad: com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAd
                ) = onAdsMain {
                    lateinit var slot: AppOpenSlot
                    slot =
                        AppOpenSlot(
                            show = { context -> ad.show(context as Activity) },
                            release = { ad.destroy() },
                        )
                    ad.adEventCallback =
                        object :
                            com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAdEventCallback {
                            override fun onAdShowedFullScreenContent() {
                                slot.events?.onAdOpened()
                            }

                            override fun onAdDismissedFullScreenContent() {
                                slot.events?.onAdClosed()
                            }

                            override fun onAdFailedToShowFullScreenContent(
                                fullScreenContentError: FullScreenContentError
                            ) {
                                slot.events?.onAdFailedToShow(
                                    AdError(fullScreenContentError.message)
                                )
                            }

                            override fun onAdClicked() {
                                slot.events?.reportAdClicked()
                            }

                            override fun onAdImpression() {
                                slot.events?.reportAdImpression()
                            }

                            override fun onAdPaid(value: AdValue) {
                                slot.events?.onPaidEvent(
                                    value.currencyCode,
                                    value.precisionType.ordinal,
                                    value.valueMicros,
                                )
                            }
                        }
                    slot.events = callback.onSuccess(slot)
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    callback.onFailure(AdError(adError.message))
                }
            },
        )
    }

    override fun loadBannerAd(
        configuration: MediationBannerAdConfiguration,
        callback: MediationAdLoadCallback<MediationBannerAd, MediationBannerAdCallback>,
    ) {
        val view = com.google.android.libraries.ads.mobile.sdk.banner.AdView(configuration.context)
        val slot = BannerSlot(view) { view.destroy() }
        val size =
            com.google.android.libraries.ads.mobile.sdk.banner.AdSize
                .getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                    configuration.context,
                    configuration.adSize.getWidth(configuration.context),
                )
        val request =
            com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest.Builder(
                    configuration.adUnit,
                    size,
                )
                .build()
        view.loadAd(
            request,
            object : AdLoadCallback<com.google.android.libraries.ads.mobile.sdk.banner.BannerAd> {
                override fun onAdLoaded(
                    ad: com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
                ) = onAdsMain {
                    ad.adEventCallback =
                        object :
                            com.google.android.libraries.ads.mobile.sdk.banner.BannerAdEventCallback {
                            override fun onAdClicked() {
                                slot.events?.reportAdClicked()
                            }

                            override fun onAdImpression() {
                                slot.events?.reportAdImpression()
                            }

                            override fun onAdPaid(value: AdValue) {
                                slot.events?.onPaidEvent(
                                    value.currencyCode,
                                    value.precisionType.ordinal,
                                    value.valueMicros,
                                )
                            }
                        }
                    slot.events = callback.onSuccess(slot)
                }

                override fun onAdFailedToLoad(adError: LoadAdError) = onAdsMain {
                    view.destroy()
                    callback.onFailure(AdError(adError.message))
                }
            },
        )
    }

    override fun loadNativeAd(
        configuration: MediationNativeAdConfiguration,
        callback: MediationAdLoadCallback<UnifiedNativeAdRender, MediationNativeAdCallback>,
    ) {
        val request =
            com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdRequest.Builder(
                    configuration.adUnit,
                    listOf(
                        com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd.NativeAdType
                            .NATIVE
                    ),
                )
                .build()
        com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoader.load(
            request,
            object : com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoaderCallback {
                override fun onNativeAdLoaded(
                    ad: com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
                ) = onAdsMain {
                    val slot =
                        NativeSlot(
                            bind = { layout ->
                                layout.detach()
                                val root =
                                    com.google.android.libraries.ads.mobile.sdk.nativead
                                        .NativeAdView(configuration.context)
                                root.addView(layout.mainView)
                                val media =
                                    com.google.android.libraries.ads.mobile.sdk.nativead.MediaView(
                                        configuration.context
                                    )
                                layout.media(media)
                                layout.headline.text = ad.headline
                                layout.body.visibility =
                                    if (ad.body.isNullOrBlank()) android.view.View.GONE
                                    else android.view.View.VISIBLE
                                layout.iconSlot.visibility =
                                    if (ad.icon == null) android.view.View.GONE
                                    else android.view.View.VISIBLE
                                layout.callToAction.visibility =
                                    if (ad.callToAction.isNullOrBlank()) android.view.View.GONE
                                    else android.view.View.VISIBLE
                                layout.body.text = ad.body
                                layout.callToAction.text = ad.callToAction
                                layout.icon.setImageDrawable(ad.icon?.drawable)
                                root.headlineView = layout.headline
                                root.bodyView = layout.body
                                root.callToActionView = layout.callToAction
                                root.iconView = layout.icon
                                root.registerNativeAd(ad, media)
                                root
                            },
                            release = { ad.destroy() },
                        )
                    ad.adEventCallback =
                        object :
                            com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdEventCallback {
                            override fun onAdClicked() {
                                slot.events?.reportAdClicked()
                            }

                            override fun onAdImpression() {
                                slot.events?.reportAdImpression()
                            }

                            override fun onAdShowedFullScreenContent() {
                                slot.events?.onAdOpened()
                            }

                            override fun onAdDismissedFullScreenContent() {
                                slot.events?.onAdClosed()
                            }

                            override fun onAdPaid(value: AdValue) {
                                slot.events?.onPaidEvent(
                                    value.currencyCode,
                                    value.precisionType.ordinal,
                                    value.valueMicros,
                                )
                            }
                        }
                    slot.events = callback.onSuccess(slot)
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    callback.onFailure(AdError(adError.message))
                }
            },
        )
    }
}
