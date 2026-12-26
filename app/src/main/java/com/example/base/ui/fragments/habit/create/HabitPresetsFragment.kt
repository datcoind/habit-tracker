package com.example.base.ui.fragments.habit.create

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.base.R
import com.example.base.databinding.FragmentHabitPresetsBinding
import com.example.base.databinding.ItemHabitPresetBinding
import com.example.base.domain.habit.existingHabit
import com.example.base.domain.habit.isScheduledOn
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.habit.appearance.HabitArtwork
import com.example.base.ui.fragments.habit.catalog.HabitPresetCatalog
import com.example.base.ui.fragments.habit.editor.HabitEditorViewModel
import com.example.base.ui.fragments.habit.shared.dialog.HabitDialogHost
import com.example.base.ui.fragments.habit.shared.dialog.HabitDialogs
import com.example.base.ui.fragments.habit.shared.state.HabitViewModel
import com.example.base.ui.navigation.habitBack
import com.example.base.ui.navigation.habitNavigate
import java.time.LocalDate
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class HabitPresetsFragment : BaseFragment<FragmentHabitPresetsBinding>(), HabitDialogHost {
    private val editor: HabitEditorViewModel by activityViewModel()
    private val model: HabitViewModel by activityViewModel()
    private val rows = HabitPresetAdapter(::choose)

    override fun getViewBinding() = FragmentHabitPresetsBinding.inflate(layoutInflater)

    override fun initView() {
        val category =
            HabitPresetCatalog.categories.first { it.id == requireArguments().getInt("category") }
        binding.title.setText(category.name)
        binding.description.setText(category.description)
        binding.list.adapter = rows
        render()
    }

    override fun addObservers() {
        collect(model.habits) { render() }
    }

    private fun render() {
        val category =
            HabitPresetCatalog.categories.first { it.id == requireArguments().getInt("category") }
        rows.submitList(
            category.presets.mapIndexed { index, id ->
                val p = HabitPresetCatalog.byId.getValue(id)
                PresetRow(
                    p.id,
                    p.name,
                    p.description,
                    p.icon,
                    listOf(0, 2, 3, 4, 5, 7, 6, 1)[index % 8],
                    model.habits.value.existingHabit(getString(p.name))?.let {
                        if (it.isScheduledOn(selectedDate())) R.string.ch_added_on_day
                        else R.string.ch_added_other_day
                    } ?: 0,
                )
            }
        )
    }

    override fun addEvent() {
        binding.back.setOnClickListener { habitBack() }
    }

    private fun selectedDate() =
        arguments?.getString("selectedDate")?.let(LocalDate::parse) ?: model.now().date

    private fun choose(id: Int) {
        val preset = HabitPresetCatalog.byId.getValue(id)
        val name = getString(preset.name)
        val existing = model.habits.value.existingHabit(name)
        val create = {
            editor.fromPreset(
                preset,
                name,
                listOf(
                    0,
                    2,
                    3,
                    4,
                    5,
                    7,
                    6,
                    1,
                )[
                    HabitPresetCatalog.categories
                        .first { it.id == requireArguments().getInt("category") }
                        .presets
                        .indexOf(id) % 8],
            )
            habitNavigate(R.id.habitEditFragment)
        }
        if (existing == null) create()
        else
            HabitDialogs.confirm(
                this,
                "existing",
                R.string.ch_duplicate_title,
                R.string.ch_duplicate_message,
                R.string.ch_duplicate_edit,
                data = bundleOf("habitId" to existing.id),
            )
    }

    override fun onHabitDialogResult(key: String, result: Bundle) {
        if (key == "existing")
            model.habits.value
                .find { it.id == result.getString("habitId") }
                ?.let {
                    editor.start(it)
                    habitNavigate(R.id.habitEditFragment)
                }
    }

    override fun onDestroyView() {
        binding.list.adapter = null
        super.onDestroyView()
    }
}

internal data class PresetRow(
    val id: Int,
    val title: Int,
    val description: Int,
    val icon: Int,
    val color: Int,
    val added: Int = 0,
)

internal class HabitPresetAdapter(private val click: (Int) -> Unit) :
    ListAdapter<PresetRow, HabitPresetAdapter.Holder>(
        object : DiffUtil.ItemCallback<PresetRow>() {
            override fun areItemsTheSame(a: PresetRow, b: PresetRow) = a.id == b.id

            override fun areContentsTheSame(a: PresetRow, b: PresetRow) = a == b
        }
    ) {
    class Holder(val b: ItemHabitPresetBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemHabitPresetBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val row = getItem(position)
        holder.b.name.setText(row.title)
        holder.b.description.setText(row.description)
        holder.b.icon.setImageResource(HabitArtwork.icon(row.icon))
        holder.b.icon.imageTintList =
            ColorStateList.valueOf(holder.b.root.context.getColor(HabitArtwork.colors[row.color]))
        holder.b.arrow.setImageResource(
            if (row.added != 0) R.drawable.ref_ic_icon_general_check_on_blue
            else R.drawable.ref_ic_icon_general_enter
        )
        holder.b.arrow.imageTintList =
            if (row.added != 0) null
            else ColorStateList.valueOf(holder.b.root.context.getColor(R.color.habit_muted))
        holder.b.added.isVisible = row.added != 0
        if (row.added != 0) holder.b.added.setText(row.added)
        holder.b.root.setOnClickListener {
            click(row.id)
        }
    }
}
