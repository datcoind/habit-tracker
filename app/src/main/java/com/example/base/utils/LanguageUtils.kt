package com.example.base.utils

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import com.example.base.R
import com.example.base.data.models.LanguageModel
import com.example.base.ui.base.storage.AppPrefers
import java.util.Locale

object LanguageUtils {
    val listLanguage = listOf(
        LanguageModel("English", "English", "en", "", R.drawable.ic_language_english),
        LanguageModel("Español", "Spanish", "es", "", R.drawable.ic_language_spanish),
        LanguageModel("Français", "French", "fr", "", R.drawable.ic_language_france),
        LanguageModel("Português", "Portuguese", "pt", "", R.drawable.ic_language_portugal),
        LanguageModel("Deutsch", "German", "de", "", R.drawable.ic_language_germany),
        LanguageModel("Türkçe", "Turkish", "tr", "", R.drawable.ic_language_turkey),
        LanguageModel("हिन्दी", "Hindi", "hi", "", R.drawable.ic_language_india),
        LanguageModel("ಕನ್ನಡ", "Kannada", "kn", "", R.drawable.ic_language_india),
        LanguageModel("తెలుగు", "Telugu", "te", "", R.drawable.ic_language_india),
        LanguageModel("தமிழ்", "Tamil", "ta", "", R.drawable.ic_language_india),
        LanguageModel("ગુજરાતી", "Gujarati", "gu", "", R.drawable.ic_language_india),
        LanguageModel("मराठी", "Marathi", "mr", "", R.drawable.ic_language_india),
        LanguageModel("ਪੰਜਾਬੀ", "Punjabi", "pa", "", R.drawable.ic_language_india),
        LanguageModel("മലയാളം", "Malayalam", "ml", "", R.drawable.ic_language_india),
        LanguageModel("한국어", "Korean", "ko", "", R.drawable.ic_language_south_korea),
        LanguageModel("日本語", "Japan", "ja", "", R.drawable.ic_language_japan),
        LanguageModel("Bahasa Indonesia", "Indonesian", "id", "", R.drawable.ic_language_indonesia),
        LanguageModel("ไทย", "Thailand", "th", "", R.drawable.ic_language_thailand),
        LanguageModel("العربية", "Arabic", "ar", "", R.drawable.ic_language_saudi_arabia),
        LanguageModel("اردو", "Urdu", "ur", "", R.drawable.ic_language_pakistan),
        LanguageModel("فارسی", "Persian", "fa", "", R.drawable.ic_language_iran),
        LanguageModel("עברית", "Hebrew", "he", "", R.drawable.ic_language_israel),
        LanguageModel("Български", "Bulgarian", "bg", "", R.drawable.ic_language_bulgaria),
        LanguageModel("বাংলা", "Bengali", "bn", "", R.drawable.ic_language_bangladesh),
        LanguageModel("Català", "Catalan", "ca", "", R.drawable.ic_language_spanish),
        LanguageModel("Čeština", "Czech", "cs", "", R.drawable.ic_language_czech_republic),
        LanguageModel("Dansk", "Denmark", "da", "", R.drawable.ic_language_denmark),
        LanguageModel("Ελληνικά", "Greek", "el", "", R.drawable.ic_language_greece),
        LanguageModel("Eesti", "Estonian", "et", "", R.drawable.ic_language_estonia),
        LanguageModel("Suomi", "Finnish", "fi", "", R.drawable.ic_language_finland),
        LanguageModel("Filipino", "Filipino", "fil", "", R.drawable.ic_language_filipino),
        LanguageModel("Hrvatski", "Croatia", "hr", "", R.drawable.ic_language_croatia),
        LanguageModel("Magyar", "Hungarian", "hu", "", R.drawable.ic_language_hungary),
        LanguageModel("Íslenska", "Icelandic", "is", "", R.drawable.ic_language_iceland),
        LanguageModel("Italiano", "Italian", "it", "", R.drawable.ic_language_italian),
        LanguageModel("Lietuvių", "Lithuanian", "lt", "", R.drawable.ic_language_lithuania),
        LanguageModel("Latviešu", "Latvian", "lv", "", R.drawable.ic_language_latvia),
        LanguageModel("Bahasa Melayu", "Malay", "ms", "", R.drawable.ic_language_malaysia),
        LanguageModel("မြန်မာစာ", "Myanmar", "my", "", R.drawable.ic_language_myanmar),
        LanguageModel("Nederlands", "Dutch", "nl", "", R.drawable.ic_language_dutch),
        LanguageModel("Norsk", "Norwegian", "no", "", R.drawable.ic_language_norway),
        LanguageModel("Polski", "Polish", "pl", "", R.drawable.ic_language_poland),
        LanguageModel("Română", "Romanian", "ro", "", R.drawable.ic_language_romania),
        LanguageModel("Slovenčina", "Slovak", "sk", "", R.drawable.ic_language_slovakia),
        LanguageModel("Slovenščina", "Slovenian", "sl", "", R.drawable.ic_language_slovenia),
        LanguageModel("Српски", "Serbian", "sr", "", R.drawable.ic_language_serbian),
        LanguageModel("Svenska", "Swedish", "sv", "", R.drawable.ic_language_sweden),
        LanguageModel("Українська", "Ukraine", "uk", "", R.drawable.ic_language_ukraine),
        LanguageModel("Русский", "Russia", "ru", "", R.drawable.ic_language_russia),
        LanguageModel("简体中文（中国）", "China", "zh", "", R.drawable.ic_language_china),
        LanguageModel("Oʻzbekcha", "Uzbek", "uz", "", R.drawable.ic_language_uzbekistan),
        LanguageModel("Avañe'ẽ", "Guarani", "gn", "", R.drawable.ic_language_paraguay),
        LanguageModel(
            "Azərbaycan dili",
            "Azerbaijani",
            "az",
            "",
            R.drawable.ic_language_azerbaijan
        ),
        LanguageModel("Қазақ тілі", "Kazakhstan", "kk", "", R.drawable.ic_language_kazakhstan),
        LanguageModel("Tiếng Việt", "Việt Nam", "vi", "", R.drawable.ic_language_vietnam),
    )

    fun setLocale(context: Context): Context {
        val language = AppPrefers.languageCode
        val country = AppPrefers.languageCountry
        val locale = Locale(language, country)
        Locale.setDefault(locale)

        val config = Configuration(context.resources.configuration)

        config.setLocale(locale)
        config.setLocales(LocaleList(locale))
        return context.createConfigurationContext(config)
    }
}