package com.example.base.firebase

import android.content.Context
import android.util.Log
import com.example.base.BuildConfig
import com.example.base.ads.AdsConfigManager
import com.example.base.ads.AdsEligibility
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.milliseconds

private const val TAG = "RemoteConfigManager"

object RemoteConfigManager {
    val remoteConfig: FirebaseRemoteConfig by lazy { Firebase.remoteConfig }
    private val state = MutableStateFlow<RemoteConfigState>(RemoteConfigState.Loading)
    fun observe() = state.asStateFlow()

    private var fetchJob: Job? = null
    private var defaults: Map<String, String> = emptyMap()

    fun init(context: Context) {
        if (fetchJob?.isActive == true || state.value is RemoteConfigState.Success) return
        defaults = RemoteConfigDefaults.load(context.applicationContext)
        applyConfig(defaults)
        fetchJob = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob()).launch {
            // A failed task must not skip applying the other local/default configuration.
            attempt("Initialize local config") {
                withTimeout(5_000L.milliseconds) {
                    remoteConfig.setConfigSettingsAsync(remoteConfigSettings {
                        minimumFetchIntervalInSeconds = if (BuildConfig.DEBUG) 0L else 3600L
                        fetchTimeoutInSeconds = 10L
                    }).await()
                    remoteConfig.setDefaultsAsync(defaults).await()
                    remoteConfig.ensureInitialized().await()
                }
            }
            applyStoredConfig()
            attempt("Fetch config") {
                withTimeout(10_000L.milliseconds) { remoteConfig.fetchAndActivate().await() }
            }
            applyStoredConfig()
            // Success means usable configuration, including offline fallback.
            state.value = RemoteConfigState.Success
        }
    }

    private suspend fun attempt(label: String, action: suspend () -> Unit) {
        try {
            action()
        } catch (timeout: TimeoutCancellationException) {
            Log.d(TAG, "$label timed out; keeping local configuration")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.d(TAG, "$label failed; keeping local configuration", error)
        }
    }

    private fun applyStoredConfig() {
        runCatching {
            remoteConfig.all.mapValues { it.value.asString() }
        }.onSuccess { applyConfig(defaults + it) }
            .onFailure {
                Log.d(TAG, "Cannot read stored config; keeping bundled values", it)
            }
    }

    private fun applyConfig(values: Map<String, String>) {
        RemoteConfigCache.init(defaults, values)
        AdsEligibility.setRemoteEnabled(RemoteConfigCache.enableAds)
        values[BuildConfig.config_id_ads]?.takeIf { it.isNotBlank() }?.let { value ->
            runCatching { AdsConfigManager.parse(value) }
                .onSuccess(AdsConfigManager::setConfig)
                .onFailure { Log.d(TAG, "Invalid ad IDs; keeping last usable configuration", it) }
        }
        values[BuildConfig.config_ads]?.takeIf { it.isNotBlank() }?.let { value ->
            runCatching { AdsConfigManager.parseConfigAds(value) }
                .onSuccess(AdsConfigManager::setConfigAds)
                .onFailure {
                    Log.d(
                        TAG,
                        "Invalid display config; keeping last usable configuration",
                        it
                    )
                }
        }
    }
}
