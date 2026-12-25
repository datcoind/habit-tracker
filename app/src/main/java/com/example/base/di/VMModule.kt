package com.example.base.di

import com.example.base.ui.fragments.language.viewmodel.LanguageSettingViewModel
import com.example.base.ui.fragments.language.viewmodel.LanguageViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val vmModule = module {

    viewModelOf(::LanguageViewModel)
    viewModelOf(::LanguageSettingViewModel)
}