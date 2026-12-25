package com.ads.network.adapter

import android.content.Context
import android.os.Bundle

class AdError(val message: String, val sdkError: Any? = null)
abstract class RewardItem {
    abstract val amount: Int
    abstract val type: String

    companion object {
        @JvmField
        val DEFAULT_REWARD = object : RewardItem() {
            override val amount = 1
            override val type = "reward"
        }
    }
}

class AdSize(val width: Int, val height: Int) {
    fun getWidth(context: Context) =
        if (width > 0) width else (context.resources.displayMetrics.widthPixels / context.resources.displayMetrics.density).toInt()

    fun getHeight(context: Context) = if (height > 0) height else 50

    companion object {
        @JvmField
        val BANNER = AdSize(320, 50)
    }
}

class AdRequest private constructor(val networkExtras: Map<String, Bundle>) {
    class Builder {
        private val extras = mutableMapOf<String, Bundle>()
        fun addNetworkExtrasBundle(adapter: Class<out Adapter>, bundle: Bundle) =
            apply { extras[adapter.name] = Bundle(bundle) }

        fun build() = AdRequest(extras.toMap())
    }
}
