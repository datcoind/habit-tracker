package com.example.base.ui.fragments.habit.shared.layout

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.base.R
import com.example.base.databinding.*
import com.example.base.domain.habit.Journey

internal fun android.content.Context.dp(value:Int):Int = when(value) {
0->resources.getDimensionPixelSize(R.dimen.ref_dp_0)
1->resources.getDimensionPixelSize(R.dimen.ref_dp_1)
10->resources.getDimensionPixelSize(R.dimen.ref_dp_10)
100->resources.getDimensionPixelSize(R.dimen.ref_dp_100)
104->resources.getDimensionPixelSize(R.dimen.ref_dp_104)
12->resources.getDimensionPixelSize(R.dimen.ref_dp_12)
136->resources.getDimensionPixelSize(R.dimen.ref_dp_136)
14->resources.getDimensionPixelSize(R.dimen.ref_dp_14)
140->resources.getDimensionPixelSize(R.dimen.ref_dp_140)
15->resources.getDimensionPixelSize(R.dimen.ref_dp_15)
16->resources.getDimensionPixelSize(R.dimen.ref_dp_16)
18->resources.getDimensionPixelSize(R.dimen.ref_dp_18)
180->resources.getDimensionPixelSize(R.dimen.ref_dp_180)
20->resources.getDimensionPixelSize(R.dimen.ref_dp_20)
210->resources.getDimensionPixelSize(R.dimen.ref_dp_210)
22->resources.getDimensionPixelSize(R.dimen.ref_dp_22)
24->resources.getDimensionPixelSize(R.dimen.ref_dp_24)
280->resources.getDimensionPixelSize(R.dimen.ref_dp_280)
290->resources.getDimensionPixelSize(R.dimen.ref_dp_290)
32->resources.getDimensionPixelSize(R.dimen.ref_dp_32)
36->resources.getDimensionPixelSize(R.dimen.ref_dp_36)
4->resources.getDimensionPixelSize(R.dimen.ref_dp_4)
48->resources.getDimensionPixelSize(R.dimen.ref_dp_48)
5->resources.getDimensionPixelSize(R.dimen.ref_dp_5)
50->resources.getDimensionPixelSize(R.dimen.ref_dp_50)
56->resources.getDimensionPixelSize(R.dimen.ref_dp_56)
60->resources.getDimensionPixelSize(R.dimen.ref_dp_60)
64->resources.getDimensionPixelSize(R.dimen.ref_dp_64)
76->resources.getDimensionPixelSize(R.dimen.ref_dp_76)
8->resources.getDimensionPixelSize(R.dimen.ref_dp_8)
88->resources.getDimensionPixelSize(R.dimen.ref_dp_88)
else->(value*resources.displayMetrics.density).toInt()
}
