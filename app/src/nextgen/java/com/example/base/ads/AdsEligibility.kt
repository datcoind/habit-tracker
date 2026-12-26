package com.example.base.ads

object AdsEligibility {
    private var remote = false
    private var consent = false
    private var premium = false
    val enabled get() = remote && consent && !premium
    fun setPremiumActive(active: Boolean) { premium = active }

    fun setRemoteEnabled(enabled: Boolean) {
        remote = enabled
    }

    fun setConsentAllowed(allowed: Boolean) {
        consent = allowed
    }
}
