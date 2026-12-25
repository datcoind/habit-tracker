package com.example.base.ui.base.extension

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.net.Uri
import android.text.SpannableString
import android.text.TextPaint
import android.text.style.URLSpan
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.widget.AppCompatEditText
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target

fun View.beVisible(condition: Boolean) {
    visibility = if (condition) {
        View.VISIBLE
    } else {
        View.GONE
    }
}

fun View.beInVisible(condition: Boolean) {
    visibility = if (condition) {
        View.INVISIBLE
    } else {
        View.VISIBLE
    }
}

fun View.beGone(condition: Boolean) {
    visibility = if (condition) {
        View.GONE
    } else {
        View.VISIBLE
    }
}

fun View.goneView() {
    visibility = View.GONE
}

fun View.visibleView() {
    visibility = View.VISIBLE
}

fun View.invisibleView() {
    visibility = View.INVISIBLE
}

fun View.toggleSelected() {
    isSelected = !isSelected
}

fun View.beSelected(condition: Boolean) {
    isSelected = condition
}

fun View.toggleVisible() {
    visibility = if (isVisible) View.GONE else View.VISIBLE
}

fun View.fadeVisible(isVisible: Boolean, duration: Long = 200) {
    if (isVisible) {
        if (visibility != View.VISIBLE) {
            alpha = 0f
            visibility = View.VISIBLE
            animate().alpha(1f).setDuration(duration).start()
        }
    } else {
        animate().alpha(0f).setDuration(duration).withEndAction { visibility = View.INVISIBLE }
            .start()
    }
}

fun View.fadeGone(duration: Long = 200, beVisible: Boolean) {
    if (beVisible) {
        if (visibility != View.VISIBLE) {
            alpha = 0f
            visibility = View.VISIBLE
            animate().alpha(1f).setDuration(duration).start()
        }
    } else {
        animate().alpha(0f).setDuration(duration).withEndAction { visibility = View.GONE }.start()
    }
}

fun View.applyInsets(
    top: Boolean = false,
    bottom: Boolean = false
) {
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

        v.setPadding(
            v.paddingLeft,
            if (top) systemBars.top else v.paddingTop,
            v.paddingRight,
            if (bottom) systemBars.bottom else v.paddingBottom
        )

        insets
    }
}

@SuppressLint("ClickableViewAccessibility")
fun AppCompatEditText.onDrawableEndClick(callback: () -> Unit) {
    setOnTouchListener { v, event ->
        if (event.action == MotionEvent.ACTION_UP) {
            val drawableEnd = compoundDrawablesRelative[2]
            if (drawableEnd != null) {
                val drawableWidth = drawableEnd.bounds.width()
                val extraPadding = 24 * v.resources.displayMetrics.density // thêm vùng click 24dp

                val touchAreaStart = width - paddingEnd - drawableWidth - extraPadding
                if (event.x >= touchAreaStart) {
                    callback()
                    return@setOnTouchListener true
                }
            }
        }
        false
    }
}

fun ImageView.loadImage(imgUri: Uri?) {
    Glide.with(context).load(imgUri).into(this)
}

fun ImageView.loadImageWithCallback(imgUrl: Uri?, onSuccess: () -> Unit) {
    Glide.with(context).load(imgUrl).listener(object : RequestListener<Drawable> {
        override fun onLoadFailed(
            e: GlideException?,
            model: Any?,
            target: Target<Drawable?>,
            isFirstResource: Boolean
        ): Boolean {
            return false
        }

        override fun onResourceReady(
            resource: Drawable,
            model: Any,
            target: Target<Drawable?>?,
            dataSource: DataSource,
            isFirstResource: Boolean
        ): Boolean {
            onSuccess()
            return false
        }
    }).into(this)
}

fun ImageView.setColorById(context: Context, idColor: Int) {
    setColorFilter(ContextCompat.getColor(context, idColor))
}

fun TextView.setTextById(idString: Int) {
    text = resources.getString(idString)
}

fun TextView.setTextByString(string: String) {
    text = string
}

val TextView.value: String get() = text.toString()

fun TextView.underlineText() {
    paintFlags = paintFlags or Paint.UNDERLINE_TEXT_FLAG
}


fun TextView.removeUnderlines() {
    val spannable = SpannableString(text)
    for (u in spannable.getSpans(0, spannable.length, URLSpan::class.java)) {
        spannable.setSpan(object : URLSpan(u.url) {
            override fun updateDrawState(textPaint: TextPaint) {
                super.updateDrawState(textPaint)
                textPaint.isUnderlineText = false
            }
        }, spannable.getSpanStart(u), spannable.getSpanEnd(u), 0)
    }
    text = spannable
}

fun TextView.setTextColorById(idColor: Int) {
    this.setTextColor(ContextCompat.getColor(context, idColor))
}

fun View.updateTopMargin(margin: Int) {
    (layoutParams as? ViewGroup.MarginLayoutParams)?.let {
        if (it.topMargin != margin) {
            it.topMargin = margin
            layoutParams = it
        }
    }
}

fun View.updateBottomMargin(margin: Int) {
    (layoutParams as? ViewGroup.MarginLayoutParams)?.let {
        if (it.bottomMargin != margin) {
            it.bottomMargin = margin
            layoutParams = it
        }
    }
}

inline fun SeekBar.onProgressChanged(
    crossinline action: (progress: Int, fromUser: Boolean) -> Unit
) {
    setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
            action(progress, fromUser)
        }

        override fun onStartTrackingTouch(seekBar: SeekBar?) {}
        override fun onStopTrackingTouch(seekBar: SeekBar?) {}
    })
}