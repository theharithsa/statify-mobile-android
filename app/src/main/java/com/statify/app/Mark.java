package com.statify.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.view.View;

/** The same fixed wing contours serve the wordmark, launch screen and exported cards. */
final class Mark extends View {
    private final Drawable wings;

    Mark(Context context, int ink) {
        super(context);
        wings = artwork(context, ink);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    static Drawable artwork(Context context, int ink) {
        return androidx.core.content.ContextCompat.getDrawable(context,Color.luminance(ink) > .5f
                ? R.drawable.statify_wings : R.drawable.statify_wings_day);
    }

    static void draw(Drawable wings, Canvas canvas, float cx, float cy, float widthPx) {
        // Remove the adaptive icon's safe margins when placing it beside text.
        int side = Math.round(widthPx * 780f / 426f);
        int left = Math.round(cx - side / 2f);
        int top = Math.round(cy - side / 2f);
        wings.setBounds(left, top, left + side, top + side);
        wings.draw(canvas);
    }

    @Override protected void onDraw(Canvas canvas) {
        draw(wings, canvas, getWidth() / 2f, getHeight() / 2f,
                Math.min(getWidth(), getHeight()));
    }
}
