package com.example.base.ads.habit

import android.content.Context
import android.content.res.ColorStateList
import android.text.TextUtils
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.ads.network.adapter.ui.UnifiedNativeAdViewBinder
import com.example.base.R
import kotlin.math.roundToInt

/** Horizontal medium card; all SDK asset views remain inside the registered native root. */
internal fun mediumNativeBinder(context: Context): UnifiedNativeAdViewBinder {
    fun dp(value: Int) = (value * context.resources.displayMetrics.density).roundToInt()

    return UnifiedNativeAdViewBinder(context).apply {
        mainView.removeAllViews()
        mainView.orientation = LinearLayout.HORIZONTAL
        mainView.gravity = Gravity.CENTER_VERTICAL
        mainView.setPadding(dp(8), dp(12), dp(8), dp(12))
        mainView.setBackgroundResource(R.drawable.bg_ad_native)
        mainView.layoutParams = FrameLayout.LayoutParams(-1, -2)
        mediaContent.minimumHeight = 0
        mainView.addView(mediaContent, LinearLayout.LayoutParams(0, dp(120), 1f))
        val details = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(8) }
        }
        val attribution = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        attribution.addView(TextView(context).apply {
            setText(R.string.habit_ads_attribution)
            textSize = 10f
            setTextColor(context.getColor(R.color.habit_text))
            setBackgroundResource(R.drawable.bg_ads)
            setPadding(dp(4), 0, dp(4), 0)
        }, LinearLayout.LayoutParams(-2, dp(20)))
        attribution.addView(adChoices, LinearLayout.LayoutParams(0, dp(24), 1f))
        details.addView(attribution)
        val heading = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        icon.layoutParams = FrameLayout.LayoutParams(-1, -1)
        heading.addView(
            iconSlot,
            LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginEnd = dp(4) })
        headline.textSize = 14f
        headline.setTextColor(context.getColor(R.color.habit_text))
        headline.maxLines = 1
        headline.ellipsize = TextUtils.TruncateAt.END
        heading.addView(headline, LinearLayout.LayoutParams(0, -2, 1f))
        details.addView(heading)
        body.textSize = 12f
        body.setTextColor(context.getColor(R.color.habit_muted))
        body.maxLines = 1
        body.ellipsize = TextUtils.TruncateAt.END
        details.addView(body)
        callToAction.setTextColor(context.getColor(R.color.habit_text))
        callToAction.textSize = 12f
        callToAction.backgroundTintList =
            ColorStateList.valueOf(context.getColor(R.color.color_main))
        callToAction.setPadding(0, 0, 0, 0)
        details.addView(callToAction, LinearLayout.LayoutParams(-1, dp(48)))
        mainView.addView(details)
    }
}
