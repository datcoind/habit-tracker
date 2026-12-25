package com.ads.network.switching

import com.ads.network.adapter.Adapter

/** Capability means a real SDK format, never an interstitial disguised as App Open. */
enum class AdNetwork(
    val key: String,
    internal val adapterClass: String,
    val formats: Set<AdFormat>
) {
    GMA_NEXTGEN("nextgen", "com.ads.nextgen.sdk.NextGenAdapter", AdFormat.entries.toSet()),
    APPLOVIN("applovin", "com.ads.network.applovin.AppLovinAdapter", AdFormat.entries.toSet()),
    INMOBI("inmobi", "com.ads.network.inmobi.InMobiAdapter", STANDARD_NATIVE),
    IRONSOURCE("ironsource", "com.ads.network.ironsource.IronSourceAdapter", STANDARD),
    LIFTOFF("liftoff", "com.ads.network.liftoff.LiftoffAdapter", STANDARD_NATIVE),
    META("meta", "com.ads.network.meta.MetaAdapter", STANDARD_NATIVE),
    UNITY("unity", "com.ads.network.unity.UnityAdapter", STANDARD);

    companion object {
        fun fromKey(key: String): AdNetwork? = entries.firstOrNull {
            it.key.equals(key.trim(), ignoreCase = true) ||
                    (it == IRONSOURCE && key.trim().equals("levelplay", true)) ||
                    (it == UNITY && key.trim().equals("unity_ads", true)) ||
                    (it == LIFTOFF && key.trim().equals("vungle", true))
        }
    }
}

enum class AdFormat { BANNER, INTERSTITIAL, REWARDED, NATIVE, APP_OPEN }

private val STANDARD = setOf(AdFormat.BANNER, AdFormat.INTERSTITIAL, AdFormat.REWARDED)
private val STANDARD_NATIVE = STANDARD + AdFormat.NATIVE

/** Optional modules are discovered locally; Remote Config cannot install an SDK. */
fun interface AdapterFactory {
    fun create(network: AdNetwork): Adapter?

    companion object {
        val INSTALLED = AdapterFactory { network ->
            try {
                Class.forName(network.adapterClass).getDeclaredConstructor()
                    .newInstance() as? Adapter
            } catch (_: ReflectiveOperationException) {
                null
            } catch (_: LinkageError) {
                null
            }
        }
    }
}
