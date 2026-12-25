package com.example.base.ads

import org.junit.Assert.assertEquals
import org.junit.Test

class SplashAdConfigTest {
    @Test fun selectedFormatUsesItsOwnRemoteSwitch() {
        for (showInter in listOf(false, true)) {
            for (interEnabled in listOf(false, true)) {
                for (openEnabled in listOf(false, true)) {
                    val config = InterstitialRemoteConfig(listOf("inter"), interEnabled)
                        .toSplashConfig(AppOpenRemoteConfig(listOf("open"), openEnabled), 1234L, showInter)
                    assertEquals(if (showInter) interEnabled else openEnabled, config.isShow)
                    assertEquals(showInter, config.isShowInter)
                    assertEquals(listOf("inter"), config.adIds)
                    assertEquals(listOf("open"), config.adOpenIds)
                    assertEquals(1234L, config.timeout)
                }
            }
        }
    }
}
