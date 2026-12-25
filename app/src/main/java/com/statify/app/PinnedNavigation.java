package com.statify.app;

import android.graphics.Rect;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** A stationary 48 dp touch row with a little more space at the top of a page. */
@android.annotation.SuppressLint("ViewConstructor") // Created by Surface with its existing controls, never inflated.
final class PinnedNavigation extends FrameLayout {
    private final LinearLayout controls;
    private final View heading, separator;
    private final int extra, titleTravel;
    private final float reduction;
    private final Rect visible = new Rect();
    private int offset;
    private final boolean blendSky;
    private final ReaderSky sky;

    PinnedNavigation(Surface screen, LinearLayout controls, View heading, boolean brand, boolean overSky) {
        super(screen);
        this.controls = controls;
        this.heading = heading;
        int compact = screen.dp(48);
        extra = screen.dp(20);
        titleTravel = screen.dp(44);
        reduction = brand ? .25f : .18f;
        boolean animate = screen.motion();
        blendSky=overSky;
        sky=screen.sky;
        setBackgroundColor(screen.PAPER);
        addView(controls, -1, compact);
        separator = new View(screen);
        separator.setBackgroundColor(screen.SOFT);
        addView(separator, new LayoutParams(-1, 1, Gravity.BOTTOM));
        heading.setPivotX(0);
        heading.setPivotY(compact / 2f);

        // Keep the scroll range stable. A fixed margin protects the touch row,
        // and only the extra space scrolls away. The bar never covers the text.
        ScrollView host = screen.scroll;
        ((LayoutParams) host.getLayoutParams()).topMargin = compact;
        host.setPadding(0, extra, 0, 0);
        host.setClipToPadding(false);
        screen.content.addView(this, -1, compact + extra);
        host.setOnScrollChangeListener((v, x, y, oldX, oldY) -> update(y, animate));
        update(0, animate);
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        visible.set(0, 0, w, h - offset);
        setClipBounds(visible);
    }

    private void update(int y, boolean animate) {
        offset = Math.min(extra, Math.max(0, y));
        visible.bottom = getHeight() - offset;
        setClipBounds(visible);
        controls.setTranslationY((extra - offset) / 2f);
        separator.setTranslationY(-offset);
        separator.setAlpha((float) offset / extra);
        if(blendSky){
            getBackground().setAlpha(255*offset/extra);
            if(sky!=null)sky.header((float)offset/extra);
        }
        // Drive type directly from scroll position. There is no animation
        // queue to catch up after a fling, a reversal or a restored offset.
        float progress = Math.min(1f, Math.max(0, y) / (float) titleTravel);
        float scale = 1f - reduction * (animate ? progress * (2f - progress) : progress);
        heading.setScaleX(scale);
        heading.setScaleY(scale);
    }
}
