package com.statify.app;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;

/** The two wings mirror one daily stroke. Orbit owns the visible animation clock. */
final class Butterfly {
    // The study interleaves upper (+) and lower (-) contours in low-discrepancy order.
    // Zero on each wing is the permanent outline. Never remove it, even at zero visits.
    private static final int[] ORDER = {
            11, -7, 6, -4, 16, 3, -10, 14, -2, 8, 19, -9, 2, 12, -5, 7, -12,
            18, 4, -1, 15, -8, 10, 20, -11, 1, 17, -3, 9, -6, 13, 5, -13, 21
    };
    static final int LINES = ORDER.length;
    private static final int DELAY_MS = 700, TRACE_MS = 1800;
    private final Path outline = new Path(), ordinary = new Path(), gold = new Path();
    private final Path current = new Path(), segment = new Path();
    private final PathMeasure measure = new PathMeasure();
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int ink, accent;
    private final int count, priorGold, today;
    private final boolean recolour;

    private final float weight;

    Butterfly(boolean dark, int days) {
        this(dark, days, true, 1f);
    }

    private Butterfly(boolean dark, int days, boolean visitedToday, float weight) {
        this.weight = weight;
        count = lineCount(days);
        priorGold = permanentGold(visitedToday ? days - 1 : days);
        today = visitedToday ? currentIndex(days) : -1;
        recolour = days > LINES;
        ink = dark ? 0xfffdfaf4 : 0xff1c1a17;
        accent = dark ? 0xffffcf6b : 0xffd2930f;
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);
    }

    /** Widget study frame at 4.55 seconds, viewBox -236 -176 480 300. */
    static void widget(Canvas c, boolean dark, int days, boolean visitedToday, float weight,
                       float x, float y, float width, float height) {
        Butterfly mark = new Butterfly(dark, days, visitedToday, weight);
        float scale = Math.min(width / 480f, height / 300f);
        c.save();
        c.translate(x + width / 2, y + height / 2);
        c.scale(scale, scale);
        c.translate(-4, 26);
        mark.wing(c, -1, 4.55f * 1.05f, 1f);
        mark.wing(c, 1, 4.55f * 1.05f, 1f);
        c.restore();
    }

    static int lineCount(int days) { return Math.max(0, Math.min(days, LINES)); }
    static int permanentGold(int days) { return days <= LINES ? 0 : lineCount(days - LINES); }
    static int currentIndex(int days) { return days > 0 ? (days - 1) % LINES : -1; }
    static int contour(int index) { return ORDER[index]; }
    static float trace(long elapsed) {
        float remaining = 1 - Math.min(1f, Math.max(0f, (elapsed - DELAY_MS) / (float) TRACE_MS));
        return 1 - remaining * remaining * remaining;
    }

    void draw(Canvas c, float width, float height, long elapsed, boolean drawing) {
        if (width <= 0 || height <= 0) return;
        double time = 1 + elapsed / 1000.0;
        float scale = .74f * Math.min(width / 392f, height / 262f);
        float progress = drawing ? trace(elapsed) : 1f;
        c.save();
        c.translate(width / 2, height / 2);
        c.scale(scale, scale);
        c.translate(5 * sin(time * .5), 33 - 7 * sin(time * .95));
        float phase = (float) (time * 1.05 % (2 * Math.PI));
        wing(c, -1, phase, progress);
        wing(c, 1, phase, progress);
        c.restore();
    }

    private static float sin(double value) { return (float) Math.sin(value); }

    private void stroke(Canvas c, Path p, int color, float width) {
        if (p.isEmpty()) return;
        pen.setStrokeWidth(width * weight);
        pen.setColor(color);
        c.drawPath(p, pen);
    }

    private void wing(Canvas c, int side, float phase, float progress) {
        float f = phase + side * .16f;
        float b = sin(f) + .28f * sin(2 * f - .55);
        float x0 = sin(f - .95) * 8;
        c.save();
        c.scale(side, 1);
        c.rotate((float) Math.toDegrees(.08 * side + .067 * b));
        c.scale(.925f + .083f * (float) Math.cos(f + .25), 1);

        outline.rewind();
        upper(outline, f, b, x0, 0);
        lower(outline, f, b, x0, 0);
        outline.moveTo(1, -12);
        outline.quadTo(5, -54, 20 + 3 * b, -70 + .6f * x0);
        stroke(c, outline, ink, weight == 1 ? 1.5f : 1.7f);

        // Group finished lines by paint. Only the new stroke needs measuring.
        ordinary.rewind();
        gold.rewind();
        current.rewind();
        for (int i = 0; i < count; i++) {
            Path path = i == today ? current : i < priorGold ? gold : ordinary;
            int k = contour(i);
            if (k > 0) upper(path, f, b, x0, k);
            else lower(path, f, b, x0, -k);
        }
        stroke(c, ordinary, ink, 1.25f);
        stroke(c, gold, accent, 1.25f);
        if (progress < 1 && today >= 0) {
            // Later days trace over an existing line. After day 68 it stays gold.
            if (recolour) {
                stroke(c, current, today < priorGold ? accent : ink, 1.25f);
            }
            segment.rewind();
            measure.setPath(current, false);
            measure.getSegment(0, progress * measure.getLength(), segment, true);
            stroke(c, segment, accent, 2.6f);
        } else {
            stroke(c, current, accent, weight == 1 ? 2.6f : 3.4f);
        }
        c.restore();
    }

    private static void upper(Path path, float f, float b, float x0, int k) {
        float u = k / 21f, z = sin(u * Math.PI);
        float w = z * (9 + 6 * sin(f + 4 * u));
        float x = 226 - 95 * u + 7 * z + 9 * b;
        float y = -124 + 41 * u + 11 * b + w;
        path.moveTo(5 + 47 * u, -5 - 41 * u);
        path.cubicTo(32 + 29 * u, -129 + 58 * u - w,
                156 - 61 * u, -141 + 56 * u + w + 12 * b, x, y);
        path.cubicTo(x - 25 + 4 * u, y + 33 - 19 * u,
                222 - 82 * u + x0, -53 - 11 * u + 8 * b, 143 - 41 * u, -37 - 20 * u + 7 * b);
        path.cubicTo(83 - 10 * u, -25 - 41 * u + x0 - w,
                53 + 24 * u, -44 - 7 * u + w, 5 + 47 * u, -5 - 41 * u);
    }

    private static void lower(Path path, float f, float b, float x0, int k) {
        float u = k / 13f, w = sin(u * Math.PI) * (9 + 5 * sin(f + 4 * u));
        float x = 165 - 63 * u + x0, y = 44 - 19 * u + 6 * b;
        path.moveTo(8 + 50 * u, 1 + 19 * u);
        path.cubicTo(48 + 22 * u, -34 + 42 * u - w,
                x + 43 - 22 * u, -39 + 52 * u + w, x, y);
        path.cubicTo(x - 58 + 42 * u, 130 - 82 * u + 5 * b,
                77 + w - 2 * u, 23 + 4 * u - w, 8 + 50 * u, 1 + 19 * u);
    }
}
