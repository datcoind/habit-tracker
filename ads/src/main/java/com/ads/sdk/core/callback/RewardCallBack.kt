package com.ads.sdk.core.callback

import com.ads.sdk.core.api.model.ContentAd
import com.google.android.gms.ads.rewarded.RewardItem

interface RewardCallBack : AdCallback<ContentAd> {
    fun onAdClose()
    fun onUserEarnedReward(rewardItem: RewardItem?)
    fun onRewardShow()
}