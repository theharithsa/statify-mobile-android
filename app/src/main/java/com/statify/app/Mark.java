package com.statify.app;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import androidx.core.graphics.PathParser;

/** Shared artwork for the splash, navigation and exported images. */
final class Mark extends View {
    private static final Path SYMBOL = PathParser.createPathFromPathData("M48 57 C38 38 14 52 14 20 Q14 10 10 4 C37 9 55 26 48 57Z M53 55 C57 30 74 18 96 20 C88 28 92 45 72 47 Q60 49 53 55Z M46 60 C27 48 6 55 10 68 C17 83 33 60 46 60Z M42 76 Q50 68 53 59 C69 50 77 67 61 74 Q52 78 42 76Z M22 73 C-5 91 94 92 73 70 C116 96 0 106 11 80 Q14 76 22 73Z");
    static { SYMBOL.setFillType(Path.FillType.EVEN_ODD); }

    private final int color;
    Mark(Context context, int ink) {
        super(context);
        color = ink;
    }

    static void draw(Canvas canvas, float cx, float cy, float sizePx, int color) {
        Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
        ink.setColor(color);
        canvas.save();
        canvas.translate(cx-sizePx/2, cy-sizePx/2);
        canvas.scale(sizePx/100, sizePx/100);
        canvas.drawPath(SYMBOL, ink);
        canvas.restore();
    }

    @Override protected void onDraw(Canvas c) {
        draw(c,getWidth()/2f,getHeight()/2f,Math.min(getWidth(),getHeight()),color);
    }
}
