package com.example.base.firebase

import android.content.Context
import android.util.Log
import com.example.base.R
import org.xmlpull.v1.XmlPullParser

/** Bundled values remain available even if Firebase's local initialization fails. */
internal object RemoteConfigDefaults {
    fun load(context: Context): Map<String, String> {
        val values = RemoteKey.entries.filter { it != RemoteKey.IS_SHOW_LANGUAGE_SCREEN_REOPEN }
            .associate { it.key to it.defaultValue }.toMutableMap()
        runCatching {
            context.resources.getXml(R.xml.remote_config_defaults).use { parser ->
                var key: String? = null
                while (parser.eventType != XmlPullParser.END_DOCUMENT) {
                    if (parser.eventType == XmlPullParser.START_TAG) {
                        when (parser.name) {
                            "entry" -> key = null
                            "key" -> key = parser.nextText().trim()
                            "value" -> {
                                val value = parser.nextText().trim()
                                key?.let { values[it] = value }
                            }
                        }
                    }
                    parser.next()
                }
            }
        }.onFailure {
            Log.e("RemoteConfigDefaults", "Cannot read bundled XML; using built-in defaults", it)
        }
        return values
    }
}
