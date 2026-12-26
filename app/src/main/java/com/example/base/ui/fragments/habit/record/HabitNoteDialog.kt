package com.example.base.ui.fragments.habit.record

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.example.base.R
import com.example.base.databinding.DialogHabitNoteBinding
import com.example.base.domain.habit.HabitNote
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseDialogFragment
import com.example.base.ui.fragments.habit.shared.state.HabitViewModel
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class HabitNoteDialog : BaseDialogFragment<DialogHabitNoteBinding>() {
    private val model: HabitViewModel by activityViewModel()
    private var mood = -1
    private val id
        get() = requireArguments().getString("habitId")!!

    private val date
        get() = requireArguments().getString("date")!!

    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?) =
        DialogHabitNoteBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        isCancel = true
        super.onViewCreated(view, savedInstanceState)
        val note = model.habits.value.find { it.id == id }?.notes?.get(date) ?: HabitNote()
        mood = savedInstanceState?.getInt("mood") ?: note.mood
        binding.note.setText(savedInstanceState?.getString("text") ?: note.text)
        renderMoods()
        binding.cancel.setOnClickListener { dismiss() }
        binding.save.setOnClickListener {
            model.note(
                id,
                date,
                HabitNote(binding.note.text.toString(), mood),
            ) {
                if (isAdded) dismiss()
            }
        }
        collect(model.busy) { binding.save.isEnabled = !it }
        collect(model.failed) {
            if (it) {
                binding.note.error = getString(R.string.habit_save_error)
                model.clearError()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(
            "mood",
            mood,
        )
        outState.putString("text", binding.note.text.toString())
    }

    private fun renderMoods() {
        binding.moods.removeAllViews()
        listOf(
                "😢",
                "🙁",
                "😐",
                "🙂",
                "😄",
            )
            .forEachIndexed { i, emoji ->
                binding.moods.addView(
                    TextView(requireContext()).apply {
                        text = emoji
                        textSize = 26f
                        gravity = android.view.Gravity.CENTER
                        layoutParams =
                            LinearLayout.LayoutParams(
                                0,
                                -1,
                                1f,
                            )
                        if (mood == i) setBackgroundResource(R.drawable.ch_pill_blue)
                        isSelected = mood == i
                        contentDescription =
                            getString(
                                listOf(
                                    R.string.ch_mood_0,
                                    R.string.ch_mood_1,
                                    R.string.ch_mood_2,
                                    R.string.ch_mood_3,
                                    R.string.ch_mood_4,
                                )[i]
                            )
                        setOnClickListener {
                            mood = if (mood == i) -1 else i
                            renderMoods()
                        }
                    }
                )
            }
    }
}
