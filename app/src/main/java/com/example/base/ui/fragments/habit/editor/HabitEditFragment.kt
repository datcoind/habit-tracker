package com.example.base.ui.fragments.habit.editor

import android.os.Bundle
import androidx.activity.addCallback
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.example.base.R
import com.example.base.databinding.FragmentHabitEditBinding
import com.example.base.domain.habit.Habit
import com.example.base.domain.habit.HabitGoal
import com.example.base.domain.habit.HabitType
import com.example.base.domain.habit.displayDayPart
import com.example.base.domain.habit.existingHabit
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.habit.appearance.HabitAppearanceDialog
import com.example.base.ui.fragments.habit.appearance.HabitArtwork
import com.example.base.ui.fragments.habit.shared.dialog.HabitActionPopup
import com.example.base.ui.fragments.habit.shared.dialog.HabitDialogHost
import com.example.base.ui.fragments.habit.shared.dialog.HabitDialogs
import com.example.base.ui.fragments.habit.shared.dialog.HabitPopupAction
import com.example.base.ui.fragments.habit.shared.dialog.confirmHabitDeletion
import com.example.base.ui.fragments.habit.shared.dialog.confirmHabitReset
import com.example.base.ui.fragments.habit.shared.layout.dp
import com.example.base.ui.fragments.habit.shared.state.HabitViewModel
import com.example.base.ui.navigation.habitBack
import com.example.base.ui.navigation.habitBackTo
import com.example.base.ui.navigation.habitNavigate
import com.example.base.ui.navigation.habitNavigation
import com.google.android.material.snackbar.Snackbar
import java.time.LocalDate
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class HabitEditFragment : BaseFragment<FragmentHabitEditBinding>(), HabitDialogHost {
    private val editor: HabitEditorViewModel by activityViewModel()
    private val model: HabitViewModel by activityViewModel()
    private var advanced = false
    private var rendering = false
    private val permission =
        registerForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) chooseReminder() else render()
        }

    override fun getViewBinding() = FragmentHabitEditBinding.inflate(layoutInflater)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        advanced = savedInstanceState?.getBoolean("advanced") ?: false
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("advanced", advanced)
    }

    override fun initView() {
        val id = arguments?.getString("habitId")
        if (id != null && editor.draft.value?.id != id)
            model.habits.value.find { it.id == id }?.let(editor::start)
        if (editor.draft.value == null) editor.newHabit(HabitType.REGULAR)
        binding.title.text = ""
        binding.name.post {
            if (isBindingActive)
                binding.name.maxWidth =
                    ((binding.name.parent as android.view.View).width - binding.editName.width)
                        .coerceAtLeast(requireContext().dp(80))
        }
        binding.name.setText(editor.draft.value!!.name)
        binding.encouragement.setText(editor.draft.value!!.encouragement)
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner) { leave() }
        parentFragmentManager.setFragmentResultListener(
            "habitAppearance",
            viewLifecycleOwner,
        ) { _, result ->
            editor.update { h ->
                if (result.containsKey("icon")) h.copy(icon = result.getInt("icon"))
                else h.copy(color = result.getInt("color"))
            }
        }
        render()
    }

    override fun addEvent() {
        binding.back.setOnClickListener { leave() }
        binding.editName.setOnClickListener {
            binding.name.requestFocus()
            (requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE)
                    as android.view.inputmethod.InputMethodManager)
                .showSoftInput(
                    binding.name,
                    android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT,
                )
        }
        binding.name.doAfterTextChanged {
            if (!rendering) editor.update { h -> h.copy(name = it.toString()) }
        }
        binding.encouragement.doAfterTextChanged {
            if (!rendering)
                editor.update { h ->
                    h.copy(encouragement = it.toString())
                }
        }
        binding.chooseIcon.setOnClickListener { appearance(false) }
        binding.icon.setOnClickListener {
            appearance(false)
        }
        binding.chooseColor.setOnClickListener { appearance(true) }
        binding.editPeriods.setOnClickListener { habitNavigate(R.id.habitTimePeriodsFragment) }
        binding.repeat.setOnClickListener {
            if (editor.draft.value?.type == HabitType.ONE_TIME) endDate()
            else habitNavigate(R.id.habitRepeatFragment)
        }
        listOf(
                binding.anytime,
                binding.morning,
                binding.afternoon,
                binding.evening,
            )
            .forEachIndexed { i, v ->
                v.setOnClickListener { editor.update { it.copy(dayPart = i) } }
            }
        listOf(
                binding.morning to R.drawable.ref_ic_icon_timestage_morning,
                binding.afternoon to R.drawable.ref_ic_icon_timestage_noon,
                binding.evening to R.drawable.ref_ic_icon_timestage_evening,
            )
            .forEach { (view, icon) ->
                val drawable =
                    androidx.appcompat.content.res.AppCompatResources.getDrawable(
                            requireContext(),
                            icon,
                        )
                        ?.mutate()
                drawable?.setTint(requireContext().getColor(R.color.habit_muted))
                drawable?.setBounds(
                    0,
                    0,
                    requireContext().dp(22),
                    requireContext().dp(22),
                )
                view.setCompoundDrawablesRelative(
                    drawable,
                    null,
                    null,
                    null,
                )
                view.compoundDrawablePadding = requireContext().dp(4)
                view.setPaddingRelative(requireContext().dp(12), 0, requireContext().dp(12), 0)
                view.maxLines = 1
                view.ellipsize = android.text.TextUtils.TruncateAt.END
            }
        binding.goalType.setOnClickListener {
            val h = editor.draft.value!!
            HabitDialogs.choice(
                this,
                "goalType",
                R.string.ch_daily_goal,
                listOf(
                    getString(R.string.ch_off),
                    getString(R.string.ch_repetitions),
                    getString(R.string.ch_duration),
                ),
                h.goalType.ordinal,
            )
        }
        binding.goalValue.setOnClickListener {
            val h = editor.draft.value!!
            if (h.goalType == HabitGoal.DURATION)
                HabitDialogs.duration(
                    this,
                    "goalValue",
                    R.string.ch_duration,
                    h.goal,
                )
            else HabitDialogs.number(this, "goalValue", R.string.ch_repeats, h.goal, 1440)
        }
        binding.advancedToggle.setOnClickListener {
            advanced = !advanced
            render()
        }
        binding.reminder.setOnCheckedChangeListener { _, checked ->
            if (!rendering) {
                if (!checked) editor.update { it.copy(reminder = null) }
                else if (
                    android.os.Build.VERSION.SDK_INT >= 33 &&
                        androidx.core.content.ContextCompat.checkSelfPermission(
                            requireContext(),
                            android.Manifest.permission.POST_NOTIFICATIONS,
                        ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                )
                    permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                else chooseReminder()
            }
        }
        binding.reminderTime.setOnClickListener { chooseReminder() }
        binding.endDate.setOnClickListener {
            HabitDialogs.choice(
                this,
                "endType",
                R.string.ch_end_on,
                listOf(
                    getString(R.string.ch_off),
                    getString(R.string.ch_end_date),
                    getString(R.string.ch_end_days),
                ),
                if (editor.draft.value?.endDate == null) 0 else 1,
            )
        }
        binding.more.setOnClickListener {
            val h = editor.draft.value ?: return@setOnClickListener
            HabitActionPopup.show(
                binding.more,
                listOf(
                    HabitPopupAction(2, getString(R.string.hd_reset)),
                    HabitPopupAction(0, getString(R.string.ri_pause_archive)),
                    HabitPopupAction(1, getString(R.string.ref_delete), destructive = true),
                ),
            ) { id ->
                if (id == 2) confirmHabitReset(h)
                else if (id == 1) confirmHabitDeletion(h)
                else
                    HabitDialogs.confirm(
                        this,
                        "archive",
                        R.string.ri_pause_archive,
                        R.string.ref_habit_archive_confirm,
                    )
            }
        }
        binding.save.setOnClickListener { save() }
    }

    override fun addObservers() {
        collect(editor.draft) { render() }
        collect(model.busy) {
            binding.save.isEnabled = !it
        }
        collect(model.failed) {
            if (it) {
                Snackbar.make(binding.root, R.string.habit_save_error, Snackbar.LENGTH_LONG).show()
                model.clearError()
            }
        }
    }

    private fun render() {
        if (!isBindingActive) return
        val h = editor.draft.value ?: return
        rendering = true
        binding.type.setText(
            when (h.type) {
                HabitType.REGULAR -> R.string.ch_regular_type
                HabitType.NEGATIVE -> R.string.ch_negative_type
                HabitType.ONE_TIME -> R.string.ch_one_type
            }
        )
        binding.icon.setImageResource(HabitArtwork.icon(h.icon))
        binding.icon.imageTintList =
            android.content.res.ColorStateList.valueOf(
                requireContext().getColor(HabitArtwork.colors[h.color])
            )
        binding.colorSwatch.backgroundTintList = binding.icon.imageTintList
        binding.more.isVisible = model.habits.value.any { it.id == h.id }
        binding.repeatHeader.setText(
            if (h.type == HabitType.ONE_TIME) R.string.catalog_when else R.string.ch_repeat
        )
        binding.repeatValue.text =
            if (h.type == HabitType.ONE_TIME) h.endDate ?: h.created else habitRepeatLabel(h)
        listOf(
                binding.anytime,
                binding.morning,
                binding.afternoon,
                binding.evening,
            )
            .forEachIndexed { i, v ->
                v.setBackgroundResource(
                    if (i == h.dayPart) R.drawable.ri_edit_choice_selected
                    else R.drawable.ri_edit_choice
                )
                v.isSelected = i == h.dayPart
                v.compoundDrawablesRelative.filterNotNull().forEach {
                    it.setTint(
                        requireContext()
                            .getColor(
                                if (i == h.dayPart) R.color.habit_text else R.color.habit_muted
                            )
                    )
                }
            }
        val longTerm = h.displayDayPart == 4
        binding.dayPartHeaderRow.isVisible = !longTerm
        binding.dayParts.isVisible = !longTerm
        binding.goalHeader.isVisible = !longTerm && h.type != HabitType.ONE_TIME
        binding.goalType.isVisible = !longTerm && h.type != HabitType.ONE_TIME
        binding.goalTypeValue.setText(
            listOf(
                R.string.ch_off,
                R.string.ch_repetitions,
                R.string.ch_duration,
            )[h.goalType.ordinal]
        )
        binding.goalValue.isVisible =
            !longTerm && h.type != HabitType.ONE_TIME && h.goalType != HabitGoal.OFF
        binding.goalValueLabel.setText(
            if (h.goalType == HabitGoal.DURATION) R.string.ch_duration else R.string.ch_repeats
        )
        binding.goalValueValue.text =
            if (h.goalType == HabitGoal.DURATION)
                when {
                    h.goal < 60 ->
                        getString(
                            R.string.ch_minutes,
                            h.goal,
                        )
                    h.goal % 60 == 0 ->
                        getString(
                            R.string.catalog_hours,
                            h.goal / 60,
                        )
                    else -> getString(R.string.catalog_hours_minutes, h.goal / 60, h.goal % 60)
                }
            else h.goal.toString()
        binding.endHeader.isVisible = h.type != HabitType.ONE_TIME
        binding.endDate.isVisible = h.type != HabitType.ONE_TIME
        binding.advanced.isVisible = advanced
        binding.reminder.isChecked = h.reminder != null
        binding.reminderTime.isVisible = h.reminder != null
        binding.reminderTimeValue.text =
            h.reminder?.let { java.time.LocalTime.of(it / 60, it % 60).toString() }.orEmpty()
        binding.endDateValue.text = h.endDate ?: getString(R.string.ch_off)
        rendering = false
    }

    private fun appearance(color: Boolean) {
        HabitAppearanceDialog()
            .apply {
                arguments =
                    androidx.core.os.bundleOf(
                        "color" to color,
                        "selectedIcon" to (editor.draft.value?.icon ?: 39),
                        "selectedColor" to (editor.draft.value?.color ?: 0),
                    )
            }
            .showOnce(parentFragmentManager, "appearance")
    }

    private fun chooseReminder() {
        HabitDialogs.time(
            this,
            "reminder",
            R.string.ch_reminder,
            editor.draft.value?.reminder ?: 540,
        )
    }

    private fun endDate() {
        val h = editor.draft.value!!
        HabitDialogs.date(
            this,
            "endDate",
            R.string.ch_end_date,
            LocalDate.parse(h.endDate ?: h.created),
            LocalDate.parse(h.created),
        )
    }

    private fun save() {
        val draft = editor.draft.value ?: return
        val h = draft.copy(name = draft.name.trim())
        if (h.name.isBlank()) {
            binding.name.error = getString(R.string.habit_required)
            binding.name.requestFocus()
            return
        }
        val duplicate = model.habits.value.existingHabit(h.name, h.id)
        if (duplicate != null) {
            showExisting(duplicate)
            return
        }
        val old = model.habits.value.find { it.id == h.id }
        val merged =
            h.copy(
                minutes = if (h.goalType == HabitGoal.DURATION) h.goal.coerceAtMost(240) else 0,
                completedDates = old?.completedDates ?: emptySet(),
                archivedAt = old?.archivedAt,
                progress = old?.progress ?: emptyMap(),
                skippedDates = old?.skippedDates ?: emptySet(),
                notes = old?.notes ?: emptyMap(),
                lastProgress = old?.lastProgress ?: emptyMap(),
            )
        model.saveHabit(
            merged,
            onDuplicate = { id -> model.habits.value.find { it.id == id }?.let(::showExisting) },
        ) {
            if (isAdded)
                habitNavigation { nav ->
                    if (!nav.popBackStack(R.id.habitHomeFragment, false)) nav.popBackStack()
                }
        }
    }

    private fun showExisting(habit: Habit) {
        HabitDialogs.confirm(
            this,
            "existing",
            R.string.ch_duplicate_title,
            R.string.ch_duplicate_message,
            R.string.ch_duplicate_edit,
            data = androidx.core.os.bundleOf("habitId" to habit.id),
        )
    }

    private fun leave() {
        if (!editor.dirty) {
            habitBack()
            return
        }
        HabitDialogs.confirm(
            this,
            "discard",
            R.string.ch_discard_title,
            R.string.ch_discard_message,
            R.string.ch_discard,
            true,
        )
    }

    override fun onHabitDialogCancelled(key: String) {
        if (key == "reminder") render()
    }

    override fun onHabitDialogResult(key: String, result: Bundle) {
        val value = result.getInt("value")
        when (key) {
            "goalType" ->
                editor.update {
                    it.copy(
                        goalType = HabitGoal.entries[value],
                        goal = if (value == 2) 30 else if (value == 1) 8 else 1,
                    )
                }

            "goalValue" -> editor.update { it.copy(goal = value) }
            "endType" ->
                when (value) {
                    0 -> editor.update { it.copy(endDate = null) }
                    1 -> endDate()
                    2 ->
                        HabitDialogs.number(
                            this,
                            "endDays",
                            R.string.ch_end_days,
                            30,
                            3660,
                        )
                }

            "endDays" ->
                editor.update {
                    it.copy(
                        endDate =
                            LocalDate.parse(it.created).plusDays(value.toLong() - 1).toString()
                    )
                }

            "endDate" -> editor.update { it.copy(endDate = result.getString("date")) }
            "reminder" -> editor.update { it.copy(reminder = value) }
            "resetHabit" ->
                model.reset(result.getString("habitId")!!) {
                    model.habits.value
                        .find {
                            it.id == result.getString("habitId")
                        }
                        ?.let(editor::start)
                    render()
                }

            "archive" ->
                editor.draft.value?.let {
                    model.archive(
                        it.id,
                        true,
                    ) {
                        if (isAdded) habitBackTo(R.id.habitHomeFragment, false)
                    }
                }

            "deleteHabit" ->
                model.delete(result.getString("habitId")!!) {
                    if (isAdded)
                        habitBackTo(
                            R.id.habitHomeFragment,
                            false,
                        )
                }

            "discard" -> habitBack()
            "existing" ->
                model.habits.value
                    .find { it.id == result.getString("habitId") }
                    ?.let {
                        editor.start(it)
                        binding.name.setText(it.name)
                        binding.encouragement.setText(it.encouragement)
                        render()
                    }
        }
    }
}
