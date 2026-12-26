package com.ads.network.adapter.ui

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.ads.network.adapter.R

/** SDK-specific providers register these assets with their own native root and media views. */
class UnifiedNativeAdViewBinder(context: Context) {
    val mainView =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                24,
                24,
                24,
                24,
            )
        }
    val headline =
        TextView(context).apply {
            textSize = 18f
            id = View.generateViewId()
        }
    val body = TextView(context).apply { id = View.generateViewId() }
    val icon =
        ImageView(context).apply {
            id = View.generateViewId()
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
    val iconSlot = FrameLayout(context).apply { addView(icon, FrameLayout.LayoutParams(96, 96)) }
    val mediaContent =
        FrameLayout(context).apply {
            id = View.generateViewId()
            minimumHeight = (context.resources.displayMetrics.density * 140).toInt()
        }
    val callToAction = Button(context).apply { id = View.generateViewId() }
    val adChoices = FrameLayout(context).apply { id = View.generateViewId() }

    init {
        mainView.addView(TextView(context).apply { setText(R.string.ads_attribution) })
        listOf(
                headline,
                body,
                iconSlot,
                mediaContent,
                callToAction,
                adChoices,
            )
            .forEach { mainView.addView(it) }
    }

    fun media(view: View) {
        (view.parent as? ViewGroup)?.removeView(view)
        mediaContent.removeAllViews()
        mediaContent.addView(view)
    }

    fun detach() {
        (mainView.parent as? ViewGroup)?.removeView(mainView)
    }
}
