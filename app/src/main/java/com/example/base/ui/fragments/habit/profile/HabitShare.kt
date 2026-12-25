package com.example.base.ui.fragments.habit.profile

import android.content.Intent
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import com.example.base.R
import com.example.base.ui.base.ui.BaseFragment
import com.google.android.material.bottomnavigation.BottomNavigationView

internal fun BaseFragment<*>.shareHabitApp(){startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,getString(R.string.ref_share_text))},getString(R.string.ref_share)))}
