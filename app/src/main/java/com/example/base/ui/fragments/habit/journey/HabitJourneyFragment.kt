package com.example.base.ui.fragments.habit.journey

import android.os.Bundle
import androidx.core.view.isVisible
import com.example.base.R
import com.example.base.databinding.FragmentReferenceListBinding
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.habit.shared.list.ReferenceAdapter
import com.example.base.ui.fragments.habit.shared.list.ReferenceRow
import com.example.base.ui.fragments.habit.shared.navigation.bindHabitTabs
import com.example.base.ui.navigation.habitNavigate
import com.google.android.material.snackbar.Snackbar
import java.time.LocalDate
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class HabitJourneyFragment : BaseFragment<FragmentReferenceListBinding>() {
    private val model: JourneyViewModel by activityViewModel()
    private val rows = ReferenceAdapter { key ->
        if (key.startsWith("journey:"))
            habitNavigate(
                if (
                    model.progress.value.any {
                        it.journeyId == key.substringAfter(':').toInt()
                    }
                )
                    R.id.journeyDetailFragment
                else R.id.journeyIntroFragment,
                Bundle().apply { putInt("journeyId", key.substringAfter(':').toInt()) },
            )
    }

    override fun getViewBinding() = FragmentReferenceListBinding.inflate(layoutInflater)

    override fun initView() {
        binding.title.setText(R.string.ref_journey_title)
        binding.list.adapter = rows
        model.retry()
        bindHabitTabs(
            binding.root.findViewById(R.id.bottomNavigation),
            R.id.habit_tab_journey,
        )
    }

    override fun addObservers() {
        collect(model.catalog) { render() }
        collect(model.progress) { render() }
        collect(model.busy) {
            binding.loading.isVisible = it
        }
        collect(model.error) {
            if (it) {
                Snackbar.make(binding.root, R.string.habit_save_error, Snackbar.LENGTH_INDEFINITE)
                    .setAction(R.string.habit_save_error) { model.retry() }
                    .show()
                model.clearError()
            }
        }
    }

    private fun render() {
        if (!isBindingActive) return
        val catalog = model.catalog.value
        if (catalog.isEmpty()) return
        val recent = model.progress.value.mapNotNull { p -> catalog.find { it.id == p.journeyId } }
        val progress =
            model.progress.value.associate {
                it.journeyId to
                    getString(
                        R.string.ref_day,
                        it.currentDay(LocalDate.now()),
                    )
            }
        val recommended = model.recommended()
        val order = listOf(1, 2, 4, 6, 7, 9, 10, 12, 11, 8, 5, 3)
        val sorted = order.mapNotNull { id -> catalog.find { it.id == id } }
        rows.submitList(
            buildList {
                if (recent.isNotEmpty()) {
                    add(ReferenceRow.Heading(getString(R.string.ref_recent)))
                    add(
                        ReferenceRow.Carousel(
                            "recent",
                            recent,
                            progress,
                        )
                    )
                }
                add(ReferenceRow.Heading(getString(R.string.ref_recommended)))
                add(
                    ReferenceRow.Carousel(
                        "recommend",
                        recommended,
                    )
                )
                add(ReferenceRow.Heading(getString(R.string.ref_all_journeys)))
                addAll(
                    (sorted.filterNot { it in recommended } + sorted.filter { it in recommended })
                        .map {
                            ReferenceRow.JourneyCard(it)
                        }
                )
            }
        )
    }

    override fun onDestroyView() {
        binding.list.adapter = null
        super.onDestroyView()
    }
}
