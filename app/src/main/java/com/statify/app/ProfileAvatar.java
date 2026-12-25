package com.statify.app;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import com.google.android.gms.tasks.Task;

/** Circular Google photo or a single initial. The header keeps a full 48 dp touch target. */
final class ProfileAvatar extends View {
    private final LiveClient client;
    private final String reader;
    private final String initial;
    private final Drawable fallback;
    private final int fill, ink, border;
    private final float radius;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private BitmapShader portrait;

    ProfileAvatar(MainActivity host, boolean header) {
        super(host);
        client = host.live.client;
        reader = client.uid();
        String name = client.name().trim();
        initial = name.isEmpty() || name.equals("Your account") ? "" :
                new String(Character.toChars(Character.toUpperCase(name.codePointAt(0))));
        fallback = initial.isEmpty() ? Mark.artwork(host,host.INK) : null;
        radius = host.dp(header ? 14 : 37);
        fill = host.dark ? 0xff382a17 : 0xffffedc8;
        ink = host.dark ? 0xffffd686 : 0xff6b480a;
        border = host.dark ? 0x66ffdf9d : 0x33805914;
        paint.setTypeface(host.display);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(radius);
        setImportantForAutofill(IMPORTANT_FOR_AUTOFILL_NO);
        if (Build.VERSION.SDK_INT >= 30) setImportantForContentCapture(IMPORTANT_FOR_CONTENT_CAPTURE_NO);
        if (header) setContentDescription("Profile");
        else setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        if (isClickable()) info.setClassName(Button.class.getName());
    }

    private boolean current() {
        return client.active() && reader.equals(client.uid());
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (!current()) return;
        Task<Bitmap> image = client.profilePhoto();
        if (image.isSuccessful()) display(image.getResult());
        else image.addOnSuccessListener(this::display);
    }

    private void display(Bitmap bitmap) {
        if (bitmap == null || !isAttachedToWindow() || !current()) return;
        float scale = radius * 2 / Math.min(bitmap.getWidth(), bitmap.getHeight());
        Matrix crop = new Matrix();
        crop.setScale(scale, scale);
        crop.postTranslate(-bitmap.getWidth()*scale/2, -bitmap.getHeight()*scale/2);
        portrait = new BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        portrait.setLocalMatrix(crop);
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        int checkpoint = canvas.save();
        canvas.translate(getWidth()/2f, getHeight()/2f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(fill);
        canvas.drawCircle(0,0,radius,paint);
        if (current()) {
            if (portrait == null && fallback != null) {
                Mark.draw(fallback,canvas,0,0,radius*1.5f);
            } else if (portrait == null) {
                paint.setColor(ink);
                canvas.drawText(initial,0,-(paint.ascent()+paint.descent())/2,paint);
            } else {
                paint.setColor(0xffffffff);
                paint.setShader(portrait);
                canvas.drawCircle(0,0,radius,paint);
                paint.setShader(null);
            }
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(getResources().getDisplayMetrics().density);
        paint.setColor(border);
        canvas.drawCircle(0,0,radius,paint);
        canvas.restoreToCount(checkpoint);
    }

    @Override protected void onDetachedFromWindow() {
        portrait = null;
        super.onDetachedFromWindow();
    }
}
