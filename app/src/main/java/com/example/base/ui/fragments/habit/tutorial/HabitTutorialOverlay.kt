package com.example.base.ui.fragments.habit.tutorial

import android.content.Context
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.example.base.R
import com.example.base.ui.fragments.habit.shared.dialog.HabitActionPopup
import com.example.base.ui.fragments.habit.shared.dialog.HabitPopupAction
import com.example.base.ui.fragments.habit.shared.layout.dp
import com.google.android.material.button.MaterialButton

/** Presentation-only tutorial. It never records a completion or an undo in the repository. */
internal class HabitTutorialOverlay(
    context: Context,
    anchor: View,
    title: Int,
    description: Int,
    next: () -> Unit,
    skip: () -> Unit,
) : FrameLayout(context) {
    private val cutout = RectF()
    private val path = Path()
    private val undoStep = title == R.string.flow_tutorial_undo

    init {
        setWillNotDraw(false)
        setOnClickListener { next() }
        isClickable = true
        isFocusable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        val bubble =
            LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(
                    context.dp(16),
                    context.dp(16),
                    context.dp(16),
                    context.dp(16),
                )
                background =
                    GradientDrawable().apply {
                        setColor(context.getColor(R.color.flow_tutorial_green))
                        cornerRadius = context.dp(12).toFloat()
                    }
                addView(
                    TextView(context).apply {
                        setText(title)
                        textSize = 17f
                        setTextColor(context.getColor(R.color.habit_text))
                        typeface =
                            androidx.core.content.res.ResourcesCompat.getFont(
                                context,
                                R.font.ref_montserrat_extra_bold,
                            )
                    }
                )
                addView(
                    TextView(context).apply {
                        setText(description)
                        textSize = 13f
                        setTextColor(context.getColor(R.color.habit_text))
                        setPadding(0, context.dp(8), 0, 0)
                    }
                )
                setOnClickListener { next() }
            }
        addView(bubble, LayoutParams(context.dp(230), -2))
        addView(
            MaterialButton(
                    context,
                    null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle,
                )
                .apply {
                    setText(R.string.flow_tutorial_skip)
                    setTextColor(context.getColor(R.color.habit_text))
                    setOnClickListener { skip() }
                },
            LayoutParams(
                    -2,
                    context.dp(52),
                    Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
                )
                .apply { bottomMargin = context.dp(48) },
        )
        val menu =
            if (undoStep) {
                val labels = listOf(R.string.ch_undo, R.string.ch_note, R.string.ch_edit)
                val icons =
                    listOf(
                        R.drawable.ref_ic_icon_general_reset,
                        R.drawable.ref_ic_icon_general_note,
                        R.drawable.ref_ic_icon_general_edit_lined,
                    )
                HabitActionPopup.createPanel(
                        context,
                        labels.mapIndexed { i, label ->
                            HabitPopupAction(
                                i,
                                context.getString(label).uppercase(java.util.Locale.getDefault()),
                                icons[i],
                            )
                        },
                        uppercase = true,
                    ) { id ->
                        if (id == 0) skip()
                    }
                    .also { panel ->
                        panel.elevation = context.dp(8).toFloat()
                        for (i in 1 until panel.childCount) panel.getChildAt(i).alpha = .45f
                        addView(panel, LayoutParams(context.dp(210), -2))
                    }
            } else null
        post {
            val host = IntArray(2)
            getLocationOnScreen(host)
            val visible = Rect()
            anchor.getGlobalVisibleRect(visible)
            cutout.set(
                (visible.left - host[0]).toFloat(),
                (visible.top - host[1]).toFloat(),
                (visible.right - host[0]).toFloat(),
                (visible.bottom - host[1]).toFloat(),
            )
            val usableBottom = (height - context.dp(120)).coerceAtLeast(context.dp(160))
            if (menu != null) {
                val widthLimit = (width - context.dp(32)).coerceAtLeast(1)
                menu.measure(
                    MeasureSpec.makeMeasureSpec(
                        minOf(context.dp(210), widthLimit),
                        MeasureSpec.EXACTLY,
                    ),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
                )
                val lp = menu.layoutParams as LayoutParams
                lp.width = minOf(context.dp(210), widthLimit)
                lp.leftMargin = (width - lp.width - context.dp(16)).coerceAtLeast(0)
                lp.topMargin =
                    (if (cutout.bottom + menu.measuredHeight < usableBottom)
                            cutout.bottom.toInt() + context.dp(4)
                        else cutout.top.toInt() - menu.measuredHeight - context.dp(4))
                        .coerceIn(
                            context.dp(16),
                            (usableBottom - menu.measuredHeight).coerceAtLeast(context.dp(16)),
                        )
                menu.layoutParams = lp
                cutout.set(
                    lp.leftMargin.toFloat(),
                    (lp.topMargin + context.dp(10)).toFloat(),
                    (lp.leftMargin + lp.width).toFloat(),
                    (lp.topMargin + context.dp(58)).toFloat(),
                )
            }
            val bubbleWidth = minOf(context.dp(230), (width - context.dp(32)).coerceAtLeast(1))
            bubble.measure(
                MeasureSpec.makeMeasureSpec(bubbleWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
            )
            val lp = bubble.layoutParams as LayoutParams
            lp.width = bubbleWidth
            lp.leftMargin =
                (cutout.centerX().toInt() - bubbleWidth / 2).coerceIn(
                    context.dp(16),
                    (width - bubbleWidth - context.dp(16)).coerceAtLeast(context.dp(16)),
                )
            lp.topMargin =
                (if (
                        !undoStep &&
                            cutout.bottom + bubble.measuredHeight + context.dp(16) < usableBottom
                    )
                        cutout.bottom.toInt() + context.dp(16)
                    else cutout.top.toInt() - bubble.measuredHeight - context.dp(16))
                    .coerceIn(
                        context.dp(48),
                        (usableBottom - bubble.measuredHeight).coerceAtLeast(context.dp(48)),
                    )
            bubble.layoutParams = lp
            bubble.requestFocus()
            announceForAccessibility(
                context.getString(title) + ". " + context.getString(description)
            )
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        path.reset()
        path.addRoundRect(
            cutout,
            context.dp(12).toFloat(),
            context.dp(12).toFloat(),
            Path.Direction.CW,
        )
        canvas.save()
        if (android.os.Build.VERSION.SDK_INT >= 26) canvas.clipOutPath(path)
        else {
            @Suppress("DEPRECATION") canvas.clipPath(path, android.graphics.Region.Op.DIFFERENCE)
        }
        canvas.drawColor(0xC0000000.toInt())
        canvas.restore()
        canvas.drawRoundRect(
            cutout,
            context.dp(12).toFloat(),
            context.dp(12).toFloat(),
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = context.getColor(R.color.habit_accent)
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = context.dp(2).toFloat()
            },
        )
    }
}
