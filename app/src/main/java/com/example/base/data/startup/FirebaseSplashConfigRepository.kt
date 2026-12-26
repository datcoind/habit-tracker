package com.example.base.data.startup

import android.content.Context
import com.example.base.ads.AdUnit
import com.example.base.ads.AdsConfigManager
import com.example.base.domain.ads.AdNetworkRepository
import com.example.base.domain.startup.SplashAdPolicy
import com.example.base.domain.startup.SplashConfigRepository
import com.example.base.firebase.RemoteConfigCache
import com.example.base.firebase.RemoteConfigManager
import com.example.base.firebase.RemoteConfigState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

class FirebaseSplashConfigRepository(
    private val context: Context,
    private val networks: AdNetworkRepository,
    private val premium: com.example.base.domain.premium.PremiumRepository
) : SplashConfigRepository {
    override suspend fun prepare(): SplashAdPolicy {
        RemoteConfigManager.init(context)
        val ready = withTimeoutOrNull(16_000) {
            RemoteConfigManager.observe().first { it !is RemoteConfigState.Loading }
        }
        // Do not request ads if local initialization itself could not complete.
        if (ready !is RemoteConfigState.Success) return SplashAdPolicy()
        return SplashAdPolicy(
            enabled = !premium.active.value && RemoteConfigCache.enableAds && RemoteConfigCache.isShowInterSplash &&
                    AdsConfigManager.getInterstitial(AdUnit.INTER_SPLASH).isShow &&
                    networks.selection.value.enabled,
            timeoutMillis = RemoteConfigCache.timeoutSplash
        )
    }
}
