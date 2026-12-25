package com.ads.sdk.core

import android.annotation.SuppressLint
import android.app.Activity
import android.provider.Settings
import android.util.Log
import com.ads.sdk.BuildConfig
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.FormError
import com.google.android.ump.UserMessagingPlatform
import java.security.MessageDigest

private const val TAG = "UmpManager"

class UmpManager private constructor(private val activity: Activity) {
    companion object {
        fun getInstance(activity: Activity): UmpManager {
            return UmpManager(activity)
        }
    }

    interface CallbackUmp {
        fun onConsentGathered(canRequestAds: Boolean)
        fun onConsentUpdateError(error: String, canRequestAds: Boolean)
    }

    private val consentInformation: ConsentInformation by lazy {
        UserMessagingPlatform.getConsentInformation(activity)
    }

    val canRequestAds: Boolean
        get() = consentInformation.canRequestAds()

    fun init(callback: CallbackUmp) {
        if (BuildConfig.DEBUG) {
            gatherConsentDebug(callback)
        } else {
            gatherConsent(callback)
        }
    }

    /**
     * Debug mode for testing GDPR
     */
    fun gatherConsentDebug(callback: CallbackUmp, testDeviceId: String = getDeviceHashedId()) {
        val debugSettings = ConsentDebugSettings.Builder(activity)
            .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
            .addTestDeviceHashedId(testDeviceId)
            .build()

        val params = ConsentRequestParameters.Builder()
            .setConsentDebugSettings(debugSettings)
            .build()

        // ONLY for testing
        consentInformation.reset()

        requestConsent(params, callback)
    }


    /**
     * Production mode
     */
    fun gatherConsent(callback: CallbackUmp) {
        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()
        requestConsent(params, callback)
    }

    private fun requestConsent(params: ConsentRequestParameters, callback: CallbackUmp) {
        consentInformation.requestConsentInfoUpdate(
            activity,
            params,
            {
                loadAndShowConsentForm(callback)
            },
            { error ->
                Log.e(TAG, "Consent info update failed: ${error.message}")
                // Google recommends checking canRequestAds()
                if (consentInformation.canRequestAds()) {
                    if (activity.isFinishing || activity.isDestroyed) return@requestConsentInfoUpdate
                    callback.onConsentGathered(true)
                } else {
                    callback.onConsentUpdateError(error.message, consentInformation.canRequestAds())
                }
            }
        )
    }

    private fun loadAndShowConsentForm(callback: CallbackUmp) {
        UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
            if (activity.isFinishing || activity.isDestroyed) return@loadAndShowConsentFormIfRequired
            if (formError != null) {
                Log.e(TAG, "Consent form error: ${formError.message}")
                callback.onConsentUpdateError(formError.message, consentInformation.canRequestAds())
                return@loadAndShowConsentFormIfRequired
            }
            callback.onConsentGathered(consentInformation.canRequestAds())
        }
    }

    /**
     * Privacy options button
     */
    fun showPrivacyOptionsForm(callback: (FormError?) -> Unit) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
            formError?.let {
                Log.e(TAG, "Privacy form error: ${it.message}")
            }
            callback.invoke(formError)
        }
    }

    fun isPrivacyOptionsRequired(): Boolean {
        return consentInformation.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    /**
     * ONLY for debug/testing
     */
    @SuppressLint("HardwareIds")
    private fun getDeviceHashedId(): String {
        return try {
            val androidId =
                Settings.Secure.getString(activity.contentResolver, Settings.Secure.ANDROID_ID)
            val digest = MessageDigest.getInstance("MD5")
            digest.update(androidId.toByteArray())

            digest.digest().joinToString("") {
                "%02X".format(it)
            }

        } catch (e: Exception) {
            ""
        }
    }
}