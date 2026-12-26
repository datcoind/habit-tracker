package com.example.base.ui.fragments.habit.editor

import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import com.example.base.R
import com.example.base.databinding.FragmentHabitRepeatBinding
import com.example.base.domain.habit.HabitPeriod
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.habit.shared.layout.dp
import com.example.base.ui.navigation.habitBack
import com.google.android.material.snackbar.Snackbar
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class HabitRepeatFragment : BaseFragment<FragmentHabitRepeatBinding>() {
    private val editor: HabitEditorViewModel by activityViewModel()
    private var mask = 127
    private var period = HabitPeriod.DAYS

    override fun getViewBinding() = FragmentHabitRepeatBinding.inflate(layoutInflater)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mask = savedInstanceState?.getInt("mask") ?: editor.draft.value?.days ?: 127
        period =
            HabitPeriod.valueOf(
                savedInstanceState?.getString("period")
                    ?: editor.draft.value?.period?.name
                    ?: "DAYS"
            )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(
            "mask",
            mask,
        )
        outState.putString("period", period.name)
    }

    override fun initView() {
        val value = editor.draft.value?.frequency ?: 1
        listOf(
                binding.weeklyCount,
                binding.monthlyCount,
                binding.yearlyCount,
            )
            .forEachIndexed { i, v ->
                v.minValue = 1
                v.maxValue = listOf(7, 31, 366)[i]
                v.value = value.coerceAtMost(v.maxValue)
                v.wrapSelectorWheel = false
            }
        render()
    }

    override fun addEvent() {
        binding.back.setOnClickListener { habitBack() }
        listOf(
                binding.specific,
                binding.weekly,
                binding.monthly,
                binding.yearly,
            )
            .forEachIndexed { i, v ->
                v.setOnClickListener {
                    period = HabitPeriod.entries[i]
                    render()
                }
            }
        binding.save.setOnClickListener {
            if (mask == 0 && period == HabitPeriod.DAYS) {
                Snackbar.make(binding.root, R.string.ch_select_days, Snackbar.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val count =
                when (period) {
                    HabitPeriod.DAYS -> 1
                    HabitPeriod.WEEK -> binding.weeklyCount.value
                    HabitPeriod.MONTH -> binding.monthlyCount.value
                    HabitPeriod.YEAR -> binding.yearlyCount.value
                }
            editor.update {
                it.copy(
                    days = mask.takeIf { it != 0 } ?: 127,
                    period = period,
                    frequency = count,
                )
            }
            habitBack()
        }
    }

    private fun render() {
        listOf(
                binding.specific,
                binding.weekly,
                binding.monthly,
                binding.yearly,
            )
            .forEachIndexed { i, v -> v.isChecked = i == period.ordinal }
        binding.days.isVisible = period == HabitPeriod.DAYS
        binding.weeklyCount.isVisible = period == HabitPeriod.WEEK
        binding.monthlyCount.isVisible = period == HabitPeriod.MONTH
        binding.yearlyCount.isVisible = period == HabitPeriod.YEAR
        binding.days.removeAllViews()
        val order = listOf(7, 1, 2, 3, 4, 5, 6)
        order.forEach { day ->
            val checked = mask and (1 shl (day - 1)) != 0
            binding.days.addView(
                TextView(requireContext()).apply {
                    text =
                        java.time.DayOfWeek.of(day)
                            .getDisplayName(
                                java.time.format.TextStyle.NARROW,
                                java.util.Locale.getDefault(),
                            )
                    gravity = android.view.Gravity.CENTER
                    textSize = 16f
                    setTextColor(requireContext().getColor(R.color.habit_text))
                    setBackgroundResource(
                        if (checked) R.drawable.ch_pill_blue else R.drawable.ch_pill
                    )
                    layoutParams =
                        LinearLayout.LayoutParams(0, requireContext().dp(48), 1f).apply {
                            setMargins(2, 4, 2, 4)
                        }
                    isSelected = checked
                    contentDescription =
                        java.time.DayOfWeek.of(day)
                            .getDisplayName(
                                java.time.format.TextStyle.FULL,
                                java.util.Locale.getDefault(),
                            )
                    setOnClickListener {
                        mask = mask xor (1 shl (day - 1))
                        render()
                    }
                }
            )
        }
    }
}
