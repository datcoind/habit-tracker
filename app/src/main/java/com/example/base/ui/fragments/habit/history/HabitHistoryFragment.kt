package com.example.base.ui.fragments.habit.history

import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.base.R
import com.example.base.databinding.FragmentReferenceHistoryBinding
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.habit.profile.shareHabitApp
import com.example.base.ui.fragments.habit.shared.navigation.bindHabitTabs
import com.google.android.material.tabs.TabLayoutMediator

class HabitHistoryFragment : BaseFragment<FragmentReferenceHistoryBinding>() {
    private var mediator: TabLayoutMediator? = null

    override fun getViewBinding() = FragmentReferenceHistoryBinding.inflate(layoutInflater)

    override fun initView() {
        binding.title.setText(R.string.ref_history_title)
        binding.share.isVisible = true
        binding.share.setOnClickListener { shareHabitApp() }
        bindHabitTabs(binding.root.findViewById(R.id.bottomNavigation), R.id.habit_tab_history)
        binding.pager.adapter =
            object : FragmentStateAdapter(this) {
                override fun getItemCount() = 3

                override fun createFragment(position: Int): Fragment =
                    when (position) {
                        0 -> HistoryCalendarFragment()
                        1 -> HistoryHabitsFragment()
                        else -> HistoryAchievementsFragment()
                    }
            }
        val titles =
            listOf(R.string.ref_calendar, R.string.ref_all_habits, R.string.ref_achievements)
        mediator =
            TabLayoutMediator(
                    binding.tabs,
                    binding.pager,
                ) { tab, position ->
                    tab.setText(titles[position])
                }
                .also { it.attach() }
    }

    override fun onDestroyView() {
        mediator?.detach()
        mediator = null
        binding.pager.adapter = null
        super.onDestroyView()
    }
}
