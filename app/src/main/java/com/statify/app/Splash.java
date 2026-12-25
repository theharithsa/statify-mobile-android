package com.statify.app;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Start in the system splash position, then lift the wings to make room for the name. */
final class Splash extends FrameLayout {
    private final Drawable wings, glow;
    private final float density;
    private final ValueAnimator timeline = ValueAnimator.ofFloat(0f, 1f);
    private float lift;

    Splash(MainActivity a) {
        super(a);
        setWillNotDraw(false);
        setBackgroundColor(0xff070707);
        setClickable(true);
        density = getResources().getDisplayMetrics().density;
        int ink = 0xfffdfaf4;
        wings = Mark.artwork(a, ink);
        glow = androidx.core.content.ContextCompat.getDrawable(a,R.drawable.wing_glow);
        TextView title = a.type("Statify", 38, ink, true);
        title.setTranslationY(42 * density);
        addView(title, new LayoutParams(-2, -2, Gravity.CENTER));
        boolean moving = a.motion();
        if (moving) {
            title.setAlpha(0);
            timeline.setInterpolator(new LinearInterpolator());
            timeline.setDuration(1050);
            timeline.addUpdateListener(v -> {
                float t = (float)v.getAnimatedValue();
                lift = Surface.EASE.getInterpolation(Math.min(1f, t * 1.28f));
                float reveal = Surface.EASE.getInterpolation(Math.max(0f, (t - .28f) / .72f));
                title.setAlpha(reveal);
                title.setTranslationY((42 + 12 * (1 - reveal)) * density);
                invalidate();
            });
            timeline.start();
        } else lift = 1;
        postDelayed(() -> {
            if (moving) animate().alpha(0).setDuration(230).withEndAction(this::dismiss);
            else dismiss();
        }, moving ? 1140 : 250);
        setOnClickListener(v -> dismiss());
    }

    private void dismiss() {
        if (getParent() instanceof ViewGroup) ((ViewGroup)getParent()).removeView(this);
    }

    @Override protected void onDetachedFromWindow() {
        timeline.cancel();
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        float x = getWidth() / 2f;
        float y = getHeight() / 2f - 32 * density * lift;
        int radius = Math.round(158 * density);
        glow.setBounds(Math.round(x) - radius, Math.round(y) - radius,
                Math.round(x) + radius, Math.round(y) + radius);
        glow.setAlpha(Math.round(255 * lift));
        glow.draw(canvas);
        Mark.draw(wings, canvas, x, y, 156 * density);
    }
}
