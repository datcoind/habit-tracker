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
import com.example.base.ui.fragments.habit.shared.dialog.HabitDialogs
import com.example.base.ui.fragments.habit.shared.list.ReferenceRow
import com.example.base.ui.fragments.habit.shared.settings.ReferenceSettingsFragment
import com.google.android.material.snackbar.Snackbar
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class HabitFeedbackFragment:ReferenceSettingsFragment(R.string.ref_feedback){
    override fun renderRows(){submit(listOf(ReferenceRow.Heading("","top"),ReferenceRow.Setting("note",getString(R.string.ref_feedback_note),arrow=false),ReferenceRow.Setting("edit",getString(R.string.ref_feedback_hint),icon=R.drawable.ref_ic_icon_me_feedback)))}
    override fun onRow(key:String){if(key=="edit")HabitDialogs.input(this,"feedback",R.string.ref_feedback,R.string.ref_feedback_hint)}
    override fun onHabitDialogResult(key:String,result:Bundle){if(key=="feedback")settings.feedback(result.getString("text").orEmpty()){message(R.string.ref_feedback_saved)}}
}
