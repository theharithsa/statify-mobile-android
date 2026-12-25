package com.statify.app;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.text.LineBreaker;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Layout;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.FileProvider;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.UUID;

/** Native card editor. Export a thought or an attributed public summary. Never attach private writing. */
public final class ThoughtShare extends ComponentActivity {
    public static final class Images extends FileProvider {}

    private static final String PNG = "image/png";
    private static final int WIDTH = 1080;
    private static final int[] HEIGHT = {1920, 1350, 1080};
    private static final String[] LABEL = {"Story", "Portrait", "Square"};
    private static final String[] RATIO = {"9:16", "4:5", "1:1"};
    private final TextView[] tabs = new TextView[HEIGHT.length];
    private int format, slot, ink, paper, soft;
    private boolean inverted;
    private String thought, source;
    private ImageView preview;
    private TextView caption;
    private LinearLayout page, actions;
    private Bitmap selectedImage;
    private Typeface body, display;
    private final ActivityResultLauncher<String> chooseFile = registerForActivityResult(
            new ActivityResultContracts.CreateDocument(PNG), uri -> {
                if (uri != null) export(false, uri);
            });

    public static void open(Activity activity, String thought, int slot, boolean dark) {
        activity.startActivity(new Intent(activity, ThoughtShare.class)
                .putExtra("thought", thought).putExtra("slot", slot).putExtra("dark", dark));
    }

    static void openGoodThing(Activity activity, GoodThing item, boolean dark) {
        activity.startActivity(new Intent(activity, ThoughtShare.class)
                .putExtra("thought",item.title+"\n"+item.text).putExtra("source",item.source)
                .putExtra("slot",1).putExtra("dark",dark));
    }

    private String shareTitle() { return source == null ? "Share thought" : "Share good thing"; }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        thought = getIntent().getStringExtra("thought");
        if (thought == null || thought.trim().isEmpty()) { finish(); return; }
        source = getIntent().getStringExtra("source");
        slot = getIntent().getIntExtra("slot", 0);
        boolean dark = getIntent().getBooleanExtra("dark", false);
        format = state == null ? 0 : state.getInt("format");
        inverted = state == null ? dark : state.getBoolean("inverted");
        ink = dark ? Color.WHITE : Color.BLACK;
        paper = dark ? Color.BLACK : Color.WHITE;
        soft = dark ? 0xff202020 : 0xfff1f1f1;
        body = getResources().getFont(R.font.body);
        display = getResources().getFont(R.font.display);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(!dark);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightNavigationBars(!dark);

        ScrollView root = new ScrollView(this);
        root.setFillViewport(true);
        root.setBackgroundColor(paper);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.setPadding(dp(16), dp(6), dp(16), dp(16));
        root.addView(page);

        LinearLayout header = row(12);
        TextView close = text("×", 30, false);
        close.setContentDescription("Close");
        close.setOnClickListener(v -> finish());
        header.addView(close, dp(48), -2);
        TextView title = text(shareTitle(), 19, true);
        title.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        header.addView(title, column(0));
        TextView invert = text("Invert", 15, true);
        invert.setMinWidth(dp(66));
        invert.setOnClickListener(v -> { inverted = !inverted; refresh(true); });
        header.addView(invert);

        preview = new ImageView(this);
        preview.setContentDescription(source == null ? thought : thought+"\n"+GoodThing.BYLINE+
                "\nOriginal source · "+source+("NASA".equals(source)?"\n"+GoodThing.DISCLAIMER:""));
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setMinimumHeight(dp(210));
        preview.setPadding(dp(14), dp(14), dp(14), dp(14));
        rounded(preview, soft, 22);
        page.addView(preview, new LinearLayout.LayoutParams(-1, -2, 1));
        // Allow short displays to scroll past the artwork without hiding the actions.
        preview.setAdjustViewBounds(true);
        preview.setMaxHeight(dp(210));
        caption = text("", 13, false);
        caption.setTextColor(dark ? 0xffbbbbbb : 0xff606060);
        page.addView(caption);

        LinearLayout formats = row(16);
        for (int i = 0; i < HEIGHT.length; i++) {
            int index = i;
            TextView tab = text(LABEL[i] + "\n" + RATIO[i], 14, true);
            tab.setPadding(0, dp(9), 0, dp(9));
            tab.setOnClickListener(v -> { format = index; refresh(true); });
            formats.addView(tab, column(3));
            tabs[i] = tab;
        }
        actions = row(0);
        TextView save = text("Save image", 16, true);
        rounded(save, soft, 26);
        save.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 29) export(false, null);
            else chooseFile.launch(filename());
        });
        actions.addView(save, column(3));
        TextView share = text("Share", 16, true);
        share.setTextColor(paper);
        rounded(share, ink, 26);
        share.setOnClickListener(v -> export(true, null));
        actions.addView(share, column(3));
        setContentView(root);
        refresh(false);
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("format", format);
        state.putBoolean("inverted", inverted);
        super.onSaveInstanceState(state);
    }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private LinearLayout.LayoutParams column(int margin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.setMargins(dp(margin), 0, dp(margin), 0);
        return p;
    }

    private LinearLayout row(int bottom) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 0, 0, dp(bottom));
        page.addView(row, -1, -2);
        return row;
    }

    private TextView text(String label, int size, boolean heavy) {
        TextView view = new TextView(this);
        view.setTypeface(heavy ? display : body);
        view.setText(label);
        view.setTextColor(ink);
        view.setTextSize(size);
        view.setMinHeight(dp(50));
        view.setGravity(Gravity.CENTER);
        return view;
    }

    private void rounded(View view, int color, int radius) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(radius));
        view.setBackground(background);
    }

    private void refresh(boolean animate) {
        for (int i = 0; i < tabs.length; i++) {
            boolean active = i == format;
            tabs[i].setSelected(active);
            tabs[i].setTextColor(active ? paper : ink);
            rounded(tabs[i], active ? ink : soft, 16);
        }
        String dimensions = WIDTH + " × " + HEIGHT[format] + " px   ·   PNG";
        caption.setText(dimensions);
        selectedImage = render(this, thought, slot, inverted, HEIGHT[format],source);
        preview.setImageBitmap(selectedImage);
        if (animate && ValueAnimator.areAnimatorsEnabled()) {
            preview.animate().cancel();
            preview.setScaleX(.97f);
            preview.setScaleY(.97f);
            preview.animate().scaleX(1).scaleY(1).setDuration(180);
        }
    }

    static Bitmap render(Context context, String thought, int slot, boolean dark, int height) {
        return render(context,thought,slot,dark,height,null);
    }

    static Bitmap render(Context context,String thought,int slot,boolean dark,int height,String source) {
        Bitmap card = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(card);
        int color = dark ? Color.WHITE : Color.BLACK;
        canvas.drawColor(dark ? Color.BLACK : Color.WHITE);
        TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(context.getResources().getFont(R.font.display));
        paint.setColor(color);
        paint.setLetterSpacing(-.04f);
        boolean daily = source != null;
        Orbit.drawStill(canvas, WIDTH / 2f, height * (daily ? .212f : .294f),
                height * (daily ? .16f : .262f), slot, color);

        // The daily title and summary share a single fit calculation, at different sizes.
        SpannableString copy = new SpannableString(thought);
        int split = thought.indexOf('\n');
        if (daily && split > 0) {
            paint.setTypeface(context.getResources().getFont(R.font.body));
            paint.setLetterSpacing(-.018f);
            copy.setSpan(new RelativeSizeSpan(1.18f),0,split,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            copy.setSpan(new StyleSpan(Typeface.BOLD),0,split,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        StaticLayout layout;
        int size = height == WIDTH ? 75 : 84;
        do {
            paint.setTextSize(size);
            StaticLayout.Builder lines = StaticLayout.Builder.obtain(copy, 0, copy.length(), paint, 880)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(false);
            if (Build.VERSION.SDK_INT >= 29) lines.setBreakStrategy(LineBreaker.BREAK_STRATEGY_BALANCED);
            layout = lines.build();
            size -= 3;
        } while (layout.getHeight() > height * (daily ? .34f : .33f) && size > 12);
        canvas.save();
        canvas.translate(100, (height * (daily ? .49f : .61f)) - layout.getHeight() / 2f);
        layout.draw(canvas);
        canvas.restore();

        if (daily) {
            paint.setTypeface(context.getResources().getFont(R.font.body));
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setLetterSpacing(0);
            paint.setTextSize(28);
            canvas.drawText("Original source · " + source, WIDTH / 2f, height * .705f, paint);
            paint.setTextSize(24);
            canvas.drawText(GoodThing.BYLINE, WIDTH / 2f, height * .74f, paint);
            if("NASA".equals(source))canvas.drawText(GoodThing.DISCLAIMER, WIDTH / 2f, height * .775f, paint);
            paint.setTypeface(context.getResources().getFont(R.font.display));
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setLetterSpacing(-.04f);
        }
        paint.setTextSize(48);
        float wordWidth = paint.measureText("Statify");
        float y = height * .851f;
        float x = (WIDTH - wordWidth - 88) / 2f;
        canvas.drawText("Statify", x + 88, y + 16, paint);
        Mark.draw(Mark.artwork(context, color), canvas, x + 36, y, 72);
        return card;
    }

    private static String filename() { return "Statify-" + UUID.randomUUID() + ".png"; }

    private void export(boolean share, Uri destination) {
        // Keep the bytes identical to the selected preview, even if the format changes.
        Bitmap image = selectedImage;
        if (!actions.isEnabled()) return;
        enableActions(false);
        new Thread(() -> {
            Uri output = null;
            try {
                if (share) output = cache(image);
                else if (destination != null) write(image, getContentResolver().openOutputStream(destination));
                else if (Build.VERSION.SDK_INT >= 29) saveToPictures(image);
            } catch (IOException | RuntimeException failure) {
                runOnUiThread(() -> complete(false, null));
                return;
            }
            Uri card = output;
            runOnUiThread(() -> complete(true, card));
        }, "Statify image export").start();
    }

    private void enableActions(boolean enabled) {
        actions.setEnabled(enabled);
        actions.setAlpha(enabled ? 1 : .5f);
        for (int i = 0; i < actions.getChildCount(); i++) actions.getChildAt(i).setEnabled(enabled);
    }

    private void complete(boolean ok, Uri card) {
        if (isFinishing() || isDestroyed()) return;
        enableActions(true);
        if (card != null) {
            Intent send = new Intent(Intent.ACTION_SEND).setType(PNG)
                    .putExtra(Intent.EXTRA_STREAM, card)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            send.setClipData(ClipData.newUri(getContentResolver(), "Statify", card));
            try {
                startActivity(Intent.createChooser(send, shareTitle()));
                return;
            } catch (ActivityNotFoundException unavailable) { ok = false; }
        }
        Toast.makeText(this, ok ? "Image saved" : "Couldn’t export image. Try again.", Toast.LENGTH_SHORT).show();
    }

    private Uri cache(Bitmap image) throws IOException {
        File folder = new File(getCacheDir(), "thoughts");
        if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("No cache");
        File[] previous = folder.listFiles();
        long cutoff = System.currentTimeMillis() - 86_400_000L;
        if (previous != null) for (File file : previous) {
            if (file.lastModified() < cutoff) file.delete();
        }
        File file = new File(folder, filename());
        write(image, new FileOutputStream(file));
        return FileProvider.getUriForFile(this, getPackageName() + ".thoughts", file);
    }

    @androidx.annotation.RequiresApi(29)
    private void saveToPictures(Bitmap image) throws IOException {
        ContentResolver resolver = getContentResolver();
        ContentValues fields = new ContentValues();
        fields.put(MediaStore.Images.Media.DISPLAY_NAME, filename());
        fields.put(MediaStore.Images.Media.MIME_TYPE, PNG);
        fields.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Statify");
        fields.put(MediaStore.Images.Media.IS_PENDING, 1);
        Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, fields);
        if (uri == null) throw new IOException("Unable to create image");
        try {
            write(image, resolver.openOutputStream(uri));
            fields.clear();
            fields.put(MediaStore.Images.Media.IS_PENDING, 0);
            if (resolver.update(uri, fields, null, null) != 1) throw new IOException("Unable to publish image");
        } catch (IOException | RuntimeException failure) {
            resolver.delete(uri, null, null);
            throw failure;
        }
    }

    private static void write(Bitmap image, OutputStream stream) throws IOException {
        if (stream == null) throw new IOException("No output");
        try (OutputStream out = stream) {
            if (!image.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new IOException("PNG encoding failed");
        }
    }
}
