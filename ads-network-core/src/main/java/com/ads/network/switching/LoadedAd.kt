package com.ads.network.switching

import android.app.Activity
import android.os.SystemClock
import android.view.View
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.ads.network.adapter.format.MediationBannerAd
import com.ads.network.adapter.format.MediationBaseAd
import com.ads.network.adapter.format.UnifiedNativeAdRender
import com.ads.network.adapter.ui.UnifiedNativeAdViewBinder

/** A handle remains owned by the network/generation that loaded it. */
class LoadedAd internal constructor(
    internal val router: NetworkAds,
    val network: AdNetwork,
    val placement: AdPlacement,
    internal val generation: Long,
    val adUnitId: String,
    internal val payload: MediationBaseAd<*>
) : AutoCloseable {
    internal var disposed = false
    internal var showing = false
    internal var consumed = false
    internal var owner: LifecycleOwner? = null
    internal var observer: DefaultLifecycleObserver? = null
    private val loadedAt = SystemClock.elapsedRealtime()
    internal val expired
        get() = SystemClock.elapsedRealtime() - loadedAt >=
                (if (placement.format == AdFormat.APP_OPEN) 4 * 60 * 60_000L else 60 * 60_000L)

    fun show(activity: Activity): Boolean = router.show(this, activity)
    fun bannerView(): View? =
        if (router.isUsable(this)) (payload as? MediationBannerAd)?.getView() else null

    fun render(binder: UnifiedNativeAdViewBinder): View? {
        router.checkMain()
        return if (router.isUsable(this)) (payload as? UnifiedNativeAdRender)?.render(binder) else null
    }

    override fun close() = router.dispose(this)
}
