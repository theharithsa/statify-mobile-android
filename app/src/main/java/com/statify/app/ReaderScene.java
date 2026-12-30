package com.statify.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.*;

/** Local direct manipulation. A tap on the labelled companion control is equivalent. */
final class ReaderScene extends View {
    private final Paint p=new Paint(3);
    private final Path path=new Path();
    private final RectF box=new RectF();
    private final float[] x=new float[64],y=new float[64],z=new float[64];
    private final int[] order=new int[64];
    private final Shader[] ions=new Shader[2];
    private final String style;
    private final int ink,tint;
    private final Bitmap picture;

    private final ScaleGestureDetector pinch;
    private final boolean still;
    private float dx,angle=.47f,lx=0,ly=0,zoom=1,f=1,scale;
    private boolean dragging,loupe;
    private int focus=-1;
    private ValueAnimator enter;

    ReaderScene(Context ctx,String scene,int color,int light,Bitmap image,boolean freeze){
        super(ctx);style=scene;ink=color;tint=light;picture=image;still=freeze;
        ions[0]=ball(0xffd7ebff,0xff5178bb,0xff132c52);
        ions[1]=ball(0xffd2ffef,0xff22ab8d,0xff004137);
        pinch=still?null:new ScaleGestureDetector(ctx,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
            @Override public boolean onScale(ScaleGestureDetector d){
                zoom=Math.min(3,Math.max(1,zoom*d.getScaleFactor()));invalidate();return true;
            }
        });
    }
    private Shader ball(int a,int b,int d){
        return new RadialGradient(-.3f,-.42f,1.45f,new int[]{0xffffffff,a,b,d,b},new float[]{0,.15f,.47f,.87f,1},Shader.TileMode.CLAMP);
    }
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        if(still||!ValueAnimator.areAnimatorsEnabled()||(getContext() instanceof Surface&&!((Surface)getContext()).motion()))return;
        enter=ValueAnimator.ofFloat(0,1);enter.setDuration(780);
        enter.addUpdateListener(a->{f=(float)a.getAnimatedValue();invalidate();});enter.start();
    }
    @Override protected void onDetachedFromWindow(){if(enter!=null)enter.cancel();super.onDetachedFromWindow();}
    void select(int n){focus=focus==n?-1:n;invalidate();}
    int selected(){return focus;}
    void explore(){
        if(style.equals("folio"))loupe=!loupe;
        if(style.equals("gallery"))zoom=zoom>1?1:2;
        if(style.equals("lattice"))angle+=.54f;
        invalidate();
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(still)return false;
        if(style.equals("gallery"))if(pinch!=null)pinch.onTouchEvent(e);
        float u=e.getX(),v=e.getY();
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:dx=u;dragging=false;return true;
            case MotionEvent.ACTION_POINTER_DOWN:getParent().requestDisallowInterceptTouchEvent(true);dragging=true;return true;
            case MotionEvent.ACTION_MOVE:
                if(Math.abs(u-dx)>ViewConfiguration.get(getContext()).getScaledTouchSlop())dragging=true;
                if(dragging&&e.getPointerCount()==1){
                    getParent().requestDisallowInterceptTouchEvent(true);
                    angle+=(u-dx)*4/getWidth();dx=u;
                    lx=(u-getWidth()/2f)/scale;ly=(v-getHeight()/2f)/scale;
                    if(style.equals("folio"))loupe=true;
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:if(!dragging)performClick();return true;
            default:return true;
        }
    }
    @Override public boolean performClick(){return super.performClick();}
    private void pen(int color,float opacity,float width){
        p.setShader(null);p.setColor(color);p.setAlpha(Math.round(opacity*255));
        p.setStyle(width==0?Paint.Style.FILL:Paint.Style.STROKE);p.setStrokeWidth(width);
    }
    @Override protected void onDraw(Canvas c){
        scale=Math.min(getWidth()/360f,getHeight()/250f);
        if(scale<=0)return;
        c.save();c.translate(getWidth()/2f,getHeight()/2f);c.scale(scale,scale);
        switch(style){
            case "folio":archive(c);break;
            case "gallery":if(picture!=null){
                float h=123,w=h*picture.getWidth()/picture.getHeight();
                box.set(-w,-h,w,h);pen(ink,1,0);
                c.scale(zoom,zoom);c.translate(5*(1-f),0);c.drawBitmap(picture,null,box,p);
            }break;
            case "lattice":if(!still)c.scale(1.40f,1.40f);crystal(c);break;
            case "canopy":frond(c);break;
            case "ink":letter(c);break;
            case "interference":if(still){
                for(int j=-1;j<=1;j+=2)for(int k=0;k<34;k++){
                    pen(ink,.71f*(1-k/34f),1.45f);c.drawCircle(j*64,0,4+k*5,p);
                }
            }break;
        }
        c.restore();
    }
    private void archive(Canvas c){
        if(picture==null)return;
        c.rotate(-2.4f);
        pen(ink,.28f,0);c.drawRect(-148,-107,161,116,p);
        pen(0xfff8e7c7,1,0);c.drawRect(-152,-110,158,112,p);
        pen(0xff5b3b17,.8f,.7f);c.drawRect(-149,-107,155,109,p);
        box.set(-143,-101,149,103);
        pen(0xff743e1a,1,0);
        p.setColorFilter(new ColorMatrixColorFilter(new float[]{
            1.02f,0,0,0,-10, 0,.9f,0,0,-12, 0,0,.69f,0,-12, 0,0,0,1,0}));
        c.drawBitmap(picture,null,box,p);
        lx=Math.max(-110,Math.min(113,lx));ly=Math.max(-73,Math.min(73,ly));
        if(loupe){
            c.save();path.reset();path.addCircle(lx,ly,48,Path.Direction.CW);c.clipPath(path);
            c.scale(2.15f,2.15f,lx,ly);c.drawBitmap(picture,null,box,p);c.restore();
        }
        p.setColorFilter(null);
        if(loupe){
            pen(0xff3f2412,1,6);c.drawCircle(lx,ly,49,p);
            pen(0xffefc885,1,2.6f);c.drawCircle(lx,ly,49,p);
        }
        if(f<1){pen(0xfff6e6bf,.8f*(1-f),0);c.drawRect(-149,-106,155-304*f,109,p);}
        for(int a=-1;a<=1;a+=2)for(int b=-1;b<=1;b+=2){
            c.save();c.translate(3,1);c.scale(a,b);pen(0xff51321e,1,0);
            path.reset();path.moveTo(156,84);path.lineTo(156,112);path.lineTo(128,112);path.close();c.drawPath(path,p);c.restore();
        }
    }
    private void crystal(Canvas c){
        float a=angle+(1-f)*.37f,b=.39f;
        float sa=(float)Math.sin(a),ca=(float)Math.cos(a);
        for(int i=0;i<64;i++){
            float k=39+(1-f)*8,u=(i%4-1.5f)*k,v=(i/4%4-1.5f)*k,w=(i/16-1.5f)*k;
            float q=w*ca-u*sa;
            x[i]=u*ca+w*sa;y[i]=v*.92f-q*b;z[i]=(q*.92f+v*b+110)/220;
            int n=i;while(n>0&&z[order[n-1]]>z[i]){order[n]=order[n-1];n--;}order[n]=i;
        }
        pen(0xff103b3c,.1f,0);c.drawOval(-82,95,85,109,p);
        for(int i:order){
            int s=(i%4+i/4%4+i/16)%2;
            boolean dim=focus!=-1&&focus!=s;
            pen(ink,.34f,1.4f);
            if(i%4!=0)c.drawLine(x[i-1],y[i-1],x[i],y[i],p);
            if(i/4%4!=0)c.drawLine(x[i-4],y[i-4],x[i],y[i],p);
            if(i>=16)c.drawLine(x[i-16],y[i-16],x[i],y[i],p);
            float r=(s==0?11:17)*(.86f+.21f*z[i]);
            c.save();c.translate(x[i],y[i]);c.scale(r,r);
            pen(ink,dim?.16f:1,0);p.setShader(ions[s]);c.drawCircle(0,0,1,p);
            pen(Color.WHITE,dim?.1f:.83f,0);c.drawOval(-.52f,-.61f,-.24f,-.46f,p);c.restore();
        }
    }
    private void frond(Canvas c){
        c.rotate(26+(1-f)*8);
        for(int i=0;i<23;i++)for(int s=-1;s<=1;s+=2){
            float y=98-i*9,span=(.76f+.24f*f)*s*(float)Math.sin((i+2)*.124)*101;
            path.reset();path.moveTo(0,y);path.quadTo(span*.22f,y-24,span,y-31);
            path.quadTo(span*.74f,y-17,0,y);pen(i%3==0?ink:tint,.8f,0);c.drawPath(path,p);
        }
        pen(ink,.86f,1.4f);c.drawLine(0,116,0,-115,p);
    }
    private void letter(Canvas c){
        pen(tint,.14f,0);c.drawRect(-149,-85,149,95,p);pen(ink,.8f,1.6f);
        c.drawRect(-149,-85,149,95,p);c.drawLine(-149,-85,0,21,p);c.drawLine(149,-85,0,21,p);
        c.drawLine(-149,95,-29,1,p);c.drawLine(149,95,29,1,p);
        pen(0xffaf4a38,1,0);c.drawCircle(0,18,17,p);
    }
}
