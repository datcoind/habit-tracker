package com.ads.network.unity

import android.app.Activity
import android.content.Context
import com.ads.network.adapter.*
import com.ads.network.adapter.callback.*
import com.ads.network.adapter.config.*
import com.ads.network.adapter.format.*
import com.unity3d.ads.*
import com.unity3d.ads.metadata.MetaData
import com.unity3d.services.banners.*

class UnityAdapter : Adapter() {
    override fun initialize(context: Context, configuration: MediationConfiguration, callback: InitializationCompleteCallback) {
        val id = configuration.serverParameters.getString("gameId")
        if (id.isNullOrBlank()) { callback.onInitializationFailed("Missing Unity game ID"); return }
        UnityAds.initialize(context.applicationContext, id, configuration.serverParameters.getBoolean("testMode"), object : IUnityAdsInitializationListener {
            override fun onInitializationComplete() { callback.onInitializationSucceeded() }
            override fun onInitializationFailed(error: UnityAds.UnityAdsInitializationError, message: String) { callback.onInitializationFailed(message) }
        })
    }
    override fun updatePrivacy(context: Context, configuration: MediationConfiguration) {
        val p = configuration.serverParameters
        MetaData(context).apply {
            if (p.containsKey("hasConsent")) set("gdpr.consent", p.getBoolean("hasConsent"))
            if (p.containsKey("doNotSell")) set("privacy.consent", !p.getBoolean("doNotSell"))
            if (p.containsKey("ageRestricted")) set("user.nonbehavioral", p.getBoolean("ageRestricted"))
            commit()
        }
    }
    override fun loadInterstitialAd(configuration: MediationInterstitialAdConfiguration, callback: MediationAdLoadCallback<MediationInterstitialAd, MediationInterstitialAdCallback>) {
        lateinit var slot: InterstitialSlot
        slot = InterstitialSlot({ context -> UnityAds.show(context as Activity, configuration.adUnit, showListener({slot.events}, { slot.events?.onAdFailedToShow(it) })) })
        load(configuration.adUnit, { slot.events = callback.onSuccess(slot) }, callback::onFailure)
    }
    override fun loadRewardedAd(configuration: MediationRewardedAdConfiguration, callback: MediationAdLoadCallback<MediationRewardedAd, MediationRewardedAdCallback>) {
        lateinit var slot: RewardedSlot
        slot = RewardedSlot({ context -> UnityAds.show(context as Activity, configuration.adUnit, showListener({slot.events}, { slot.events?.onAdFailedToShow(it) }, { slot.events?.onUserEarnedReward(reward(1,"reward")) })) })
        load(configuration.adUnit, { slot.events = callback.onSuccess(slot) }, callback::onFailure)
    }
    private fun load(id: String, success: () -> Unit, failed: (AdError) -> Unit) {
        UnityAds.load(id, object : IUnityAdsLoadListener {
            override fun onUnityAdsAdLoaded(placementId: String) = onAdsMain(success)
            override fun onUnityAdsFailedToLoad(placementId: String, error: UnityAds.UnityAdsLoadError, message: String) { failed(AdError(message)) }
        })
    }
    private fun showListener(events: () -> MediationAdCallback?, failed: (AdError) -> Unit, earned: () -> Unit = {}) = object : IUnityAdsShowListener {
        override fun onUnityAdsShowFailure(id: String, error: UnityAds.UnityAdsShowError, message: String) { failed(AdError(message)) }
        override fun onUnityAdsShowStart(id: String) { events()?.onAdOpened(); events()?.reportAdImpression() }
        override fun onUnityAdsShowClick(id: String) { events()?.reportAdClicked() }
        override fun onUnityAdsShowComplete(id: String, state: UnityAds.UnityAdsShowCompletionState) {
            if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) earned()
            events()?.onAdClosed()
        }
    }
    override fun loadBannerAd(configuration: MediationBannerAdConfiguration, callback: MediationAdLoadCallback<MediationBannerAd, MediationBannerAdCallback>) {
        val view = BannerView(configuration.context as Activity, configuration.adUnit, UnityBannerSize(configuration.adSize.getWidth(configuration.context),configuration.adSize.getHeight(configuration.context)))
        val slot = BannerSlot(view) { view.destroy() }
        view.listener = object : BannerView.IListener {
            override fun onBannerLoaded(view: BannerView) = onAdsMain { slot.events = callback.onSuccess(slot) }
            override fun onBannerFailedToLoad(view: BannerView, error: BannerErrorInfo) { view.destroy(); callback.onFailure(AdError(error.errorMessage)) }
            override fun onBannerClick(view: BannerView) { slot.events?.reportAdClicked() }
            override fun onBannerLeftApplication(view: BannerView) { slot.events?.onAdLeftApplication() }
            override fun onBannerShown(view: BannerView) { slot.events?.reportAdImpression() }
        }
        view.load()
    }
}
