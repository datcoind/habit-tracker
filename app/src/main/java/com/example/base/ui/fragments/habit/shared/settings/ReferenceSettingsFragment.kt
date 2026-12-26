package com.example.base.ui.fragments.habit.shared.settings

import android.os.Bundle
import androidx.core.view.isVisible
import com.example.base.R
import com.example.base.databinding.FragmentReferenceListBinding
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.habit.settings.HabitSettingsViewModel
import com.example.base.ui.fragments.habit.shared.dialog.HabitDialogHost
import com.example.base.ui.fragments.habit.shared.dialog.HabitDialogs
import com.example.base.ui.fragments.habit.shared.list.ReferenceAdapter
import com.example.base.ui.fragments.habit.shared.list.ReferenceRow
import com.example.base.ui.fragments.habit.shared.navigation.bindHabitTabs
import com.example.base.ui.fragments.habit.shared.state.HabitViewModel
import com.example.base.ui.navigation.habitBack
import com.example.base.ui.navigation.habitNavigate
import com.google.android.material.snackbar.Snackbar
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import org.koin.androidx.viewmodel.ext.android.activityViewModel

abstract class ReferenceSettingsFragment(
    private val heading: Int,
    private val showBottom: Boolean = false,
) : BaseFragment<FragmentReferenceListBinding>(), HabitDialogHost {
    protected val model: HabitViewModel by activityViewModel()
    protected val settings: HabitSettingsViewModel by activityViewModel()
    private val rows = ReferenceAdapter { onRow(it) }

    override fun getViewBinding() = FragmentReferenceListBinding.inflate(layoutInflater)

    override fun initView() {
        binding.title.setText(heading)
        binding.list.adapter = rows
        binding.back.isVisible = !showBottom
        binding.back.setOnClickListener { habitBack() }
        binding.root.findViewById<android.view.View>(R.id.bottomNavigation).isVisible = showBottom
        if (showBottom)
            bindHabitTabs(
                binding.root.findViewById(R.id.bottomNavigation),
                R.id.habit_tab_me,
            )
    }

    override fun addObservers() {
        collect(model.profile) { renderRows() }
        collect(model.habits) { renderRows() }
        collect(settings.settings) { renderRows() }
        collect(settings.busy) { binding.loading.isVisible = it }
        collect(settings.error) {
            if (it) {
                message(R.string.ref_export_failed)
                settings.clearError()
            }
        }
        collect(model.failed) {
            if (it) {
                message(R.string.habit_save_error)
                model.clearError()
            }
        }
    }

    protected abstract fun renderRows()

    protected open fun onRow(key: String) {}

    protected fun submit(rows: List<ReferenceRow>) {
        this.rows.submitList(rows)
    }

    protected fun go(id: Int) = habitNavigate(id)

    protected fun message(text: Int) {
        if (isBindingActive) Snackbar.make(binding.root, text, Snackbar.LENGTH_LONG).show()
    }

    protected fun time(value: Int) =
        LocalTime.of(value / 60, value % 60)
            .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

    protected fun chooseTime(key: String, title: Int, value: Int) {
        HabitDialogs.time(this, key, title, value)
    }

    override fun onHabitDialogResult(key: String, result: Bundle) {}

    override fun onDestroyView() {
        binding.list.adapter = null
        super.onDestroyView()
    }
}
