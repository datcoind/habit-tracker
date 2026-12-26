package com.example.base.ui.fragments.habit.onboarding

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.base.R
import com.example.base.databinding.ItemGuideHabitBinding
import com.example.base.ui.fragments.habit.appearance.HabitArtwork
import com.example.base.ui.fragments.habit.catalog.HabitPreset

internal data class GuideHabitRow(val preset: HabitPreset, val selected: Boolean, val color: Int)

internal class HabitGuideHabitAdapter(private val choose: (HabitPreset) -> Unit) :
    ListAdapter<GuideHabitRow, HabitGuideHabitAdapter.Holder>(
        object : DiffUtil.ItemCallback<GuideHabitRow>() {
            override fun areItemsTheSame(old: GuideHabitRow, new: GuideHabitRow) =
                old.preset.id == new.preset.id

            override fun areContentsTheSame(old: GuideHabitRow, new: GuideHabitRow) = old == new
        }
    ) {
    class Holder(val binding: ItemGuideHabitBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, type: Int) =
        Holder(ItemGuideHabitBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val row = getItem(position)
        val b = holder.binding
        val c = b.root.context
        b.habitName.setText(row.preset.name)
        b.habitIcon.setImageResource(HabitArtwork.icon(row.preset.icon))
        b.habitIcon.imageTintList =
            ColorStateList.valueOf(
                c.getColor(if (row.selected) R.color.habit_text else HabitArtwork.colors[row.color])
            )
        b.root.isSelected = row.selected
        b.habitSelected.isVisible = row.selected
        b.root.setOnClickListener { choose(row.preset) }
    }
}
