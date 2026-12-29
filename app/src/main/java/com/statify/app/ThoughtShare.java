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
import android.graphics.RadialGradient;
import android.graphics.Shader;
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
    private Usage usage;
    private String reader;
    private LinearLayout formats;
    private String thought, source, skySlot;
    private SpaceScene scene;
    private ReaderCatalog.Entry subject;
    static void openEntry(MainActivity a,ReaderCatalog.Entry entry,float wave){
        a.startActivity(new Intent(a,ThoughtShare.class).putExtra("readingId",entry.id)
                .putExtra("dark",a.dark).putExtra("wave",wave));
    }
    private boolean allowed(){
        if(subject==null)return true;
        LiveClient client=LiveClient.get(this);
        ReaderCatalog.Entry current=ReaderCatalog.find(this,subject.id);
        return client.active()&&!client.ending&&reader.equals(client.uid())&&Agreement.current(client.prefs)
                &&current!=null&&current.text.equals(subject.text);
    }
    @Override protected void onResume(){
        super.onResume();
        if(!allowed())finish();
    }
    private Bitmap sky;
    private boolean rendering;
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

    static void openSpace(Activity a,SpaceFacts.Fact fact){
        a.startActivity(new Intent(a,ThoughtShare.class).putExtra("thought",fact.text)
                .putExtra("source",fact.source).putExtra("scene",fact.scene.name)
                .putExtra("skySlot",fact.slot).putExtra("factId",fact.id).putExtra("dark",true));
    }

    static void openGoodThing(Activity activity, GoodThing item, boolean dark) {
        activity.startActivity(new Intent(activity, ThoughtShare.class)
                .putExtra("thought",item.title+"\n"+item.text).putExtra("source",item.source)
                .putExtra("slot",1).putExtra("dark",dark));
    }

    private String shareTitle() { return scene!=null?"Share space fact":source == null ? "Share thought" : "Share good thing"; }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LiveClient client=LiveClient.get(this);
        reader=client.uid();
        usage=new Usage(getApplication(),client.prefs);
        thought = getIntent().getStringExtra("thought");
        if(getIntent().hasExtra("readingId")){
            subject=ReaderCatalog.find(this,getIntent().getStringExtra("readingId"));
            if(subject==null||!allowed()){finish();return;}
            thought=subject.text;
        }
        if (thought == null || thought.trim().isEmpty()) { finish(); return; }
        source = getIntent().getStringExtra("source");
        if(getIntent().hasExtra("scene")){
            scene=SpaceScene.forKey(getIntent().getStringExtra("scene"));
            skySlot=getIntent().getStringExtra("skySlot");
        }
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
        close.setOnClickListener(v -> { track(Usage.Action.SHARE_CLOSE); finish(); });
        header.addView(close, dp(48), -2);
        TextView title = text(shareTitle(), 19, true);
        title.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        header.addView(title, column(0));
        TextView invert = text("Invert", 15, true);
        invert.setMinWidth(dp(66));
        invert.setOnClickListener(v -> { track(Usage.Action.SHARE_THEME); inverted = !inverted; refresh(true); });
        header.addView(invert);

        preview = new ImageView(this);
        preview.setContentDescription(subject!=null?thought+" "+subject.credit():scene!=null?thought+" "+SpaceFacts.credit(source):source == null ? thought : thought+"\n"+GoodThing.BYLINE+
                "\nOriginal source · "+source+("NASA".equals(source)?"\n"+GoodThing.DISCLAIMER:""));
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setMinimumHeight(dp(210));
        preview.setPadding(dp(10), dp(10), dp(10), dp(10));
        rounded(preview,soft,18);
        preview.setClipToOutline(true);
        page.addView(preview, new LinearLayout.LayoutParams(-1, -2, 1));
        // Allow short displays to scroll past the artwork without hiding the actions.
        preview.setAdjustViewBounds(true);
        preview.setMaxHeight(dp(210));
        caption = text("", 13, false);
        caption.setTextColor(dark ? 0xffbbbbbb : 0xff606060);
        page.addView(caption);

        formats = row(0);
        rounded(formats,soft,18);
        formats.setPadding(dp(3),dp(3),dp(3),dp(3));
        for (int i = 0; i < HEIGHT.length; i++) {
            int index = i;
            TextView tab = text(LABEL[i] + "\n" + RATIO[i], 14, true);
            tab.setPadding(0, dp(9), 0, dp(9));
            tab.setOnClickListener(v -> {track(Usage.Action.SHARE_FORMAT);format = index; refresh(true); });
            formats.addView(tab, column(3));
            tabs[i] = tab;
        }
        actions = row(0);
        actions.setPadding(0,dp(15),0,0);
        TextView save = text("Save image", 16, true);
        rounded(save, soft, 26);
        save.setOnClickListener(v -> {
            track(Usage.Action.IMAGE_SAVE);
            if (Build.VERSION.SDK_INT >= 29) export(false, null);
            else chooseFile.launch(filename());
        });
        actions.addView(save, column(3));
        TextView share = text("Share", 16, true);
        share.setTextColor(paper);
        rounded(share, ink, 26);
        share.setOnClickListener(v -> {track(Usage.Action.SHARE_SEND);export(true,null);});
        actions.addView(share, column(3));
        setContentView(root);
        if(state==null)track(Usage.Action.SHARE_OPEN);
        if(scene==null)refresh(false);
        else {
            rendering=true;
            enableActions(false);
            caption.setText(R.string.drawing_sky);
            String id=getIntent().getStringExtra("factId");
            new Thread(()->{
                Bitmap image=null;
                try(SpaceRenderer renderer=new SpaceRenderer(getApplicationContext(),720,1440)){
                    image=renderer.draw(id,scene,"morning".equals(skySlot),.5f,1,0);
                }catch(Exception|OutOfMemoryError unavailable){ /* Draw the matching line illustration. */ }
                Bitmap result=image;
                runOnUiThread(()->{
                    if(isDestroyed()||isFinishing())return;
                    sky=result;rendering=false;refresh(false);enableActions(true);
                });
            },"StatifySkyCard").start();
        }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("format", format);
        state.putBoolean("inverted", inverted);
        super.onSaveInstanceState(state);
    }

    private void track(Usage.Action action){
        LiveClient client=LiveClient.get(this);
        if(client.active()&&reader.equals(client.uid())&&Agreement.current(client.prefs)&&!client.ending)
            usage.editorAction(action);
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
        if(rendering)return;
        for (int i = 0; i < tabs.length; i++) {
            boolean active = i == format;
            tabs[i].setSelected(active);
            tabs[i].setTextColor(ink);
            rounded(tabs[i], active ? paper : soft, 15);
        }
        String dimensions = WIDTH + " × " + HEIGHT[format] + " px   ·   PNG";
        caption.setText(dimensions);
        if(!allowed()){finish();return;}
        selectedImage = subject!=null?new ReaderCards(this,subject.pack,subject.text,inverted,
                getIntent().getFloatExtra("wave",0),0).render(ReaderCards.Kind.values()[format]):scene==null?render(this, thought, slot, inverted, HEIGHT[format],source):
                SpaceCard.draw(this,sky,scene,thought,source,skySlot,inverted,HEIGHT[format]);
        preview.setImageBitmap(selectedImage);
        if (animate && ValueAnimator.areAnimatorsEnabled() && LiveClient.get(this).prefs.getBoolean("motion",true)) {
            preview.animate().cancel();
            preview.setAlpha(.72f);
            preview.setTranslationY(dp(5));
            preview.animate().alpha(1).translationY(0).setDuration(240).setInterpolator(Surface.EASE);
        }
    }

    static Bitmap render(Context context, String thought, int slot, boolean dark, int height) {
        return render(context,thought,slot,dark,height,null);
    }

    static Bitmap render(Context context,String thought,int slot,boolean dark,int height,String source) {
        Bitmap card = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(card);
        int color=dark?0xfffdfaf4:0xff1c1a17;
        int muted=dark?0xffc5bfb3:0xff6a645a;
        int gold=dark?0xffffcf6b:0xffbc850e;
        boolean daily=source!=null;
        canvas.drawColor(dark?0xff070707:0xfffffefb);
        TextPaint paint=new TextPaint(Paint.ANTI_ALIAS_FLAG);
        Typeface display=context.getResources().getFont(R.font.display);
        Typeface body=context.getResources().getFont(R.font.body);
        // The artwork is deliberately independent of the reader’s private visit count.
        float center=height*(daily?.197f:.291f);
        int[] light=dark?new int[]{0x66e9a93a,0x1ae9a93a,0x00e9a93a}:
                new int[]{0x42f0ba52,0x12f0ba52,0x00f0ba52};
        paint.setShader(new RadialGradient(WIDTH/2f,center,Math.min(850,height*.48f),light,
                new float[]{0,.58f,1},Shader.TileMode.CLAMP));
        canvas.drawPaint(paint);paint.setShader(null);
        float wingHeight=Math.min(540,height*(daily?.18f:.30f));
        Butterfly.widget(canvas,dark,24,true,1.34f,58,center-wingHeight/2,WIDTH-116,wingHeight);
        if(!daily){
            paint.setTypeface(body);paint.setTextSize(27);paint.setColor(muted);paint.setLetterSpacing(.15f);
            String label=slot==3?"EVENING":"MORNING";
            float start=(WIDTH-paint.measureText(label)-68)/2f, y=height*.476f;
            paint.setColor(gold);canvas.drawRoundRect(start,y-13,start+46,y-7,3,3,paint);
            paint.setColor(muted);canvas.drawText(label,start+68,y,paint);
        }
        paint.setTypeface(display);paint.setColor(color);paint.setLetterSpacing(-.035f);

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
        int size = daily?70:height==WIDTH?78:92;
        do {
            paint.setTextSize(size);
            StaticLayout.Builder lines = StaticLayout.Builder.obtain(copy, 0, copy.length(), paint, 880)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER).setLineSpacing(0,1.04f).setIncludePad(false)
                    .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);
            if (Build.VERSION.SDK_INT >= 29) lines.setBreakStrategy(LineBreaker.BREAK_STRATEGY_BALANCED);
            layout = lines.build();
            size -= 3;
        } while (layout.getHeight() > height * (daily ? .33f : .269f) && size > 12);
        canvas.save();
        canvas.translate(100, (height * (daily ? .49f : .645f)) - layout.getHeight() / 2f);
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
        // Keep the complete signature inside common Story overlay margins.
        float y=height*.844f;
        paint.setColor(color);paint.setTypeface(display);paint.setTextSize(41);
        paint.setLetterSpacing(-.048f);paint.setTextAlign(Paint.Align.LEFT);
        Mark.draw(Mark.artwork(context,color),canvas,133,y,64);
        canvas.drawText("Statify",176,y+14,paint);
        paint.setTypeface(body);paint.setLetterSpacing(.01f);paint.setTextSize(30);paint.setColor(muted);
        paint.setTextAlign(Paint.Align.RIGHT);canvas.drawText("statify.today",980,y+10,paint);
        paint.setColor(gold);canvas.drawCircle(WIDTH/2f,y,5,paint);
        return card;
    }

    private static String filename() { return "Statify-" + UUID.randomUUID() + ".png"; }

    private void export(boolean share, Uri destination) {
        if(!allowed()){finish();return;}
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
