package com.statify.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.PathInterpolator;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;

/** The edition clock runs once per minute. Only the opening pen stroke needs frames. */
final class Horizon extends View {
    private final ZoneId zone;
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint marker = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arc = new Path(), stroke = new Path();
    private final PathMeasure measure = new PathMeasure();
    private final Rect visibleArea = new Rect();
    private final ViewTreeObserver.OnScrollChangedListener viewport = this::updatePlayback;
    private final Runnable minute = this::readTime;
    private final float dp;
    private ValueAnimator opening;
    private boolean visible, running;
    private float position, progress;

    Horizon(Context context, boolean dark, ZoneId zone, boolean motion) {
        super(context);
        this.zone = zone;
        dp = getResources().getDisplayMetrics().density;
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeWidth(dp * 1.6f);
        ink.setStrokeCap(Paint.Cap.ROUND);
        ink.setColor(dark ? 0xfffdfaf4 : 0xff1c1a17);
        marker.setColor(dark ? 0xffffcf6b : 0xffd2930f);
        marker.setStrokeWidth(dp * 1.4f);
        progress = motion && ValueAnimator.areAnimatorsEnabled() ? 0 : 1;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    // Work on the real timeline. A night containing a time change may be 11 or 13 hours.
    static float positionAt(ZonedDateTime local) {
        int hour = Edition.slot(local.getHour()) == 1 ? 6 : 18;
        ZonedDateTime start = Edition.dateAt(local).atTime(hour, 0).atZone(local.getZone());
        long duration = ChronoUnit.MINUTES.between(start, Edition.nextAt(local));
        if (duration <= 0) return 0;
        return Math.max(0f, Math.min(1f, ChronoUnit.MINUTES.between(start, local) / (float) duration));
    }

    private void readTime() {
        ZonedDateTime now = ZonedDateTime.now(zone);
        position = positionAt(now);
        invalidate();
        postDelayed(minute, 60_000L - now.getSecond() * 1000L - now.getNano() / 1_000_000);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnScrollChangedListener(viewport);
    }

    @Override public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        visible = isVisible;
        updatePlayback();
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        updatePlayback();
    }

    @Override protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnScrollChangedListener(viewport);
        removeCallbacks(minute);
        running = false;
        visible = false;
        if (opening != null) opening.cancel();
        opening = null;
        super.onDetachedFromWindow();
    }

    private void updatePlayback() {
        boolean play = visible && hasWindowFocus() && getLocalVisibleRect(visibleArea);
        if (running == play) return;
        running = play;
        if (!play) {
            removeCallbacks(minute);
            if (opening != null && opening.isRunning()) opening.pause();
            return;
        }
        readTime();
        if (progress >= 1) return;
        if (!ValueAnimator.areAnimatorsEnabled()) {
            if (opening != null) opening.cancel();
            progress = 1;
        } else if (opening != null) {
            opening.resume();
        } else {
            opening = ValueAnimator.ofFloat(progress, 1);
            opening.setDuration(1700);
            opening.setInterpolator(new PathInterpolator(.2f, .78f, .18f, 1));
            opening.addUpdateListener(a -> {
                progress = (float) a.getAnimatedValue();
                invalidate();
            });
            opening.start();
        }
    }

    private float y(float x) {
        return (46 - 30 * (float) Math.sin(Math.PI * x)) * (getHeight() / 64f);
    }

    @Override protected void onSizeChanged(int w, int h, int oldWidth, int oldHeight) {
        super.onSizeChanged(w, h, oldWidth, oldHeight);
        arc.rewind();
        arc.moveTo(0, y(0));
        for (int i = 1; i <= 40; i++) {
            float fraction = i / 40f;
            arc.lineTo(w * fraction, y(fraction));
        }
        measure.setPath(arc, false);
        updatePlayback();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (progress < 1) {
            stroke.rewind();
            measure.getSegment(0, progress * measure.getLength(), stroke, true);
            canvas.drawPath(stroke, ink);
        } else {
            canvas.drawPath(arc, ink);
        }
        float x = position * progress;
        float cx = getWidth() * x, cy = y(x);
        marker.setStyle(Paint.Style.FILL);
        marker.setAlpha(255);
        canvas.drawCircle(cx, cy, 8 * dp, marker);
        marker.setStyle(Paint.Style.STROKE);
        marker.setAlpha(140);
        canvas.drawCircle(cx, cy, (12 + 3 * progress) * dp, marker);
    }
}
