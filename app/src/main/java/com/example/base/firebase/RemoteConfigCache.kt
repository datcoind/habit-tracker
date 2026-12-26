package com.example.base.firebase

object RemoteConfigCache {
    private data class Snapshot(
        val defaults: Map<String, String> = emptyMap(),
        val values: Map<String, String> = emptyMap()
    )

    @Volatile
    private var snapshot = Snapshot()

    /** Publish defaults and overrides together so readers always use the same version. */
    fun init(defaults: Map<String, String>, overrides: Map<String, String> = emptyMap()) {
        val bundled = defaults.toMap()
        snapshot = Snapshot(bundled, bundled + overrides)
    }

    private fun bool(key: RemoteKey): Boolean {
        fun parse(value: String?): Boolean? = when (value?.trim()?.lowercase()) {
            "true", "1", "yes", "on" -> true
            "false", "0", "no", "off" -> false
            else -> null
        }

        val current = snapshot
        return parse(current.values[key.key])
            ?: parse(current.defaults[key.key])
            ?: key.defaultValue.toBoolean()
    }

    private fun long(key: RemoteKey): Long {
        fun parse(value: String?) = value?.trim()?.toLongOrNull()?.takeIf { it > 0L }
        val current = snapshot
        return parse(current.values[key.key])
            ?: parse(current.defaults[key.key])
            ?: key.defaultValue.toLong()
    }

    fun contains(key: RemoteKey): Boolean = snapshot.values.containsKey(key.key)

    val enableAds get() = bool(RemoteKey.ENABLE_ADS)
    val isShowLanguageScreenReopen get() = bool(RemoteKey.IS_SHOW_LANGUAGE_SCREEN_REOPEN)
    val isShowLanguageScreen get() = bool(RemoteKey.IS_SHOW_LANGUAGE_SCREEN)
    val isShowInterSplash get() = bool(RemoteKey.IS_SHOW_INTER_SPLASH)
    val isShowOnboardScreen get() = bool(RemoteKey.IS_SHOW_ONBOARD_SCREEN)
    val timeoutSplash get() = long(RemoteKey.TIMEOUT_SPLASH).coerceAtMost(90_000L)
    val isShowPremium get() = bool(RemoteKey.ENABLE_PREMIUM)
    val interTimeInterval get() = long(RemoteKey.INTER_TIME_INTERVAL)
}
