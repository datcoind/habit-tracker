package com.example.base.ui.customs;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.view.animation.AccelerateDecelerateInterpolator;

import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.content.ContextCompat;

import com.example.base.R;


public class TextViewGradient extends AppCompatTextView {

    private boolean useGradient = false;
    private float gradientAlpha = 0f;
    private LinearGradient gradientShader;
    int[] colors = new int[]{
            ContextCompat.getColor(getContext(), R.color.color_start),
            ContextCompat.getColor(getContext(), R.color.color_end)
    };

    private int textColor = Color.WHITE;

    public TextViewGradient(Context context) {
        super(context);
        init();
    }

    public TextViewGradient(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public TextViewGradient(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        textColor = ContextCompat.getColor(getContext(), R.color.white);
        setTextColor(textColor);
    }

    public void startGradientFade() {
        if (useGradient) return;

        useGradient = true;

        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(600);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());

        animator.addUpdateListener(animation -> {
            gradientAlpha = (float) animation.getAnimatedValue();
            invalidate();
        });

        animator.start();
    }

    public void resetToColorDefault() {
        if (!useGradient) return;

        useGradient = false;
        gradientAlpha = 0f;
        getPaint().setShader(null);
        setTextColor(textColor);
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        gradientShader = new LinearGradient(
                0, 0, w, h,
                colors,
                null, // auto chia đều
                Shader.TileMode.CLAMP
        );
    }

    @Override
    protected void onDraw(Canvas canvas) {
        TextPaint paint = getPaint();

        if (useGradient && gradientShader != null) {
            // Vẽ màu trắng phía dưới
            paint.setShader(null);
            paint.setColor(textColor);
            super.onDraw(canvas);

            // Vẽ gradient phía trên với alpha động
            int save = canvas.saveLayer(null, null);

            paint.setShader(gradientShader);
            paint.setAlpha((int) (255 * gradientAlpha));
            super.onDraw(canvas);

            canvas.restoreToCount(save);

        } else {
            // Bình thường
            paint.setShader(null);
            paint.setColor(textColor);
            super.onDraw(canvas);
        }
    }
}