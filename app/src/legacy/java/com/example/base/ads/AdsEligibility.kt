package com.example.base.ads

import com.ads.sdk.core.impl.AdmobManager

/** App requests require both Remote Config and the current UMP result. */
object AdsEligibility {
    private var remoteEnabled = false
    private var consentAllowed = false
    private var premium = false

    @Synchronized
    fun setPremiumActive(active: Boolean) {
        premium = active
        publish()
    }

    @Synchronized
    fun setRemoteEnabled(enabled: Boolean) {
        remoteEnabled = enabled
        publish()
    }

    @Synchronized
    fun setConsentAllowed(allowed: Boolean) {
        consentAllowed = allowed
        publish()
    }

    val enabled: Boolean
        @Synchronized get() = remoteEnabled && consentAllowed && !premium

    private fun publish() {
        AdmobManager.enableAds = remoteEnabled && consentAllowed && !premium
    }
}
