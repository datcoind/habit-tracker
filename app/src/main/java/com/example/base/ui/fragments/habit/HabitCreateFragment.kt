package com.example.base.ui.fragments.habit

import android.os.Bundle
import android.content.res.ColorStateList
import com.example.base.ui.base.extension.collect
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.base.R
import com.example.base.databinding.FragmentHabitCreateBinding
import com.example.base.databinding.FragmentHabitPresetsBinding
import com.example.base.databinding.ItemHabitPresetBinding
import com.example.base.domain.habit.HabitType
import com.example.base.domain.habit.existingHabit
import com.example.base.domain.habit.isScheduledOn
import androidx.core.view.isVisible
import java.time.LocalDate
import com.example.base.ui.base.ui.BaseFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class HabitCreateFragment:BaseFragment<FragmentHabitCreateBinding>() {
    private val editor:HabitEditorViewModel by activityViewModel()
    private var type=HabitType.REGULAR
    private val rows=HabitPresetAdapter { id -> findNavController().navigate(R.id.habitPresetsFragment,bundleOf("category" to id,"type" to type.name,"selectedDate" to arguments?.getString("selectedDate"))) }
    override fun getViewBinding()=FragmentHabitCreateBinding.inflate(layoutInflater)
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);type=HabitType.valueOf(savedInstanceState?.getString("type")?:"REGULAR")}
    override fun onSaveInstanceState(outState:Bundle){super.onSaveInstanceState(outState);outState.putString("type",type.name)}
    override fun initView(){binding.presets.adapter=rows;render()}
    override fun addEvent(){binding.back.setOnClickListener{findNavController().popBackStack()};listOf(binding.regular,binding.negative,binding.oneTime).forEachIndexed{i,v->v.setOnClickListener{type=HabitType.entries[i];render()}};binding.createOwn.setOnClickListener{editor.newHabit(type);findNavController().navigate(R.id.habitEditFragment)}}
    private fun render(){val i=type.ordinal;listOf(binding.regular,binding.negative,binding.oneTime).forEachIndexed{index,v->v.setBackgroundResource(if(index==i)R.drawable.ch_blue else R.drawable.ch_card);v.isSelected=index==i};binding.typeTitle.setText(listOf(R.string.ch_regular,R.string.ch_negative,R.string.ch_one_time)[i]);binding.typeDescription.setText(listOf(R.string.ch_regular_desc,R.string.ch_negative_desc,R.string.ch_one_desc)[i]);rows.submitList(HabitPresetCatalog.categories.map{PresetRow(it.id,it.name,it.description,it.icon,it.color)})}
    override fun onDestroyView(){binding.presets.adapter=null;super.onDestroyView()}
}
class HabitPresetsFragment:BaseFragment<FragmentHabitPresetsBinding>() {
    private val editor:HabitEditorViewModel by activityViewModel()
    private val model:HabitViewModel by activityViewModel()
    private val rows=HabitPresetAdapter(::choose)
    override fun getViewBinding()=FragmentHabitPresetsBinding.inflate(layoutInflater)
    override fun initView(){val category=HabitPresetCatalog.categories.first{it.id==requireArguments().getInt("category")};binding.title.setText(category.name);binding.description.setText(category.description);binding.list.adapter=rows;render()}
    override fun addObservers(){collect(model.habits){render()}}
    private fun render(){val category=HabitPresetCatalog.categories.first{it.id==requireArguments().getInt("category")};rows.submitList(category.presets.mapIndexed{index,id->val p=HabitPresetCatalog.byId.getValue(id);PresetRow(p.id,p.name,p.description,p.icon, listOf(0,2,3,4,5,7,6,1)[index%8],model.habits.value.existingHabit(getString(p.name))?.let{if(it.isScheduledOn(selectedDate()))R.string.ch_added_on_day else R.string.ch_added_other_day}?:0)})}
    override fun addEvent(){binding.back.setOnClickListener{findNavController().popBackStack()}}
    private fun selectedDate()=arguments?.getString("selectedDate")?.let(LocalDate::parse)?:model.now().date
    private fun choose(id:Int){val preset=HabitPresetCatalog.byId.getValue(id);val name=getString(preset.name);val existing=model.habits.value.existingHabit(name)
        val create={editor.fromPreset(preset,name,listOf(0,2,3,4,5,7,6,1)[HabitPresetCatalog.categories.first{it.id==requireArguments().getInt("category")}.presets.indexOf(id)%8]);findNavController().navigate(R.id.habitEditFragment)}
        if(existing==null)create() else MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.ch_duplicate_title).setMessage(R.string.ch_duplicate_message).setNegativeButton(R.string.habit_cancel,null).setPositiveButton(R.string.ch_duplicate_edit){_,_->editor.start(existing);findNavController().navigate(R.id.habitEditFragment)}.show()
    }
    override fun onDestroyView(){binding.list.adapter=null;super.onDestroyView()}
}
internal data class PresetRow(val id:Int,val title:Int,val description:Int,val icon:Int,val color:Int,val added:Int=0)
internal class HabitPresetAdapter(private val click:(Int)->Unit):ListAdapter<PresetRow,HabitPresetAdapter.Holder>(object:DiffUtil.ItemCallback<PresetRow>(){override fun areItemsTheSame(a:PresetRow,b:PresetRow)=a.id==b.id;override fun areContentsTheSame(a:PresetRow,b:PresetRow)=a==b}){
    class Holder(val b:ItemHabitPresetBinding):RecyclerView.ViewHolder(b.root)
    override fun onCreateViewHolder(parent:ViewGroup,viewType:Int)=Holder(ItemHabitPresetBinding.inflate(LayoutInflater.from(parent.context),parent,false))
    override fun onBindViewHolder(holder:Holder,position:Int){val row=getItem(position);holder.b.name.setText(row.title);holder.b.description.setText(row.description);holder.b.icon.setImageResource(HabitArtwork.icon(row.icon));holder.b.icon.imageTintList=ColorStateList.valueOf(holder.b.root.context.getColor(HabitArtwork.colors[row.color]));holder.b.arrow.setImageResource(if(row.added!=0)R.drawable.ref_ic_icon_general_check_on_blue else R.drawable.ref_ic_icon_general_enter);holder.b.arrow.imageTintList=if(row.added!=0)null else ColorStateList.valueOf(holder.b.root.context.getColor(R.color.habit_muted));holder.b.added.isVisible=row.added!=0;if(row.added!=0)holder.b.added.setText(row.added);holder.b.root.setOnClickListener{click(row.id)}}
}
