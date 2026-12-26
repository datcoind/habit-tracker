package com.example.base.ads

import com.example.base.firebase.RemoteConfigCache
import com.example.base.firebase.RemoteKey
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class RemoteConfigCacheTest {
    @After fun reset() = RemoteConfigCache.init(emptyMap())

    @Test fun firstOfflineLaunchHasUsableDefaults() {
        RemoteConfigCache.init(emptyMap())
        assertFalse(RemoteConfigCache.enableAds)
        assertTrue(RemoteConfigCache.isShowOnboardScreen)
        assertTrue(RemoteConfigCache.isShowInterSplash)
        assertFalse(RemoteConfigCache.isShowLanguageScreenReopen)
        assertEquals(15000L, RemoteConfigCache.timeoutSplash)
    }

    @Test fun storedValuesOverrideBundledDefaultsWithoutLosingMissingKeys() {
        RemoteConfigCache.init(
            mapOf("is_show_onboard_screen" to "true", "timeout_splash" to "15000"),
            mapOf("enable_ads" to "true", "timeout_splash" to "25000")
        )
        assertTrue(RemoteConfigCache.enableAds)
        assertTrue(RemoteConfigCache.isShowOnboardScreen)
        assertEquals(25000L, RemoteConfigCache.timeoutSplash)
    }

    @Test fun malformedScalarValuesDoNotCrashScreens() {
        RemoteConfigCache.init(mapOf(
            "enable_ads" to "invalid", "is_show_onboard_screen" to "invalid",
            "timeout_splash" to "not a number"
        ))
        assertFalse(RemoteConfigCache.enableAds)
        assertTrue(RemoteConfigCache.isShowOnboardScreen)
        assertEquals(15000L, RemoteConfigCache.timeoutSplash)
    }

    @Test fun nonpositiveTimeoutCannotImmediatelySkipSplashAd() {
        for (timeout in listOf("0", "-100")) {
            RemoteConfigCache.init(mapOf("timeout_splash" to timeout))
            assertEquals(15000L, RemoteConfigCache.timeoutSplash)
        }
    }

    @Test fun explicitFalseIsPreserved() {
        RemoteConfigCache.init(mapOf("is_show_onboard_screen" to "false"))
        assertFalse(RemoteConfigCache.isShowOnboardScreen)
    }

    @Test fun snapshotReplacementDoesNotKeepRemovedOverride() {
        RemoteConfigCache.init(emptyMap(), mapOf("enable_ads" to "true"))
        RemoteConfigCache.init(mapOf("enable_ads" to "false"))
        assertFalse(RemoteConfigCache.enableAds)
        assertTrue(RemoteConfigCache.contains(RemoteKey.ENABLE_ADS))
    }
    @Test fun invalidRemoteUsesSuppliedDefaultsBeforeBuiltInValues() {
        RemoteConfigCache.init(
            mapOf("timeout_splash" to "30000", "is_show_language_screen_reopen" to "true"),
            mapOf("timeout_splash" to "invalid", "is_show_language_screen_reopen" to "invalid")
        )
        assertEquals(30000L, RemoteConfigCache.timeoutSplash)
        assertTrue(RemoteConfigCache.isShowLanguageScreenReopen)
    }

    @Test fun validRemoteStillOverridesDifferentSuppliedDefaults() {
        RemoteConfigCache.init(
            mapOf("timeout_splash" to "30000", "is_show_onboard_screen" to "true"),
            mapOf("timeout_splash" to "20000", "is_show_onboard_screen" to "false")
        )
        assertEquals(20000L, RemoteConfigCache.timeoutSplash)
        assertFalse(RemoteConfigCache.isShowOnboardScreen)
    }

    @Test fun invalidDefaultsAndRemoteFallBackToBuiltInValues() {
        RemoteConfigCache.init(
            mapOf("timeout_splash" to "0", "is_show_onboard_screen" to "invalid"),
            mapOf("timeout_splash" to "-1", "is_show_onboard_screen" to "invalid")
        )
        assertEquals(15000L, RemoteConfigCache.timeoutSplash)
        assertTrue(RemoteConfigCache.isShowOnboardScreen)
    }

    @Test fun firstOpenLanguageFlagControlsLanguageScreen() {
        RemoteConfigCache.init(mapOf("is_show_language_screen" to "true"))
        assertTrue(RemoteConfigCache.isShowLanguageScreen)
        RemoteConfigCache.init(mapOf("is_show_language_screen" to "false"))
        assertFalse(RemoteConfigCache.isShowLanguageScreen)
    }

    @Test fun firstOpenAndReopenLanguageFlagsAreIndependent() {
        RemoteConfigCache.init(mapOf(
            "is_show_language_screen" to "false",
            "is_show_language_screen_reopen" to "true"
        ))
        assertFalse(RemoteConfigCache.isShowLanguageScreen)
        assertTrue(RemoteConfigCache.isShowLanguageScreenReopen)
        RemoteConfigCache.init(mapOf(
            "is_show_language_screen" to "true",
            "is_show_language_screen_reopen" to "false"
        ))
        assertTrue(RemoteConfigCache.isShowLanguageScreen)
        assertFalse(RemoteConfigCache.isShowLanguageScreenReopen)
    }

    @Test fun remoteTimeoutHasUpperBound() {
        RemoteConfigCache.init(mapOf("timeout_splash" to Long.MAX_VALUE.toString()))
        assertEquals(90_000L, RemoteConfigCache.timeoutSplash)
    }

    @Test fun publishedSnapshotDoesNotKeepMutableDefaultMap() {
        val defaults = mutableMapOf("timeout_splash" to "30000")
        RemoteConfigCache.init(defaults, mapOf("timeout_splash" to "invalid"))
        defaults["timeout_splash"] = "40000"
        assertEquals(30000L, RemoteConfigCache.timeoutSplash)
    }
}
