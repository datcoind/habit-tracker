package com.example.base.ads

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.ContextThemeWrapper
import android.view.View
import android.widget.FrameLayout
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.base.R
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NativeLargeLayoutTest {
    @Test fun largeNativeKeepsHeaderMediaAndCtaWithinContentHeight() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val context = ContextThemeWrapper(instrumentation.targetContext, R.style.Theme_Habit)
            val density = context.resources.displayMetrics.density
            fun dp(value: Int) = (value * density + 0.5f).toInt()
            for (width in listOf(320, 411)) {
                val binder = nativeAdBinder(context, R.layout.layout_native_large)
                binder.headline.text = "Sample ad headline"
                binder.body.text = "Sample ad description"
                binder.callToAction.text = "Install"
                binder.icon.setImageResource(R.drawable.ic_launcher_foreground)
                binder.media(FrameLayout(context).apply {
                    setBackgroundColor(context.getColor(R.color.color_main))
                })
                val sdkRoot = FrameLayout(context).apply { addView(binder.mainView) }
                val host = FrameLayout(context).apply {
                    addView(sdkRoot, FrameLayout.LayoutParams(-1, -2))
                }
                host.measure(
                    View.MeasureSpec.makeMeasureSpec(dp(width), View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(dp(800), View.MeasureSpec.EXACTLY)
                )
                host.layout(0, 0, host.measuredWidth, host.measuredHeight)
                assertEquals(dp(140), binder.mediaContent.height)
                assertEquals(dp(50), binder.callToAction.height)
                assertTrue("Large native must not expand to host height", sdkRoot.height < dp(360))
                assertTrue(binder.mediaContent.bottom <= binder.callToAction.top)
                assertEquals(1, binder.headline.maxLines)
                assertEquals(1, binder.body.maxLines)
                if (width == 411) {
                    val bitmap = Bitmap.createBitmap(sdkRoot.width, sdkRoot.height, Bitmap.Config.ARGB_8888)
                    sdkRoot.draw(Canvas(bitmap))
                    File(context.cacheDir, "native-large-layout-preview.png").outputStream().use {
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                    bitmap.recycle()
                }
            }
        }
    }
}
