package com.example.base.ui.fragments.habit.history

import android.os.Bundle
import android.view.View
import android.widget.GridLayout
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.base.R
import com.example.base.databinding.*
import com.example.base.domain.habit.*
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.habit.profile.shareHabitApp
import com.example.base.ui.fragments.habit.shared.navigation.bindHabitTabs
import com.google.android.material.tabs.TabLayoutMediator
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class HabitHistoryFragment:BaseFragment<FragmentReferenceHistoryBinding>() {
    private var mediator:TabLayoutMediator?=null
    override fun getViewBinding()=FragmentReferenceHistoryBinding.inflate(layoutInflater)
    override fun initView(){binding.title.setText(R.string.ref_history_title);binding.share.isVisible=true;binding.share.setOnClickListener{shareHabitApp()}
        bindHabitTabs(binding.root.findViewById(R.id.bottomNavigation),R.id.habit_tab_history)
        binding.pager.adapter=object:FragmentStateAdapter(this){override fun getItemCount()=3;override fun createFragment(position:Int):Fragment=when(position){0->HistoryCalendarFragment();1->HistoryHabitsFragment();else->HistoryAchievementsFragment()}}
        val titles=listOf(R.string.ref_calendar,R.string.ref_all_habits,R.string.ref_achievements)
        mediator=TabLayoutMediator(binding.tabs,binding.pager){tab,position->tab.setText(titles[position])}.also{it.attach()}
    }
    override fun onDestroyView(){mediator?.detach();mediator=null;binding.pager.adapter=null;super.onDestroyView()}
}
