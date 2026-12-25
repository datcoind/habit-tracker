package com.example.base.ui.base.extension

import androidx.core.graphics.Insets

/** Calculate from the original XML padding, so redispatch and IME changes never accumulate. */
internal fun Insets.withWindowInsets(safe: Insets, imeBottom: Int, fullBleed: Boolean): Insets =
    if (fullBleed) this else Insets.of(
        left + safe.left,
        top + safe.top,
        right + safe.right,
        bottom + maxOf(safe.bottom, imeBottom)
    )

