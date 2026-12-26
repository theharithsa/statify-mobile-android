package com.statify.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import java.util.Arrays;

/** Coordinates are dp. The selected city's edition, not the launcher theme, changes the paper. */
final class WidgetArt {
    static final String TODAY = "Today’s thought";
    private static final int DAY = 0xfffffefb, NIGHT = 0xff070707, DARK = 0xff0b0a08;
    private static final int INK = 0xff1c1a17, LIGHT = 0xfffdfaf4, GOLD = 0xffffcf6b;
    private static final String TURN = "And you?", CAPTION = "Write about it";
    private final Canvas c;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
    private final float w, h, radius;
    private final boolean evening;
    private final int paper, ink, tint, writeInk;

    WidgetArt(Context context, Canvas canvas, float width, float height, boolean evening) {
        c = canvas;
        w = width;
        h = height;
        radius = context.getResources().getDimension(R.dimen.widget_corner)
                / context.getResources().getDisplayMetrics().density;
        this.evening = evening;
        paper = evening ? NIGHT : DAY;
        ink = evening ? LIGHT : INK;
        tint = evening ? GOLD : 0xffa86f0c;
        writeInk = evening ? GOLD : INK;
        p.setTypeface(context.getResources().getFont(R.font.display));
    }

    void draw(String kind, String start, String words, int days, boolean visited, int hour) {
        boolean wide = w >= 224 && w >= h * 1.28f;
        boolean write = "write".equals(kind);
        boolean count = "days".equals(kind);
        boolean all = "all".equals(kind);
        boolean black = count && (!wide || evening);
        Path bounds = new Path();
        bounds.addRoundRect(0, 0, w, h, radius, radius, Path.Direction.CW);
        c.clipPath(bounds);
        c.drawColor(write ? (evening ? DARK : GOLD) : black ? DARK : paper);
        if (start != null) {
            // A neutral card contains no previous count, wing strokes or wording.
            int color = write ? writeInk : black ? LIGHT : ink;
            sentence(start, -1, 14, 0, w - 28, h, 32, 1.04f, color, false);
        } else if (count) {
            days(days, visited, wide);
        } else if (write) {
            writing(words, wide || h < 100);
        } else {
            boolean compact = !all && w < 240;
            float x = compact ? 16 : 22;
            float y = all ? 22 : compact ? 16 : 20;
            float bottom = all ? h * 226 / 350 - 8 : h - y;
            int size = all ? 42 : compact ? 24 : h < 190 ? 36 : 40;
            if (words == null || !sentence(words, hour, x, y, w - 2*x, bottom - y,
                    size, all ? 1.04f : compact ? 1.08f : 1.06f, ink, all)) {
                sentence(TODAY, -1, x, y, w - 2*x, bottom - y, size, 1.04f, ink, all);
            }
            if (all) footer(days, visited);
        }
    }

    void sky(String kind,SpaceScene scene,String words,int days,boolean visited){
        Path bounds=new Path();
        bounds.addRoundRect(0,0,w,h,radius,radius,Path.Direction.CW);
        c.clipPath(bounds);
        c.drawColor(evening?0xff070b15:0xff101e34);
        SpaceCard.stars(c,w,h,scene.name);
        if("days".equals(kind)){
            boolean wide=w>h*1.38f;
            float wingW=wide?w*.51f:w*.75f;
            Butterfly.widget(c,true,days,visited,1.9f,wide?w*.45f:w*.125f,h*.07f,wingW,h*(wide?.86f:.49f));
            String value=String.valueOf(days);
            fit(value,h*(wide?.56f:.32f),-.06f,GOLD,w*(wide?.38f:.5f));
            c.drawText(value,w*.1f,h*(wide?.62f:.89f),p);
            float x=wide?w*.1f:w*.125f+p.measureText(value);
            String caption=days==1?"day here":"days here";
            fit(caption,Math.min(16,h*.095f),0,LIGHT,w*.92f-x);
            c.drawText(caption,x,h*(wide?.83f:.88f),p);
            return;
        }
        if("write".equals(kind)){
            boolean wide=w>h*1.45f;
            SpaceMark.draw(c,scene,wide?w*.8f:w*.24f,wide?h*.5f:h*.24f,
                    Math.min(w*.42f,h*.86f),GOLD);
            float x=w*.1f;
            fit("Write",Math.min(h*.36f,54),-.04f,LIGHT,w*(wide?.5f:.76f));
            c.drawText("Write",x,h*(wide?.53f:.68f),p);
            fit("A private note",Math.min(h*.15f,15),0,SpaceMode.CYAN,w*(wide?.55f:.8f));
            c.drawText("A private note",x,h*(wide?.8f:.87f),p);
            return;
        }
        boolean all="all".equals(kind);
        float pad=Math.min(w*.09f,20),bottom=all?h*226/350:h;
        float header=Math.min(55,bottom*.27f);
        SpaceMark.draw(c,scene,w-pad-header*.38f,header*.61f,header*1.13f,SpaceMode.CYAN);
        String title=evening?"Evening sky":"Morning sky";
        fit(title,Math.min(15,header*.36f),.01f,GOLD,w-2*pad-header);
        c.drawText(title,pad,header*.72f,p);
        if(!sentence(words,-1,pad,header,w-pad*2,bottom-header-pad*.65f,
                all?37:32,1.08f,LIGHT,false,13))
            sentence("Go closer",-1,pad,header,w-pad*2,bottom-header,22,1.04f,LIGHT,false);
        if(!all)return;
        float foot=h-bottom;
        p.setColor(0x44cde6ff);c.drawRect(0,bottom,w,bottom+1,p);
        c.drawRect(w*.5f,bottom+foot*.17f,w*.5f+1,h-foot*.17f,p);
        Butterfly.widget(c,true,days,visited,2f,pad,bottom+foot*.12f,w*.27f,foot*.4f);
        String count=days+(days==1?" day here":" days here");
        fit(count,Math.min(20,foot*.23f),-.02f,LIGHT,w*.5f-pad*2);
        c.drawText(count,pad,h-foot*.18f,p);
        float x=w*.5f+pad;
        fit("Write",Math.min(28,foot*.34f),-.03f,GOLD,w*.5f-pad*2);
        c.drawText("Write",x,bottom+foot*.49f,p);
        fit("A private note",Math.min(14,foot*.18f),0,SpaceMode.CYAN,w*.5f-pad*2);
        c.drawText("A private note",x,h-foot*.19f,p);
    }

    /** Move through the original sentence, skipping tiny words and punctuation. */
    static int goldWord(String[] words, int hour) {
        int start = hour >= 11 ? words.length - 1 : Math.max(0, hour) * words.length / 12;
        int last = -1;
        for (int i = 0; i < words.length; i++) {
            String word = words[i];
            int letters = 0;
            for (int j = 0; j < word.length(); j++) {
                if (Character.isLetterOrDigit(word.charAt(j))) letters++;
            }
            if (letters < 3) continue;
            if (i >= start) return i;
            last = i;
        }
        return last;
    }

    /**
     * Prefer the fewest rows, then minimise squared unused width including the last row.
     * Break only between whole words. The caller supplies a neutral fallback at the 18 dp floor.
     */
    private boolean sentence(String text, int hour, float x, float top, float width, float height,
                             int max, float spacing, int color, boolean alignTop) {
        return sentence(text,hour,x,top,width,height,max,spacing,color,alignTop,18);
    }
    private boolean sentence(String text, int hour, float x, float top, float width, float height,
                             int max, float spacing, int color, boolean alignTop,int minimum) {
        String[] words = text.trim().split("\\s+");
        int at = hour < 0 ? -1 : goldWord(words, hour);
        int n = words.length;
        float[] widths = new float[n], cost = new float[n + 1];
        int[] next = new int[n], rows = new int[n + 1];
        for (int size = max; size >= minimum; size--) {
            float step = size * spacing;
            if (step > height) continue;
            font(size, -.05f, color);
            // Tight letter tracking should never pull neighbouring words together.
            float space = Math.max(p.measureText(" "), .20f * size);
            for (int i = 0; i < n; i++) widths[i] = p.measureText(words[i]);
            Arrays.fill(rows, 0, n, n + 1);
            for (int i = n - 1; i >= 0; i--) {
                float used = 0;
                for (int j = i; j < n; j++) {
                    used += widths[j] + (j == i ? 0 : space);
                    if (used > width) break;
                    int r = 1 + rows[j + 1];
                    float slack = width - used;
                    float score = slack * slack + cost[j + 1];
                    if (r < rows[i] || (r == rows[i] && score < cost[i])) {
                        rows[i] = r;
                        cost[i] = score;
                        next[i] = j + 1;
                    }
                }
            }
            if (rows[0] > n || rows[0] * step > height) continue;
            float y = top + (alignTop ? 0 : (height - rows[0] * step) / 2) + size * .86f;
            for (int i = 0; i < n; i = next[i]) {
                float left = x;
                for (int j = i; j < next[i]; j++) {
                    p.setColor(j == at ? tint : color);
                    c.drawText(words[j], left, y, p);
                    left += widths[j] + space;
                }
                y += step;
            }
            return true;
        }
        return false;
    }

    private void days(int days, boolean visited, boolean wide) {
        String number = Integer.toString(days);
        String unit = days == 1 ? "day" : "days";
        if (wide) {
            float sx = w / 350, sy = h / 168;
            Butterfly.widget(c, evening, days, visited, 1.3f,
                    138*sx, 22*sy, 196*sx, 124*sy);
            fit(number, Math.min(118, 118*sy), -.08f, ink, 120*sx);
            c.drawText(number, 16*sx, 72*sy + .4f*p.getTextSize(), p);
            fit(unit + " here", 16, -.01f, ink, 120*sx);
            c.drawText(unit + " here", 22*sx, h - 18*sy, p);
        } else {
            float sx = w / 167, sy = h / 168;
            Butterfly.widget(c, true, days, visited, 1.7f,
                    18*sx, 14*sy, 131*sx, 82*sy);
            float labelSize = Math.min(14, 14 * Math.min(sx, sy));
            font(labelSize, -.01f, LIGHT);
            float left = w - 18*sx - Math.max(p.measureText(unit), p.measureText("here"));
            c.drawText(unit, left, h - 13*sy - labelSize*1.15f, p);
            c.drawText("here", left, h - 13*sy, p);
            fit(number, Math.min(days >= 100 ? 54 : 72, 72*sy), -.07f, LIGHT, left - 18*sx);
            c.drawText(number, 14*sx, h - 13*sy, p);
        }
    }

    private void writing(String words, boolean wide) {
        if (!wide) {
            float sx = w / 167, sy = h / 168;
            fit("you?", Math.min(54, 54*sy), -.065f, writeInk, 124*sx);
            float size = p.getTextSize();
            float y = 14*sy + size*.82f;
            c.drawText("And", 16*sx, y, p);
            caret("you?", 16*sx, y + size*.92f);
            fit(CAPTION, 14, -.01f, writeInk, w - 36*sx);
            c.drawText(CAPTION, 18*sx, h - 16*sy, p);
        } else if (h < 108 || w > h * 3) {
            float pad = Math.min(22, w*.063f);
            fit(CAPTION, 14, -.01f, writeInk, w*.28f);
            float x = w - pad - p.measureText(CAPTION);
            if (w >= 222) c.drawText(CAPTION, x, h/2 + p.getTextSize()*.36f, p);
            else x = w - pad;
            fit(TURN, Math.min(44, h*.63f), -.065f, writeInk, x - pad - (w >= 222 ? 22 : 9));
            caret(TURN, pad, h/2 + p.getTextSize()*.36f);
        } else {
            float sx = w / 350, sy = h / 168;
            fit(TURN, Math.min(76, 76*sy), -.075f, writeInk, 302*sx);
            float size = p.getTextSize(), baseline = h - 19*sy;
            caret(TURN, 18*sx, baseline);
            float space = baseline - size*.86f - 17*sy;
            if (words == null || !sentence(words, -1, 22*sx, 17*sy, w - 44*sx,
                    space, 18, 1.15f, writeInk, true)) {
                sentence(TODAY, -1, 22*sx, 17*sy, w - 44*sx, space, 18, 1.15f, writeInk, true);
            }
        }
    }

    private float turnWidth() {
        return p.measureText("And") + p.getTextSize()*.20f + p.measureText("you?");
    }

    private void drawTurn(float left, float baseline) {
        c.drawText("And", left, baseline, p);
        c.drawText("you?", left + p.measureText("And") + p.getTextSize()*.20f, baseline, p);
    }

    private void caret(String line, float left, float baseline) {
        if (TURN.equals(line)) drawTurn(left, baseline);
        else c.drawText(line, left, baseline, p);
        float size = p.getTextSize();
        float x = left + (TURN.equals(line) ? turnWidth() : p.measureText(line)) + size*.095f;
        float width = Math.max(2, size*.074f);
        p.setColor(evening ? LIGHT : DAY);
        c.drawRoundRect(x, baseline - size*.68f, x + width, baseline + size*.10f, width/2, width/2, p);
    }

    private void footer(int days, boolean visited) {
        float sx = w / 350, sy = h / 350;
        float top = h * 226 / 350;
        p.setColor(evening ? 0xff38342d : 0xffddd5c5);
        c.drawRect(0, top, w/2, top + 1.5f, p);
        p.setColor(evening ? 0xff17140d : GOLD);
        c.drawRect(w/2, top, w, h, p);

        String number = Integer.toString(days);
        fit(number, Math.min(48, 48*sy), -.07f, ink, 78*sx);
        c.drawText(number, 20*sx, h - 44*sy, p);
        float wingLeft = Math.max(60*sx, 22*sx + p.measureText(number));
        Butterfly.widget(c, evening, days, visited, 1.9f, wingLeft, top + 12*sy, 164*sx - wingLeft, 65*sy);
        String count = days == 1 ? "day here" : "days here";
        fit(count, 14, -.01f, ink, 138*sx);
        c.drawText(count, 22*sx, h - 17*sy, p);
        fit(TURN, 33, -.065f, writeInk, 144*sx);
        drawTurn(w/2 + 16*sx, h - 44*sy);
        fit(CAPTION, 14, -.01f, writeInk, 138*sx);
        c.drawText(CAPTION, w/2 + 18*sx, h - 17*sy, p);
    }

    private void font(float size, float tracking, int color) {
        p.setTextSize(size);
        p.setLetterSpacing(tracking);
        p.setColor(color);
    }

    private void fit(String text, float size, float tracking, int color, float width) {
        font(size, tracking, color);
        float measured = TURN.equals(text) ? turnWidth() : p.measureText(text);
        if (measured > width) p.setTextSize(size * Math.max(1, width) / measured);
    }
}
