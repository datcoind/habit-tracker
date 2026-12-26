package com.example.base.ui.fragments.habit.today

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.base.R
import com.example.base.ads.AdUnit
import com.example.base.ads.AdsConfigManager
import com.example.base.ads.habit.HabitAdGateway
import com.example.base.databinding.FragmentHabitHomeBinding
import com.example.base.databinding.ItemHabitBinding
import com.example.base.domain.habit.Habit
import com.example.base.domain.habit.HabitGoal
import com.example.base.domain.habit.HabitItemStatus
import com.example.base.domain.habit.HabitPeriod
import com.example.base.domain.habit.HabitType
import com.example.base.domain.habit.TodayHabitAction
import com.example.base.domain.habit.WeekCalendar
import com.example.base.domain.habit.displayDayPart
import com.example.base.domain.habit.forDate
import com.example.base.domain.habit.isRequiredOn
import com.example.base.domain.habit.isScheduledOn
import com.example.base.domain.habit.itemStatus
import com.example.base.domain.habit.matchesDayPart
import com.example.base.domain.habit.periodTotalSettled
import com.example.base.domain.habit.todayActions
import com.example.base.domain.premium.PremiumRepository
import com.example.base.firebase.RemoteConfigCache
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.habit.appearance.HabitArtwork
import com.example.base.ui.fragments.habit.record.HabitNoteDialog
import com.example.base.ui.fragments.habit.record.HabitRecordDialog
import com.example.base.ui.fragments.habit.settings.HabitSettingsViewModel
import com.example.base.ui.fragments.habit.shared.calendar.HabitWeekAdapter
import com.example.base.ui.fragments.habit.shared.dialog.HabitActionPopup
import com.example.base.ui.fragments.habit.shared.dialog.HabitCelebrationDialog
import com.example.base.ui.fragments.habit.shared.dialog.HabitDialogHost
import com.example.base.ui.fragments.habit.shared.dialog.HabitDialogs
import com.example.base.ui.fragments.habit.shared.dialog.HabitPopupAction
import com.example.base.ui.fragments.habit.shared.format.habitDuration
import com.example.base.ui.fragments.habit.shared.layout.dp
import com.example.base.ui.fragments.habit.shared.navigation.bindHabitTabs
import com.example.base.ui.fragments.habit.shared.state.HabitEffect
import com.example.base.ui.fragments.habit.shared.state.HabitViewModel
import com.example.base.ui.fragments.habit.tutorial.HabitTutorialOverlay
import com.example.base.ui.fragments.habit.tutorial.HabitTutorialViewModel
import com.example.base.ui.navigation.habitNavigate
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class HabitHomeFragment : BaseFragment<FragmentHabitHomeBinding>(), HabitDialogHost {
    private val tutorial: HabitTutorialViewModel by activityViewModel()
    private val premium: PremiumRepository by inject()
    private val adGateway: HabitAdGateway by inject()
    private var bannerRequest: AutoCloseable? = null
    private var tutorialOverlay: HabitTutorialOverlay? = null
    private val settings: HabitSettingsViewModel by activityViewModel()
    private val model: HabitViewModel by activityViewModel()
    private var date = LocalDate.now()
    private var followsToday = true
    private var filter = 0
    private var weekAdapter: HabitWeekAdapter? = null
    private var weekCallback: androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback? = null
    private var filterSignature: List<Int> = emptyList()
    private var savedDate: String? = null
    private var browsedWeek: LocalDate? = null
    private val adapter = HabitAdapter(::check, ::details, ::menu, ::addProgress, ::timer)

    override fun getViewBinding() = FragmentHabitHomeBinding.inflate(layoutInflater)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        browsedWeek = savedInstanceState?.getString("browsedWeek")?.let(LocalDate::parse)
        savedDate = savedInstanceState?.getString("day")
        date =
            LocalDate.parse(
                savedDate ?: arguments?.getString("selectedDate") ?: model.now().date.toString()
            )
        followsToday =
            savedInstanceState?.getBoolean("followsToday")
                ?: (arguments?.getString("selectedDate") == null)
        filter = savedInstanceState?.getInt("filter") ?: 0
        adapter.expandedId = savedInstanceState?.getString("expandedHabit")
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(
            "day",
            date.toString(),
        )
        outState.putString("browsedWeek", browsedWeek?.toString())
        outState.putInt(
            "filter",
            filter,
        )
        outState.putBoolean("followsToday", followsToday)
        outState.putString(
            "expandedHabit",
            adapter.expandedId,
        )
    }

    override fun initView() {
        binding.list.adapter = adapter
        binding.list.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            if (tutorialOverlay == null) showTutorial()
        }
        bindHabitTabs(binding.root.findViewById(R.id.bottomNavigation), R.id.habit_tab_today)
        setupBottomBanner(adGateway, premium, bannerRequest) { bannerRequest = it }
        collect(premium.active) { active ->
            if (active) {
                bannerRequest?.close()
                bannerRequest = null
                binding.bannerContainer.removeAllViews()
                binding.bannerContainer.visibility = View.GONE
            } else {
                setupBottomBanner(adGateway, premium, bannerRequest) { bannerRequest = it }
            }
        }
        parentFragmentManager.setFragmentResultListener(
            "habitSelectedDate",
            viewLifecycleOwner,
        ) { _, result ->
            result.getString("date")?.let {
                filter = 0
                selectDate(LocalDate.parse(it))
            }
        }
        renderFilters()
        binding.title.setText(R.string.habit_today)
        val calendar = WeekCalendar(date, settings.settings.value.firstDay)
        weekAdapter = HabitWeekAdapter(calendar, date, ::selectDate)
        binding.week.adapter = weekAdapter
        binding.week.setCurrentItem(calendar.page(browsedWeek ?: date), false)
        weekCallback =
            object : androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    val c = weekAdapter?.calendar ?: return
                    browsedWeek = c.start(position)
                    binding.backToToday.isVisible =
                        date != model.now().date || position != c.page(model.now().date)
                }
            }
                .also { binding.week.registerOnPageChangeCallback(it) }
        render()
    }

    override fun addEvent() {
        binding.add.setOnClickListener { create() }
        binding.emptyAdd.setOnClickListener { create() }
        binding.date.setOnClickListener {
            HabitDialogs.date(this, "todayDate", R.string.habit_today, date)
        }
        binding.backToToday.setOnClickListener { selectDate(model.now().date) }
    }

    override fun addObservers() {
        collect(tutorial.step) { render() }
        collect(model.timeChanges) { refreshDay() }
        collect(model.effects) { effect ->
            when (effect) {
                is HabitEffect.DayCompleted ->
                    HabitCelebrationDialog()
                        .apply {
                            arguments = bundleOf("streak" to effect.streak)
                        }
                        .showOnce(childFragmentManager, "dayCompleted")
            }
        }
        collect(model.habits) { render() }
        collect(settings.settings) {
            if (weekAdapter?.calendar?.firstDay != it.firstDay) week()
            render()
        }
        collect(model.failed) {
            if (it) {
                Snackbar.make(binding.root, R.string.habit_save_error, Snackbar.LENGTH_LONG).show()
                model.clearError()
            }
        }
    }

    private fun renderFilters() {
        val options = buildList {
            add(0 to R.string.habit_all)
            add(1 to R.string.habit_morning)
            add(2 to R.string.habit_afternoon)
            add(3 to R.string.habit_evening)
            if (model.habits.value.any { it.archivedAt == null && it.displayDayPart == 4 })
                add(4 to R.string.ch_long_term)
        }
        val signature = options.map { it.first }
        if (signature == filterSignature) return
        filterSignature = signature
        if (filter !in signature) filter = 0
        binding.filters.removeAllViews()
        options.forEach { (i, s) ->
            binding.filters.addView(
                Chip(requireContext()).apply {
                    id = android.view.View.generateViewId()
                    tag = i
                    setText(s)
                    textSize = 14f
                    minWidth = context.dp(100)
                    if (i == 0)
                        layoutParams =
                            com.google.android.material.chip.ChipGroup.LayoutParams(
                                context.dp(100),
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                            )
                    isCheckedIconVisible = false
                    if (i in 1..3) {
                        setChipIconResource(
                            listOf(
                                R.drawable.ref_ic_icon_timestage_morning,
                                R.drawable.ref_ic_icon_timestage_noon,
                                R.drawable.ref_ic_icon_timestage_evening,
                            )[i - 1]
                        )
                        isChipIconVisible = true
                        chipIconTint =
                            ColorStateList(
                                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                                intArrayOf(
                                    context.getColor(R.color.habit_text),
                                    context.getColor(R.color.ch_icon_muted),
                                ),
                            )
                        chipIconSize = context.dp(20).toFloat()
                    }
                    isAllCaps = true
                    typeface =
                        androidx.core.content.res.ResourcesCompat.getFont(
                            context,
                            R.font.ref_montserrat_extra_bold,
                        )
                    isCheckable = true
                    isChecked = i == filter
                    chipStrokeWidth = 0f
                    chipCornerRadius = context.dp(28).toFloat()
                    chipMinHeight = context.dp(44).toFloat()
                    if (i == 0) {
                        val space =
                            ((context.dp(100) -
                                    kotlin.math.ceil(
                                        paint.measureText(
                                            text.toString().uppercase(Locale.getDefault())
                                        )
                                    )) / 2 - 1)
                                .coerceAtLeast(0f)
                        chipStartPadding = (space - textStartPadding).coerceAtLeast(0f)
                        chipEndPadding = (space - textEndPadding).coerceAtLeast(0f)
                    }
                    chipBackgroundColor =
                        ColorStateList(
                            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                            intArrayOf(
                                context.getColor(R.color.habit_accent),
                                context.getColor(R.color.habit_surface),
                            ),
                        )
                    setTextColor(
                        ColorStateList(
                            arrayOf(
                                intArrayOf(android.R.attr.state_checked),
                                intArrayOf(),
                            ),
                            intArrayOf(
                                context.getColor(R.color.habit_text),
                                context.getColor(R.color.ch_icon_muted),
                            ),
                        )
                    )
                    setOnClickListener {
                        filter = i
                        render()
                    }
                }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        refreshDay()
    }

    private fun refreshDay() {
        if (!isBindingActive) return
        if (followsToday && date != model.now().date) {
            date = model.now().date
            week()
        }
        render()
    }

    private fun selectDate(value: LocalDate) {
        browsedWeek = value
        date = value
        followsToday = value == model.now().date
        week()
        render()
    }

    private fun week() {
        val a = weekAdapter ?: return
        if (
            a.calendar.firstDay != settings.settings.value.firstDay ||
            a.calendar.page(date) in
            listOf(
                0,
                a.calendar.pageCount - 1,
            )
        ) {
            a.calendar = WeekCalendar(date, settings.settings.value.firstDay)
        }
        a.selected = date
        a.notifyDataSetChanged()
        binding.week.setCurrentItem(a.calendar.page(date), false)
    }

    private fun render() {
        if (!isBindingActive) return
        renderFilters()
        for (i in 0 until binding.filters.childCount) (binding.filters.getChildAt(i) as Chip).let {
            it.isChecked = it.tag == filter
        }
        binding.backToToday.isVisible =
            date != model.now().date ||
                    binding.week.currentItem !=
                    (weekAdapter?.calendar?.page(model.now().date) ?: binding.week.currentItem)
        binding.date.text = date.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
        val items =
            model.habits.value
                .map { it.forDate(date) }
                .filter {
                    it.archivedAt == null && it.isScheduledOn(date) && it.matchesDayPart(filter)
                }
                .sortedBy {
                    if (
                        date.toString() in it.completedDates ||
                        date.toString() in it.skippedDates ||
                        !it.isRequiredOn(
                            date,
                            settings.settings.value.firstDay,
                        )
                    )
                        1
                    else 0
                }
                .mapIndexed { index, h ->
                    if (index == 0 && tutorial.step.value in 2..3)
                        h.copy(completedDates = h.completedDates + date.toString())
                    else h
                }
        adapter.submitList(
            if (filter != 0)
                items.map {
                    HabitRow(
                        it,
                        date.toString(),
                        model.now().date.toString(),
                        settings.settings.value.firstDay,
                    )
                }
            else
                buildList {
                    listOf(
                        0 to R.string.ch_anytime,
                        1 to R.string.habit_morning,
                        2 to R.string.habit_afternoon,
                        3 to R.string.habit_evening,
                        4 to R.string.ch_long_term,
                    )
                        .forEach { (part, title) ->
                            val group = items.filter { it.displayDayPart == part }
                            if (group.isNotEmpty()) {
                                add(HabitSection(part, getString(title)))
                                addAll(
                                    group.map {
                                        HabitRow(
                                            it,
                                            date.toString(),
                                            model.now().date.toString(),
                                            settings.settings.value.firstDay,
                                        )
                                    }
                                )
                            }
                        }
                }
        )
        binding.summary.text =
            getString(
                R.string.habit_progress,
                items.count { date.toString() in it.completedDates },
                items.size,
            )
        binding.empty.isVisible = items.isEmpty()
        binding.list.isVisible = items.isNotEmpty()
        binding.list.post { showTutorial() }
    }

    private fun create() =
        habitNavigate(
            R.id.habitCreateFragment,
            androidx.core.os.bundleOf("selectedDate" to date.toString()),
        )

    private fun canRecord(): Boolean {
        if (!date.isAfter(model.now().date)) return true
        Snackbar.make(
            binding.root,
            R.string.ch_future,
            Snackbar.LENGTH_SHORT,
        )
            .show()
        return false
    }

    private fun check(h: Habit) {
        if (!canRecord()) return
        if (date.toString() in h.skippedDates) {
            model.skip(h.id, date.toString())
            return
        }
        if (date.toString() in h.completedDates) {
            model.toggle(h.id, date.toString())
            return
        }
        if (h.goalType == HabitGoal.OFF)
            model.toggle(
                h.id,
                date.toString(),
            )
        else
            HabitRecordDialog()
                .apply {
                    arguments = bundleOf("habitId" to h.id, "date" to date.toString())
                }
                .showOnce(parentFragmentManager, "habitRecord")
    }

    private fun addProgress(h: Habit, amount: Int) {
        if (canRecord())
            model.progress(
                h.id,
                date.toString(),
                ((h.progress[date.toString()] ?: 0) + amount).coerceAtMost(1440),
            )
    }

    private fun timer(h: Habit) {
        if (canRecord())
            HabitRecordDialog()
                .apply {
                    arguments = bundleOf("habitId" to h.id, "date" to date.toString())
                }
                .showOnce(parentFragmentManager, "habitRecord")
    }

    private fun details(h: Habit) {
        habitNavigate(
            if (h.type == HabitType.ONE_TIME) R.id.habitEditFragment else R.id.habitDetailFragment,
            bundleOf("habitId" to h.id, "selectedDate" to date.toString()),
        )
    }

    private fun menu(h: Habit, anchor: android.view.View) {
        if (date.isAfter(model.now().date)) {
            details(h)
            return
        }
        val actions =
            h.todayActions(date, model.now().date).map { action ->
                HabitPopupAction(
                    action.ordinal,
                    getString(
                        when (action) {
                            TodayHabitAction.UNDO -> R.string.ch_undo
                            TodayHabitAction.TAKE_DAY_OFF -> R.string.ch_take_off
                            TodayHabitAction.TAKE_NOTE -> R.string.ch_note
                            TodayHabitAction.EDIT -> R.string.ch_edit
                            TodayHabitAction.CONTINUE -> R.string.flow_continue_tracking
                        }
                    ),
                    when (action) {
                        TodayHabitAction.UNDO -> R.drawable.ref_ic_icon_general_reset
                        TodayHabitAction.TAKE_DAY_OFF -> R.drawable.ref_ic_icon_general_rest
                        TodayHabitAction.TAKE_NOTE -> R.drawable.ref_ic_icon_general_note
                        TodayHabitAction.EDIT -> R.drawable.ref_ic_icon_general_edit_lined
                        TodayHabitAction.CONTINUE -> R.drawable.ref_ic_icon_general_tracking
                    },
                )
            }
        HabitActionPopup.show(anchor, actions, uppercase = true) { id ->
            when (TodayHabitAction.entries[id]) {
                TodayHabitAction.UNDO ->
                    if (date.toString() in h.skippedDates)
                        model.skip(
                            h.id,
                            date.toString(),
                        )
                    else if (h.goalType == HabitGoal.OFF) {
                        if (date.toString() in h.completedDates) model.toggle(h.id, date.toString())
                    } else
                        model.progress(
                            h.id,
                            date.toString(),
                            ((h.progress[date.toString()] ?: 0) -
                                    (h.lastProgress[date.toString()]
                                        ?: h.progress[date.toString()]
                                        ?: 0))
                                .coerceAtLeast(0),
                        )

                TodayHabitAction.TAKE_DAY_OFF ->
                    HabitDialogs.confirm(
                        this,
                        "dayOff",
                        R.string.ch_skip_title,
                        R.string.ch_skip_message,
                        android.R.string.yes,
                        data = bundleOf("habitId" to h.id, "date" to date.toString()),
                    )

                TodayHabitAction.TAKE_NOTE ->
                    HabitNoteDialog()
                        .apply {
                            arguments = bundleOf("habitId" to h.id, "date" to date.toString())
                        }
                        .showOnce(parentFragmentManager, "habitNote")

                TodayHabitAction.EDIT ->
                    habitNavigate(
                        R.id.habitEditFragment,
                        bundleOf("habitId" to h.id),
                    )

                TodayHabitAction.CONTINUE ->
                    HabitRecordDialog()
                        .apply {
                            arguments = bundleOf("habitId" to h.id, "date" to date.toString())
                        }
                        .showOnce(parentFragmentManager, "habitRecord")
            }
        }
    }

    override fun onHabitDialogResult(key: String, result: Bundle) {
        when (key) {
            "todayDate" -> selectDate(LocalDate.parse(result.getString("date")!!))
            "dayOff" ->
                model.skip(
                    result.getString("habitId")!!,
                    result.getString("date")!!,
                )
        }
    }

    private fun showTutorial() {
        if (!isBindingActive) return
        val step = tutorial.step.value
        tutorialOverlay?.let { (it.parent as? android.view.ViewGroup)?.removeView(it) }
        tutorialOverlay = null
        if (step !in 0..3) return
        val holder =
            (0 until adapter.itemCount).firstNotNullOfOrNull { position ->
                binding.list.findViewHolderForAdapterPosition(position)?.takeIf {
                    it.itemView.findViewById<android.view.View>(R.id.card) != null
                }
            } ?: return
        val anchor =
            holder.itemView.findViewById<android.view.View>(
                when (step) {
                    0 -> R.id.card
                    1 -> R.id.check
                    else -> R.id.more
                }
            )
        val title =
            listOf(
                R.string.flow_tutorial_habit,
                R.string.flow_tutorial_check,
                R.string.flow_tutorial_more,
                R.string.flow_tutorial_undo,
            )[step]
        val description =
            listOf(
                R.string.flow_tutorial_habit_desc,
                R.string.flow_tutorial_check_desc,
                R.string.flow_tutorial_more_desc,
                R.string.flow_tutorial_undo_desc,
            )[step]
        val host = requireActivity().findViewById<android.view.ViewGroup>(android.R.id.content)
        tutorialOverlay =
            HabitTutorialOverlay(
                requireContext(),
                anchor,
                title,
                description,
                { tutorial.next() },
                { tutorial.finish() },
            )
                .also {
                    host.addView(
                        it,
                        android.view.ViewGroup.LayoutParams(-1, -1),
                    )
                }
    }

    override fun onDestroyView() {
        tutorialOverlay?.let { (it.parent as? android.view.ViewGroup)?.removeView(it) }
        tutorialOverlay = null
        weekCallback?.let { binding.week.unregisterOnPageChangeCallback(it) }
        weekCallback = null
        binding.week.adapter = null
        weekAdapter = null
        filterSignature = emptyList()
        binding.list.adapter = null
        super.onDestroyView()
    }
}

private sealed interface TodayRow {
    val identity: String
}

private data class HabitSection(val part: Int, val title: String) : TodayRow {
    override val identity = "part:$part"
}

private data class HabitRow(
    val habit: Habit,
    val date: String,
    val today: String,
    val firstDay: Int,
) : TodayRow {
    override val identity = habit.id
}

private class HabitAdapter(
    private val check: (Habit) -> Unit,
    private val details: (Habit) -> Unit,
    private val menu: (Habit, android.view.View) -> Unit,
    private val progress: (Habit, Int) -> Unit,
    private val timer: (Habit) -> Unit,
) :
    ListAdapter<TodayRow, RecyclerView.ViewHolder>(
        object : DiffUtil.ItemCallback<TodayRow>() {
            override fun areItemsTheSame(a: TodayRow, b: TodayRow) = a.identity == b.identity

            override fun areContentsTheSame(a: TodayRow, b: TodayRow) = a == b
        }
    ) {
    var expandedId: String? = null

    class Holder(val binding: ItemHabitBinding) : RecyclerView.ViewHolder(binding.root)

    class Section(val text: TextView) : RecyclerView.ViewHolder(text)

    override fun getItemViewType(position: Int) = if (getItem(position) is HabitSection) 1 else 0

    override fun onCreateViewHolder(parent: ViewGroup, type: Int): RecyclerView.ViewHolder =
        if (type == 0)
            Holder(
                ItemHabitBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false,
                )
                    .also { b ->
                        // CompoundButton positions its drawable at the leading edge; inset it in
                        // the full hit column.
                        b.check.buttonDrawable?.let { circle ->
                            val inset =
                                ((b.check.layoutParams.width - circle.intrinsicWidth) / 2)
                                    .coerceAtLeast(0)
                            b.check.buttonDrawable =
                                android.graphics.drawable.InsetDrawable(circle, inset, 0, inset, 0)
                        }
                    }
            )
        else
            Section(
                TextView(parent.context).apply {
                    layoutParams =
                        RecyclerView.LayoutParams(
                            -1,
                            -2,
                        )
                    setPaddingRelative(
                        resources.getDimensionPixelSize(R.dimen.ref_dp_16),
                        resources.getDimensionPixelSize(R.dimen.ref_dp_8),
                        0,
                        resources.getDimensionPixelSize(R.dimen.ref_dp_16),
                    )
                    setTextColor(context.getColor(R.color.habit_muted))
                    textSize = 14f
                    typeface =
                        androidx.core.content.res.ResourcesCompat.getFont(
                            context,
                            R.font.ref_montserrat_extra_bold,
                        )
                }
            )

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val entry = getItem(position)
        if (holder is Section) {
            holder.text.text = (entry as HabitSection).title.uppercase(Locale.getDefault())
            return
        }
        val h = holder as Holder
        val row = entry as HabitRow
        val item = row.habit
        val b = h.binding
        val c = b.root.context
        val day = LocalDate.parse(row.date)
        val today = LocalDate.parse(row.today)
        val status = item.itemStatus(day, today, row.firstDay)
        val done = status == HabitItemStatus.FINISHED
        val skipped = status == HabitItemStatus.SKIPPED
        val dimmed =
            status in
                    setOf(
                        HabitItemStatus.FINISHED,
                        HabitItemStatus.SKIPPED,
                        HabitItemStatus.QUOTA_MET,
                        HabitItemStatus.PERIOD_REMAINING,
                    )
        val amount = item.progress[row.date] ?: 0
        val progress =
            when (item.goalType) {
                HabitGoal.OFF -> ""
                HabitGoal.REPETITIONS ->
                    c.getString(
                        R.string.ch_progress,
                        amount,
                        item.goal,
                        c.getString(R.string.ch_rep_unit),
                    )

                HabitGoal.DURATION ->
                    c.getString(
                        R.string.ht_duration_progress,
                        c.habitDuration(amount),
                        c.habitDuration(item.goal),
                    )
            }
        b.name.text = item.name
        b.goal.text =
            when (status) {
                HabitItemStatus.FINISHED -> c.getString(R.string.ht_finished)
                HabitItemStatus.SKIPPED -> c.getString(R.string.ht_skipped)
                HabitItemStatus.QUOTA_MET -> c.getString(R.string.ht_extra_optional)
                HabitItemStatus.PERIOD_REMAINING ->
                    c.getString(
                        when (item.period) {
                            HabitPeriod.MONTH -> R.string.ht_month_remaining
                            HabitPeriod.YEAR -> R.string.ht_year_remaining
                            else -> R.string.ht_period_remaining
                        }
                    )

                HabitItemStatus.MISSED ->
                    if (progress.isEmpty()) c.getString(R.string.ht_missed)
                    else
                        c.getString(
                            R.string.ht_status_progress,
                            c.getString(R.string.ht_missed),
                            progress,
                        )

                else ->
                    when {
                        progress.isNotEmpty() -> progress
                        item.type == HabitType.NEGATIVE -> c.getString(R.string.ht_encouragement)
                        item.type == HabitType.ONE_TIME ->
                            if (day == today) c.getString(R.string.ht_today)
                            else
                                day.format(
                                    DateTimeFormatter.ofLocalizedDate(
                                        java.time.format.FormatStyle.MEDIUM
                                    )
                                )

                        else -> ""
                    }
            }
        val statusIcon =
            if (done) R.drawable.ri_color_check
            else if (skipped) R.drawable.ref_ic_icon_general_rest else 0
        val statusDrawable =
            if (statusIcon == 0) null
            else
                androidx.appcompat.content.res.AppCompatResources.getDrawable(
                    c,
                    statusIcon,
                )
                    ?.mutate()
                    ?.apply {
                        setBounds(
                            0,
                            0,
                            c.resources.getDimensionPixelSize(R.dimen.ref_dp_16),
                            c.resources.getDimensionPixelSize(R.dimen.ref_dp_16),
                        )
                        setTint(c.getColor(R.color.habit_text))
                    }
        b.goal.setCompoundDrawablesRelative(
            statusDrawable,
            null,
            null,
            null,
        )
        b.goal.compoundDrawablePadding =
            c.resources.getDimensionPixelSize(R.dimen.ri_today_status_gap)
        b.goal.isVisible = b.goal.text.isNotEmpty()
        b.periodProgress.isVisible = item.period != HabitPeriod.DAYS
        b.periodProgress.text =
            if (item.period == HabitPeriod.DAYS) ""
            else
                c.getString(
                    R.string.catalog_period_progress,
                    item.periodTotalSettled(day, row.firstDay),
                    item.frequency,
                    c.getString(
                        when (item.period) {
                            HabitPeriod.WEEK -> R.string.ch_week_unit
                            HabitPeriod.MONTH -> R.string.ch_month_unit
                            else -> R.string.ch_year_unit
                        }
                    ),
                )
        b.check.isVisible = !day.isAfter(today)
        (b.card.layoutParams as LinearLayout.LayoutParams).let { params ->
            val margin =
                if (day.isAfter(today)) c.resources.getDimensionPixelSize(R.dimen.ref_dp_16) else 0
            if (params.marginStart != margin) {
                params.marginStart = margin
                b.card.layoutParams = params
            }
        }
        b.check.isChecked = done
        b.check.contentDescription =
            if (skipped) c.getString(R.string.ch_undo_skip) + " " + item.name
            else
                c.getString(
                    if (done) R.string.habit_undo_desc else R.string.habit_complete_desc,
                    item.name,
                )
        b.recordPanel.isVisible = expandedId == item.id && !day.isAfter(today)
        b.recordAmount.minValue = 1
        b.recordAmount.maxValue = 1440
        b.recordAmount.wrapSelectorWheel = false
        b.recordTimer.isVisible = item.goalType == HabitGoal.DURATION
        b.recordFinish.setOnClickListener {
            b.recordAmount.clearFocus()
            progress(
                item,
                b.recordAmount.value,
            )
            expandedId = null
            notifyDataSetChanged()
        }
        b.recordFinishAll.setOnClickListener {
            progress(
                item,
                (item.goal - amount).coerceAtLeast(1),
            )
            expandedId = null
            notifyDataSetChanged()
        }
        b.recordTimer.setOnClickListener { timer(item) }
        b.check.setOnClickListener {
            b.check.isChecked = done
            if (done || skipped || item.goalType == HabitGoal.OFF) check(item)
            else if (item.goalType == HabitGoal.REPETITIONS && item.goal - amount <= 1)
                progress(
                    item,
                    1,
                )
            else {
                expandedId = if (expandedId == item.id) null else item.id
                notifyDataSetChanged()
            }
        }
        b.card.backgroundTintList =
            ColorStateList.valueOf(
                c.getColor(if (dimmed) R.color.ch_finished_bg else HabitArtwork.colors[item.color])
            )
        b.card.setOnClickListener { details(item) }
        b.more.setOnClickListener {
            if (expandedId == item.id) {
                expandedId = null
                notifyDataSetChanged()
            } else menu(item, b.more)
        }
        b.more.contentDescription = c.getString(R.string.ch_edit) + " " + item.name
        b.icon.setImageResource(HabitArtwork.icon(item.icon))
        b.name.alpha = if (dimmed) 0.6f else 1f
        b.goal.alpha = if (dimmed) 0.6f else 1f
        b.icon.alpha = if (dimmed) 0.6f else 1f
    }
}

private fun HabitHomeFragment.setupBottomBanner(
    adGateway: HabitAdGateway,
    premium: PremiumRepository,
    currentRequest: AutoCloseable?,
    onRequest: (AutoCloseable) -> Unit,
) {
    val bannerConfig = AdsConfigManager.getBanner(AdUnit.BANNER_HOME)
    val canShow = RemoteConfigCache.enableAds && !premium.active.value && bannerConfig.isShow
    val container = view?.findViewById<android.widget.FrameLayout>(R.id.bannerContainer) ?: return
    if (!canShow) {
        container.visibility = View.GONE
        return
    }
    if (currentRequest != null) return
    onRequest(adGateway.loadHomeBanner(requireActivity(), viewLifecycleOwner, container))
}
