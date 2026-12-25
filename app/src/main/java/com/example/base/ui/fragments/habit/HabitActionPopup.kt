package com.example.base.ui.fragments.habit

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.res.ResourcesCompat
import com.example.base.R

internal data class HabitPopupAction(val id:Int,val title:String,val icon:Int=0,val destructive:Boolean=false)

/** Reference menus share an anchor arrow, typography, spacing and destructive-action treatment. */
internal object HabitActionPopup {
 fun show(anchor:View,actions:List<HabitPopupAction>,uppercase:Boolean=false,onSelect:(Int)->Unit){
  val c=anchor.context
  val content=LinearLayout(c).apply{orientation=LinearLayout.VERTICAL}
  val panel=LinearLayout(c).apply{orientation=LinearLayout.VERTICAL;minimumWidth=c.dp(160);setPadding(0,c.dp(10),0,c.dp(10));background=GradientDrawable().apply{setColor(c.getColor(R.color.habit_border));cornerRadius=c.dp(12).toFloat()}}
  val popup=PopupWindow(content,ViewGroup.LayoutParams.WRAP_CONTENT,ViewGroup.LayoutParams.WRAP_CONTENT,true).apply{isOutsideTouchable=true;setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT));elevation=c.dp(8).toFloat()}
  actions.forEachIndexed{index,action->
   if(index>0 && !uppercase)panel.addView(View(c).apply{setBackgroundColor(c.getColor(R.color.habit_muted));alpha=.3f},LinearLayout.LayoutParams(-1,c.dp(1)).apply{marginStart=c.dp(16);marginEnd=c.dp(16)})
   panel.addView(TextView(c).apply{
    text=action.title;isAllCaps=uppercase;textSize=15f;gravity=Gravity.CENTER_VERTICAL;minHeight=c.dp(48);setPaddingRelative(c.dp(if(uppercase)20 else 16),c.dp(10),c.dp(if(uppercase)40 else 16),c.dp(10));setTextColor(c.getColor(if(action.destructive)R.color.ref_red else R.color.habit_text))
    typeface=ResourcesCompat.getFont(c,R.font.ref_montserrat_extra_bold)
    if(action.icon!=0){val drawable=AppCompatResources.getDrawable(c,action.icon)?.mutate();drawable?.setBounds(0,0,c.dp(20),c.dp(20));drawable?.setTint(currentTextColor);setCompoundDrawablesRelative(drawable,null,null,null);compoundDrawablePadding=c.dp(12)}
    val typed=android.util.TypedValue();c.theme.resolveAttribute(android.R.attr.selectableItemBackground,typed,true);setBackgroundResource(typed.resourceId)
    setOnClickListener{popup.dismiss();onSelect(action.id)}
   },LinearLayout.LayoutParams(-1,-2))
  }
  val arrow=ImageView(c).apply{setImageResource(R.drawable.ri_popup_arrow)}
  val arrowParams=LinearLayout.LayoutParams(c.dp(12),c.dp(7)).apply{gravity=Gravity.END;marginEnd=c.dp(12)}
  content.addView(arrow,arrowParams);content.addView(panel)
  content.measure(View.MeasureSpec.makeMeasureSpec(c.resources.displayMetrics.widthPixels-c.dp(32),View.MeasureSpec.AT_MOST),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED))
  popup.width=content.measuredWidth;popup.height=content.measuredHeight
  val frame=android.graphics.Rect();anchor.getWindowVisibleDisplayFrame(frame);val point=IntArray(2);anchor.getLocationOnScreen(point)
  if(frame.bottom-point[1]-anchor.height<content.measuredHeight){content.removeView(arrow);arrow.rotation=180f;content.addView(arrow,arrowParams)}
  popup.showAsDropDown(anchor,0,0,Gravity.END)
  val decor=content.rootView
  (decor.layoutParams as? android.view.WindowManager.LayoutParams)?.let{params->params.flags=params.flags or android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND;params.dimAmount=.6f;(c.getSystemService(android.content.Context.WINDOW_SERVICE) as android.view.WindowManager).updateViewLayout(decor,params)}
 }
}
