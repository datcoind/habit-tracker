package com.example.base.ui.fragments.habit

import android.content.Context
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.example.base.R
import com.google.android.material.button.MaterialButton

/** A real layout overlay: the highlighted control stays visible beneath the dimmed scrim. */
internal class HabitTutorialOverlay(context:Context,anchor:View,title:Int,description:Int,next:()->Unit,skip:()->Unit):FrameLayout(context){
 private val cutout=RectF()
 private val path=Path()
 private val undoStep=title==R.string.flow_tutorial_undo
 init {
  setWillNotDraw(false);setOnClickListener{next()};isClickable=true;isFocusable=true;importantForAccessibility=IMPORTANT_FOR_ACCESSIBILITY_YES
  val bubble=LinearLayout(context).apply{orientation=LinearLayout.VERTICAL;setPadding(context.dp(15),context.dp(15),context.dp(15),context.dp(15));background=android.graphics.drawable.GradientDrawable().apply{setColor(context.getColor(R.color.flow_tutorial_green));cornerRadius=context.dp(12).toFloat()}
   addView(TextView(context).apply{setText(title);textSize=17f;setTextColor(context.getColor(R.color.habit_text));typeface=androidx.core.content.res.ResourcesCompat.getFont(context,R.font.ref_montserrat_extra_bold)})
   addView(TextView(context).apply{setText(description);textSize=12f;setTextColor(context.getColor(R.color.habit_text));setPadding(0,context.dp(10),0,context.dp(12))})
   setOnClickListener{next()}
  }
  addView(bubble,LayoutParams(context.dp(230),-2).apply{leftMargin=context.dp(56);rightMargin=context.dp(16);gravity=Gravity.TOP})
  addView(MaterialButton(context,null,com.google.android.material.R.attr.materialButtonOutlinedStyle).apply{setText(R.string.flow_tutorial_skip);setTextColor(context.getColor(R.color.habit_text));setOnClickListener{skip()}},LayoutParams(-2,context.dp(52),Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply{bottomMargin=context.dp(60)})
  val menu=if(undoStep)LinearLayout(context).apply{
   orientation=LinearLayout.VERTICAL;background=android.graphics.drawable.GradientDrawable().apply{setColor(context.getColor(R.color.habit_surface));cornerRadius=context.dp(12).toFloat()}
   listOf(R.string.ch_undo,R.string.ch_note,R.string.ch_edit).forEachIndexed{index,label->addView(TextView(context).apply{text=context.getString(label).uppercase(java.util.Locale.getDefault());isAllCaps=true;textSize=15f;gravity=Gravity.CENTER_VERTICAL;setPadding(context.dp(16),0,context.dp(16),0);setTextColor(context.getColor(R.color.habit_text));setCompoundDrawablesRelativeWithIntrinsicBounds(listOf(R.drawable.ref_ic_icon_general_reset,R.drawable.ref_ic_icon_general_note,R.drawable.ref_ic_icon_general_edit_lined)[index],0,0,0);compoundDrawablePadding=context.dp(12);layoutParams=LinearLayout.LayoutParams(-1,context.dp(48));if(index==0)setOnClickListener{skip()}})}
   this@HabitTutorialOverlay.addView(this,LayoutParams(context.dp(210),-2))
  }else null
  post{
   val hostLocation=IntArray(2);val anchorLocation=IntArray(2);getLocationOnScreen(hostLocation);anchor.getLocationOnScreen(anchorLocation)
   cutout.set((anchorLocation[0]-hostLocation[0]).toFloat(),(anchorLocation[1]-hostLocation[1]).toFloat(),(anchorLocation[0]-hostLocation[0]+anchor.width).toFloat(),(anchorLocation[1]-hostLocation[1]+anchor.height).toFloat())
   if(menu!=null){val menuParams=menu.layoutParams as LayoutParams;menuParams.leftMargin=(width-context.dp(226)).coerceAtLeast(0);menuParams.topMargin=cutout.bottom.toInt()+context.dp(4);menu.layoutParams=menuParams;cutout.set(menuParams.leftMargin.toFloat(),menuParams.topMargin.toFloat(),(menuParams.leftMargin+context.dp(210)).toFloat(),(menuParams.topMargin+context.dp(48)).toFloat())}
   val lp=bubble.layoutParams as LayoutParams
   lp.leftMargin=(cutout.centerX().toInt()-context.dp(115)).coerceIn(context.dp(3),(width-context.dp(233)).coerceAtLeast(context.dp(3)));lp.topMargin=(if(!undoStep&&cutout.bottom+context.dp(160)<height-context.dp(120))cutout.bottom.toInt()+context.dp(20)else (cutout.top-context.dp(160)).toInt()).coerceAtLeast(context.dp(80));bubble.layoutParams=lp
   bubble.requestFocus();announceForAccessibility(context.getString(title)+". "+context.getString(description));invalidate()
  }
 }
 override fun onDraw(canvas:Canvas){super.onDraw(canvas);path.reset();path.addRoundRect(cutout,context.dp(12).toFloat(),context.dp(12).toFloat(),Path.Direction.CW);canvas.save();if(android.os.Build.VERSION.SDK_INT>=26)canvas.clipOutPath(path)else{ @Suppress("DEPRECATION") canvas.clipPath(path,android.graphics.Region.Op.DIFFERENCE) };canvas.drawColor(0xC0000000.toInt());canvas.restore();canvas.drawRoundRect(cutout,context.dp(12).toFloat(),context.dp(12).toFloat(),android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{color=context.getColor(R.color.habit_accent);style=android.graphics.Paint.Style.STROKE;strokeWidth=context.dp(2).toFloat()})}
}
