package com.statify.app;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** A single continuous field behind the window insets, header and reading surface. */
final class ReaderSky extends Drawable {
    private final Surface host;
    private final Paint light=new Paint();
    private final Matrix placement=new Matrix();
    private final int paper;
    private float cover,travel,shade;

    ReaderSky(Surface host){
        this.host=host;
        paper=host.PAPER;
        int[] colors=host.dark?new int[]{0x66e9a93a,0x1ae9a93a,0x00e9a93a}:
                new int[]{0x42f0ba52,0x12f0ba52,0x00f0ba52};
        light.setShader(new RadialGradient(0,0,host.dp(320),colors,
                new float[]{0,.58f,1},Shader.TileMode.CLAMP));
    }
    void header(float amount){
        if(cover!=amount){cover=amount;invalidateSelf();}
    }
    void reader(float distance,float veil){
        if(travel==distance&&shade==veil)return;
        travel=distance;shade=veil;invalidateSelf();
    }
    @Override public void draw(Canvas canvas){
        Rect bounds=getBounds();
        canvas.drawColor(paper);
        int top=host.stage.getPaddingTop();
        float scale=1-.2f*travel;
        placement.setScale(scale,scale);
        placement.postTranslate(bounds.exactCenterX(),top+host.dp(182)-host.dp(130)*travel);
        light.getShader().setLocalMatrix(placement);
        light.setAlpha(Math.round(255*(1-shade)));
        canvas.drawRect(bounds,light);
        if(cover>0&&travel<1){
            canvas.save();
            canvas.clipRect(0,0,bounds.right,top);
            canvas.drawColor((paper&0xffffff)|(Math.round(255*cover*(1-travel))<<24));
            canvas.restore();
        }
    }
    @Override public void setAlpha(int alpha){ /* The window is always opaque. */ }
    @Override public void setColorFilter(ColorFilter filter){light.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.OPAQUE;}
}
