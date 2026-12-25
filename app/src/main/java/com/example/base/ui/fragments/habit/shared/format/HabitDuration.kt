package com.example.base.ui.fragments.habit.shared.format

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.base.R
import com.example.base.databinding.FragmentHabitHomeBinding
import com.example.base.databinding.ItemHabitBinding
import com.example.base.domain.habit.*
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.koin.androidx.viewmodel.ext.android.activityViewModel

internal fun android.content.Context.habitDuration(minutes:Int):String=when{
    minutes<60->getString(R.string.ch_minutes,minutes)
    minutes%60==0->getString(R.string.catalog_hours,minutes/60)
    else->getString(R.string.catalog_hours_minutes,minutes/60,minutes%60)
}
