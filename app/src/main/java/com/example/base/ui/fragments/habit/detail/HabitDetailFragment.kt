package com.example.base.ui.fragments.habit.detail

import android.os.Bundle
import android.view.Gravity
import android.widget.GridLayout
import android.widget.TextView
import androidx.core.os.bundleOf
import com.example.base.R
import com.example.base.databinding.FragmentHabitDetailBinding
import com.example.base.databinding.ItemReferenceStatBinding
import com.example.base.domain.habit.CalculateHistoryUseCase
import com.example.base.domain.habit.Habit
import com.example.base.domain.habit.displayDayPart
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.habit.editor.habitRepeatLabel
import com.example.base.ui.fragments.habit.profile.shareHabitApp
import com.example.base.ui.fragments.habit.settings.HabitSettingsViewModel
import com.example.base.ui.fragments.habit.shared.dialog.HabitActionPopup
import com.example.base.ui.fragments.habit.shared.dialog.HabitDialogHost
import com.example.base.ui.fragments.habit.shared.dialog.HabitDialogs
import com.example.base.ui.fragments.habit.shared.dialog.HabitPopupAction
import com.example.base.ui.fragments.habit.shared.dialog.confirmHabitDeletion
import com.example.base.ui.fragments.habit.shared.dialog.confirmHabitReset
import com.example.base.ui.fragments.habit.shared.layout.dp
import com.example.base.ui.fragments.habit.shared.list.Stat
import com.example.base.ui.fragments.habit.shared.state.HabitViewModel
import com.example.base.ui.navigation.habitBack
import com.example.base.ui.navigation.habitNavigate
import com.example.base.ui.navigation.habitNavigation
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class HabitDetailFragment : BaseFragment<FragmentHabitDetailBinding>(), HabitDialogHost {
    private val model: HabitViewModel by activityViewModel()
    private val settings: HabitSettingsViewModel by activityViewModel()
    private val habitId
        get() = requireArguments().getString("habitId")!!

    private var month = YearMonth.now()
    private var selected = LocalDate.now()

    override fun getViewBinding() = FragmentHabitDetailBinding.inflate(layoutInflater)

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        selected =
            LocalDate.parse(
                state?.getString("selected")
                    ?: arguments?.getString("selectedDate")
                    ?: model.now().date.toString()
            )
        month = state?.getString("month")?.let(YearMonth::parse) ?: YearMonth.from(selected)
    }

    override fun onSaveInstanceState(state: Bundle) {
        super.onSaveInstanceState(state)
        state.putString(
            "selected",
            selected.toString(),
        )
        state.putString("month", month.toString())
    }

    override fun addEvent() {
        binding.back.setOnClickListener { habitBack() }
        binding.edit.setOnClickListener {
            habitNavigate(
                R.id.habitEditFragment,
                bundleOf("habitId" to habitId),
            )
        }
        binding.share.setOnClickListener { shareHabitApp() }
        binding.more.setOnClickListener {
            val h = habit() ?: return@setOnClickListener
            HabitActionPopup.show(
                binding.more,
                listOf(
                    HabitPopupAction(2, getString(R.string.hd_reset)),
                    HabitPopupAction(
                        0,
                        getString(
                            if (h.archivedAt == null) R.string.ri_pause_archive
                            else R.string.ref_activate
                        ),
                    ),
                    HabitPopupAction(1, getString(R.string.ref_delete), destructive = true),
                ),
            ) { action ->
                if (action == 2) confirmHabitReset(h)
                else if (action == 0)
                    HabitDialogs.confirm(
                        this,
                        "archive",
                        if (h.archivedAt == null) R.string.ri_pause_archive
                        else R.string.ref_activate,
                        if (h.archivedAt == null) R.string.ref_habit_archive_confirm
                        else R.string.ref_habit_activate_confirm,
                        data =
                            androidx.core.os.bundleOf(
                                "habitId" to h.id,
                                "archive" to (h.archivedAt == null),
                            ),
                    )
                else confirmHabitDeletion(h)
            }
        }
        binding.previous.setOnClickListener {
            month = month.minusMonths(1)
            render()
        }
        binding.next.setOnClickListener {
            month = month.plusMonths(1)
            render()
        }
    }

    override fun addObservers() {
        collect(model.habits) { render() }
        collect(model.timeChanges) { render() }
        collect(settings.settings) { render() }
        collect(model.failed) {
            if (it) {
                com.google.android.material.snackbar.Snackbar.make(
                        binding.root,
                        R.string.habit_save_error,
                        com.google.android.material.snackbar.Snackbar.LENGTH_LONG,
                    )
                    .show()
                model.clearError()
            }
        }
    }

    private fun habit() = model.habits.value.find { it.id == habitId }

    private fun render() {
        if (!isBindingActive) return
        val h = habit() ?: return
        val today = model.now().date
        val first = settings.settings.value.firstDay
        binding.title.text = h.name
        binding.dayPartTag.text =
            getString(
                    when (h.displayDayPart) {
                        1 -> R.string.habit_morning
                        2 -> R.string.habit_afternoon
                        3 -> R.string.habit_evening
                        4 -> R.string.ch_long_term
                        else -> R.string.ch_anytime
                    }
                )
                .uppercase(Locale.getDefault())
        binding.repeatTag.text = habitRepeatLabel(h).uppercase(Locale.getDefault())
        val summary = CalculateHistoryUseCase()(listOf(h), today, first)
        val values =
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
                    "${if (summary.scheduledCount == 0) 0 else summary.finishedScheduledCount * 100 / summary.scheduledCount}%",
                    getString(
                        R.string.ref_ratio_habits,
                        summary.finishedScheduledCount,
                        summary.scheduledCount,
                    ),
                    R.drawable.ref_bg_yellow,
                ),
            )
        if (binding.stats.childCount == 0)
            repeat(3) {
                binding.stats.addView(
                    ItemReferenceStatBinding.inflate(layoutInflater, binding.stats, false).root
                )
            }
        values.forEachIndexed { i, stat ->
            ItemReferenceStatBinding.bind(binding.stats.getChildAt(i)).apply {
                title.text = stat.title
                value.text = stat.value
                subtitle.text = stat.subtitle
                root.setBackgroundResource(stat.background)
            }
        }
        binding.month.text =
            month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
        binding.calendar.removeAllViews()
        repeat(7) { i ->
            cell(
                java.time.DayOfWeek.of((first - 1 + i) % 7 + 1)
                    .getDisplayName(TextStyle.SHORT, Locale.getDefault())
                    .uppercase(Locale.getDefault()),
                null,
                h,
            )
        }
        repeat((month.atDay(1).dayOfWeek.value - first + 7) % 7) {
            cell(
                "",
                null,
                h,
            )
        }
        (1..month.lengthOfMonth()).forEach { cell(it.toString(), month.atDay(it), h) }
    }

    private fun cell(label: String, day: LocalDate?, h: Habit) {
        val c = requireContext()
        binding.calendar.addView(
            TextView(c).apply {
                text = label
                gravity = Gravity.CENTER
                textSize = if (day == null) 11f else 15f
                typeface =
                    androidx.core.content.res.ResourcesCompat.getFont(
                        c,
                        R.font.ref_montserrat_extra_bold,
                    )
                setTextColor(
                    c.getColor(
                        if (day == null || day == selected) R.color.habit_text
                        else if (day.toString() in h.completedDates) R.color.habit_accent
                        else R.color.habit_muted
                    )
                )
                if (day == selected) setBackgroundResource(R.drawable.ref_calendar_selected)
                layoutParams =
                    GridLayout.LayoutParams(
                            GridLayout.spec(GridLayout.UNDEFINED),
                            GridLayout.spec(GridLayout.UNDEFINED, 1f),
                        )
                        .apply {
                            width = 0
                            height = c.dp(48)
                        }
                if (day != null) {
                    contentDescription = day.toString()
                    setOnClickListener {
                        parentFragmentManager.setFragmentResult(
                            "habitSelectedDate",
                            bundleOf("date" to day.toString()),
                        )
                        habitNavigation { nav ->
                            if (!nav.popBackStack(R.id.habitHomeFragment, false))
                                nav.navigate(
                                    R.id.habitHomeFragment,
                                    bundleOf("selectedDate" to day.toString()),
                                )
                        }
                    }
                }
            }
        )
    }

    override fun onHabitDialogResult(key: String, result: Bundle) {
        when (key) {
            "resetHabit" -> model.reset(result.getString("habitId")!!) {}
            "archive" ->
                model.archive(
                    result.getString("habitId")!!,
                    result.getBoolean("archive"),
                )
            "deleteHabit" ->
                model.delete(result.getString("habitId")!!) { if (isAdded) habitBack() }
        }
    }
}
