package com.example.base.ads

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.LayoutRes
import com.ads.network.adapter.ui.NativeAdViewAssets
import com.ads.network.adapter.ui.UnifiedNativeAdViewBinder
import com.example.base.R
import com.example.base.databinding.LayoutNativeLargeNextgenBinding

internal fun nativeAdBinder(context: Context, @LayoutRes layout: Int): UnifiedNativeAdViewBinder {
    if (layout != R.layout.layout_native_large) return UnifiedNativeAdViewBinder(context)
    val binding = LayoutNativeLargeNextgenBinding.inflate(LayoutInflater.from(context))
    binding.root.layoutParams = FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    )
    return UnifiedNativeAdViewBinder(context, NativeAdViewAssets(
        root = binding.root,
        headline = binding.adHeadline,
        body = binding.adBody,
        icon = binding.adAppIcon,
        iconSlot = binding.adIconSlot,
        media = binding.adMedia,
        callToAction = binding.adCallToAction,
        adChoices = binding.adChoices,
    ))
}
