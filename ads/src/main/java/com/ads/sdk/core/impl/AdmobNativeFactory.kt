package com.ads.sdk.core.impl

import android.content.Context
import android.widget.FrameLayout
import androidx.annotation.LayoutRes
import com.ads.sdk.core.callback.NativeCallback
import com.facebook.shimmer.ShimmerFrameLayout
import com.google.android.gms.ads.nativead.NativeAd


interface AdmobNativeFactory {

    fun requestNativeAd(
        context: Context,
        adId: String,
        adCallback: NativeCallback
    )

    fun populateNativeAdView(
        context: Context,
        nativeAd: NativeAd,
        @LayoutRes layoutId: Int,
        adPlaceHolder: FrameLayout,
        containerShimmerLoading: ShimmerFrameLayout? = null,
        isCollapse: Boolean = false,
        adCallback: NativeCallback?
    )

    companion object {
        @Volatile
        private var instance: AdmobNativeFactory? = null

        @JvmStatic
        fun getInstance(): AdmobNativeFactory {
            return instance ?: synchronized(this) {
                instance ?: AdmobNativeFactoryImpl().also {
                    instance = it
                }
            }
        }
    }
}