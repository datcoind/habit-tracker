package com.example.base.ads

object AdsEligibility {
    private var remote = false
    private var consent = false
    val enabled get() = remote && consent
    fun setRemoteEnabled(enabled: Boolean) { remote = enabled }
    fun setConsentAllowed(allowed: Boolean) { consent = allowed }
}
