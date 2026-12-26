package com.ads.network.adapter.ui

import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class UnifiedNativeAdViewBinderTest {
    @Test fun suppliedLayoutKeepsItsHierarchyAndMediaHeightWhenSdkMediaIsAttached() {
        val context = RuntimeEnvironment.getApplication()
        val root = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val header = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val icon = ImageView(context)
        val iconSlot = FrameLayout(context).apply { addView(icon) }
        val headline = TextView(context)
        val body = TextView(context)
        header.addView(iconSlot)
        header.addView(headline)
        header.addView(body)
        val media = FrameLayout(context)
        val cta = Button(context)
        val choices = FrameLayout(context)
        root.addView(header)
        root.addView(media, LinearLayout.LayoutParams(320, 140))
        root.addView(cta)
        root.addView(choices)
        val binder = UnifiedNativeAdViewBinder(context, NativeAdViewAssets(
            root, headline, body, icon, iconSlot, media, cta, choices
        ))
        binder.media(View(context))
        binder.media(View(context))
        assertSame(root, binder.mainView)
        assertSame(header, binder.headline.parent)
        assertEquals(4, root.childCount)
        assertEquals(140, binder.mediaContent.layoutParams.height)
        assertEquals(1, binder.mediaContent.childCount)
        assertSame(cta, binder.callToAction)
    }
}
