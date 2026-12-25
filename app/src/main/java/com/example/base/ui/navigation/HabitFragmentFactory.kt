package com.example.base.ui.navigation

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentFactory

/** Keeps saved Fragment state readable after the feature package migration. */
class HabitFragmentFactory : FragmentFactory() {
    override fun instantiate(classLoader: ClassLoader, className: String): Fragment =
        super.instantiate(classLoader, HabitFragmentNames.resolve(className))
}

internal object HabitFragmentNames {
    internal val legacyNames = mapOf(
        "com.example.base.ui.fragments.habit.HabitAppearanceDialog" to "com.example.base.ui.fragments.habit.appearance.HabitAppearanceDialog",
        "com.example.base.ui.fragments.habit.HabitCreateFragment" to "com.example.base.ui.fragments.habit.create.HabitCreateFragment",
        "com.example.base.ui.fragments.habit.HabitPresetsFragment" to "com.example.base.ui.fragments.habit.create.HabitPresetsFragment",
        "com.example.base.ui.fragments.habit.HabitDetailFragment" to "com.example.base.ui.fragments.habit.detail.HabitDetailFragment",
        "com.example.base.ui.fragments.habit.HabitAlertDialog" to "com.example.base.ui.fragments.habit.shared.dialog.HabitAlertDialog",
        "com.example.base.ui.fragments.habit.HabitPickerDialog" to "com.example.base.ui.fragments.habit.shared.dialog.HabitPickerDialog",
        "com.example.base.ui.fragments.habit.HabitCelebrationDialog" to "com.example.base.ui.fragments.habit.shared.dialog.HabitCelebrationDialog",
        "com.example.base.ui.fragments.habit.HabitMedalDialog" to "com.example.base.ui.fragments.habit.shared.dialog.HabitMedalDialog",
        "com.example.base.ui.fragments.habit.HabitEditFragment" to "com.example.base.ui.fragments.habit.editor.HabitEditFragment",
        "com.example.base.ui.fragments.habit.HabitGuideFragment" to "com.example.base.ui.fragments.habit.onboarding.HabitGuideFragment",
        "com.example.base.ui.fragments.habit.IntroFragment" to "com.example.base.ui.fragments.habit.onboarding.IntroFragment",
        "com.example.base.ui.fragments.habit.WakeTimeFragment" to "com.example.base.ui.fragments.habit.onboarding.WakeTimeFragment",
        "com.example.base.ui.fragments.habit.SleepTimeFragment" to "com.example.base.ui.fragments.habit.onboarding.SleepTimeFragment",
        "com.example.base.ui.fragments.habit.PersonalTargetFragment" to "com.example.base.ui.fragments.habit.onboarding.PersonalTargetFragment",
        "com.example.base.ui.fragments.habit.FirstHabitFragment" to "com.example.base.ui.fragments.habit.onboarding.FirstHabitFragment",
        "com.example.base.ui.fragments.habit.HabitGoalFragment" to "com.example.base.ui.fragments.habit.onboarding.HabitGoalFragment",
        "com.example.base.ui.fragments.habit.PlanReadyFragment" to "com.example.base.ui.fragments.habit.onboarding.PlanReadyFragment",
        "com.example.base.ui.fragments.habit.HabitHistoryFragment" to "com.example.base.ui.fragments.habit.history.HabitHistoryFragment",
        "com.example.base.ui.fragments.habit.HistoryCalendarFragment" to "com.example.base.ui.fragments.habit.history.HistoryCalendarFragment",
        "com.example.base.ui.fragments.habit.HistoryHabitsFragment" to "com.example.base.ui.fragments.habit.history.HistoryHabitsFragment",
        "com.example.base.ui.fragments.habit.HistoryAchievementsFragment" to "com.example.base.ui.fragments.habit.history.HistoryAchievementsFragment",
        "com.example.base.ui.fragments.habit.HabitHomeFragment" to "com.example.base.ui.fragments.habit.today.HabitHomeFragment",
        "com.example.base.ui.fragments.habit.HabitJourneyFragment" to "com.example.base.ui.fragments.habit.journey.HabitJourneyFragment",
        "com.example.base.ui.fragments.habit.HabitNoteDialog" to "com.example.base.ui.fragments.habit.record.HabitNoteDialog",
        "com.example.base.ui.fragments.habit.ReferenceSettingsFragment" to "com.example.base.ui.fragments.habit.shared.settings.ReferenceSettingsFragment",
        "com.example.base.ui.fragments.habit.HabitProfileFragment" to "com.example.base.ui.fragments.habit.profile.HabitProfileFragment",
        "com.example.base.ui.fragments.habit.HabitGeneralFragment" to "com.example.base.ui.fragments.habit.settings.HabitGeneralFragment",
        "com.example.base.ui.fragments.habit.HabitTimePeriodsFragment" to "com.example.base.ui.fragments.habit.settings.HabitTimePeriodsFragment",
        "com.example.base.ui.fragments.habit.HabitNotificationFragment" to "com.example.base.ui.fragments.habit.settings.HabitNotificationFragment",
        "com.example.base.ui.fragments.habit.HabitPrivacyFragment" to "com.example.base.ui.fragments.habit.settings.HabitPrivacyFragment",
        "com.example.base.ui.fragments.habit.HabitLanguageFragment" to "com.example.base.ui.fragments.habit.settings.HabitLanguageFragment",
        "com.example.base.ui.fragments.habit.HabitBackupFragment" to "com.example.base.ui.fragments.habit.settings.HabitBackupFragment",
        "com.example.base.ui.fragments.habit.HabitFeedbackFragment" to "com.example.base.ui.fragments.habit.settings.HabitFeedbackFragment",
        "com.example.base.ui.fragments.habit.HabitRecordDialog" to "com.example.base.ui.fragments.habit.record.HabitRecordDialog",
        "com.example.base.ui.fragments.habit.HabitRepeatFragment" to "com.example.base.ui.fragments.habit.editor.HabitRepeatFragment",
        "com.example.base.ui.fragments.habit.JourneyDetailFragment" to "com.example.base.ui.fragments.habit.journey.JourneyDetailFragment",
        "com.example.base.ui.fragments.habit.JourneyIntroFragment" to "com.example.base.ui.fragments.habit.journey.JourneyIntroFragment",
    )

    fun resolve(className: String): String = legacyNames[className] ?: className
}
