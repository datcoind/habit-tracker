package com.example.base.ui.fragments.habit

import android.content.Intent
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import com.example.base.R
import com.example.base.ui.base.ui.BaseFragment
import com.google.android.material.bottomnavigation.BottomNavigationView

internal fun BaseFragment<*>.bindHabitTabs(view:BottomNavigationView,selected:Int) {
    view.isItemActiveIndicatorEnabled=false
    view.selectedItemId=selected
    view.setOnItemSelectedListener { item ->
        if(item.itemId!=selected){
            val destination=when(item.itemId){R.id.habit_tab_journey->R.id.habitJourneyFragment;R.id.habit_tab_history->R.id.habitHistoryFragment;R.id.habit_tab_me->R.id.habitProfileFragment;else->R.id.habitHomeFragment}
            findNavController().navigate(destination,null,navOptions{popUpTo(R.id.habitHomeFragment){inclusive=false};launchSingleTop=true})
        };true
    }
}
internal fun BaseFragment<*>.shareHabitApp(){startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,getString(R.string.ref_share_text))},getString(R.string.ref_share)))}
