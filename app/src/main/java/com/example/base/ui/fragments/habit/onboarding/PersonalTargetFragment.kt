package com.example.base.ui.fragments.habit.onboarding

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Gravity
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import com.example.base.R
import com.example.base.databinding.FragmentHabitGuideBinding
import com.example.base.databinding.ItemGuideTargetBinding
import com.example.base.domain.habit.*
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class PersonalTargetFragment:HabitGuideFragment(3)
