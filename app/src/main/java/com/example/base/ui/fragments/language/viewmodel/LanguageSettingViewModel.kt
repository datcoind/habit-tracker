package com.example.base.ui.fragments.language.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.base.data.models.LanguageModel
import com.example.base.ui.base.storage.AppPrefers
import com.example.base.utils.LanguageUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class LanguageSettingViewModel : ViewModel() {
    private val _selectedLanguage = MutableStateFlow<LanguageModel?>(null)

    private val defaultLanguages = LanguageUtils.listLanguage

    val languageItems = _selectedLanguage
        .map { selected ->
            defaultLanguages.map {
                it.copy(
                    isSelected =
                        it.isoLanguage == selected?.isoLanguage &&
                                it.countryLanguage == selected.countryLanguage
                )
            }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    init {
        loadSavedLanguage()
    }

    private fun loadSavedLanguage() {

        val savedIso = AppPrefers.languageCode
        val savedCountry = AppPrefers.languageCountry

        val language = defaultLanguages.firstOrNull {
            it.isoLanguage == savedIso && it.countryLanguage == savedCountry
        }

        _selectedLanguage.value = language
    }

    fun selectLanguage(language: LanguageModel) {
        _selectedLanguage.value = language
    }

    fun saveLanguage() {
        _selectedLanguage.value?.let {
            AppPrefers.languageCode = it.isoLanguage
            AppPrefers.languageCountry = it.countryLanguage
        }
    }

    fun getSelectedLanguage(): LanguageModel? {
        return _selectedLanguage.value
    }
}