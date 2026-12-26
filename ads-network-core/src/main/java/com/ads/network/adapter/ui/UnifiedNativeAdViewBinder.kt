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

/** Views inflated by the app; providers still own native registration and SDK media. */
data class NativeAdViewAssets(
    val root: LinearLayout,
    val headline: TextView,
    val body: TextView,
    val icon: ImageView,
    val iconSlot: FrameLayout,
    val media: FrameLayout,
    val callToAction: Button,
    val adChoices: FrameLayout,
)

/** SDK-specific providers register these assets with their own native root and media views. */
class UnifiedNativeAdViewBinder(context: Context, assets: NativeAdViewAssets? = null) {
    val mainView =
        assets?.root ?: LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                24,
                24,
                24,
                24,
            )
        }
    val headline =
        assets?.headline ?: TextView(context).apply {
            textSize = 18f
            id = View.generateViewId()
        }
    val body = assets?.body ?: TextView(context).apply { id = View.generateViewId() }
    val icon =
        assets?.icon ?: ImageView(context).apply {
            id = View.generateViewId()
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
    val iconSlot = assets?.iconSlot ?: FrameLayout(context).apply { addView(icon, FrameLayout.LayoutParams(96, 96)) }
    val mediaContent =
        assets?.media ?: FrameLayout(context).apply {
            id = View.generateViewId()
            minimumHeight = (context.resources.displayMetrics.density * 140).toInt()
        }
    val callToAction = assets?.callToAction ?: Button(context).apply { id = View.generateViewId() }
    val adChoices = assets?.adChoices ?: FrameLayout(context).apply { id = View.generateViewId() }

    init {
        if (assets == null) {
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
