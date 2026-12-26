package com.example.base.ui.fragments.habit.appearance

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.base.R
import com.example.base.databinding.DialogHabitChoiceBinding
import com.example.base.databinding.ItemHabitChoiceBinding
import com.example.base.ui.base.ui.BaseBottomSheetDialogFragment
import com.example.base.ui.fragments.habit.shared.layout.dp
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.tabs.TabLayoutMediator

class HabitAppearanceDialog : BaseBottomSheetDialogFragment<DialogHabitChoiceBinding>() {
    override fun getTheme() = R.style.HabitSheetTheme

    private val colors
        get() = arguments?.getBoolean("color") == true

    private var selected = 39
    private var mediator: TabLayoutMediator? = null
    private val grids = mutableListOf<AppearanceAdapter>()

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        selected =
            state?.getInt("selection")
                ?: arguments?.getInt(
                    if (colors) "selectedColor" else "selectedIcon",
                    if (colors) 0 else 39,
                )
                ?: if (colors) 0 else 39
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("selection", selected)
    }

    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?) =
        DialogHabitChoiceBinding.inflate(inflater, container, false)

    override fun initView() {
        binding.title.setText(if (colors) R.string.ch_choose_color else R.string.ch_choose_icon)
        binding.title.isVisible = colors
        binding.tabs.isVisible = !colors
        val groups = if (colors) listOf((0..19).toList()) else HabitIconGroups.groups
        binding.pages.adapter =
            object : RecyclerView.Adapter<Page>() {
                override fun getItemCount() = groups.size

                override fun onCreateViewHolder(parent: ViewGroup, type: Int) =
                    Page(
                        RecyclerView(parent.context).apply {
                            layoutParams = ViewGroup.LayoutParams(-1, -1)
                            layoutManager = GridLayoutManager(context, if (colors) 5 else 4)
                            setPadding(
                                context.dp(12),
                                0,
                                context.dp(12),
                                0,
                            )
                            clipToPadding = false
                        }
                    )

                override fun onBindViewHolder(holder: Page, position: Int) {
                    (holder.list.adapter as? AppearanceAdapter)?.let { grids.remove(it) }
                    val adapter =
                        AppearanceAdapter(
                            colors,
                            selected,
                            arguments?.getInt("selectedColor") ?: 0,
                        ) { value ->
                            selected = value
                            grids.forEach {
                                it.selection = value
                                it.notifyDataSetChanged()
                            }
                        }
                    grids.add(adapter)
                    holder.list.adapter = adapter
                    adapter.submitList(groups[position]) {
                        if (position == 0)
                            holder.list.scrollToPosition(
                                groups[position].indexOf(selected).coerceAtLeast(0)
                            )
                    }
                }

                override fun onViewRecycled(holder: Page) {
                    (holder.list.adapter as? AppearanceAdapter)?.let { grids.remove(it) }
                    holder.list.adapter = null
                }
            }
        if (!colors)
            mediator =
                TabLayoutMediator(binding.tabs, binding.pages) { tab, index ->
                        tab.setText(HabitIconGroups.titles[index])
                    }
                    .also { it.attach() }
    }

    override fun addEvent() {
        binding.cancel.setOnClickListener { dismiss() }
        binding.save.setOnClickListener {
            parentFragmentManager.setFragmentResult(
                "habitAppearance",
                bundleOf((if (colors) "color" else "icon") to selected),
            )
            dismiss()
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.let {
            it.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            BottomSheetBehavior.from(it).apply {
                state = BottomSheetBehavior.STATE_EXPANDED
                skipCollapsed = true
            }
        }
    }

    override fun onDestroyView() {
        mediator?.detach()
        mediator = null
        binding.pages.adapter = null
        grids.clear()
        super.onDestroyView()
    }

    private class Page(val list: RecyclerView) : RecyclerView.ViewHolder(list)
}

private class AppearanceAdapter(
    private val colors: Boolean,
    var selection: Int,
    private val color: Int,
    private val click: (Int) -> Unit,
) :
    ListAdapter<Int, AppearanceAdapter.Holder>(
        object : DiffUtil.ItemCallback<Int>() {
            override fun areItemsTheSame(a: Int, b: Int) = a == b

            override fun areContentsTheSame(a: Int, b: Int) = a == b
        }
    ) {
    class Holder(val b: ItemHabitChoiceBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemHabitChoiceBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val value = getItem(position)
        val b = holder.b
        val c = b.root.context
        b.icon.setPadding(c.dp(13), c.dp(13), c.dp(13), c.dp(13))
        b.icon.scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
        b.icon.setImageResource(
            if (colors && value == selection) R.drawable.ri_color_check
            else if (colors) R.drawable.ri_tick_off else HabitArtwork.icon(value)
        )
        b.icon.backgroundTintList =
            ColorStateList.valueOf(
                if (colors) c.getColor(HabitArtwork.colors[value])
                else if (value == selection) c.getColor(HabitArtwork.colors[color.coerceIn(0, 19)])
                else android.graphics.Color.TRANSPARENT
            )
        b.icon.imageTintList =
            ColorStateList.valueOf(
                if (colors && value != selection) android.graphics.Color.TRANSPARENT
                else c.getColor(R.color.habit_text)
            )
        b.icon.isSelected = value == selection
        b.icon.contentDescription =
            c.getString(if (colors) R.string.ch_choose_color else R.string.ch_choose_icon) +
                " " +
                value
        b.icon.setOnClickListener { click(value) }
    }
}
