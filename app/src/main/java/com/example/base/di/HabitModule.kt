package com.example.base.di

import com.example.base.data.habit.LocalHabitRepository
import com.example.base.domain.habit.HabitRepository
import com.example.base.ui.fragments.habit.editor.HabitEditorViewModel
import com.example.base.ui.fragments.habit.journey.JourneyViewModel
import com.example.base.ui.fragments.habit.settings.HabitSettingsViewModel
import com.example.base.ui.fragments.habit.shared.state.HabitViewModel
import com.example.base.ui.fragments.habit.tutorial.HabitTutorialViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val habitModule = module {
    single<com.example.base.domain.habit.HabitTutorialRepository>{com.example.base.data.habit.LocalHabitTutorialRepository(androidContext())}
    viewModelOf(::HabitTutorialViewModel)

    single<com.example.base.domain.habit.HabitTimeSource>{com.example.base.data.habit.AndroidHabitTimeSource(androidContext())}
    single { LocalHabitRepository(androidContext(),time=get(),schedule={com.example.base.data.habit.ReminderScheduler.reschedule(androidContext())}) }
    single<HabitRepository> { get<LocalHabitRepository>() }
    viewModel {
        val settings=get<com.example.base.domain.habit.HabitSettingsRepository>()
        HabitViewModel(get(),get(),get(),get(),{settings.settings.value.firstDay})
    }
    viewModelOf(::HabitEditorViewModel)
    single { com.example.base.data.habit.LocalJourneyRepository(androidContext()) }
    single<com.example.base.domain.habit.JourneyRepository> { get<com.example.base.data.habit.LocalJourneyRepository>() }
    single<com.example.base.domain.habit.HabitSettingsRepository> { com.example.base.data.habit.LocalHabitSettingsRepository(androidContext(),get(),get(),applyLanguage={ code ->
        val locale=java.util.Locale.forLanguageTag(code)
        com.example.base.ui.base.storage.AppPrefers.languageCode=locale.language
        com.example.base.ui.base.storage.AppPrefers.languageCountry=locale.country
    }) }
    viewModelOf(::HabitSettingsViewModel)
    factory { com.example.base.domain.habit.RecommendJourneysUseCase() }
    factory { com.example.base.domain.habit.CalculateHistoryUseCase() }
    factory { com.example.base.domain.habit.BuildFirstHabitUseCase() }
    viewModelOf(::JourneyViewModel)
}
