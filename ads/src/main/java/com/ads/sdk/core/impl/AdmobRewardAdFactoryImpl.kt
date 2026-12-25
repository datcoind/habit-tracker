package com.ads.sdk.core.impl

import android.app.Activity
import android.content.Context
import com.ads.sdk.core.api.model.ContentAd
import com.ads.sdk.core.callback.RewardCallBack
import com.ads.sdk.core.getAdRequest
import com.ads.sdk.tracking.TrackingUtils
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

class AdmobRewardAdFactoryImpl : AdmobRewardAdFactory {

    override fun requestRewardAd(
        context: Context,
        adId: String,
        adCallback: RewardCallBack
    ) {
        RewardedAd.load(
            context,
            adId,
            getAdRequest(),
            object : RewardedAdLoadCallback() {

                override fun onAdLoaded(rewardedAd: RewardedAd) {
                    super.onAdLoaded(rewardedAd)
                    rewardedAd.setOnPaidEventListener { adValue ->
                        TrackingUtils.logEventImpressionReward(context, adValue, adId, rewardedAd)
                    }
                    adCallback.onAdLoaded(ContentAd.ApRewardAd(rewardedAd))
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    super.onAdFailedToLoad(loadAdError)

                    adCallback.onAdFailedToLoad(loadAdError)
                }
            }
        )
    }

    override fun showRewardAd(
        activity: Activity,
        rewardedAd: RewardedAd,
        adCallback: RewardCallBack
    ) {

        setupFullScreenCallback(rewardedAd = rewardedAd, adCallback = adCallback)
        runCatching {
            rewardedAd.show(activity) { rewardItem ->
                adCallback.onUserEarnedReward(rewardItem)
            }
        }.onFailure { throwable ->
            adCallback.onAdFailedToShow(
                AdError(
                    99,
                    throwable.message ?: "Reward ad show failed",
                    "ADMOB_REWARD"
                )
            )
        }
    }

    private fun setupFullScreenCallback(
        rewardedAd: RewardedAd,
        adCallback: RewardCallBack
    ) {
        rewardedAd.fullScreenContentCallback =
            object : FullScreenContentCallback() {
                override fun onAdShowedFullScreenContent() {
                    super.onAdShowedFullScreenContent()
                    adCallback.onRewardShow()
                }

                override fun onAdDismissedFullScreenContent() {
                    super.onAdDismissedFullScreenContent()
                    adCallback.onAdClose()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    super.onAdFailedToShowFullScreenContent(adError)
                    adCallback.onAdFailedToShow(adError)
                }

                override fun onAdClicked() {
                    super.onAdClicked()
                    AdmobManager.onAdClicked()
                    adCallback.onAdClicked()
                }

                override fun onAdImpression() {
                    super.onAdImpression()
                    adCallback.onAdImpression()
                }
            }
    }
}