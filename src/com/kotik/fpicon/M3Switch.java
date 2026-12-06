package com.kotik.fpicon;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.PathInterpolator;

/** Minimal Material 3 switch (pill track + animated thumb with a check mark). */
public final class M3Switch extends View {
    public interface OnCheckedChangeListener {
        void onCheckedChanged(M3Switch view, boolean checked);
    }

    private static final int TRACK_W = 56;
    private static final int TRACK_H = 32;
    private static final int THUMB = 24;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path checkPath = new Path();
    private final RectF trackRect = new RectF();

    private boolean checked;
    private float progress;
    private ValueAnimator animator;

    private int checkedTrack;
    private int uncheckedTrack;
    private int checkedThumb;
    private int uncheckedThumb;
    private int onChecked;

    private OnCheckedChangeListener listener;

    public M3Switch(Context context) {
        super(context);
        setClickable(true);
        setFocusable(true);
        setColors(0xFF7EC8FF, 0xFF00344F, 0xFF2A3038, 0xFF8A94A0);
    }

    public void setColors(int accent, int onAccent, int track, int outline) {
        this.checkedTrack = accent;
        this.checkedThumb = onAccent;
        this.onChecked = onAccent;
        this.uncheckedTrack = track;
        this.uncheckedThumb = outline;
        invalidate();
    }

    public boolean isChecked() {
        return checked;
    }

    public void setOnCheckedChangeListener(OnCheckedChangeListener l) {
        this.listener = l;
    }

    public void setChecked(boolean value, boolean animate) {
        if (checked == value) {
            return;
        }
        checked = value;
        if (animate) {
            animateTo(value ? 1f : 0f);
        } else {
            progress = value ? 1f : 0f;
            invalidate();
        }
    }

    private void animateTo(float target) {
        if (animator != null) {
            animator.cancel();
        }
        animator = ValueAnimator.ofFloat(progress, target);
        animator.setDuration(220L);
        animator.setInterpolator(new PathInterpolator(0.2f, 0f, 0f, 1f));
        animator.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(dp(TRACK_W + 8), dp(TRACK_H + 8));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float trackW = dp(TRACK_W);
        float trackH = dp(TRACK_H);
        trackRect.set(cx - trackW / 2f, cy - trackH / 2f, cx + trackW / 2f, cy + trackH / 2f);

        trackPaint.setColor(blend(uncheckedTrack, checkedTrack, progress));
        canvas.drawRoundRect(trackRect, trackH / 2f, trackH / 2f, trackPaint);

        float thumbR = dp(THUMB) / 2f * (1f + 0.08f * (float) Math.sin(progress * Math.PI));
        float margin = trackH / 2f;
        float left = trackRect.left + margin;
        float right = trackRect.right - margin;
        float tx = left + (right - left) * progress;

        thumbPaint.setColor(blend(uncheckedThumb, checkedThumb, progress));
        canvas.drawCircle(tx, cy, thumbR, thumbPaint);

        if (progress > 0.05f) {
            iconPaint.setStyle(Paint.Style.STROKE);
            iconPaint.setStrokeWidth(dp(2));
            iconPaint.setStrokeCap(Paint.Cap.ROUND);
            iconPaint.setStrokeJoin(Paint.Join.ROUND);
            iconPaint.setColor(withAlpha(checkedTrack, (int) (255 * Math.min(1f, progress * 1.4f))));
            checkPath.reset();
            float s = dp(9);
            float x0 = tx - s / 2f;
            float y0 = cy;
            checkPath.moveTo(x0, y0);
            checkPath.lineTo(x0 + s * 0.35f, y0 + s * 0.4f);
            checkPath.lineTo(x0 + s, y0 - s * 0.35f);
            canvas.drawPath(checkPath, iconPaint);
        }
    }

    @Override
    public boolean performClick() {
        checked = !checked;
        animateTo(checked ? 1f : 0f);
        if (listener != null) {
            listener.onCheckedChanged(this, checked);
        }
        return super.performClick();
    }

    private int blend(int from, int to, float t) {
        return Color.argb(
                (int) (Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * t),
                (int) (Color.red(from) + (Color.red(to) - Color.red(from)) * t),
                (int) (Color.green(from) + (Color.green(to) - Color.green(from)) * t),
                (int) (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t));
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
