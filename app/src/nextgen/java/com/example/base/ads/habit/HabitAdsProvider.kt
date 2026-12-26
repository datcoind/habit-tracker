package com.example.base.ads.habit

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.lifecycle.LifecycleOwner
import com.ads.network.switching.AdEvents
import com.ads.network.switching.AdFailure
import com.ads.network.switching.AdFormat
import com.ads.network.switching.AdLoadListener
import com.ads.network.switching.LoadedAd
import com.example.base.ads.AdUnit
import com.example.base.ads.AdsConfigManager
import com.example.base.ads.AdsEligibility
import com.example.base.ads.network.AppNetworkAds
import com.example.base.ads.startup.SplashAds

class HabitAdsProvider(private val ads: AppNetworkAds) : HabitAdGateway {
    override val cacheKey
        get() = "${ads.selection.value.selected}:${ads.selection.value.enabled}"

    private val eligible
        get() = AdsEligibility.enabled && ads.selection.value.enabled

    override val nativeEnabled
        get() = eligible && AdsConfigManager.getNative(AdUnit.NATIVE_INTRO).isShow

    override val interstitialEnabled
        get() = eligible && AdsConfigManager.getInterstitial(AdUnit.INTER_IN_APP).isShow

    override fun loadHomeBanner(
        activity: Activity,
        owner: LifecycleOwner,
        container: FrameLayout,
    ): AutoCloseable {
        val bannerConfig = AdsConfigManager.getBanner(AdUnit.BANNER_HOME)
        if (!eligible || !bannerConfig.isShow) {
            container.visibility = View.GONE
            return AutoCloseable {}
        }
        val request =
            ads.load(
                activity,
                owner,
                ads.placement(
                    AdUnit.BANNER_HOME.unitName,
                    AdFormat.BANNER,
                    bannerConfig.adIds,
                ),
                object : AdEvents {},
                object : AdLoadListener {
                    override fun onLoaded(ad: LoadedAd) {
                        val view = ad.bannerView()
                        if (view != null) {
                            (view.parent as? ViewGroup)?.removeView(view)
                            container.removeAllViews()
                            container.addView(view, FrameLayout.LayoutParams(-1, -2))
                            container.visibility = View.VISIBLE
                        } else {
                            container.visibility = View.GONE
                        }
                    }

                    override fun onFailure(failure: AdFailure) {
                        container.visibility = View.GONE
                    }
                },
            )
        return AutoCloseable {
            request.cancel()
        }
    }

    override fun loadIntroNative(
        activity: Activity,
        owner: LifecycleOwner,
        result: (HabitAdGateway.Native?) -> Unit,
    ): AutoCloseable {
        if (!nativeEnabled) {
            result(null)
            return AutoCloseable {}
        }
        val request =
            ads.load(
                activity,
                owner,
                ads.placement(
                    AdUnit.NATIVE_INTRO.unitName,
                    AdFormat.NATIVE,
                    AdsConfigManager.getNative(AdUnit.NATIVE_INTRO).adIds,
                ),
                object : AdEvents {},
                object : AdLoadListener {
                    override fun onLoaded(ad: LoadedAd) =
                        result(
                            object : HabitAdGateway.Native {
                                private var rendered: View? = null

                                override fun render(
                                    activity: Activity,
                                    container: FrameLayout,
                                ): Boolean {
                                    val view =
                                        rendered
                                            ?: ad.render(mediumNativeBinder(activity))?.also {
                                                rendered = it
                                            }
                                            ?: return false
                                    if (view.parent !== container) {
                                        (view.parent as? ViewGroup)?.removeView(view)
                                        container.removeAllViews()
                                        container.addView(view, FrameLayout.LayoutParams(-1, -2))
                                    }
                                    return true
                                }

                                override fun close() {
                                    (rendered?.parent as? ViewGroup)?.removeView(rendered)
                                    rendered = null
                                    ad.close()
                                }
                            }
                        )

                    override fun onFailure(failure: AdFailure) = result(null)
                },
            )
        return AutoCloseable { request.cancel() }
    }

    override fun loadInterstitial(
        activity: Activity,
        owner: LifecycleOwner,
        events: SplashAds.Events,
    ): AutoCloseable {
        if (!interstitialEnabled) {
            events.onFailure()
            return AutoCloseable {}
        }
        val request =
            ads.load(
                activity,
                owner,
                ads.placement(
                    AdUnit.INTER_IN_APP.unitName,
                    AdFormat.INTERSTITIAL,
                    AdsConfigManager.getInterstitial(AdUnit.INTER_IN_APP).adIds,
                ),
                object : AdEvents {
                    override fun onOpened() = events.onOpened()

                    override fun onClosed() = events.onClosed()

                    override fun onShowFailed(failure: AdFailure) = events.onFailure()
                },
                object : AdLoadListener {
                    override fun onLoaded(ad: LoadedAd) =
                        events.onLoaded(
                            object : SplashAds.Interstitial {
                                override fun show(activity: Activity) = ad.show(activity)

                                override fun close() = ad.close()
                            }
                        )

                    override fun onFailure(failure: AdFailure) = events.onFailure()
                },
            )
        return AutoCloseable { request.cancel() }
    }
}
