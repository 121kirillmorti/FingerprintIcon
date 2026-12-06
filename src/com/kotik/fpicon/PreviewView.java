package com.kotik.fpicon;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** Animated live preview using the exact same renderer as SystemUI. */
public final class PreviewView extends View {
    private Bitmap custom;
    private String key = "star";
    private String shape = "none";
    private String anim = "pulse";
    private float scale = 1f;
    private boolean mask;
    private int accent = 0xFF7EC8FF;
    private float speed = 1f;

    private float phase;
    private ValueAnimator animator;

    public PreviewView(Context context) {
        super(context);
        setWillNotDraw(false);
    }

    public void setState(Bitmap custom, String key, String shape, String anim,
                         float scale, boolean mask, int accent, float speed) {
        this.custom = custom;
        this.key = key;
        this.shape = shape;
        this.anim = anim;
        this.scale = scale;
        this.mask = mask;
        this.accent = accent;
        this.speed = Math.max(0.2f, speed);
        if (animator != null) {
            stop();
            animator = null;
        }
        if ("none".equals(anim)) {
            stop();
            phase = 0f;
        } else {
            start();
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        Rect bounds = new Rect(getPaddingLeft(), getPaddingTop(),
                getWidth() - getPaddingRight(), getHeight() - getPaddingBottom());
        IconRenderer.drawIcon(canvas, bounds, custom, key, shape, anim, phase, scale, mask, accent);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (!"none".equals(anim)) {
            start();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }

    private void start() {
        if ("none".equals(anim)) {
            return;
        }
        if (animator == null) {
            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration((long) (("spin".equals(anim) ? 4000f : 1600f) / speed));
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(a -> {
                phase = (float) a.getAnimatedValue();
                invalidate();
            });
        }
        if (!animator.isStarted()) {
            animator.start();
        }
    }

    private void stop() {
        if (animator != null && animator.isStarted()) {
            animator.cancel();
        }
    }
}
