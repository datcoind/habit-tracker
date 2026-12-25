package com.ads.network.switching

import android.os.Bundle
import com.ads.network.adapter.AdRequest
import com.ads.network.adapter.AdSize

/** Signals must come from the app's CMP. Null means no publisher override. */
data class PrivacySignals(
    val gdprApplies: Boolean? = null,
    val hasConsent: Boolean? = null,
    val doNotSell: Boolean? = null,
    val ageRestricted: Boolean? = null
)

class NetworkSettings(
    parameters: Map<String, String>,
    val privacy: PrivacySignals = PrivacySignals(),
    val testMode: Boolean = false
) {
    val parameters: Map<String, String> = parameters.toMap()
    internal fun bundle() = Bundle().apply {
        parameters.forEach { (key, value) -> putString(key, value) }
        putBoolean("testMode", testMode)
        privacy.gdprApplies?.let { putBoolean("gdprApplies", it) }
        privacy.hasConsent?.let { putBoolean("hasConsent", it) }
        privacy.doNotSell?.let { putBoolean("doNotSell", it) }
        privacy.ageRestricted?.let { putBoolean("ageRestricted", it) }
    }
}

/** Each format/placement has its own IDs for each network; IDs are not interchangeable. */
class AdPlacement(
    val key: String,
    val format: AdFormat,
    units: Map<AdNetwork, List<String>>,
    val bannerSize: AdSize = AdSize.BANNER,
    val request: AdRequest? = null,
    val bidPayload: String? = null
) {
    val units =
        units.mapValues { (_, ids) -> ids.map(String::trim).filter(String::isNotEmpty).distinct() }

    init {
        require(key.isNotBlank())
    }
}

fun interface ConsentGate {
    fun canRequestAds(network: AdNetwork): Boolean
}

enum class FailureCode { DISABLED, CONSENT, NOT_CONFIGURED, MISSING_ADAPTER, UNSUPPORTED_FORMAT, INVALID_ID, INIT_FAILED, LOAD_FAILED, TIMEOUT, CANCELLED, HOST_DESTROYED, SHOW_FAILED, BUSY, STALE }
data class AdFailure(val code: FailureCode, val network: AdNetwork?, val message: String)
data class AdRevenue(val currencyCode: String, val precisionType: Int, val valueMicros: Long)
data class EarnedReward(val amount: Int, val type: String)

interface AdEvents {
    fun onOpened() {}
    fun onClosed() {}
    fun onClicked() {}
    fun onImpression() {}
    fun onPaid(revenue: AdRevenue) {}
    fun onReward(reward: EarnedReward) {}
    fun onShowFailed(failure: AdFailure) {}
}

interface AdLoadListener {
    fun onLoaded(ad: LoadedAd)
    fun onFailure(failure: AdFailure)
}

fun interface AdRequestCancellation {
    fun cancel()
}
