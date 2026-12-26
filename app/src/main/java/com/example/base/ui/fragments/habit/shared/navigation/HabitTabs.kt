package com.example.base.ui.fragments.habit.shared.navigation

import androidx.navigation.navOptions
import com.example.base.R
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.navigation.habitNavigate
import com.google.android.material.bottomnavigation.BottomNavigationView

internal fun BaseFragment<*>.bindHabitTabs(view: BottomNavigationView, selected: Int) {
    view.isItemActiveIndicatorEnabled = false
    view.selectedItemId = selected
    view.setOnItemSelectedListener { item ->
        if (item.itemId != selected) {
            val destination =
                when (item.itemId) {
                    R.id.habit_tab_journey -> R.id.habitJourneyFragment
                    R.id.habit_tab_history -> R.id.habitHistoryFragment
                    R.id.habit_tab_me -> R.id.habitProfileFragment
                    else -> R.id.habitHomeFragment
                }
            habitNavigate(
                destination,
                null,
                navOptions {
                    popUpTo(R.id.habitHomeFragment) {
                        inclusive = false
                    }
                    launchSingleTop = true
                },
            )
        }
        item.itemId == selected
    }
}
