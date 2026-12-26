package com.example.base.ui.fragments.habit.shared.list

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.GridLayout
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.base.R
import com.example.base.databinding.ItemReferenceBadgeBinding
import com.example.base.databinding.ItemReferenceCarouselBinding
import com.example.base.databinding.ItemReferenceHeadingBinding
import com.example.base.databinding.ItemReferenceJourneyBinding
import com.example.base.databinding.ItemReferenceMedalBinding
import com.example.base.databinding.ItemReferenceRecommendationBinding
import com.example.base.databinding.ItemReferenceReminderBinding
import com.example.base.databinding.ItemReferenceSettingsBinding
import com.example.base.databinding.ItemReferenceStatBinding
import com.example.base.domain.habit.Journey
import com.example.base.ui.fragments.habit.appearance.ReferenceAssets
import com.example.base.ui.fragments.habit.shared.layout.dp

sealed class ReferenceRow(val key: String) {
    data class Premium(val active: Boolean) : ReferenceRow("premium")

    data class Heading(val text: String, val identity: String = text) :
        ReferenceRow("heading:$identity")

    data class JourneyCard(val journey: Journey) : ReferenceRow("journey:${journey.id}")

    data class Carousel(
        val identity: String,
        val journeys: List<Journey>,
        val progress: Map<Int, String> = emptyMap(),
    ) : ReferenceRow("carousel:$identity")

    data class Setting(
        val identity: String,
        val title: String,
        val subtitle: String = "",
        val icon: Int = 0,
        val group: Int = 0,
        val destructive: Boolean = false,
        val arrow: Boolean = true,
    ) : ReferenceRow("setting:$identity")

    data class Reminder(
        val index: Int,
        val title: String,
        val minute: Int,
        val days: Int,
        val enabled: Boolean,
    ) : ReferenceRow("reminder:$index")

    data class Stats(val items: List<Stat>) : ReferenceRow("stats")

    data class Medals(
        val identity: String,
        val title: String,
        val value: Int,
        val thresholds: List<Int>,
    ) : ReferenceRow("medals:$identity")
}

data class Stat(val title: String, val value: String, val subtitle: String, val background: Int)

internal class ReferenceAdapter(private val action: (String) -> Unit) :
    ListAdapter<ReferenceRow, RecyclerView.ViewHolder>(
        object : DiffUtil.ItemCallback<ReferenceRow>() {
            override fun areItemsTheSame(a: ReferenceRow, b: ReferenceRow) = a.key == b.key

            override fun areContentsTheSame(a: ReferenceRow, b: ReferenceRow) = a == b
        }
    ) {
    class Premium(val b: com.example.base.databinding.ItemReferencePremiumBinding) :
        RecyclerView.ViewHolder(b.root)

    class Heading(val b: ItemReferenceHeadingBinding) : RecyclerView.ViewHolder(b.root)

    class JourneyCard(val b: ItemReferenceJourneyBinding) : RecyclerView.ViewHolder(b.root)

    class Carousel(val b: ItemReferenceCarouselBinding) : RecyclerView.ViewHolder(b.root)

    class Setting(val b: ItemReferenceSettingsBinding) : RecyclerView.ViewHolder(b.root)

    class Reminder(val b: ItemReferenceReminderBinding) : RecyclerView.ViewHolder(b.root)

    class Stats(val b: ItemReferenceCarouselBinding) : RecyclerView.ViewHolder(b.root)

    class Medals(val b: ItemReferenceMedalBinding) : RecyclerView.ViewHolder(b.root)

    override fun getItemViewType(position: Int) =
        when (getItem(position)) {
            is ReferenceRow.Premium -> 7
            is ReferenceRow.Heading -> 0
            is ReferenceRow.JourneyCard -> 1
            is ReferenceRow.Carousel -> 2
            is ReferenceRow.Setting -> 3
            is ReferenceRow.Stats -> 4
            is ReferenceRow.Medals -> 5
            is ReferenceRow.Reminder -> 6
        }

    override fun onCreateViewHolder(parent: ViewGroup, type: Int): RecyclerView.ViewHolder {
        val i = LayoutInflater.from(parent.context)
        return when (type) {
            7 ->
                Premium(
                    com.example.base.databinding.ItemReferencePremiumBinding.inflate(
                        i,
                        parent,
                        false,
                    )
                )
            0 -> Heading(ItemReferenceHeadingBinding.inflate(i, parent, false))
            1 -> JourneyCard(ItemReferenceJourneyBinding.inflate(i, parent, false))
            2 -> Carousel(ItemReferenceCarouselBinding.inflate(i, parent, false))
            3 -> Setting(ItemReferenceSettingsBinding.inflate(i, parent, false))
            4 -> Stats(ItemReferenceCarouselBinding.inflate(i, parent, false))
            6 -> Reminder(ItemReferenceReminderBinding.inflate(i, parent, false))
            else -> Medals(ItemReferenceMedalBinding.inflate(i, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val row = getItem(position)
        val c = holder.itemView.context
        when (holder) {
            is Premium -> {
                row as ReferenceRow.Premium
                holder.b.root.setText(
                    if (row.active) R.string.premium_active else R.string.premium_title
                )
                holder.b.root.setOnClickListener { action("premium") }
            }
            is Heading -> {
                row as ReferenceRow.Heading
                holder.b.root.text = row.text
                holder.b.root.layoutParams =
                    holder.b.root.layoutParams.apply {
                        height =
                            if (row.text.isEmpty()) c.dp(if (row.identity == "top") 5 else 10)
                            else ViewGroup.LayoutParams.WRAP_CONTENT
                    }
                holder.b.root.setAllCaps(row.identity != "version")
                holder.b.root.gravity =
                    if (row.identity == "version") android.view.Gravity.CENTER
                    else android.view.Gravity.START
                holder.b.root.setTextColor(
                    c.getColor(
                        if (row.identity == "version") R.color.ref_muted else R.color.habit_text
                    )
                )
                if (row.text.isEmpty())
                    holder.b.root.setPadding(
                        0,
                        0,
                        0,
                        0,
                    )
                else holder.b.root.setPadding(c.dp(16), c.dp(16), c.dp(16), c.dp(16))
            }

            is JourneyCard -> {
                row as ReferenceRow.JourneyCard
                holder.b.title.text = row.journey.title
                Glide.with(holder.b.cover)
                    .load(ReferenceAssets.drawable(row.journey.image))
                    .into(holder.b.cover)
                holder.b.root.setOnClickListener { action("journey:${row.journey.id}") }
            }

            is Carousel -> {
                row as ReferenceRow.Carousel
                holder.b.root.adapter =
                    RecommendationAdapter(row.journeys, row.progress) { action("journey:$it") }
            }

            is Reminder -> {
                row as ReferenceRow.Reminder
                val b = holder.b
                b.title.text = row.title
                b.enabled.setOnCheckedChangeListener(null)
                b.enabled.isChecked = row.enabled
                b.enabled.contentDescription = row.title
                b.enabled.setOnCheckedChangeListener { _, _ ->
                    action("reminderToggle:${row.index}")
                }
                b.time.text =
                    java.time.LocalTime.of(row.minute / 60, row.minute % 60)
                        .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                b.repeat.text =
                    if (row.days == 127) c.getString(R.string.habit_daily)
                    else
                        c.getString(
                            R.string.ref_week_day,
                            Integer.bitCount(row.days),
                        )
                b.time.setOnClickListener { action("reminderTime:${row.index}") }
                b.repeat.setOnClickListener {
                    action("reminderDays:${row.index}")
                }
            }

            is Stats -> {
                row as ReferenceRow.Stats
                holder.b.root.adapter = StatAdapter(row.items)
            }

            is Setting -> {
                row as ReferenceRow.Setting
                val b = holder.b
                b.divider.isVisible = row.group == 1 || row.group == 2
                b.title.text = row.title
                b.subtitle.text = row.subtitle
                b.subtitle.isVisible = row.subtitle.isNotEmpty()
                b.icon.isVisible = row.icon != 0
                if (row.icon != 0)
                    b.icon.setImageResource(
                        if (row.identity.startsWith("habit:") && row.title.contains("water", true))
                            R.drawable.ref_habit_icon_59
                        else row.icon
                    )
                b.arrow.isVisible =
                    row.arrow &&
                        row.identity !in
                            setOf(
                                "notification",
                                "general",
                                "language",
                                "share",
                                "rate",
                                "feedback",
                            )
                b.arrow.setImageResource(
                    if (row.identity == "backup") R.drawable.ref_icon_login_synchronizing
                    else R.drawable.ref_ic_icon_general_enter
                )
                b.root.minimumHeight =
                    if (row.identity == "backup") c.dp(80)
                    else (60 * c.resources.displayMetrics.density).toInt()
                b.arrow.imageTintList =
                    android.content.res.ColorStateList.valueOf(
                        c.getColor(
                            if (row.identity == "backup") R.color.ref_blue else R.color.ref_muted
                        )
                    )
                b.title.setTextColor(
                    c.getColor(if (row.destructive) R.color.ref_red else R.color.habit_text)
                )
                b.root.setBackgroundResource(
                    when (row.group) {
                        1 -> R.drawable.ref_bg_setting_top
                        2 -> R.drawable.ref_bg_setting_middle
                        3 -> R.drawable.ref_bg_setting_bottom
                        else -> R.drawable.ref_bg_card
                    }
                )
                if (row.identity.startsWith("habit:")) {
                    b.root.setBackgroundResource(R.drawable.ref_bg_blue)
                    b.arrow.isVisible = false
                    b.root.minimumHeight = c.dp(80)
                }
                b.root.isClickable = row.arrow
                b.root.setOnClickListener { action(row.identity) }
            }

            is Medals -> {
                row as ReferenceRow.Medals
                val b = holder.b
                b.title.text = row.title
                b.progress.text =
                    c.getString(
                        R.string.ref_medal_progress,
                        row.thresholds.count { row.value >= it },
                        row.thresholds.size,
                    )
                b.grid.removeAllViews()
                row.thresholds.forEach { threshold ->
                    val cell =
                        ItemReferenceBadgeBinding.inflate(LayoutInflater.from(c), b.grid, false)
                    val label =
                        when (row.identity) {
                            "statistic" ->
                                if (threshold == 1) c.getString(R.string.ref_first_finish)
                                else
                                    c.getString(
                                        R.string.ref_finish_habit,
                                        threshold,
                                    )
                            "perfect" ->
                                c.getString(
                                    R.string.ref_perfect_days_count,
                                    threshold,
                                )
                            else -> c.getString(R.string.ref_streak_days, threshold)
                        }
                    cell.title.text = label
                    cell.icon.setImageResource(
                        ReferenceAssets.drawable("ref_ic_img_badge_d_${row.identity}_$threshold")
                    )
                    cell.icon.alpha = if (row.value >= threshold) 1f else 0.3f
                    cell.root.layoutParams =
                        GridLayout.LayoutParams(
                                GridLayout.spec(GridLayout.UNDEFINED),
                                GridLayout.spec(GridLayout.UNDEFINED, 1f),
                            )
                            .apply { width = 0 }
                    cell.root.contentDescription =
                        label +
                            ". " +
                            c.getString(
                                if (row.value >= threshold) R.string.ref_badge_earned
                                else R.string.ref_badge_locked
                            )
                    cell.root.setOnClickListener {
                        action("badge:${row.identity}:$threshold:${row.value}")
                    }
                    b.grid.addView(cell.root)
                }
            }
        }
    }
}

private class RecommendationAdapter(
    private val items: List<Journey>,
    private val progress: Map<Int, String>,
    private val click: (Int) -> Unit,
) : RecyclerView.Adapter<RecommendationAdapter.Holder>() {
    class Holder(val b: ItemReferenceRecommendationBinding) : RecyclerView.ViewHolder(b.root)

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, type: Int) =
        Holder(
            ItemReferenceRecommendationBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false,
            )
        )

    override fun onBindViewHolder(h: Holder, p: Int) {
        val item = items[p]
        h.b.title.text = item.title
        h.b.progress.text =
            progress[item.id]
                ?: android.text
                    .SpannableString(h.b.root.context.getString(R.string.ref_journey_days))
                    .apply {
                        setSpan(android.text.style.RelativeSizeSpan(0.38f), 3, length, 0)
                        setSpan(
                            android.text.style.ForegroundColorSpan(
                                h.b.root.context.getColor(R.color.ref_muted)
                            ),
                            3,
                            length,
                            0,
                        )
                    }
        Glide.with(h.b.cover).load(ReferenceAssets.drawable(item.image)).into(h.b.cover)
        h.b.root.setOnClickListener { click(item.id) }
    }
}

private class StatAdapter(private val items: List<Stat>) :
    RecyclerView.Adapter<StatAdapter.Holder>() {
    class Holder(val b: ItemReferenceStatBinding) : RecyclerView.ViewHolder(b.root)

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, type: Int) =
        Holder(ItemReferenceStatBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(h: Holder, p: Int) {
        val item = items[p]
        h.b.title.text = item.title
        h.b.value.text = item.value
        h.b.subtitle.text = item.subtitle
        h.b.root.setBackgroundResource(item.background)
    }
}
