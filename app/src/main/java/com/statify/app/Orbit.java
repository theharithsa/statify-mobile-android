package com.statify.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.LinearInterpolator;

/** A moving envelope of contours. History opens the same waves into a horizontal ribbon. */
final class Orbit extends View {
    private static final float TURN = (float) (Math.PI * 2);
    private final Artwork art;
    private Butterfly butterfly;
    private boolean traceToday;
    private long elapsed;
    private final Rect visibleArea = new Rect();
    private final ViewTreeObserver.OnScrollChangedListener viewport = this::updatePlayback;
    private ValueAnimator clock;
    private boolean visible, frozen;
    void setFrozen(boolean value) { frozen=value; updatePlayback(); }
    private float phase;

    void useButterfly(boolean dark, int days, boolean firstOpenOfDay) {
        butterfly = new Butterfly(dark, days);
        traceToday = firstOpenOfDay && !frozen && ValueAnimator.areAnimatorsEnabled();
        invalidate();
    }

    Orbit(Context context, int slot, int color) {
        this(context, slot, color, false);
    }

    Orbit(Context context, int slot, int color, boolean history) {
        super(context);
        art = new Artwork(slot, color, history);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** Draw on a share image without attaching a view or starting an animator. */
    static void drawStill(Canvas canvas, float cx, float cy, float diameterPx, int slot, int color) {
        new Artwork(slot, color, false).draw(canvas, cx, cy, diameterPx * 1.35f, diameterPx, 0);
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

    @Override protected void onSizeChanged(int w, int h, int oldWidth, int oldHeight) {
        super.onSizeChanged(w, h, oldWidth, oldHeight);
        updatePlayback();
    }

    // A ScrollView may keep both the hero and the archive attached but only one in view.
    private void updatePlayback() {
        boolean motion = ValueAnimator.areAnimatorsEnabled();
        if (!motion && traceToday) {
            traceToday = false;
            invalidate();
        }
        if (frozen || !visible || !hasWindowFocus() || !motion
                || !getLocalVisibleRect(visibleArea)) {
            stopMotion();
            return;
        }
        if (clock != null) return;
        clock = ValueAnimator.ofFloat(0, TURN);
        clock.setInterpolator(new LinearInterpolator());
        clock.setDuration(butterfly!=null ? 5984 : art.history ? 10500 : 8800);
        clock.setRepeatCount(ValueAnimator.INFINITE);
        clock.addUpdateListener(a -> {
            elapsed = a.getCurrentPlayTime();
            phase = (float) a.getAnimatedValue();
            invalidate();
        });
        long resume = elapsed;
        clock.start();
        if (resume > 0) clock.setCurrentPlayTime(resume);
    }

    private void stopMotion() {
        if (clock != null) clock.cancel();
        clock = null;
    }

    @Override protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnScrollChangedListener(viewport);
        stopMotion();
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (butterfly != null) {
            butterfly.draw(canvas, getWidth(), getHeight(), elapsed, traceToday);
            return;
        }
        art.draw(canvas, getWidth() / 2f, getHeight() / 2f, getWidth(), getHeight(), phase);
    }

    private static final class Artwork {
        private static final int POINTS = 52;
        private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final float[] x = new float[POINTS], y = new float[POINTS];
        private final float[] unitX = new float[POINTS], unitY = new float[POINTS];
        private final Wave lobes, folds, drift;
        private final float offset;
        final boolean history;

        Artwork(int slot, int color, boolean history) {
            this.history = history;
            int edition = Math.floorMod(slot, 4);
            offset = edition * .47f;
            pen.setColor(color);
            pen.setStyle(Paint.Style.STROKE);
            pen.setStrokeJoin(Paint.Join.ROUND);
            for (int i = 0; i < POINTS; i++) {
                double angle = (double) TURN * i / POINTS;
                unitX[i] = (float) Math.cos(angle);
                unitY[i] = (float) Math.sin(angle);
            }
            lobes = new Wave(history ? 1.3 + .14 * edition : 2 + edition, history);
            folds = new Wave(history ? 2.7 : 3, history);
            drift = new Wave(history ? 1 : 2, history);
        }

        void draw(Canvas canvas, float cx, float cy, float width, float height, float phase) {
            if (width <= 0 || height <= 0) return;
            canvas.save();
            canvas.translate(cx, cy);
            float diameter = Math.min(height, width / 1.35f);
            float scale = diameter / 224f;
            if (!history) canvas.scale(scale, scale);
            // Thin down the number of strokes on compact previews to avoid aliasing.
            int count = history ? 22 : Math.max(14, Math.min(31, Math.round(diameter / 16f)));
            pen.setStrokeWidth(history ? Math.max(1f, height / 175f) : Math.max(.76f, 1f / scale));
            path.rewind();
            for (int k = 0; k < count; k++) {
                float u = 2f * k / (count - 1) - 1;
                if (history) ribbon(phase + offset, u, width, height);
                else contour(phase + offset, u);
                appendContour();
            }
            canvas.drawPath(path, pen);
            canvas.restore();
        }

        // Independent travelling waves deform the radius and the centre of every ring.
        // Different phase delays from inside to outside make the edges fold through each other.
        private void contour(float p, float u) {
            float radius = 57 + 24 * u;
            float amplitude = 11 + 3 * (float) Math.sin(2 * p + u);
            float dx = 8 * (float) Math.sin(2 * p + u);
            float dy = 3 * (float) Math.cos(3 * p + u);
            lobes.shift(1.6 * u - p);
            folds.shift(2 * p - 1.1 * u);
            drift.shift(p + 1.25 * u);
            float bend = (float) (2 * p + 1.1 * u);
            float bendX = (float) Math.cos(bend), bendY = (float) Math.sin(bend);
            for (int i = 0; i < POINTS; i++) {
                float r = radius + amplitude * lobes.at(i) + 6 * folds.at(i);
                x[i] = 1.23f * (r * unitX[i] + 8 * drift.at(i)) + dx;
                y[i] = r * unitY[i] + 8 * (drift.cos[i] * bendX - drift.sin[i] * bendY) + dy;
            }
        }

        private void ribbon(float p, float u, float width, float height) {
            lobes.shift(p + 1.05 * u);
            folds.shift(2 * u - 2 * p + Math.PI / 2);
            drift.shift(3 * p + 3 * u);
            for (int i = 0; i < POINTS; i++) {
                float t = 2f * i / (POINTS - 1) - 1;
                x[i] = t * width * .49f;
                y[i] = height * (1 - t * t) * (20 * u + 40 * lobes.at(i)
                        + 22 * folds.at(i) + 8 * drift.at(i)) / 190;
            }
        }

        private void appendContour() {
            int last = POINTS - 1;
            if (history) path.moveTo(x[0], y[0]);
            else path.moveTo((x[last] + x[0]) / 2, (y[last] + y[0]) / 2);
            for (int i = 0; i < POINTS; i++) {
                int next = i == last ? (history ? last : 0) : i + 1;
                path.quadTo(x[i], y[i], (x[i] + x[next]) / 2, (y[i] + y[next]) / 2);
            }
            if (!history) path.close();
        }

        /** Cache the spatial component so each moving wave needs only one trig pair per line. */
        private static final class Wave {
            final float[] sin = new float[POINTS], cos = new float[POINTS];
            float a, b;

            Wave(double frequency, boolean open) {
                for (int i = 0; i < POINTS; i++) {
                    double t = open ? (double) i / (POINTS - 1) - .5 : (double) i / POINTS;
                    sin[i] = (float) Math.sin(TURN * frequency * t);
                    cos[i] = (float) Math.cos(TURN * frequency * t);
                }
            }

            void shift(double angle) {
                a = (float) Math.cos(angle);
                b = (float) Math.sin(angle);
            }

            float at(int i) {
                return sin[i] * a + cos[i] * b;
            }
        }
    }
}
