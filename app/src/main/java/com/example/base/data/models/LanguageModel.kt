package com.example.base.data.models

import android.os.Parcelable
import androidx.annotation.Keep
import kotlinx.parcelize.Parcelize

@Keep
@Parcelize
data class LanguageModel(
    var languageName: String = "",
    var languageNameEnglish: String = "",
    var isoLanguage: String = "",
    var countryLanguage: String = "",
    var image: Int = 0,
    var isSelected: Boolean = false,
) : Parcelable