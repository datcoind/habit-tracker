package com.example.base.ui.fragments.habit.journey

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.base.R
import com.example.base.databinding.FragmentReferenceDetailBinding
import com.example.base.databinding.ItemJourneyDayBinding
import com.example.base.databinding.ItemReferenceTaskBinding
import com.example.base.domain.habit.JourneyTask
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.habit.appearance.ReferenceAssets
import com.example.base.ui.fragments.habit.shared.dialog.HabitActionPopup
import com.example.base.ui.fragments.habit.shared.dialog.HabitDialogHost
import com.example.base.ui.fragments.habit.shared.dialog.HabitDialogs
import com.example.base.ui.fragments.habit.shared.dialog.HabitPopupAction
import com.example.base.ui.fragments.habit.shared.state.HabitViewModel
import com.example.base.ui.navigation.habitBack
import com.example.base.ui.navigation.habitNavigate
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class JourneyDetailFragment : BaseFragment<FragmentReferenceDetailBinding>(), HabitDialogHost {
    private val model: JourneyViewModel by activityViewModel()
    private val time: HabitViewModel by activityViewModel()
    private val journeyId
        get() = requireArguments().getInt("journeyId")

    private var selectedDay = 1
    private var restored = false
    private val rows =
        JourneyDayAdapter({ day ->
            selectedDay = day
            render()
        }) { day, task ->
            model.toggle(
                journeyId,
                day,
                task,
            )
        }

    override fun getViewBinding() = FragmentReferenceDetailBinding.inflate(layoutInflater)

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        selectedDay = state?.getInt("day") ?: 1
        restored = state != null
    }

    override fun onSaveInstanceState(state: Bundle) {
        super.onSaveInstanceState(state)
        state.putInt("day", selectedDay)
    }

    override fun initView() {
        binding.tasks.adapter = rows
    }

    override fun addEvent() {
        binding.back.setOnClickListener { habitBack() }
        binding.details.setOnClickListener {
            habitNavigate(
                R.id.journeyIntroFragment,
                bundleOf("journeyId" to journeyId, "overviewOnly" to true),
            )
        }
        binding.more.setOnClickListener {
            HabitActionPopup.show(
                binding.more,
                listOf(
                    HabitPopupAction(0, getString(R.string.ref_restart)),
                    HabitPopupAction(1, getString(R.string.ref_quit)),
                ),
            ) { id ->
                HabitDialogs.confirm(
                    this,
                    if (id == 0) "restart" else "quit",
                    if (id == 0) R.string.ref_restart else R.string.ref_quit,
                    if (id == 0) R.string.ref_restart_confirm else R.string.ref_quit_confirm,
                )
            }
        }
    }

    override fun onHabitDialogResult(key: String, result: Bundle) {
        if (key == "restart") {
            selectedDay = 1
            model.restart(journeyId)
        } else if (key == "quit") model.quit(journeyId)
    }

    override fun addObservers() {
        collect(model.catalog) { render() }
        collect(model.progress) { render() }
        collect(time.timeChanges) { render() }
        collect(model.error) {
            if (it) {
                com.google.android.material.snackbar.Snackbar.make(
                        binding.root,
                        R.string.habit_save_error,
                        com.google.android.material.snackbar.Snackbar.LENGTH_LONG,
                    )
                    .show()
                model.clearError()
            }
        }
    }

    private fun render() {
        if (!isBindingActive) return
        val j = model.catalog.value.find { it.id == journeyId } ?: return
        val p = model.progress.value.find { it.journeyId == journeyId }
        if (p == null) {
            if (restored) habitBack()
            return
        }
        val current = p.currentDay(time.now().date)
        if (!restored) {
            selectedDay = current
            restored = true
        }
        binding.coverTitle.text = j.title
        Glide.with(this).load(ReferenceAssets.drawable(j.image)).into(binding.cover)
        binding.progress.text =
            getString(
                R.string.ref_day_progress,
                (1..j.days).count { day -> j.tasks.indices.all { p.isDone(day, it) } },
            )
        rows.submitList(
            (1..j.days).map { day ->
                JourneyDayRow(
                    day,
                    day == selectedDay,
                    day <= current,
                    j.tasks,
                    p.completed,
                )
            }
        )
    }

    override fun onDestroyView() {
        binding.tasks.adapter = null
        super.onDestroyView()
    }
}

private data class JourneyDayRow(
    val day: Int,
    val selected: Boolean,
    val available: Boolean,
    val tasks: List<JourneyTask>,
    val completed: Set<String>,
)

private class JourneyDayAdapter(
    private val select: (Int) -> Unit,
    private val toggle: (Int, Int) -> Unit,
) :
    ListAdapter<JourneyDayRow, JourneyDayAdapter.Holder>(
        object : DiffUtil.ItemCallback<JourneyDayRow>() {
            override fun areItemsTheSame(a: JourneyDayRow, b: JourneyDayRow) = a.day == b.day

            override fun areContentsTheSame(a: JourneyDayRow, b: JourneyDayRow) = a == b
        }
    ) {
    class Holder(val b: ItemJourneyDayBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        Holder(ItemJourneyDayBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: Holder, position: Int) {
        val r = getItem(position)
        val c = h.b.root.context
        h.b.day.text = c.getString(R.string.flow_day_tasks, r.day)
        h.b.day.alpha = if (r.available) 1f else .45f
        h.b.day.setOnClickListener { select(r.day) }
        h.b.tasks.isVisible = r.selected
        val adapter =
            (h.b.tasks.adapter as? JourneyTaskAdapter)
                ?: JourneyTaskAdapter { index ->
                    val current = getItem(h.bindingAdapterPosition)
                    if (current.available) toggle(current.day, index)
                }
                    .also { h.b.tasks.adapter = it }
        adapter.submitList(
            r.tasks.mapIndexed { index, t ->
                JourneyTaskRow(
                    index,
                    t,
                    "${r.day}:$index" in r.completed,
                    r.available,
                )
            }
        )
    }
}

private data class JourneyTaskRow(
    val index: Int,
    val task: JourneyTask,
    val done: Boolean,
    val canCheck: Boolean,
)

private class JourneyTaskAdapter(private val click: (Int) -> Unit) :
    ListAdapter<JourneyTaskRow, JourneyTaskAdapter.Holder>(
        object : DiffUtil.ItemCallback<JourneyTaskRow>() {
            override fun areItemsTheSame(a: JourneyTaskRow, b: JourneyTaskRow) = a.index == b.index

            override fun areContentsTheSame(a: JourneyTaskRow, b: JourneyTaskRow) = a == b
        }
    ) {
    class Holder(val b: ItemReferenceTaskBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        Holder(ItemReferenceTaskBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: Holder, p: Int) {
        val r = getItem(p)
        h.b.title.text = r.task.title
        h.b.description.text = r.task.description
        h.b.icon.setImageResource(ReferenceAssets.drawable(r.task.icon))
        h.b.check.isChecked = r.done
        h.b.check.isEnabled = r.canCheck
        h.b.check.contentDescription = r.task.title
        h.b.check.setOnClickListener {
            h.b.check.isChecked = r.done
            if (r.canCheck) click(r.index)
        }
        h.b.root.setOnClickListener { if (r.canCheck) click(r.index) }
    }
}
