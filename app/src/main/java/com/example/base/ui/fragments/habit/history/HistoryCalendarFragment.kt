package com.example.base.ui.fragments.habit.history

import android.os.Bundle
import android.widget.GridLayout
import android.widget.TextView
import com.example.base.R
import com.example.base.databinding.FragmentReferenceCalendarBinding
import com.example.base.domain.habit.HabitItemStatus
import com.example.base.domain.habit.forDate
import com.example.base.domain.habit.isScheduledOn
import com.example.base.domain.habit.itemStatus
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.habit.appearance.HabitArtwork
import com.example.base.ui.fragments.habit.editor.habitRepeatLabel
import com.example.base.ui.fragments.habit.settings.HabitSettingsViewModel
import com.example.base.ui.fragments.habit.shared.layout.dp
import com.example.base.ui.fragments.habit.shared.list.ReferenceAdapter
import com.example.base.ui.fragments.habit.shared.list.ReferenceRow
import com.example.base.ui.fragments.habit.shared.list.Stat
import com.example.base.ui.fragments.habit.shared.state.HabitViewModel
import com.example.base.ui.navigation.habitNavigate
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class HistoryCalendarFragment : BaseFragment<FragmentReferenceCalendarBinding>() {
    private val model: HabitViewModel by activityViewModel()
    private val settings: HabitSettingsViewModel by activityViewModel()
    private var month = YearMonth.now()
    private var selected = LocalDate.now()
    private var followsToday = true
    private val stats = ReferenceAdapter {}
    private val records = ReferenceAdapter { openHabit(it) }

    override fun getViewBinding() = FragmentReferenceCalendarBinding.inflate(layoutInflater)

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        state?.getString("month")?.let { month = YearMonth.parse(it) }
        state?.getString("selected")?.let { selected = LocalDate.parse(it) }
        followsToday = state?.getBoolean("followsToday") ?: true
        if (followsToday) {
            selected = model.now().date
            month = YearMonth.from(selected)
        }
    }

    override fun onSaveInstanceState(state: Bundle) {
        super.onSaveInstanceState(state)
        state.putString(
            "month",
            month.toString(),
        )
        state.putString("selected", selected.toString())
        state.putBoolean(
            "followsToday",
            followsToday,
        )
    }

    override fun initView() {
        binding.stats.adapter = stats
        binding.records.adapter = records
        render()
    }

    override fun addEvent() {
        binding.previous.setOnClickListener {
            followsToday = false
            month = month.minusMonths(1)
            render()
        }
        binding.next.setOnClickListener {
            followsToday = false
            month = month.plusMonths(1)
            render()
        }
    }

    override fun addObservers() {
        collect(model.timeChanges) { refreshDay() }
        collect(model.habits) { render() }
        collect(settings.settings) { render() }
    }

    override fun onResume() {
        super.onResume()
        refreshDay()
    }

    private fun refreshDay() {
        if (!isBindingActive) return
        if (followsToday) {
            selected = model.now().date
            month = YearMonth.from(selected)
        }
        render()
    }

    private fun render() {
        if (!isBindingActive) return
        val summary = model.history(settings.settings.value.firstDay)
        val today = model.now().date
        val total = summary.scheduledCount
        val done = summary.finishedScheduledCount
        stats.submitList(
            listOf(
                ReferenceRow.Stats(
                    listOf(
                        Stat(
                            getString(R.string.ref_current_streak),
                            summary.currentStreak.toString(),
                            getString(R.string.ref_best_streak, summary.bestStreak),
                            R.drawable.ref_bg_blue,
                        ),
                        Stat(
                            getString(R.string.ref_habits_finished),
                            summary.completions.toString(),
                            getString(R.string.ref_this_week, summary.thisWeek),
                            R.drawable.ref_bg_red,
                        ),
                        Stat(
                            getString(R.string.ref_completion_rate),
                            "${if (total == 0) 0 else done * 100 / total}%",
                            getString(R.string.ref_ratio_habits, done, total),
                            R.drawable.ref_bg_yellow,
                        ),
                        Stat(
                            getString(R.string.ref_perfect_days),
                            summary.perfectDays.toString(),
                            getString(R.string.ref_this_week, summary.perfectDaysThisWeek),
                            R.drawable.ref_bg_blue,
                        ),
                    )
                )
            )
        )
        binding.month.text =
            month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
        binding.calendar.removeAllViews()
        val first = settings.settings.value.firstDay
        repeat(7) { i ->
            val day = java.time.DayOfWeek.of((first - 1 + i) % 7 + 1)
            cell(
                day.getDisplayName(
                        TextStyle.SHORT,
                        Locale.getDefault(),
                    )
                    .uppercase(Locale.getDefault()),
                false,
                null,
                true,
            )
        }
        val offset = (month.atDay(1).dayOfWeek.value - first + 7) % 7
        repeat(offset) { cell("", false, null) }
        for (d in 1..month.lengthOfMonth()) {
            val date = month.atDay(d)
            cell(d.toString(), date == selected, date)
        }
        binding.selection.text =
            selected.format(DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM))
        val habits =
            model.habits.value.map { it.forDate(selected) }.filter { it.isScheduledOn(selected) }
        records.submitList(
            if (habits.isEmpty())
                listOf(
                    ReferenceRow.Setting(
                        "empty",
                        getString(R.string.ref_no_data),
                        arrow = false,
                    )
                )
            else
                habits.map { h ->
                    ReferenceRow.Setting(
                        "habit:${h.id}",
                        h.name,
                        when (
                            h.itemStatus(
                                selected,
                                model.now().date,
                                settings.settings.value.firstDay,
                            )
                        ) {
                            HabitItemStatus.FINISHED -> getString(R.string.ht_finished)
                            HabitItemStatus.SKIPPED -> getString(R.string.ht_skipped)
                            HabitItemStatus.MISSED -> getString(R.string.ht_missed)
                            HabitItemStatus.QUOTA_MET -> getString(R.string.ht_extra_optional)
                            HabitItemStatus.PERIOD_REMAINING ->
                                getString(R.string.ht_period_remaining)
                            else -> habitRepeatLabel(h)
                        },
                        HabitArtwork.icon(h.icon),
                    )
                }
        )
    }

    private fun cell(
        label: String,
        isSelected: Boolean,
        date: LocalDate?,
        header: Boolean = false,
    ) {
        val c = requireContext()
        binding.calendar.addView(
            TextView(c).apply {
                text = label
                gravity = android.view.Gravity.CENTER
                textSize = if (header) 11f else 14f
                typeface =
                    androidx.core.content.res.ResourcesCompat.getFont(
                        c,
                        R.font.ref_montserrat_extra_bold,
                    )
                val hasRecord =
                    date != null && model.habits.value.any { date.toString() in it.completedDates }
                setTextColor(
                    c.getColor(
                        if (header || isSelected) R.color.habit_text
                        else if (hasRecord) R.color.ref_blue else R.color.ref_muted
                    )
                )
                if (isSelected) setBackgroundResource(R.drawable.ref_calendar_selected)
                layoutParams =
                    GridLayout.LayoutParams(
                            GridLayout.spec(GridLayout.UNDEFINED),
                            GridLayout.spec(GridLayout.UNDEFINED, 1f),
                        )
                        .apply {
                            width = 0
                            height = c.dp(if (header) 40 else 48)
                        }
                if (date != null) {
                    contentDescription = date.toString()
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        selected = date
                        followsToday = date == model.now().date
                        render()
                    }
                }
            }
        )
    }

    private fun openHabit(key: String) {
        if (key.startsWith("habit:"))
            parentFragment?.habitNavigate(
                R.id.habitDetailFragment,
                Bundle().apply { putString("habitId", key.substringAfter(':')) },
            )
    }

    override fun onDestroyView() {
        binding.stats.adapter = null
        binding.records.adapter = null
        super.onDestroyView()
    }
}
