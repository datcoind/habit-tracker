package com.ads.network.bundle

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ads.network.switching.AdNetwork
import com.ads.network.switching.AdapterFactory
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InstalledNetworksTest {
    @Test
    fun everyNextGenStackNetworkHasAnInstantiableAdapter() {
        AdNetwork.entries.forEach { network ->
            assertNotNull(
                "Missing adapter for ${network.key}",
                AdapterFactory.INSTALLED.create(network)
            )
        }
    }
}
