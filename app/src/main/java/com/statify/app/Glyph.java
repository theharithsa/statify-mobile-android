package com.statify.app;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import androidx.core.graphics.PathParser;

final class Glyph extends View {
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path;
    final int size;
    static final String USER="M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12M15.5 9A3.5 3.5 0 1 1 8.5 9A3.5 3.5 0 1 1 15.5 9M5 19Q12 10 19 19";
    static final String SETTINGS="M3 7H8M14 7H21M3 17H12M18 17H21M14 7A3 3 0 1 1 8 7A3 3 0 1 1 14 7M18 17A3 3 0 1 1 12 17A3 3 0 1 1 18 17";
    static final String HEART="M12 21L4 13C-2 6 6 0 12 6C18 0 26 6 20 13Z";
    static final String LESS="M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12M8 12H16";
    static final String SAVE="M5 21V5Q5 3 7 3H17Q19 3 19 5V21L12 16Z";
    static final String WRITE="M4 16L16 4Q18 2 20 4Q22 6 20 8L8 20L3 21ZM14 6L18 10";
    static final String SHARE="M12 15V2M7 7L12 2L17 7M6 10H4V21H20V10H18";
    static final String BACK="M15 4L7 12L15 20";
    static final String SUN="M17 12A5 5 0 1 1 7 12A5 5 0 1 1 17 12M12 1V3M12 21V23M1 12H3M21 12H23M4 4L6 6M18 18L20 20M4 20L6 18M18 6L20 4";
    static final String MOON="M20 16A9 9 0 0 1 8 4A9 9 0 1 0 20 16Z";
    static final String CLOUD="M6 17A4 4 0 0 1 6 9A6 6 0 0 1 18 10A3.5 3.5 0 0 1 18 17Z";
    Glyph(Context c,String d,int color,int size){
        super(c);path=PathParser.createPathFromPathData(d);this.size=size;
        p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.8f);
        p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);
    }
    @Override protected void onDraw(Canvas c){
        float width=size*getResources().getDisplayMetrics().density;
        c.translate((getWidth()-width)/2,(getHeight()-width)/2);
        c.scale(width/24,width/24);c.drawPath(path,p);
    }
}
