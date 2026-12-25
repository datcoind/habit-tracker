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

class HabitLanguageFragment:ReferenceSettingsFragment(R.string.ref_languages){
    private val languages=listOf("en" to "English","de" to "Deutsch","es" to "Español","fr" to "Français","pt" to "Português","ru" to "Русский","zh-CN" to "简体中文","ar" to "العربية","tr" to "Türkçe","ja" to "日本語","ko" to "한국어")
    override fun renderRows(){submit(buildList{add(ReferenceRow.Heading("","top"));languages.forEach{(code,name)->add(ReferenceRow.Setting("lang:$code",name,if(settings.settings.value.language==code)getString(R.string.habit_selected)else ""))};add(ReferenceRow.Heading("","note"));add(ReferenceRow.Setting("note",getString(R.string.ref_language_note),arrow=false))})}
    override fun onRow(key:String){if(key.startsWith("lang:"))settings.save(settings.settings.value.copy(language=key.substringAfter(':'))){if(isAdded)requireActivity().recreate()}}
}
