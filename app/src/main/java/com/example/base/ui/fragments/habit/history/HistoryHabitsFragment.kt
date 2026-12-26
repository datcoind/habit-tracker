package com.example.base.ui.fragments.habit.history

import android.os.Bundle
import com.example.base.R
import com.example.base.databinding.FragmentReferencePageBinding
import com.example.base.domain.habit.displayDayPart
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.habit.appearance.HabitArtwork
import com.example.base.ui.fragments.habit.editor.habitRepeatLabel
import com.example.base.ui.fragments.habit.shared.list.ReferenceAdapter
import com.example.base.ui.fragments.habit.shared.list.ReferenceRow
import com.example.base.ui.fragments.habit.shared.state.HabitViewModel
import com.example.base.ui.navigation.habitNavigate
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class HistoryHabitsFragment : BaseFragment<FragmentReferencePageBinding>() {
    private val model: HabitViewModel by activityViewModel()
    private val rows = ReferenceAdapter { key ->
        if (key.startsWith("habit:"))
            parentFragment?.habitNavigate(
                R.id.habitDetailFragment,
                Bundle().apply { putString("habitId", key.substringAfter(':')) },
            )
    }

    override fun getViewBinding() = FragmentReferencePageBinding.inflate(layoutInflater)

    override fun initView() {
        binding.root.adapter = rows
    }

    override fun addObservers() {
        collect(model.habits) { habits ->
            rows.submitList(
                buildList {
                    val active = habits.filter { it.archivedAt == null }
                    val archived = habits.filter { it.archivedAt != null }
                    add(ReferenceRow.Heading(getString(R.string.ref_active) + " (${active.size})"))
                    if (active.isEmpty())
                        add(
                            ReferenceRow.Setting(
                                "empty",
                                getString(R.string.habit_empty_title),
                                arrow = false,
                            )
                        )
                    listOf(
                            0 to R.string.ref_anytime,
                            1 to R.string.habit_morning,
                            2 to R.string.habit_afternoon,
                            3 to R.string.habit_evening,
                            4 to R.string.ch_long_term,
                        )
                        .forEach { (part, title) ->
                            val group = active.filter { it.displayDayPart == part }
                            if (group.isNotEmpty()) {
                                add(ReferenceRow.Heading(getString(title)))
                                group.forEach {
                                    add(
                                        ReferenceRow.Setting(
                                            "habit:${it.id}",
                                            it.name,
                                            habitRepeatLabel(it),
                                            HabitArtwork.icon(it.icon),
                                        )
                                    )
                                }
                            }
                        }
                    if (archived.isNotEmpty()) {
                        add(
                            ReferenceRow.Heading(
                                getString(R.string.ref_archived) + " (${archived.size})"
                            )
                        )
                        archived.forEach {
                            add(
                                ReferenceRow.Setting(
                                    "habit:${it.id}",
                                    it.name,
                                    getString(R.string.ref_archived),
                                    HabitArtwork.icon(it.icon),
                                )
                            )
                        }
                    }
                }
            )
        }
    }

    override fun onDestroyView() {
        binding.root.adapter = null
        super.onDestroyView()
    }
}
