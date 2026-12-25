package com.example.base.ui.fragments.habit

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
import com.example.base.ui.base.ui.BaseFragment
import com.example.base.ui.base.extension.collect
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

abstract class ReferenceSettingsFragment(private val heading:Int,private val showBottom:Boolean=false):BaseFragment<FragmentReferenceListBinding>() {
    protected val model:HabitViewModel by activityViewModel()
    protected val settings:HabitSettingsViewModel by activityViewModel()
    private val rows=ReferenceAdapter{onRow(it)}
    override fun getViewBinding()=FragmentReferenceListBinding.inflate(layoutInflater)
    override fun initView(){binding.title.setText(heading);binding.list.adapter=rows;binding.back.isVisible=!showBottom;binding.back.setOnClickListener{findNavController().popBackStack()};binding.root.findViewById<android.view.View>(R.id.bottomNavigation).isVisible=showBottom;if(showBottom)bindHabitTabs(binding.root.findViewById(R.id.bottomNavigation),R.id.habit_tab_me)}
    override fun addObservers(){collect(model.profile){renderRows()};collect(model.habits){renderRows()};collect(settings.settings){renderRows()};collect(settings.busy){binding.loading.isVisible=it};collect(settings.error){if(it){message(R.string.ref_export_failed);settings.clearError()}};collect(model.failed){if(it){message(R.string.habit_save_error);model.clearError()}}}
    protected abstract fun renderRows()
    protected open fun onRow(key:String){}
    protected fun submit(rows:List<ReferenceRow>){this.rows.submitList(rows)}
    protected fun go(id:Int)=findNavController().navigate(id)
    protected fun message(text:Int){if(isBindingActive)Snackbar.make(binding.root,text,Snackbar.LENGTH_LONG).show()}
    protected fun confirm(title:Int,message:Int,action:()->Unit){MaterialAlertDialogBuilder(requireContext()).setTitle(title).setMessage(message).setNegativeButton(R.string.habit_cancel,null).setPositiveButton(title){_,_->action()}.show()}
    protected fun time(value:Int)=LocalTime.of(value/60,value%60).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
    protected fun chooseTime(title:Int,value:Int,save:(Int)->Unit){android.app.TimePickerDialog(requireContext(),{_,h,m->save(h*60+m)},value/60,value%60,android.text.format.DateFormat.is24HourFormat(requireContext())).apply{setTitle(title)}.show()}
    override fun onDestroyView(){binding.list.adapter=null;super.onDestroyView()}
}
class HabitProfileFragment:ReferenceSettingsFragment(R.string.ref_profile_title,true){
    override fun renderRows(){submit(listOf(
        ReferenceRow.Heading("","top"),ReferenceRow.Setting("backup",getString(R.string.ref_backup),getString(R.string.ref_backup_sub)),ReferenceRow.Heading("","group1"),
        ReferenceRow.Setting("notification",getString(R.string.ref_notification),icon=R.drawable.ref_ic_icon_me_notification,group=1),
        ReferenceRow.Setting("general",getString(R.string.ref_general),icon=R.drawable.ref_ic_icon_me_general,group=2),
        ReferenceRow.Setting("language",getString(R.string.ref_languages),icon=R.drawable.ref_ic_icon_me_language,group=3),ReferenceRow.Heading("","group2"),
        ReferenceRow.Setting("share",getString(R.string.ref_share),icon=R.drawable.ref_ic_icon_me_share,group=1),
        ReferenceRow.Setting("rate",getString(R.string.ref_rate),icon=R.drawable.ref_ic_icon_me_rate,group=2),
        ReferenceRow.Setting("feedback",getString(R.string.ref_feedback),icon=R.drawable.ref_ic_icon_me_feedback,group=3),
        ReferenceRow.Heading(getString(R.string.ref_version,BuildConfig.VERSION_NAME),"version")
    ))}
    override fun onRow(key:String){when(key){"backup"->go(R.id.habitBackupFragment);"notification"->go(R.id.habitNotificationFragment);"general"->go(R.id.habitGeneralFragment);"language"->go(R.id.habitLanguageFragment);"share"->shareHabitApp();"rate"->MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.ref_rate).setMessage(R.string.ref_rating_note).setPositiveButton(android.R.string.ok,null).show();"feedback"->go(R.id.habitFeedbackFragment)}}
}
class HabitGeneralFragment:ReferenceSettingsFragment(R.string.ref_general){
    override fun renderRows(){val day=if(settings.settings.value.firstDay==7)R.string.ref_sunday else R.string.ref_monday
        submit(listOf(ReferenceRow.Heading("","top"),ReferenceRow.Setting("periods",getString(R.string.ref_periods),group=1),ReferenceRow.Setting("week",getString(R.string.ref_first_day),getString(day),group=3),ReferenceRow.Heading("","group"),ReferenceRow.Setting("privacy",getString(R.string.ref_privacy),group=1),ReferenceRow.Setting("delete",getString(R.string.ref_delete_data),group=3,destructive=true)))
    }
    override fun onRow(key:String){when(key){"periods"->go(R.id.habitTimePeriodsFragment);"week"->MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.ref_first_day).setSingleChoiceItems(arrayOf(getString(R.string.ref_sunday),getString(R.string.ref_monday)),if(settings.settings.value.firstDay==7)0 else 1){dialog,index->settings.save(settings.settings.value.copy(firstDay=if(index==0)7 else 1));dialog.dismiss()}.show();"privacy"->go(R.id.habitPrivacyFragment);"delete"->confirm(R.string.ref_delete,R.string.ref_delete_confirm){settings.clearAll{if(isBindingActive)findNavController().navigate(R.id.introFragment,null,navOptions{popUpTo(R.id.habit_graph){inclusive=true}})}}}}
}
class HabitTimePeriodsFragment:ReferenceSettingsFragment(R.string.ref_periods){
    override fun renderRows(){val p=model.profile.value;val s=settings.settings.value;submit(listOf(ReferenceRow.Heading("","top"),ReferenceRow.Setting("wake",getString(R.string.habit_morning),time(p.wake),group=1),ReferenceRow.Setting("afternoon",getString(R.string.habit_afternoon),time(s.afternoon),group=2),ReferenceRow.Setting("evening",getString(R.string.habit_evening),time(s.evening),group=2),ReferenceRow.Setting("sleep",getString(R.string.ref_end_day),time(p.sleep),group=3)))}
    override fun onRow(key:String){val p=model.profile.value;val s=settings.settings.value;when(key){"wake"->chooseTime(R.string.habit_morning,p.wake){model.saveProfile(p.copy(wake=it)) {}};"sleep"->chooseTime(R.string.ref_end_day,p.sleep){model.saveProfile(p.copy(sleep=it)) {}};"afternoon"->chooseTime(R.string.habit_afternoon,s.afternoon){settings.save(s.copy(afternoon=it))};"evening"->chooseTime(R.string.habit_evening,s.evening){settings.save(s.copy(evening=it))}}}
}
class HabitNotificationFragment:ReferenceSettingsFragment(R.string.ref_notification){
    private var pendingIndex=0
    private val permission=registerForActivityResult(ActivityResultContracts.RequestPermission()){granted->if(granted)setEnabled(pendingIndex,true)else renderRows()}
    override fun renderRows(){val titles=listOf(R.string.ref_global_reminders,R.string.ref_morning_habits,R.string.ref_afternoon_habits,R.string.ref_evening_habits)
        submit(buildList{add(ReferenceRow.Heading(getString(R.string.ref_global_reminders)));settings.settings.value.reminders.forEachIndexed{i,p->add(ReferenceRow.Reminder(i,getString(titles[i]),p.minute,p.days,p.enabled))};add(ReferenceRow.Setting("system",getString(R.string.ref_system_settings)));add(ReferenceRow.Setting("note",getString(R.string.ref_reminder_note),arrow=false))})
    }
    private fun setEnabled(index:Int,enabled:Boolean){val s=settings.settings.value;settings.save(s.copy(reminders=s.reminders.mapIndexed{i,p->if(i==index)p.copy(enabled=enabled)else p}))}
    override fun onRow(key:String){if(key=="system"){startActivity(if(android.os.Build.VERSION.SDK_INT>=26)Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,requireContext().packageName) else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+requireContext().packageName)));return}
        val index=key.substringAfter(':',"-1").toIntOrNull()?:return;val s=settings.settings.value;val reminder=s.reminders.getOrNull(index)?:return
        when(key.substringBefore(':')){
            "reminderToggle"->{if(!reminder.enabled && android.os.Build.VERSION.SDK_INT>=33 && androidx.core.content.ContextCompat.checkSelfPermission(requireContext(),android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){pendingIndex=index;permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)}else setEnabled(index,!reminder.enabled)}
            "reminderTime"->chooseTime(R.string.ref_notification,reminder.minute){value->settings.save(s.copy(reminders=s.reminders.mapIndexed{i,p->if(i==index)p.copy(minute=value)else p}))}
            "reminderDays"->{val names=(1..7).map{java.time.DayOfWeek.of(it).getDisplayName(java.time.format.TextStyle.FULL,java.util.Locale.getDefault())}.toTypedArray();var mask=reminder.days
                MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.ref_first_day).setMultiChoiceItems(names,BooleanArray(7){mask and (1 shl it)!=0}){_,which,checked->mask=if(checked)mask or(1 shl which)else mask and(1 shl which).inv()}.setNegativeButton(R.string.habit_cancel,null).setPositiveButton(R.string.habit_save){_,_->if(mask!=0)settings.save(s.copy(reminders=s.reminders.mapIndexed{i,p->if(i==index)p.copy(days=mask)else p}))}.show()
            }
        }
    }
}
class HabitPrivacyFragment:ReferenceSettingsFragment(R.string.ref_privacy){override fun renderRows(){submit(listOf(ReferenceRow.Heading("","top"),ReferenceRow.Setting("privacy",getString(R.string.ref_local_only),arrow=false)))}}
class HabitLanguageFragment:ReferenceSettingsFragment(R.string.ref_languages){
    private val languages=listOf("en" to "English","de" to "Deutsch","es" to "Español","fr" to "Français","pt" to "Português","ru" to "Русский","zh-CN" to "简体中文","ar" to "العربية","tr" to "Türkçe","ja" to "日本語","ko" to "한국어")
    override fun renderRows(){submit(buildList{add(ReferenceRow.Heading("","top"));languages.forEach{(code,name)->add(ReferenceRow.Setting("lang:$code",name,if(settings.settings.value.language==code)getString(R.string.habit_selected)else ""))};add(ReferenceRow.Heading("","note"));add(ReferenceRow.Setting("note",getString(R.string.ref_language_note),arrow=false))})}
    override fun onRow(key:String){if(key.startsWith("lang:"))settings.save(settings.settings.value.copy(language=key.substringAfter(':'))){if(isAdded)requireActivity().recreate()}}
}
class HabitBackupFragment:ReferenceSettingsFragment(R.string.ref_backup){
    private val saveDocument=registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->if(uri!=null)settings.saveBackup(uri.toString()){message(R.string.ref_saved)}}
    private val openDocument=registerForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)settings.readBackup(uri.toString()){json->if(isBindingActive)confirm(R.string.ref_backup_import,R.string.ref_restore_confirm){settings.restoreBackup(json){message(R.string.ref_restored)}}}}
    override fun renderRows(){submit(listOf(ReferenceRow.Heading("","top"),ReferenceRow.Setting("note",getString(R.string.ref_backup_note),arrow=false),ReferenceRow.Heading("","actions"),ReferenceRow.Setting("export",getString(R.string.ref_backup_export),group=1),ReferenceRow.Setting("import",getString(R.string.ref_backup_import),group=3)))}
    override fun onRow(key:String){when(key){"export"->saveDocument.launch("habit-tracker-backup.json");"import"->openDocument.launch(arrayOf("application/json","text/plain"))}}
}
class HabitFeedbackFragment:ReferenceSettingsFragment(R.string.ref_feedback){
    override fun renderRows(){submit(listOf(ReferenceRow.Heading("","top"),ReferenceRow.Setting("note",getString(R.string.ref_feedback_note),arrow=false),ReferenceRow.Setting("edit",getString(R.string.ref_feedback_hint),icon=R.drawable.ref_ic_icon_me_feedback)))}
    override fun onRow(key:String){if(key!="edit")return;val input=EditText(requireContext()).apply{setHint(R.string.ref_feedback_hint);minLines=4;maxLines=8;inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE;filters=arrayOf(android.text.InputFilter.LengthFilter(4000))}
        val dialog=MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.ref_feedback).setView(input).setNegativeButton(R.string.habit_cancel,null).setPositiveButton(R.string.habit_save,null).create()
        dialog.setOnShowListener{dialog.getButton(-1).setOnClickListener{if(input.text.isNullOrBlank())input.error=getString(R.string.habit_required) else settings.feedback(input.text.toString()){dialog.dismiss();message(R.string.ref_feedback_saved)}}};dialog.show()
    }
}
