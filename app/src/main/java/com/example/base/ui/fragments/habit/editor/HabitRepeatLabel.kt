package com.example.base.ui.fragments.habit.editor

import com.example.base.R
import com.example.base.domain.habit.Habit
import com.example.base.domain.habit.HabitPeriod

internal fun androidx.fragment.app.Fragment.habitRepeatLabel(h: Habit): String =
    if (h.period == HabitPeriod.DAYS) {
        if (h.days == 127) getString(R.string.ch_everyday)
        else
            (1..7)
                .filter { h.days and (1 shl (it - 1)) != 0 }
                .joinToString(", ") {
                    java.time.DayOfWeek.of(it)
                        .getDisplayName(
                            java.time.format.TextStyle.SHORT,
                            java.util.Locale.getDefault(),
                        )
                }
    } else
        getString(
            R.string.ch_frequency,
            h.frequency,
            getString(
                when (h.period) {
                    HabitPeriod.WEEK -> R.string.ch_week_unit
                    HabitPeriod.MONTH -> R.string.ch_month_unit
                    else -> R.string.ch_year_unit
                }
            ),
        )
