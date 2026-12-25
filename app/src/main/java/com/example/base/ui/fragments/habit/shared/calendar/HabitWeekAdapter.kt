package com.example.base.ui.fragments.habit.shared.calendar

import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.base.R
import com.example.base.domain.habit.WeekCalendar
import com.example.base.ui.fragments.habit.shared.layout.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** A recycled page contains exactly one week; the calendar never inflates its whole date range. */
internal class HabitWeekAdapter(
    var calendar: WeekCalendar,
    var selected: LocalDate,
    private val choose: (LocalDate) -> Unit
) : RecyclerView.Adapter<HabitWeekAdapter.Holder>() {
    class Holder(val row: LinearLayout) : RecyclerView.ViewHolder(row)

    override fun getItemCount() = calendar.pageCount

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(LinearLayout(parent.context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        })

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val row = holder.row
        val context = row.context
        row.removeAllViews()
        repeat(7) { offset ->
            val day = calendar.start(position).plusDays(offset.toLong())
            val active = day == selected
            row.addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                contentDescription = day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL))
                isSelected = active
                isFocusable = true
                setOnClickListener { choose(day) }
                addView(TextView(context).apply {
                    text = day.format(DateTimeFormatter.ofPattern("EEE", Locale.getDefault()))
                        .uppercase(Locale.getDefault())
                    gravity = Gravity.CENTER
                    textSize = 12f
                    setTextColor(context.getColor(if (active) R.color.habit_text else R.color.ch_icon_muted))
                    layoutParams = LinearLayout.LayoutParams(-1, context.dp(28))
                })
                addView(TextView(context).apply {
                    text = day.dayOfMonth.toString()
                    gravity = Gravity.CENTER
                    textSize = 20f
                    typeface = ResourcesCompat.getFont(context, R.font.ref_montserrat_extra_bold)
                    setTextColor(context.getColor(if (active) R.color.habit_text else R.color.ch_icon_muted))
                    layoutParams = LinearLayout.LayoutParams(context.dp(42), context.dp(42))
                        .apply { topMargin = context.dp(8) }
                    if (active) background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(context.getColor(R.color.habit_border))
                    }
                })
                addView(android.view.View(context).apply {
                    layoutParams = LinearLayout.LayoutParams(context.dp(24), context.dp(4))
                        .apply { topMargin = context.dp(6) }
                    if (active) setBackgroundResource(R.drawable.ch_pill_blue)
                })
            })
        }
    }
}
