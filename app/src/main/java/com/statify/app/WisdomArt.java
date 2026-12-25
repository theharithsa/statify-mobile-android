package com.statify.app;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;

import androidx.core.graphics.PathParser;

import java.util.ArrayList;

/**
 * The reading and writing drawings use the study's 300 × 260 coordinates. The reader owns
 * the opening clock, so it can also scrub the drawing backwards on dismissal.
 * Only a single detail has an independent, visible-at-rest animation.
 */
final class WisdomArt extends View {
    private static final int START_MS = 350, STEP_MS = 120, LINE_MS = 1900;
    private static final int LIGHT_MS = 1500, FADE_MS = 1400;
    static final int DURATION_MS = START_MS + 14 * STEP_MS + LINE_MS;
    private static final PathInterpolator FADE = new PathInterpolator(.25f, .1f, .25f, 1f);
    private static final String FLAME = "M0 0C-24-26-4-50 0-86C6-50 24-26 0 0Z";

    private enum Detail { FLOAT, SWAY, PULSE, TURN, STARS }

    static String storyKey(GoodThing story) {
        if ("nature".equals(story.interest)) return "tree";
        if ("people".equals(story.interest)) return "web";
        // The scale caption only applies to the approved Roman telescope story.
        return "jan27-roman".equals(story.id) && story.text.contains("300 million") ? "roman" : "stars";
    }

    private static final int STAR_START = 500, STAR_STEP = 7, STAR_FADE = 700;
    private float[] stars;
    private void buildStars(int count) {
        detail = Detail.STARS;
        stars = new float[3 * count];
        // Allocate and place stars once. The two paths are reused for the slow idle turn.
        for (int i = 0; i < count; i++) {
            double angle = (i + 1) * 2.39996;
            double distance = 7.4 * Math.sqrt(i * 300.0 / count);
            double value = (i * 7919 % 100) / 100.0;
            float x = stars[i*3] = 150 + (float) (1.12 * distance * Math.cos(angle));
            float y = stars[i*3+1] = 130 + (float) (.82 * distance * Math.sin(angle));
            float radius = stars[i*3+2] = (float) (.7 + value * value * 2);
            (i % 11 == 4 ? movingLight : lights).addCircle(x, y, radius, Path.Direction.CW);
        }
    }

    private void drawStars(Canvas canvas, int ms, int ink, int gold, float turn) {
        paint.setStyle(Paint.Style.FILL);
        canvas.rotate(360 * turn, 150, 130);
        if (ms >= STAR_START + STAR_STEP * (stars.length / 3 - 1) + STAR_FADE) {
            paint.setColor(ink);
            canvas.drawPath(lights, paint);
            paint.setColor(gold);
            canvas.drawPath(movingLight, paint);
            return;
        }
        for (int i = 0; i < stars.length / 3; i++) {
            int elapsed = ms - STAR_START - i * STAR_STEP;
            if (elapsed <= 0) break;
            paint.setColor(i % 11 == 4 ? gold : ink);
            paint.setAlpha(Math.round(255 * FADE.getInterpolation(Math.min(1, elapsed / (float) STAR_FADE))));
            canvas.drawCircle(stars[i*3], stars[i*3+1], stars[i*3+2], paint);
        }
    }

    private static final class Stroke {
        final Path path;
        final int start;
        final boolean gold;
        final float length;

        Stroke(Path path, int step, boolean gold, PathMeasure measure) {
            this.path = path;
            this.start = START_MS + step * STEP_MS;
            this.gold = gold;
            // A branch, stand or reflection may have several disjoint pen strokes.
            measure.setPath(path, false);
            float total = 0;
            do { total += measure.getLength(); } while (measure.nextContour());
            length = total;
        }
    }

    private final Surface host;
    private final boolean thumbnail;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ArrayList<Stroke> lines = new ArrayList<>();
    private final PathMeasure measure = new PathMeasure();
    private final Path segment = new Path();
    private final Path lights = new Path();
    private final Path movingLight = new Path();
    private final Rect visibleArea = new Rect();
    private final ViewTreeObserver.OnScrollChangedListener viewport = this::updatePlayback;
    private Path horizon, nodeHoles;
    private int nodeStart, turnStart;
    private float pivotX, pivotY;
    private Detail detail = Detail.FLOAT;

    private int elapsed;
    private boolean resting, visible;
    private ValueAnimator idle;
    private float phase;

    WisdomArt(Surface host, String artKey, boolean thumbnail) {
        super(host);
        this.host = host;
        this.thumbnail = thumbnail;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        build(artKey);
        elapsed = thumbnail ? DURATION_MS : 0;
    }

    void seek(long elapsedMs) {
        if (thumbnail) return;
        int next = (int) Math.max(0L, Math.min(DURATION_MS, elapsedMs));
        if (next == elapsed) return;
        boolean boundary = elapsed == DURATION_MS || next == DURATION_MS;
        elapsed = next;
        if (boundary) updatePlayback();
        if (elapsed == 0) phase = 0;
        invalidate();
    }

    void rest(boolean active) {
        if (thumbnail) return;
        resting = active;
        updatePlayback();
    }

    private void updatePlayback() {
        if (thumbnail) return;
        if (!resting || elapsed < DURATION_MS || !visible || !isAttachedToWindow()
                || !hasWindowFocus() || !host.motion() || !getLocalVisibleRect(visibleArea)) {
            if (idle != null) {
                idle.cancel();
                idle = null;
            }
            return;
        }
        if (idle != null) return;
        idle = ValueAnimator.ofFloat(0f, 1f);
        idle.setDuration(detail == Detail.STARS ? 90000 :
                detail == Detail.TURN ? 70000 : detail == Detail.SWAY ? 7200 : 12000);
        idle.setInterpolator(new LinearInterpolator());
        idle.setRepeatCount(ValueAnimator.INFINITE);
        idle.addUpdateListener(animator -> {
            if (!host.motion()) {
                updatePlayback();
                invalidate();
                return;
            }
            phase = animator.getAnimatedFraction();
            invalidate();
        });
        idle.setCurrentFraction(phase);
        idle.start();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (!thumbnail) getViewTreeObserver().addOnScrollChangedListener(viewport);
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

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updatePlayback();
    }

    @Override protected void onDetachedFromWindow() {
        visible = false;
        if (!thumbnail) getViewTreeObserver().removeOnScrollChangedListener(viewport);
        updatePlayback();
        super.onDetachedFromWindow();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int horizontal = getPaddingLeft() + getPaddingRight();
        int vertical = getPaddingTop() + getPaddingBottom();
        int width = resolveSize(host.dp(thumbnail ? 96 : 346) + horizontal, widthSpec);
        int height = Math.round(Math.max(0, width - horizontal) * 260f / 300f);
        setMeasuredDimension(width, resolveSize(height + vertical, heightSpec));
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        boolean animate = !thumbnail && host.motion();
        int time = animate ? elapsed : DURATION_MS;
        if (time <= START_MS) return;
        float width = getWidth() - getPaddingLeft() - getPaddingRight();
        float height = getHeight() - getPaddingTop() - getPaddingBottom();
        // Leave space for the long side of the star field to turn through vertical.
        float scale = Math.min(width / 304f, height / (stars != null && animate ? 294f : 264f));
        if (scale <= 0) return;
        int ink = host.dark ? 0xfffdfaf4 : 0xff1c1a17;
        int gold = host.dark ? 0xffffcf6b : 0xffd2930f;
        float progress = animate ? phase : 0;
        float wave = (float) (.5 - .5 * Math.cos(progress * 2 * Math.PI));

        canvas.save();
        canvas.translate(getPaddingLeft() + width / 2, getPaddingTop() + height / 2);
        canvas.scale(scale, scale);
        canvas.translate(-150, -130);
        if (stars != null) {
            drawStars(canvas, time, ink, gold, progress);
            canvas.restore();
            return;
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(2, 1f / scale));
        // Cut out the web's hollow nodes without assuming a solid background.
        canvas.save();
        if (nodeHoles != null) canvas.clipOutPath(nodeHoles);
        for (int i = 0; i < lines.size(); i++) {
            if (nodeHoles != null && i == nodeStart) {
                canvas.restore();
                canvas.save();
            }
            if (detail == Detail.TURN && i == turnStart) canvas.rotate(360 * progress, 150, 130);
            Stroke line = lines.get(i);
            if (time <= line.start) continue;
            paint.setColor(line.gold ? gold : ink);
            if (time >= line.start + LINE_MS) {
                canvas.drawPath(line.path, paint);
            } else {
                float fraction = Surface.EASE.getInterpolation((time - line.start) / (float) LINE_MS);
                segment.rewind();
                measure.setPath(line.path, false);
                float left = fraction * line.length;
                do {
                    float length = measure.getLength();
                    measure.getSegment(0, Math.min(left, length), segment, true);
                    left -= length;
                } while (left > 0 && measure.nextContour());
                canvas.drawPath(segment, paint);
            }
        }
        canvas.restore();

        if (time > LIGHT_MS) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(gold);
            float opacity = FADE.getInterpolation(Math.min(1f, (time - LIGHT_MS) / (float) FADE_MS));
            paint.setAlpha(Math.round((detail == Detail.SWAY ? 230 : 255) * opacity));
            canvas.drawPath(lights, paint);
            // Only the rising sun is masked by the hill. The rest stays transparent.
            if (horizon != null) canvas.clipOutPath(horizon);
            switch (detail) {
                case FLOAT: canvas.translate(0, -9 * wave); break;
                case SWAY: canvas.scale(1 - .045f * wave, 1 + .05f * wave, pivotX, pivotY); break;
                case PULSE: canvas.scale(1 + .1f * wave, 1 + .1f * wave, pivotX, pivotY); break;
                case TURN: break;
            }
            canvas.drawPath(movingLight, paint);
        }
        canvas.restore();
    }

    private void line(String data, int step) {
        line(PathParser.createPathFromPathData(data), step, false);
    }

    private void line(Path path, int step, boolean gold) {
        lines.add(new Stroke(path, step, gold, measure));
    }

    private void light(float x, float y, float radius) {
        pivotX = x;
        pivotY = y;
        movingLight.addCircle(x, y, radius, Path.Direction.CW);
    }

    private void flame(int x, int y, float size, boolean moves) {
        Matrix place = new Matrix();
        place.setScale(size, size);
        place.postTranslate(x, y);
        (moves ? movingLight : lights).addPath(PathParser.createPathFromPathData(FLAME), place);
        if (moves) {
            detail = Detail.SWAY;
            pivotX = x;
            pivotY = y;
        }
    }

    private static float x(int radius, int eighth) {
        return Math.round((150 + radius * Math.cos(eighth * Math.PI / 4)) * 10) / 10f;
    }

    private static float y(int radius, int eighth) {
        return Math.round((130 + radius * Math.sin(eighth * Math.PI / 4)) * 10) / 10f;
    }

    private void build(String key) {
        switch (key) {
            case "roman":
                buildStars(300);
                break;
            case "stars":
                buildStars(90);
                break;
            case "write":
                line("M48 236C110 196 150 140 246 34C160 48 92 104 88 196", 0);
                line("M88 196C132 150 176 110 222 66", 2);
                line("M100 168L150 160M116 138L172 128M140 108L196 98", 3);
                line(PathParser.createPathFromPathData("M120 236q14 -12 28 0t28 0t28 0t28 0"), 5, true);
                break;
            case "lamp":
                line("M62 236V126A88 88 0 0 1 238 126V236", 0);
                line("M78 236V128A72 72 0 0 1 222 128V236", 1);
                line("M98 196Q150 252 202 196Q150 212 98 196ZM132 230L126 240H174L168 230", 2);
                flame(150, 200, 1, true);
                for (int i = 0; i < 4; i++) {
                    int h = 84 + 36 * i;
                    Path wind = new Path();
                    wind.moveTo(2, h);
                    wind.cubicTo(24, h - 12, 32, h + 14, 54, h);
                    line(wind, i, false);
                    wind = new Path();
                    wind.moveTo(246, h);
                    wind.cubicTo(268, h - 12, 276, h + 14, 298, h);
                    line(wind, i + 2, false);
                }
                break;
            case "star":
                detail = Detail.TURN;
                for (int i = 0; i < 5; i++) {
                    int r = 26 + i * 24;
                    if (i == 4) turnStart = lines.size();
                    for (int offset = 0; offset < 2; offset++) {
                        Path square = new Path();
                        square.moveTo(x(r, offset), y(r, offset));
                        for (int j = 2; j < 8; j += 2) {
                            square.lineTo(x(r, offset + j), y(r, offset + j));
                        }
                        square.close();
                        line(square, i * 2 + offset, i == 4 && offset == 1);
                    }
                }
                lights.addCircle(150, 130, 11, Path.Direction.CW);
                break;
            case "tree":
                line("M10 232C80 220 200 240 290 226", 0);
                line("M168 230C174 196 162 178 168 148M168 178L140 152M168 166L198 138", 1);
                line("M168 150C120 164 92 128 118 104C104 70 146 46 170 62"
                        + "C196 38 244 60 232 98C258 124 222 162 168 150Z", 2);
                line(PathParser.createPathFromPathData("M92 230C76 230 72 206 88 198C96 194 108 194 114 200"
                        + "C128 212 118 230 92 230ZM92 197L88 186M106 196L112 185M88 186L112 185"), 4, true);
                light(196, 98, 6);
                lights.addCircle(140, 92, 4, Path.Direction.CW);
                lights.addCircle(168, 122, 5, Path.Direction.CW);
                break;
            case "fire":
                line("M88 176H212C208 208 184 218 150 218C116 218 92 208 88 176Z", 0);
                line("M150 218V236M116 240H184M102 188H198", 2);
                flame(118, 174, .86f, false);
                flame(150, 174, 1.3f, true);
                flame(182, 174, .86f, false);
                break;
            case "web":
                detail = Detail.PULSE;
                nodeHoles = new Path();
                for (int i = 0; i < 8; i++) {
                    for (int k = 0; k < 3; k++) {
                        Path chord = new Path();
                        chord.moveTo(x(96, i), y(96, i));
                        chord.lineTo(x(96, i + k + 1), y(96, i + k + 1));
                        line(chord, i + k, k == 1 && i % 2 == 1);
                    }
                }
                nodeStart = lines.size();
                for (int i = 0; i < 8; i++) {
                    float cx = x(96, i), cy = y(96, i);
                    if (i % 2 == 0) {
                        Path circle = new Path();
                        circle.addCircle(cx, cy, 13, Path.Direction.CW);
                        nodeHoles.addPath(circle);
                        line(circle, i, false);
                    } else if (i == 7) {
                        light(cx, cy, 8);
                    } else {
                        lights.addCircle(cx, cy, 8, Path.Direction.CW);
                    }
                }
                break;
            case "lotus":
                for (int i = -3; i <= 3; i++) {
                    Path petal = new Path();
                    int tip = 84 + Math.abs(i) * 9;
                    petal.moveTo(150, 196);
                    petal.cubicTo(122, 160, 132, 112, 150, tip);
                    petal.cubicTo(168, 112, 178, 160, 150, 196);
                    petal.close();
                    Matrix rotation = new Matrix();
                    rotation.setRotate(i * 24, 150, 196);
                    petal.transform(rotation);
                    line(petal, Math.abs(i) * 2, i == 0);
                }
                for (int i = 0; i < 3; i++) {
                    Path ripple = new Path();
                    ripple.moveTo(88 - i * 30, 212 + i * 13);
                    ripple.quadTo(150, 226 + i * 13, 212 + i * 30, 212 + i * 13);
                    line(ripple, 6 + i, false);
                }
                light(150, 62, 7);
                break;
            case "river":
                for (int i = -4; i <= 4; i++) {
                    int source = 150 + i * 34, end = 150 + i * 2;
                    Path stream = new Path();
                    stream.moveTo(source, 26);
                    stream.cubicTo(source, 100, 150 + i * 9, 118, 150 + i * 3, 172);
                    stream.cubicTo(end, 200, end, 214, end, 240);
                    line(stream, Math.abs(i) * 2, i == 0);
                }
                light(150, 150, 9);
                break;
            case "door":
                detail = Detail.PULSE;
                light(150, 128, 15);
                for (int i = 0; i < 5; i++) {
                    int w = 24 + i * 20, base = 150 + i * 20, top = base - 30 - i * 22;
                    Path arch = new Path();
                    arch.moveTo(150 - w, base);
                    arch.lineTo(150 - w, top);
                    arch.arcTo(150 - w, top - w, 150 + w, top + w, 180, 180, false);
                    arch.lineTo(150 + w, base);
                    line(arch, 10 - i * 2, i == 0);
                }
                line("M126 150L54 230M174 150L246 230", 11);
                break;
            case "moon":
                light(150, 72, 34);
                line("M14 134H286", 0);
                for (int i = 0; i < 7; i++) {
                    int step = 23 - i;
                    String wave = "M" + (104 + i * 2) + " " + (150 + i * 13)
                            + "q" + (12 - i) + " -6 " + step + " 0t" + step + " 0t" + step + " 0t" + step + " 0";
                    line(PathParser.createPathFromPathData(wave), 2 + i, i % 2 == 0);
                }
                break;
            case "pool":
                for (int i = 0; i < 5; i++) {
                    Path basin = new Path();
                    basin.moveTo(26 + i * 22, 54 + i * 16);
                    basin.lineTo(274 - i * 22, 54 + i * 16);
                    basin.lineTo(290 - i * 26, 230 - i * 15);
                    basin.lineTo(10 + i * 26, 230 - i * 15);
                    basin.close();
                    line(basin, i * 2, false);
                }
                for (int i = 0; i < 3; i++) {
                    line(PathParser.createPathFromPathData("M132 " + (140 + i * 12) + "q9 -5 18 0t18 0"), 10 + i, true);
                }
                light(150, 104, 7);
                break;
            case "dawn":
                light(150, 150, 40);
                for (int i = 0; i < 9; i++) {
                    double angle = Math.PI + (i + .5) * Math.PI / 9;
                    float dx = (float) Math.cos(angle), dy = (float) Math.sin(angle);
                    int reach = 78 + i % 2 * 12;
                    Path ray = new Path();
                    ray.moveTo(150 + 58 * dx, 150 + 58 * dy);
                    ray.lineTo(150 + reach * dx, 150 + reach * dy);
                    line(ray, 6 + i, true);
                }
                String hill = "M0 182C60 140 110 172 160 160C210 148 250 172 300 150";
                horizon = PathParser.createPathFromPathData(hill + "V260H0Z");
                line(hill, 0);
                line("M0 218C70 186 150 214 300 190", 2);
                line("M44 250C90 230 130 236 176 222M78 238L66 222M100 233L96 214"
                        + "M124 233L130 214M146 230L160 216", 4);
                break;
            default:
                // Unknown keys are decorative. Do not misattribute another book's picture.
                break;
        }
    }
}
