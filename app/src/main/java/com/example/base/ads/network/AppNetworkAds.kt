package com.example.base.ads.network

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import androidx.lifecycle.LifecycleOwner
import com.ads.network.switching.AdEvents
import com.ads.network.switching.AdFormat
import com.ads.network.switching.AdLoadListener
import com.ads.network.switching.AdNetwork
import com.ads.network.switching.AdPlacement
import com.ads.network.switching.AdRequestCancellation
import com.ads.network.switching.AdRevenue
import com.ads.network.switching.ConsentGate
import com.ads.network.switching.LoadedAd
import com.ads.network.switching.NetworkAds
import com.ads.network.switching.NetworkSettings
import com.example.base.BuildConfig
import com.example.base.domain.ads.AdNetworkRepository
import com.example.base.domain.ads.AdNetworkSelection
import com.example.base.domain.premium.PremiumRepository
import com.example.base.firebase.RemoteConfigCache
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/** One process-level router. It initializes no vendor until an explicitly eligible load. */
class AppNetworkAds(private val context: Context, private val premium: PremiumRepository) :
    AdNetworkRepository {

    private val preferences =
        context.getSharedPreferences("ad_network_selection", Context.MODE_PRIVATE)

    private val state =
        MutableStateFlow(
            AdNetworkSelection(
                AdNetwork.fromKey(
                    preferences.getString(
                        "network",
                        "nextgen",
                    ) ?: "nextgen"
                )
                    ?.key ?: "nextgen",
                preferences.getBoolean("enabled", true),
            )
        )
    override val selection = state.asStateFlow()
    private val config = runCatching {
        JSONObject(context.assets.open("ad_networks.json").bufferedReader().use { it.readText() })
    }
        .getOrDefault(JSONObject())
    private var consentCheckedThisLaunch = false
    val router =
        NetworkAds(
            ConsentGate { network ->
                RemoteConfigCache.enableAds &&
                        !premium.active.value &&
                        consentCheckedThisLaunch &&
                        state.value.enabled &&
                        UserMessagingPlatform.getConsentInformation(context).canRequestAds() &&
                        (network == AdNetwork.GMA_NEXTGEN ||
                                config.optJSONObject(network.key)
                                    ?.optBoolean("cmpConfigured", false) ==
                                true)
            }
        )
    var fullscreenNativeVisible = false

    init {
        AdNetwork.entries.forEach { network ->
            val params = config.optJSONObject(network.key)?.optJSONObject("parameters")
            val values =
                params
                    ?.keys()
                    ?.asSequence()
                    ?.associateWith { params.getString(it) }
                    .orEmpty()
                    .toMutableMap()
            if (network == AdNetwork.GMA_NEXTGEN) {
                val id =
                    context.packageManager
                        .getApplicationInfo(
                            context.packageName,
                            PackageManager.GET_META_DATA,
                        )
                        .metaData
                        ?.getString("com.google.android.gms.ads.APPLICATION_ID")
                if (!id.isNullOrBlank()) values["appId"] = id
            }
            router.configure(
                network,
                NetworkSettings(values, testMode = BuildConfig.DEBUG && network == AdNetwork.UNITY),
            )
        }
        router.select(AdNetwork.fromKey(state.value.selected) ?: AdNetwork.GMA_NEXTGEN)
        applyPremiumStatus()
    }

    override fun select(key: String): Boolean {
        val network = AdNetwork.fromKey(key) ?: return false
        if (fullscreenNativeVisible || router.select(network) != null) return false
        preferences.edit().putString("network", network.key).apply()
        state.value = state.value.copy(selected = network.key)
        return true
    }

    override fun setEnabled(enabled: Boolean) {
        preferences.edit().putBoolean("enabled", enabled).apply()
        state.value = state.value.copy(enabled = enabled)
        applyPremiumStatus()
    }

    fun applyPremiumStatus() = router.setEnabled(state.value.enabled && !premium.active.value)

    fun gatherConsent(activity: Activity, completion: (Boolean) -> Unit) {
        val information = UserMessagingPlatform.getConsentInformation(context)
        information.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                if (activity.isDestroyed || activity.isFinishing) {
                    completion(false)
                    return@requestConsentInfoUpdate
                }
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    consentCheckedThisLaunch = true
                    router.consentChanged(context)
                    completion(information.canRequestAds())
                }
            },
            {
                consentCheckedThisLaunch = true
                completion(information.canRequestAds())
            },
        )
    }

    fun privacyOptions(activity: Activity, completion: () -> Unit) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) {
            router.consentChanged(context)
            completion()
        }
    }

    fun placement(
        key: String,
        format: AdFormat,
        googleIds: List<String> = emptyList(),
        bidPayload: String? = null,
    ): AdPlacement {
        val units =
            AdNetwork.entries.associateWith { network ->
                val array =
                    config
                        .optJSONObject(network.key)
                        ?.optJSONObject("placements")
                        ?.optJSONArray(key)
                val supplied =
                    if (array == null) emptyList()
                    else
                        (0 until array.length())
                            .map {
                                array.optString(it)
                            }
                            .filter(String::isNotBlank)
                if (network == AdNetwork.GMA_NEXTGEN && supplied.isEmpty()) {
                    if (googleIds.isNotEmpty()) googleIds
                    else if (BuildConfig.DEBUG) listOfNotNull(demoId(format)) else emptyList()
                } else supplied
            }
        return AdPlacement(key, format, units, bidPayload = bidPayload)
    }

    fun load(
        activity: Activity,
        owner: LifecycleOwner,
        placement: AdPlacement,
        events: AdEvents,
        listener: AdLoadListener,
    ): AdRequestCancellation {
        val network = router.selectedNetwork?.key.orEmpty()
        var actualUnit = ""
        return router.load(
            activity,
            owner,
            placement,
            object : AdEvents by events {
                override fun onPaid(revenue: AdRevenue) {
                    AdRevenueReporter.record(context, placement, actualUnit, network, revenue)
                    events.onPaid(revenue)
                }
            },
            object : AdLoadListener by listener {
                override fun onLoaded(ad: LoadedAd) {
                    actualUnit = ad.adUnitId
                    listener.onLoaded(ad)
                }
            },
        )
    }

    private fun demoId(format: AdFormat) =
        when (format) {
            AdFormat.BANNER -> "ca-app-pub-3940256099942544/6300978111"
            AdFormat.INTERSTITIAL -> "ca-app-pub-3940256099942544/1033173712"
            AdFormat.REWARDED -> "ca-app-pub-3940256099942544/5224354917"
            AdFormat.NATIVE -> "ca-app-pub-3940256099942544/2247696110"
            AdFormat.APP_OPEN -> "ca-app-pub-3940256099942544/9257395921"
        }
}
