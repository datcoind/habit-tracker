package com.example.base.ads.premium

import com.example.base.ads.AdsEligibility
import com.example.base.ads.clearPreloadedAdsForPremium
import com.example.base.ads.network.AppNetworkAds
import com.example.base.domain.premium.PremiumRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PremiumAdsObserver(private val premium: PremiumRepository, private val ads: AppNetworkAds) {
    private var job: Job? = null
    fun start() {
        if (job != null) return
        AdsEligibility.setPremiumActive(premium.active.value)
        ads.applyPremiumStatus()
        job = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).launch {
            premium.active.collect { active ->
                AdsEligibility.setPremiumActive(active)
                ads.applyPremiumStatus()
                if (active) clearPreloadedAdsForPremium()
            }
        }
    }
}
