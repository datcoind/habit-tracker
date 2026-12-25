package com.example.base.ui.fragments.habit.settings

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.EditText
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import com.example.base.BuildConfig
import com.example.base.R
import com.example.base.databinding.FragmentReferenceListBinding
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.fragments.habit.shared.list.ReferenceRow
import com.example.base.ui.fragments.habit.shared.settings.ReferenceSettingsFragment
import com.google.android.material.snackbar.Snackbar
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class HabitPrivacyFragment:ReferenceSettingsFragment(R.string.ref_privacy){override fun renderRows(){submit(listOf(ReferenceRow.Heading("","top"),ReferenceRow.Setting("privacy",getString(R.string.ref_local_only),arrow=false)))}}
