package com.example.base.ui.fragments.habit.shared.dialog

import android.os.Bundle
import android.view.Gravity
import android.widget.GridLayout
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.navigation.fragment.findNavController
import com.example.base.R
import com.example.base.databinding.FragmentHabitDetailBinding
import com.example.base.databinding.ItemReferenceStatBinding
import com.example.base.domain.habit.*
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import org.koin.androidx.viewmodel.ext.android.activityViewModel

internal fun BaseFragment<*>.confirmHabitDeletion(habit:Habit){
 HabitDialogs.confirm(this,"deleteHabit",R.string.ri_delete_confirm,if(habit.completedDates.isEmpty()&&habit.progress.isEmpty())R.string.ri_delete_empty else R.string.ri_delete_recorded,R.string.ref_delete,true,androidx.core.os.bundleOf("habitId" to habit.id))
}

internal fun BaseFragment<*>.confirmHabitReset(habit:Habit){HabitDialogs.confirm(this,"resetHabit",R.string.hd_reset_title,R.string.hd_reset_message,destructive=true,data=bundleOf("habitId" to habit.id))}
