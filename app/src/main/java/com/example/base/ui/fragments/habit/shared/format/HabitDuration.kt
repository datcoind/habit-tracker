package com.example.base.ui.fragments.habit.shared.format

import com.example.base.R

internal fun android.content.Context.habitDuration(minutes: Int): String = when {
    minutes < 60 -> getString(R.string.ch_minutes, minutes)
    minutes % 60 == 0 -> getString(R.string.catalog_hours, minutes / 60)
    else -> getString(R.string.catalog_hours_minutes, minutes / 60, minutes % 60)
}
