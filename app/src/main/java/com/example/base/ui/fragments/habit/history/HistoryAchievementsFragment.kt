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
import com.example.base.ui.fragments.habit.shared.dialog.HabitMedalDialog
import com.example.base.ui.fragments.habit.shared.list.ReferenceAdapter
import com.example.base.ui.fragments.habit.shared.list.ReferenceRow
import com.example.base.ui.fragments.habit.shared.state.HabitViewModel
import com.google.android.material.tabs.TabLayoutMediator
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class HistoryAchievementsFragment:BaseFragment<FragmentReferencePageBinding>() {
    private val model:HabitViewModel by activityViewModel()
    private val rows=ReferenceAdapter{key->if(key.startsWith("badge:")){val parts=key.split(':');HabitMedalDialog().apply{arguments=androidx.core.os.bundleOf("category" to parts[1],"target" to parts[2].toInt(),"count" to parts[3].toInt())}.showOnce(childFragmentManager,"medal")}}
    override fun getViewBinding()=FragmentReferencePageBinding.inflate(layoutInflater)
    override fun initView(){binding.root.adapter=rows}
    override fun addObservers(){collect(kotlinx.coroutines.flow.merge(model.habits,model.timeChanges)){val s=model.history();val counts=listOf(1,10,20,50,100,300);val perfect=listOf(3,10,20,30,50,100);val streak=listOf(3,5,10,15,30,90);val achieved=counts.count{s.completions>=it}+perfect.count{s.perfectDays>=it}+streak.count{s.bestStreak>=it}
        rows.submitList(listOf(ReferenceRow.Heading("","space"),ReferenceRow.Setting("achievementSummary",getString(R.string.ref_my_achievements),getString(R.string.ref_earned,achieved*100/18),arrow=false),ReferenceRow.Heading("","space2"),ReferenceRow.Medals("statistic",getString(R.string.ref_habits_finished).replace('\n',' '),s.completions,counts),ReferenceRow.Medals("perfect",getString(R.string.ref_perfect_days),s.perfectDays,perfect),ReferenceRow.Medals("streak",getString(R.string.ref_current_streak).replace('\n',' '),s.bestStreak,streak)))
    }}
    override fun onDestroyView(){binding.root.adapter=null;super.onDestroyView()}
}
