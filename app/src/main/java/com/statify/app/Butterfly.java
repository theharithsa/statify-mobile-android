package com.statify.app;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import java.util.Random;

/** Native contours from the motion study. Orbit owns the clock, visibility and reduced motion. */
final class Butterfly {
    private static final float WIDTH = 550f, HEIGHT = WIDTH * 2f / 3f;
    private static final double TURN = Math.PI * 2;
    private final Path path = new Path();
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dust = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] stars = new float[46 * 4];
    private double cycles;
    private float previous;

    Butterfly(boolean dark) {
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeWidth(1.25f);
        ink.setStrokeCap(Paint.Cap.ROUND);
        ink.setStrokeJoin(Paint.Join.ROUND);
        ink.setColor(dark ? 0xffffe7ad : 0xff221d16);
        dust.setColor(dark ? 0xfffdfaf4 : 0xff72531c);
        halo.setShader(new RadialGradient(0, 0, 186,
                dark ? 0x25ffcf6b : 0x20ffce66, 0x00ffcf6b, Shader.TileMode.CLAMP));
        path.incReserve(220);
        // Repeatable positions keep the still image stable across themes and relayouts.
        Random random = new Random(0x53544154L);
        for (int i = 0; i < stars.length; i += 4) {
            stars[i] = random.nextFloat() * WIDTH;
            stars[i + 1] = random.nextFloat() * HEIGHT * .85f;
            stars[i + 2] = random.nextFloat() * 6;
            stars[i + 3] = .5f + random.nextFloat();
        }
    }

    void draw(Canvas c, float width, float height, float phaseRadians) {
        if (width <= 0 || height <= 0) return;
        // The body and stars have different periods. Unwrap Orbit's phase so neither jumps.
        if (previous - phaseRadians > Math.PI) cycles += TURN;
        previous = phaseRadians;
        double time = (cycles + phaseRadians) / 1.05;
        float scale = Math.min(width / WIDTH, height / HEIGHT);
        c.save();
        c.translate((width - WIDTH * scale) / 2, (height - HEIGHT * scale) / 2);
        c.scale(scale, scale);
        c.clipRect(0, 0, WIDTH, HEIGHT);
        for (int i = 0; i < stars.length; i += 4) {
            float speed = stars[i + 3];
            float y = (float) ((stars[i + 1] - time * 2.2 * speed) % HEIGHT);
            if (y < 0) y += HEIGHT;
            double pulse = Math.abs(Math.sin(time * .5 * speed + stars[i + 2]));
            float fade = Math.min(1f, Math.min(y, HEIGHT - y) / 24);
            dust.setAlpha(Math.round((float) (255 * (.16 + .3 * pulse)) * fade));
            c.drawCircle(stars[i], y, speed * 1.45f, dust);
        }
        c.translate(275 + 5 * sin(time * .5), 206 - 7 * sin(time * .95));
        c.drawCircle(0, 0, 186, halo);
        wing(c, -1, phaseRadians);
        wing(c, 1, phaseRadians);
        c.restore();
    }

    private static float sin(double value) { return (float) Math.sin(value); }

    private void wing(Canvas c, int side, float phase) {
        float f = phase + side * .16f;
        float b = sin(f) + .28f * sin(2 * f - .55);
        float x0 = sin(f - .95) * 8;
        c.save();
        c.scale(side, 1);
        c.rotate((float) Math.toDegrees(.08 * side + .067 * b));
        c.scale(.925f + .083f * (float) Math.cos(f + .25), 1);

        path.rewind();
        for (int k = 0; k < 22; k++) {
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
        c.drawPath(path, ink);

        path.rewind();
        for (int k = 0; k < 14; k++) {
            float u = k / 13f, w = sin(u * Math.PI) * (9 + 5 * sin(f + 4 * u));
            float x = 165 - 63 * u + x0, y = 44 - 19 * u + 6 * b;
            path.moveTo(8 + 50 * u, 1 + 19 * u);
            path.cubicTo(48 + 22 * u, -34 + 42 * u - w,
                    x + 43 - 22 * u, -39 + 52 * u + w, x, y);
            path.cubicTo(x - 58 + 42 * u, 130 - 82 * u + 5 * b,
                    77 + w - 2 * u, 23 + 4 * u - w, 8 + 50 * u, 1 + 19 * u);
        }
        c.drawPath(path, ink);

        path.rewind();
        path.moveTo(1, -12);
        path.quadTo(5, -54, 20 + 3 * b, -70 + .6f * x0);
        c.drawPath(path, ink);
        c.restore();
    }
}
