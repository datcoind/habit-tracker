package com.example.base.ui.fragments.habit

import android.os.Bundle
import android.content.res.ColorStateList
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
import com.example.base.domain.habit.*
import com.example.base.ui.base.extension.collect
import com.example.base.ui.base.ui.BaseFragment
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import java.util.UUID

abstract class HabitGuideFragment(private val page:Int):BaseFragment<FragmentHabitGuideBinding>() {
 private val model:HabitViewModel by activityViewModel()
 private val tutorial:HabitTutorialViewModel by activityViewModel()
 private val actual get()=if(page==0)1 else page
 private var target=0
 private var chosen=""
 private var generated=false
 private var updating=false
 private var restoredTarget:Int?=null
 private var restoredChoice:String?=null
 private val targetLabels=listOf(R.string.habit_target_health,R.string.habit_target_pressure,R.string.habit_target_new,R.string.habit_target_focus,R.string.habit_target_relationship,R.string.habit_target_sleep)
 private val firstIds=listOf(10021,10083,10013,10020,10015,10026,10022,10006)
 override fun getViewBinding()=FragmentHabitGuideBinding.inflate(layoutInflater)
 override fun onCreate(state:Bundle?){super.onCreate(state);generated=state?.getBoolean("generated")?:false;restoredTarget=state?.getInt("target");restoredChoice=state?.getString("choice")}
 override fun onSaveInstanceState(state:Bundle){super.onSaveInstanceState(state);state.putBoolean("generated",generated);state.putInt("target",target);state.putString("choice",chosen)}
 override fun initView(){
  val p=model.profile.value;if(page==0&&p.finished){home();return}
  target=restoredTarget?:p.target;chosen=restoredChoice?:p.firstHabit
  binding.header.isVisible=actual!=6;binding.back.isVisible=actual>1
  binding.steps.removeAllViews();repeat(4){i->binding.steps.addView(android.view.View(requireContext()).apply{setBackgroundResource(R.drawable.ch_pill_blue);backgroundTintList=ColorStateList.valueOf(context.getColor(if(i<actual)R.color.habit_accent else R.color.habit_border));layoutParams=LinearLayout.LayoutParams(0,context.dp(5),1f).apply{marginEnd=context.dp(5)}})}
  binding.title.setText(when(actual){1->R.string.habit_wake_title;2->R.string.habit_sleep_title;3->R.string.habit_target_title;4->R.string.habit_habit_title;5->R.string.habit_goal_title;else->R.string.habit_result_title})
  binding.subtitle.setText(when(actual){1->R.string.habit_wake_subtitle;2->R.string.habit_sleep_subtitle;3->R.string.habit_target_subtitle;5->R.string.habit_goal_subtitle;else->R.string.habit_result_subtitle})
  binding.subtitle.isVisible=actual!=4
  binding.time.isVisible=actual in 1..2
  binding.topSpace.isVisible=actual in 3..5;binding.bottomSpace.isVisible=actual in 3..5
  val time=if(actual==2)p.sleep else p.wake
  binding.hour.minValue=0;binding.hour.maxValue=23;binding.hour.value=time/60;binding.hour.setFormatter{String.format(java.util.Locale.getDefault(),"%02d",it)}
  binding.minute.minValue=0;binding.minute.maxValue=59;binding.minute.value=time%60;binding.minute.setFormatter{String.format(java.util.Locale.getDefault(),"%02d",it)}
  listOf(binding.hour,binding.minute).forEach{picker->
   if(android.os.Build.VERSION.SDK_INT>=29){picker.textSize=24*resources.displayMetrics.scaledDensity;picker.setTextColor(requireContext().getColor(R.color.habit_text));picker.selectionDividerHeight=1}
  }
  binding.next.typeface=androidx.core.content.res.ResourcesCompat.getFont(requireContext(),R.font.ref_montserrat_extra_bold)
  binding.skip.typeface=binding.next.typeface
  binding.targets.isVisible=actual==3
  if(actual==3)renderTargets()
  binding.custom.isVisible=actual==4;binding.customLabel.isVisible=actual==4;binding.custom.setText(chosen)
  binding.goal.isVisible=actual==5;binding.goal.minValue=0;binding.goal.maxValue=24;binding.goal.displayedValues=Array(25){if(it==0)getString(R.string.habit_no_goal)else getString(R.string.habit_minutes,it*5)};binding.goal.value=(p.goal/5).coerceIn(0,24)
  if(actual==4)renderHabits()
  binding.skip.isVisible=actual==4;binding.restore.isVisible=actual==1
  binding.restore.text=getString(R.string.flow_already_user)+"\n"+getString(R.string.flow_restore)
  if(actual==6){if(generated)result()else generate()}
 }
 private fun renderTargets(){binding.targets.removeAllViews();val icons=listOf(58,16,79,32,93,46)
  targetLabels.forEachIndexed{i,label->binding.targets.addView(MaterialButton(requireContext()).apply{
   text=getString(label);isAllCaps=false;isCheckable=true;isChecked=i==target;cornerRadius=context.dp(12);setTextColor(context.getColor(R.color.habit_text));textSize=15f
   icon=androidx.appcompat.content.res.AppCompatResources.getDrawable(context,HabitArtwork.icon(icons[i]));iconSize=context.dp(32);iconGravity=MaterialButton.ICON_GRAVITY_TEXT_TOP
   iconTint=ColorStateList.valueOf(context.getColor(if(i==target)R.color.habit_text else HabitArtwork.colors[listOf(0,2,4,3,5,6)[i]]))
   backgroundTintList=ColorStateList.valueOf(context.getColor(if(i==target)R.color.habit_accent else R.color.habit_surface))
   layoutParams=GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED),GridLayout.spec(GridLayout.UNDEFINED,1f)).apply{width=0;height=context.dp(120);setMargins(context.dp(4),context.dp(4),context.dp(4),context.dp(4))}
   setOnClickListener{target=i;renderTargets()}
  })}
 }
 private fun renderHabits(){binding.options.removeAllViews();firstIds.mapNotNull{HabitPresetCatalog.byId[it]}.forEach{preset->
  binding.options.addView(MaterialButton(requireContext()).apply{
   text=getString(preset.name);isAllCaps=false;gravity=Gravity.START or Gravity.CENTER_VERTICAL;cornerRadius=context.dp(12);setTextColor(context.getColor(R.color.habit_text));icon=androidx.appcompat.content.res.AppCompatResources.getDrawable(context,HabitArtwork.icon(preset.icon));iconSize=context.dp(28);iconPadding=context.dp(20)
   backgroundTintList=ColorStateList.valueOf(context.getColor(if(chosen==text.toString())R.color.habit_accent else R.color.habit_surface))
   layoutParams=LinearLayout.LayoutParams(-1,context.dp(64)).apply{bottomMargin=context.dp(4)}
   setOnClickListener{chosen=getString(preset.name);updating=true;binding.custom.setText(chosen);updating=false;renderHabits()}
  })
 }}
 override fun addEvent(){binding.back.setOnClickListener{findNavController().popBackStack()};binding.next.setOnClickListener{next(false)};binding.skip.setOnClickListener{next(true)}
  binding.restore.setOnClickListener{findNavController().navigate(R.id.habitBackupFragment)}
  binding.custom.doAfterTextChanged{if(!updating){chosen=it.toString();binding.next.isEnabled=chosen.isNotBlank()}}
 }
 override fun addObservers(){collect(model.busy){binding.next.isEnabled=!it&&(actual!=4||chosen.isNotBlank());binding.skip.isEnabled=!it};collect(model.failed){if(it){com.google.android.material.snackbar.Snackbar.make(binding.root,R.string.habit_save_error,com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show();model.clearError()}}}
 private fun next(skip:Boolean){val p=model.profile.value
  when(actual){
   1->model.saveProfile(p.copy(wake=binding.hour.value*60+binding.minute.value)){go(R.id.sleepFragment)}
   2->model.saveProfile(p.copy(sleep=binding.hour.value*60+binding.minute.value)){go(R.id.targetFragment)}
   3->model.saveProfile(p.copy(target=target)){go(R.id.firstHabitFragment)}
   4->{val name=if(skip)"" else chosen.trim();val preset=firstIds.mapNotNull{HabitPresetCatalog.byId[it]}.find{getString(it.name)==name};model.saveProfile(p.copy(firstHabit=name,goal=0)){go(if(name.isNotEmpty()&&preset==null)R.id.goalFragment else R.id.planReadyFragment)}}
   5->model.saveProfile(p.copy(goal=binding.goal.value*5)){go(R.id.planReadyFragment)}
   6->{val preset=firstIds.mapNotNull{HabitPresetCatalog.byId[it]}.find{getString(it.name)==p.firstHabit};val h=if(p.firstHabit.isBlank())null else Habit(UUID.randomUUID().toString(),p.firstHabit,created=model.now().date.toString(),icon=preset?.icon?:73,goalType=if(p.goal>0)HabitGoal.DURATION else HabitGoal.OFF,goal=p.goal.coerceAtLeast(1),minutes=p.goal.coerceAtMost(240))
    model.completeGuide(h){tutorial.begin{home()}}
   }
  }
 }
 private fun generate(){binding.title.setText(R.string.flow_generating);binding.subtitle.isVisible=false;binding.footer.isVisible=false;binding.generation.isVisible=true
  viewLifecycleOwner.lifecycleScope.launch{for(value in 0..100 step 5){binding.generationProgress.progress=value;binding.percentage.text="$value%";delay(40)};generated=true;result()}
 }
 private fun result(){
  (binding.art.parent as android.widget.LinearLayout).setPadding(0,0,0,0)
  binding.art.layoutParams=binding.art.layoutParams.apply{height=requireContext().dp(360)}
  binding.title.textSize=35f;binding.title.layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=-requireContext().dp(20)};binding.title.setPadding(requireContext().dp(30),0,requireContext().dp(30),0)
  binding.subtitle.textSize=13f;binding.subtitle.layoutParams=LinearLayout.LayoutParams(-1,-2);binding.subtitle.setPadding(requireContext().dp(30),requireContext().dp(10),requireContext().dp(30),0)
  binding.options.setPadding(requireContext().dp(30),0,requireContext().dp(30),0)
  binding.footer.setPadding(0,0,0,requireContext().dp(60));binding.next.layoutParams=LinearLayout.LayoutParams(requireContext().dp(240),requireContext().dp(56))
  binding.generation.isVisible=false;binding.footer.isVisible=true;binding.art.isVisible=true;binding.title.setText(R.string.habit_result_title);binding.title.gravity=Gravity.START;binding.subtitle.isVisible=true;binding.subtitle.setText(R.string.habit_result_subtitle);binding.subtitle.gravity=Gravity.START
  binding.options.removeAllViews();listOf(R.string.habit_result_1,R.string.flow_result2,R.string.flow_result3,R.string.habit_result_3).forEach{label->binding.options.addView(TextView(requireContext()).apply{setText(label);textSize=15f;typeface=androidx.core.content.res.ResourcesCompat.getFont(context,R.font.ref_lato_black);setTextColor(context.getColor(R.color.habit_text));setPadding(0,context.dp(10),0,context.dp(10))})};binding.next.setText(R.string.habit_start)
 }
 private fun go(id:Int){if(isAdded)findNavController().navigate(id)}
 private fun home(){if(isAdded)findNavController().navigate(R.id.habitHomeFragment,null,navOptions{popUpTo(R.id.habit_graph){inclusive=true}})}
}
class IntroFragment:HabitGuideFragment(0)
class WakeTimeFragment:HabitGuideFragment(1)
class SleepTimeFragment:HabitGuideFragment(2)
class PersonalTargetFragment:HabitGuideFragment(3)
class FirstHabitFragment:HabitGuideFragment(4)
class HabitGoalFragment:HabitGuideFragment(5)
class PlanReadyFragment:HabitGuideFragment(6)
