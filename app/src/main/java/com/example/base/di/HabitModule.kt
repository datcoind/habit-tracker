package com.example.base.di

import com.example.base.data.habit.AndroidHabitTimeSource
import com.example.base.data.habit.LocalHabitRepository
import com.example.base.data.habit.LocalHabitSettingsRepository
import com.example.base.data.habit.LocalHabitTutorialRepository
import com.example.base.data.habit.LocalJourneyRepository
import com.example.base.data.habit.ReminderScheduler
import com.example.base.domain.habit.BuildFirstHabitUseCase
import com.example.base.domain.habit.CalculateHistoryUseCase
import com.example.base.domain.habit.HabitRepository
import com.example.base.domain.habit.HabitSettingsRepository
import com.example.base.domain.habit.HabitTimeSource
import com.example.base.domain.habit.HabitTutorialRepository
import com.example.base.domain.habit.JourneyRepository
import com.example.base.domain.habit.RecommendJourneysUseCase
import com.example.base.ui.base.storage.AppPrefers
import com.example.base.ui.fragments.habit.editor.HabitEditorViewModel
import com.example.base.ui.fragments.habit.journey.JourneyViewModel
import com.example.base.ui.fragments.habit.settings.HabitSettingsViewModel
import com.example.base.ui.fragments.habit.shared.state.HabitViewModel
import com.example.base.ui.fragments.habit.tutorial.HabitTutorialViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import java.util.Locale

val habitModule = module {
    single<HabitTutorialRepository> {
        LocalHabitTutorialRepository(
            androidContext()
        )
    }
    viewModelOf(::HabitTutorialViewModel)

    single<HabitTimeSource> {
        AndroidHabitTimeSource(
            androidContext()
        )
    }
    single {
        LocalHabitRepository(
            androidContext(),
            time = get(),
            schedule = { ReminderScheduler.reschedule(androidContext()) })
    }
    single<HabitRepository> { get<LocalHabitRepository>() }
    viewModel {
        val settings = get<HabitSettingsRepository>()
        HabitViewModel(get(), get(), get(), get(), { settings.settings.value.firstDay })
    }
    viewModelOf(::HabitEditorViewModel)
    single { LocalJourneyRepository(androidContext()) }
    single<JourneyRepository> { get<LocalJourneyRepository>() }
    single<HabitSettingsRepository> {
        LocalHabitSettingsRepository(
            androidContext(),
            get(),
            get(),
            applyLanguage = { code ->
                val locale = Locale.forLanguageTag(code)
                AppPrefers.languageCode = locale.language
                AppPrefers.languageCountry = locale.country
            })
    }
    viewModelOf(::HabitSettingsViewModel)
    factory { RecommendJourneysUseCase() }
    factory { CalculateHistoryUseCase() }
    factory { BuildFirstHabitUseCase() }
    viewModelOf(::JourneyViewModel)
}
