package com.statify.app;

import android.content.Context;
import android.graphics.*;
import android.view.View;

final class SpaceMark extends View {
    private final SpaceScene scene;
    private final Paint stroke=new Paint(Paint.ANTI_ALIAS_FLAG);

    SpaceMark(Context c,SpaceScene s){super(c);scene=s;}
    @Override protected void onDraw(Canvas c){
        draw(c,scene,getWidth()/2f,getHeight()/2f,getWidth(),0xffcee3ff,stroke);
    }
    static void draw(Canvas c,SpaceScene scene,float x,float y,float width,int color){
        draw(c,scene,x,y,width,color,new Paint(Paint.ANTI_ALIAS_FLAG));
    }
    private static void draw(Canvas c,SpaceScene scene,float x,float y,float width,int color,Paint paint){
        paint.setStyle(Paint.Style.STROKE);paint.setColor(color);paint.setStrokeWidth(1.25f);
        c.save();c.translate(x,y);float u=width/66f;c.scale(u,u);
        c.rotate(-18);
        switch(scene.kind) {
            case 1:
                c.drawCircle(0,0,8,paint);
                for(int i=0;i<12;i++){c.drawLine(0,11,0,15,paint);c.rotate(30);}
                break;
            case 2:
                c.drawCircle(0,0,12,paint);c.drawCircle(-4,-3,3,paint);c.drawCircle(3,5,2,paint);break;
            case 3: case 4:
                c.drawCircle(0,0,11,paint);
                c.drawOval(scene.kind==4?-23:-11,-4,scene.kind==4?23:11,4,paint);break;
            case 7:
                c.drawCircle(-10,0,6,paint);
                for(int i=-1;i<=1;i++)c.drawLine(-5,i*3,18,i*5,paint);break;
            case 8:
                c.drawCircle(0,0,9,paint);c.drawOval(-22,-3,22,3,paint);break;
            case 10:
                if(scene.name.equals("station")){
                    c.drawLine(-24,0,24,0,paint);for(int i:new int[]{-18,-9,9,18})c.drawRect(i-3,-10,i+3,10,paint);
                }else{c.drawOval(-10,-8,10,1,paint);c.drawLine(0,0,0,-14,paint);c.drawLine(-20,8,14,2,paint);}
                break;
            default:
                for(int i=0;i<48;i++){
                    double t=i*.29;float r=i*.41f;
                    c.drawCircle((float)Math.cos(t)*r,(float)Math.sin(t)*r*.54f,.45f,paint);
                }
        }
        c.restore();
    }
}
