package com.example.base.ui.navigation

import com.example.base.R

internal object HabitAdDestinations {
    val intro = setOf(
        R.id.introFragment, R.id.wakeFragment, R.id.sleepFragment,
        R.id.targetFragment, R.id.firstHabitFragment, R.id.goalFragment, R.id.planReadyFragment
    )

    fun isFeature(id: Int) =
        id !in setOf(
            R.id.habitSplashFragment,
            R.id.languageFragment,
            R.id.languageDupFragment,
            R.id.habitProfileFragment,
            R.id.premiumFragment,
        ) && id !in intro
}
