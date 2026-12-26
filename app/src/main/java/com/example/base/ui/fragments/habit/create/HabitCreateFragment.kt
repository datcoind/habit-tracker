package com.example.base.ui.fragments.habit.create

import android.os.Bundle
import androidx.core.os.bundleOf
import com.example.base.R
import com.example.base.databinding.FragmentHabitCreateBinding
import com.example.base.domain.habit.HabitType
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.habit.catalog.HabitPresetCatalog
import com.example.base.ui.fragments.habit.editor.HabitEditorViewModel
import com.example.base.ui.navigation.habitBack
import com.example.base.ui.navigation.habitNavigate
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class HabitCreateFragment : BaseFragment<FragmentHabitCreateBinding>() {
    private val editor: HabitEditorViewModel by activityViewModel()
    private var type = HabitType.REGULAR
    private val rows = HabitPresetAdapter { id ->
        habitNavigate(
            R.id.habitPresetsFragment,
            bundleOf(
                "category" to id,
                "type" to type.name,
                "selectedDate" to arguments?.getString("selectedDate"),
            ),
        )
    }

    override fun getViewBinding() = FragmentHabitCreateBinding.inflate(layoutInflater)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        type = HabitType.valueOf(savedInstanceState?.getString("type") ?: "REGULAR")
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("type", type.name)
    }

    override fun initView() {
        binding.presets.adapter = rows
        render()
    }

    override fun addEvent() {
        binding.back.setOnClickListener { habitBack() }
        listOf(
                binding.regular,
                binding.negative,
                binding.oneTime,
            )
            .forEachIndexed { i, v ->
                v.setOnClickListener {
                    type = HabitType.entries[i]
                    render()
                }
            }
        binding.createOwn.setOnClickListener {
            editor.newHabit(type)
            habitNavigate(R.id.habitEditFragment)
        }
    }

    private fun render() {
        val i = type.ordinal
        listOf(
                binding.regular,
                binding.negative,
                binding.oneTime,
            )
            .forEachIndexed { index, v ->
                v.setBackgroundResource(if (index == i) R.drawable.ch_blue else R.drawable.ch_card)
                v.isSelected = index == i
            }
        binding.typeTitle.setText(
            listOf(
                R.string.ch_regular,
                R.string.ch_negative,
                R.string.ch_one_time,
            )[i]
        )
        binding.typeDescription.setText(
            listOf(
                R.string.ch_regular_desc,
                R.string.ch_negative_desc,
                R.string.ch_one_desc,
            )[i]
        )
        rows.submitList(
            HabitPresetCatalog.categories.map {
                PresetRow(
                    it.id,
                    it.name,
                    it.description,
                    it.icon,
                    it.color,
                )
            }
        )
    }

    override fun onDestroyView() {
        binding.presets.adapter = null
        super.onDestroyView()
    }
}
