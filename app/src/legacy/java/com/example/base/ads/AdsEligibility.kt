package com.example.base.ads

import com.ads.sdk.core.impl.AdmobManager

/** App requests require both Remote Config and the current UMP result. */
object AdsEligibility {
    private var remoteEnabled = false
    private var consentAllowed = false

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

    private fun publish() {
        AdmobManager.enableAds = remoteEnabled && consentAllowed
    }
}
