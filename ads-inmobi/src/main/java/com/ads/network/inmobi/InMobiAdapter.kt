package com.ads.network.inmobi

import android.content.Context
import com.ads.network.adapter.*
import com.ads.network.adapter.callback.*
import com.ads.network.adapter.config.*
import com.ads.network.adapter.format.*
import com.inmobi.ads.*
import com.inmobi.ads.listeners.*
import com.inmobi.sdk.InMobiSdk
import org.json.JSONObject

class InMobiAdapter : Adapter() {
    private fun privacy(configuration: MediationConfiguration) = JSONObject().apply {
        val p = configuration.serverParameters
        if (p.containsKey("gdprApplies")) put("gdpr", if(p.getBoolean("gdprApplies")) "1" else "0")
        if (p.containsKey("hasConsent")) put("gdpr_consent_available", p.getBoolean("hasConsent"))
    }
    override fun initialize(context: Context, configuration: MediationConfiguration, callback: InitializationCompleteCallback) {
        val id = configuration.serverParameters.getString("accountId")
        if (id.isNullOrBlank()) { callback.onInitializationFailed("Missing InMobi account ID"); return }
        InMobiSdk.init(context.applicationContext, id, privacy(configuration), object : com.inmobi.sdk.SdkInitializationListener {
            override fun onInitializationComplete(error: Error?) {
                if (error == null) callback.onInitializationSucceeded() else callback.onInitializationFailed("InMobi initialization failed")
            }
        })
    }
    override fun updatePrivacy(context: Context, configuration: MediationConfiguration) {
        InMobiSdk.updateGDPRConsent(privacy(configuration))
        if (configuration.serverParameters.containsKey("ageRestricted")) InMobiSdk.setIsAgeRestricted(configuration.serverParameters.getBoolean("ageRestricted"))
    }

    override fun loadInterstitialAd(configuration: MediationInterstitialAdConfiguration, callback: MediationAdLoadCallback<MediationInterstitialAd, MediationInterstitialAdCallback>) {
        lateinit var ad: InMobiInterstitial
        val slot = InterstitialSlot({ context -> ad.show(context) }, { ad.setListener(object : InterstitialAdEventListener() {}) })
        ad = InMobiInterstitial(configuration.context, configuration.adUnit.toLong(), object : InterstitialAdEventListener() {
            override fun onAdLoadSucceeded(ad: InMobiInterstitial, info: AdMetaInfo) = onAdsMain { slot.events = callback.onSuccess(slot) }
            override fun onAdLoadFailed(ad: InMobiInterstitial, status: InMobiAdRequestStatus) { callback.onFailure(AdError(status.message ?: "InMobi request failed")) }
            override fun onAdDisplayFailed(ad: InMobiInterstitial) { slot.events?.onAdFailedToShow(AdError("InMobi display failed")) }
            override fun onAdDisplayed(ad: InMobiInterstitial, info: AdMetaInfo) { slot.events?.onAdOpened() }
            override fun onAdDismissed(ad: InMobiInterstitial) { slot.events?.onAdClosed() }
            override fun onAdClicked(ad: InMobiInterstitial, values: Map<Any, Any>?) { slot.events?.reportAdClicked() }
            override fun onAdImpression(ad: InMobiInterstitial) { slot.events?.reportAdImpression() }
        })
        ad.load()
    }

    override fun loadRewardedAd(configuration: MediationRewardedAdConfiguration, callback: MediationAdLoadCallback<MediationRewardedAd, MediationRewardedAdCallback>) {
        lateinit var ad: InMobiInterstitial
        val slot = RewardedSlot({ context -> ad.show(context) }, { ad.setListener(object : InterstitialAdEventListener() {}) })
        ad = InMobiInterstitial(configuration.context, configuration.adUnit.toLong(), object : InterstitialAdEventListener() {
            override fun onAdLoadSucceeded(ad: InMobiInterstitial, info: AdMetaInfo) = onAdsMain { slot.events = callback.onSuccess(slot) }
            override fun onAdLoadFailed(ad: InMobiInterstitial, status: InMobiAdRequestStatus) { callback.onFailure(AdError(status.message ?: "InMobi request failed")) }
            override fun onAdDisplayFailed(ad: InMobiInterstitial) { slot.events?.onAdFailedToShow(AdError("InMobi display failed")) }
            override fun onAdDisplayed(ad: InMobiInterstitial, info: AdMetaInfo) { slot.events?.onAdOpened() }
            override fun onAdDismissed(ad: InMobiInterstitial) { slot.events?.onAdClosed() }
            override fun onAdClicked(ad: InMobiInterstitial, values: Map<Any, Any>?) { slot.events?.reportAdClicked() }
            override fun onAdImpression(ad: InMobiInterstitial) { slot.events?.reportAdImpression() }
            override fun onRewardsUnlocked(ad: InMobiInterstitial, rewards: Map<Any, Any>?) { slot.events?.onUserEarnedReward(reward(1,"reward")) }
        })
        ad.load()
    }

    override fun loadBannerAd(configuration: MediationBannerAdConfiguration, callback: MediationAdLoadCallback<MediationBannerAd, MediationBannerAdCallback>) {
        val view = InMobiBanner(configuration.context, configuration.adUnit.toLong())
        view.setBannerSize(configuration.adSize.getWidth(configuration.context), configuration.adSize.getHeight(configuration.context))
        val slot = BannerSlot(view) { view.destroy() }
        view.setListener(object : BannerAdEventListener() {
            override fun onAdLoadSucceeded(ad: InMobiBanner, info: AdMetaInfo) = onAdsMain { slot.events = callback.onSuccess(slot) }
            override fun onAdLoadFailed(ad: InMobiBanner, status: InMobiAdRequestStatus) { view.destroy(); callback.onFailure(AdError(status.message ?: "InMobi request failed")) }
            override fun onAdClicked(ad: InMobiBanner, values: Map<Any, Any>?) { slot.events?.reportAdClicked() }
            override fun onAdImpression(ad: InMobiBanner) { slot.events?.reportAdImpression() }
        })
        view.load()
    }
    override fun loadNativeAd(configuration: MediationNativeAdConfiguration, callback: MediationAdLoadCallback<UnifiedNativeAdRender, MediationNativeAdCallback>) {
        lateinit var ad: InMobiNative
        val slot = NativeSlot(bind = { layout ->
            layout.detach()
            com.bumptech.glide.Glide.with(configuration.context).load(ad.getAdIcon()?.url).into(layout.icon)
            layout.headline.text = ad.getAdTitle(); layout.body.text = ad.getAdDescription(); layout.callToAction.text = ad.getCtaText()
            ad.getMediaView()?.let(layout::media)
            ad.getAdChoiceIcon()?.let { choice -> (choice.parent as? android.view.ViewGroup)?.removeView(choice); layout.adChoices.addView(choice) }
            val data = com.inmobi.media.ads.nativeAd.InMobiNativeViewData.Builder(layout.mainView)
                .setTitleView(layout.headline).setDescriptionView(layout.body).setIconView(layout.icon).setCTAView(layout.callToAction).build()
            ad.registerViewForTracking(data)
            layout.mainView
        }, release = { ad.unTrackViews(); ad.destroy() })
        ad = InMobiNative(configuration.context, configuration.adUnit.toLong(), object : NativeAdEventListener() {
            override fun onAdLoadSucceeded(ad: InMobiNative, info: AdMetaInfo) = onAdsMain { slot.events = callback.onSuccess(slot) }
            override fun onAdLoadFailed(ad: InMobiNative, status: InMobiAdRequestStatus) { callback.onFailure(AdError(status.message ?: "InMobi request failed")) }
            override fun onAdClicked(ad: InMobiNative) { slot.events?.reportAdClicked() }
            override fun onAdImpression(ad: InMobiNative) { slot.events?.reportAdImpression() }
            override fun onAdFullScreenDisplayed(ad: InMobiNative) { slot.events?.onAdOpened() }
            override fun onAdFullScreenDismissed(ad: InMobiNative) { slot.events?.onAdClosed() }
        })
        ad.load()
    }
}
