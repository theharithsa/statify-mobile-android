package com.statify.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;

import org.junit.Test;

import static org.junit.Assert.*;

/** Exercise the actual native contours without a running clock, account or screenshot. */
public class GrowthDrawingTest {
    private static final int WIDTH = 784, HEIGHT = 524;

    private static int count(Bitmap image, int colour) {
        int[] row = new int[WIDTH];
        int result = 0;
        for (int y = 0; y < HEIGHT; y++) {
            image.getPixels(row, 0, WIDTH, 0, y, WIDTH, 1);
            for (int pixel : row) if (pixel == colour) result++;
        }
        return result;
    }

    private static void draw(Bitmap image, boolean dark, int days, long elapsed, boolean trace) {
        image.eraseColor(0);
        new Butterfly(dark, days).draw(new Canvas(image), WIDTH, HEIGHT, elapsed, trace);
    }

    @Test public void firstOpenTracesAndReducedMotionShowsTheCompleteLine() {
        Bitmap image = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        try {
            draw(image, false, 1, 0, true);
            assertTrue(count(image, 0xff1c1a17) > 0);
            assertEquals(0, count(image, 0xffd2930f));
            draw(image, false, 1, 0, false);
            assertTrue(count(image, 0xffd2930f) > 0);
            draw(image, false, 1, 2500, true);
            assertTrue(count(image, 0xffd2930f) > 0);
        } finally {
            image.recycle();
        }
    }

    @Test public void allLinesStayGoldAfterSixtyEightVisitsAndTheOutlineRemains() {
        Bitmap image = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        try {
            draw(image, true, 34, 0, false);
            int one = count(image, 0xffffcf6b);
            assertTrue(one > 0);
            draw(image, true, 68, 0, false);
            int complete = count(image, 0xffffcf6b);
            assertTrue(complete > 5 * one);
            assertTrue(count(image, 0xfffdfaf4) > 0);
            draw(image, true, 69, 0, true);
            assertTrue(count(image, 0xffffcf6b) > complete / 2);
        } finally {
            image.recycle();
        }
    }
}
