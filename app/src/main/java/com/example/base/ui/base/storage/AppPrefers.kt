package com.example.base.ui.base.storage

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.google.gson.Gson

object AppPrefers {
    private lateinit var sharedPreferences: SharedPreferences
    private val gson = Gson()

    private const val PREFS_FILE_NAME = "app_prefers"
    private const val KEY_LANGUAGE_CODE = "key_language_code"
    private const val KEY_LANGUAGE_COUNTRY = "key_language_country"
    private const val KEY_FIRST_OPEN = "key_first_open"


    /**
     * MUST be called once, typically in your Application class,
     * to initialize SharedPreferences.
     */
    fun init(context: Context) {
        sharedPreferences = context.getSharedPreferences(PREFS_FILE_NAME, Context.MODE_PRIVATE)
    }

    var languageCode: String
        get() = sharedPreferences.getString(KEY_LANGUAGE_CODE, "en").toString()
        set(value) {
            sharedPreferences.edit { putString(KEY_LANGUAGE_CODE, value) }
        }

    var languageCountry: String
        get() = sharedPreferences.getString(KEY_LANGUAGE_COUNTRY, "").toString()
        set(value) {
            sharedPreferences.edit { putString(KEY_LANGUAGE_COUNTRY, value) }
        }

    var firstOpen: Boolean
        get() = sharedPreferences.getBoolean(KEY_FIRST_OPEN, true)
        set(value) {
            sharedPreferences.edit { putBoolean(KEY_FIRST_OPEN, value) }
        }
}