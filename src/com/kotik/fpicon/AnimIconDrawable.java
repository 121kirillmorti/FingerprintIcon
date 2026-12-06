package com.kotik.fpicon;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.animation.LinearInterpolator;

/** Drawable used inside SystemUI: renders the selected icon with its M3 shape and animation. */
public final class AnimIconDrawable extends Drawable {
    private final Bitmap custom;
    private final String key;
    private final String shape;
    private final String anim;
    private final float scale;
    private final boolean mask;
    private final int accent;
    private final float speed;

    private float phase;
    private ValueAnimator animator;
    private boolean visible = true;

    public AnimIconDrawable(Bitmap custom, String key, String shape, String anim,
                            float scale, boolean mask, int accent, float speed) {
        this.custom = custom;
        this.key = key;
        this.shape = shape;
        this.anim = anim;
        this.scale = scale;
        this.mask = mask;
        this.accent = accent;
        this.speed = Math.max(0.2f, speed);
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        if (bounds.isEmpty()) {
            return;
        }
        if (visible && !"none".equals(anim)) {
            start();
        }
        IconRenderer.drawIcon(canvas, bounds, custom, key, shape, anim, phase, scale, mask, accent);
    }

    @Override
    public void setAlpha(int alpha) {
        // The renderer draws with its own paint; alpha is not used by SystemUI here.
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    @Override
    public boolean setVisible(boolean visible, boolean restart) {
        this.visible = visible;
        if (visible) {
            start();
        } else {
            stop();
        }
        return super.setVisible(visible, restart);
    }

    public boolean isAnimated() {
        return !"none".equals(anim);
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
            animator.addUpdateListener(animation -> {
                phase = (float) animation.getAnimatedValue();
                invalidateSelf();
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
