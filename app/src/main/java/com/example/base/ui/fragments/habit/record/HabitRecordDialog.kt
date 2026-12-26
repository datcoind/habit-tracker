package com.example.base.ui.fragments.habit.record

import android.os.Bundle
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.example.base.R
import com.example.base.databinding.DialogHabitRecordBinding
import com.example.base.domain.habit.HabitGoal
import com.example.base.domain.habit.forDate
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseDialogFragment
import com.example.base.ui.fragments.habit.shared.state.HabitViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/** Repetition and duration records deliberately use different interactions, as in the reference. */
class HabitRecordDialog : BaseDialogFragment<DialogHabitRecordBinding>() {
    private val model: HabitViewModel by activityViewModel()
    private val id
        get() = requireArguments().getString("habitId")!!

    private val date
        get() = requireArguments().getString("date")!!

    private var elapsed = 0L
    private var started: Long? = null

    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?) =
        DialogHabitRecordBinding.inflate(inflater, container, false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        elapsed = savedInstanceState?.getLong("elapsed") ?: 0
        started = savedInstanceState?.getLong("started", -1)?.takeIf { it >= 0 }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong("elapsed", elapsed)
        outState.putLong(
            "started",
            started ?: -1,
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        isCancel = true
        super.onViewCreated(view, savedInstanceState)
        val h =
            model.habits.value.find { it.id == id }?.forDate(java.time.LocalDate.parse(date))
                ?: run {
                    dismiss()
                    return
                }
        val timed = h.goalType == HabitGoal.DURATION
        binding.name.text = h.name
        binding.subtitle.text =
            getString(
                R.string.ch_progress,
                h.progress[date] ?: 0,
                h.goal,
                getString(if (timed) R.string.ch_min_unit else R.string.ch_rep_unit),
            )
        binding.amount.minValue = 1
        binding.amount.maxValue = 1440
        binding.amount.value = 1
        binding.amount.wrapSelectorWheel = false
        binding.timer.isVisible = timed
        binding.startTimer.isVisible = timed
        binding.startTimer.setOnClickListener {
            if (started == null) started = SystemClock.elapsedRealtime()
            else {
                elapsed += SystemClock.elapsedRealtime() - started!!
                started = null
            }
            updateClock()
        }
        binding.finish.setOnClickListener {
            binding.amount.clearFocus()
            val recorded =
                if (timed && totalElapsed() >= 60_000)
                    (totalElapsed() / 60_000).toInt().coerceAtMost(1440)
                else binding.amount.value
            model.progress(
                id,
                date,
                ((h.progress[date] ?: 0) + recorded).coerceAtMost(1440),
            ) {
                if (isAdded) dismiss()
            }
        }
        binding.finishAll.setOnClickListener {
            model.progress(
                id,
                date,
                h.goal,
            ) {
                if (isAdded) dismiss()
            }
        }
        binding.note.setOnClickListener {
            HabitNoteDialog()
                .apply {
                    arguments = bundleOf("habitId" to id, "date" to date)
                }
                .showOnce(parentFragmentManager, "habitNote")
            dismiss()
        }
        collect(model.busy) {
            binding.finish.isEnabled = !it
            binding.finishAll.isEnabled = !it
        }
        collect(model.failed) {
            if (it) {
                binding.subtitle.setText(R.string.habit_save_error)
                model.clearError()
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            while (true) {
                updateClock()
                delay(250)
            }
        }
    }

    private fun totalElapsed() =
        elapsed + (started?.let { (SystemClock.elapsedRealtime() - it).coerceAtLeast(0) } ?: 0)

    private fun updateClock() {
        val seconds = totalElapsed() / 1000
        binding.timer.text =
            String.format(
                java.util.Locale.getDefault(),
                "%02d:%02d",
                seconds / 60,
                seconds % 60,
            )
        binding.startTimer.setText(
            if (started == null) R.string.ch_timer_start else R.string.ch_timer_pause
        )
    }
}
