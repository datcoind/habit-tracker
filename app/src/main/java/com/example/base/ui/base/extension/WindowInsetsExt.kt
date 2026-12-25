package com.example.base.ui.base.extension

import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.ViewGroupCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

private val safeAreaTypes: Int
    get() = WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()

/**
 * Install once on a window's content root. Normal screens share this safe area; children
 * receive the remaining insets. Full-bleed media receives the original insets for its overlays.
 */
fun View.applySystemWindowInsets(
    fullBleed: () -> Boolean = { false },
    onInsetsChanged: (systemBars: Insets, keyboard: Insets) -> Unit = { _, _ -> }
) {
    val initial = Insets.of(paddingLeft, paddingTop, paddingRight, paddingBottom)
    if (this is ViewGroup) ViewGroupCompat.installCompatInsetsDispatch(this)
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val safe = insets.getInsets(safeAreaTypes)
        val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime())
        val isFullBleed = fullBleed()
        val padding = initial.withWindowInsets(safe, keyboard.bottom, isFullBleed)
        if (view.paddingLeft != padding.left || view.paddingTop != padding.top ||
            view.paddingRight != padding.right || view.paddingBottom != padding.bottom
        ) {
            view.setPadding(padding.left, padding.top, padding.right, padding.bottom)
        }
        onInsetsChanged(safe, keyboard)
        if (isFullBleed) {
            insets
        } else {
            val handled = safeAreaTypes or WindowInsetsCompat.Type.ime()
            WindowInsetsCompat.Builder(insets)
                .setInsets(handled, Insets.NONE)
                .setInsetsIgnoringVisibility(safeAreaTypes, Insets.NONE)
                .setVisible(handled, false)
                .build()
        }
    }
    requestWindowInsetsWhenAttached()
}

/** Observe remaining insets without adding a second safe area to normal Fragment content. */
fun View.observeSystemWindowInsets(onInsetsChanged: (systemBars: Insets, keyboard: Insets) -> Unit) {
    ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
        onInsetsChanged(
            insets.getInsets(safeAreaTypes),
            insets.getInsets(WindowInsetsCompat.Type.ime())
        )
        insets
    }
    requestWindowInsetsWhenAttached()
}

private fun View.requestWindowInsetsWhenAttached() {
    if (isAttachedToWindow) {
        ViewCompat.requestApplyInsets(this)
    } else {
        addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                view.removeOnAttachStateChangeListener(this)
                ViewCompat.requestApplyInsets(view)
            }

            override fun onViewDetachedFromWindow(view: View) = Unit
        })
    }
}

/** Floating dialogs own a separate window; let that window fit bars and resize for the IME. */
@Suppress("DEPRECATION") // adjustResize is required for dialog IME handling on API 24–29.
fun Window.fitDialogSystemInsets() {
    WindowCompat.setDecorFitsSystemWindows(this, true)
    setSoftInputMode(
        (attributes.softInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST.inv()) or
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
    )
}
