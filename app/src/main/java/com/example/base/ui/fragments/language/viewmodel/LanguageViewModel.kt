package com.example.base.ui.fragments.language.viewmodel

import android.content.res.Resources
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.base.data.models.LanguageModel
import com.example.base.ui.base.storage.AppPrefers
import com.example.base.utils.LanguageUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class LanguageViewModel : ViewModel() {
    val selectedLanguage = MutableStateFlow<LanguageModel?>(null)
    val selectedPosition = MutableStateFlow(-1)
    var offset = MutableStateFlow(0)

    private val defaultLanguages: List<LanguageModel> by lazy {
        buildLanguageList()
    }

    val languageItems = selectedLanguage.map { selected ->
        defaultLanguages.map {
            it.copy(
                isSelected =
                    it.isoLanguage == selected?.isoLanguage && it.countryLanguage == selected.countryLanguage
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = defaultLanguages
    )

    private fun buildLanguageList(): List<LanguageModel> {
        val list = LanguageUtils.listLanguage.toMutableList()

        getLanguageDevice()?.let { deviceLanguage ->
            val oldIndex = list.indexOfFirst {
                it.isoLanguage == deviceLanguage.isoLanguage &&
                        it.countryLanguage == deviceLanguage.countryLanguage
            }

            if (oldIndex >= 0) {
                val item = list.removeAt(oldIndex)
                val targetIndex = minOf(2, list.size)
                list.add(targetIndex, item)
            }
        }
        return list
    }

    private fun getLanguageDevice(): LanguageModel? {
        val locale = Resources.getSystem()
            .configuration
            .locales[0]

        val list = LanguageUtils.listLanguage
        return list.firstOrNull {
            it.isoLanguage.equals(locale.language, true) &&
                    it.countryLanguage.equals(locale.country, true)
        } ?: list.firstOrNull {
            it.isoLanguage.equals(locale.language, true)
        }
    }

    fun selectLanguage(language: LanguageModel, position: Int, offset: Int) {
        selectedLanguage.value = language
        selectedPosition.value = position
        this.offset.value = offset
    }

    fun saveLanguage() {
        selectedLanguage.value?.let {
            AppPrefers.languageCode = it.isoLanguage
            AppPrefers.languageCountry = it.countryLanguage
        }
    }
}