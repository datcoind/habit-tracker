package com.example.base.ads

import com.ads.sdk.core.impl.AdmobManager
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AdsEligibilityTest {
    @Before fun reset() {
        AdsEligibility.setRemoteEnabled(false)
        AdsEligibility.setConsentAllowed(false)
    }

    @After fun cleanUp() = reset()

    @Test fun remoteConfigCannotEnableAdsBeforeConsent() {
        AdsEligibility.setRemoteEnabled(true)
        assertFalse(AdmobManager.enableAds)
    }

    @Test fun consentCannotOverrideRemoteDisable() {
        AdsEligibility.setConsentAllowed(true)
        assertFalse(AdmobManager.enableAds)
    }

    @Test fun bothConditionsEnableAdsInEitherArrivalOrder() {
        AdsEligibility.setRemoteEnabled(true)
        AdsEligibility.setConsentAllowed(true)
        assertTrue(AdmobManager.enableAds)
        reset()
        AdsEligibility.setConsentAllowed(true)
        AdsEligibility.setRemoteEnabled(true)
        assertTrue(AdmobManager.enableAds)
    }

    @Test fun remoteRefreshCannotOverrideDeniedConsent() {
        AdsEligibility.setRemoteEnabled(true)
        AdsEligibility.setConsentAllowed(false)
        AdsEligibility.setRemoteEnabled(true)
        assertFalse(AdmobManager.enableAds)
    }

    @Test fun eitherConditionCanDisablePreviouslyEnabledAds() {
        AdsEligibility.setRemoteEnabled(true)
        AdsEligibility.setConsentAllowed(true)
        AdsEligibility.setRemoteEnabled(false)
        assertFalse(AdmobManager.enableAds)
        AdsEligibility.setRemoteEnabled(true)
        assertTrue(AdmobManager.enableAds)
        AdsEligibility.setConsentAllowed(false)
        assertFalse(AdmobManager.enableAds)
    }
}
