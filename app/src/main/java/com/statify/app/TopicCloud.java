package com.statify.app;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import java.util.ArrayList;

/** A centred, wrapping word cloud that keeps each topic whole, even at large font scales. */
final class TopicCloud extends ViewGroup {
    private final int gap;
    private final ArrayList<int[]> lines=new ArrayList<>();
    TopicCloud(Context c) {
        super(c);
        gap=Math.round(getResources().getDisplayMetrics().density*8);
    }

    @Override protected void onMeasure(int widthSpec,int heightSpec) {
        int width=MeasureSpec.getSize(widthSpec), available=width-getPaddingLeft()-getPaddingRight();
        int start=0, used=0, height=0, total=getPaddingTop()+getPaddingBottom();
        lines.clear();
        for(int i=0;i<getChildCount();i++){
            View chip=getChildAt(i);
            chip.measure(MeasureSpec.makeMeasureSpec(Math.max(1,available),MeasureSpec.AT_MOST),
                    MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED));
            if(used>0 && used+gap+chip.getMeasuredWidth()>available){
                lines.add(new int[]{start,i,used,height});
                total+=height+gap;
                start=i; used=0; height=0;
            }
            used+=chip.getMeasuredWidth()+(used==0?0:gap);
            height=Math.max(height,chip.getMeasuredHeight());
        }
        lines.add(new int[]{start,getChildCount(),used,height});
        setMeasuredDimension(width,resolveSize(total+height,heightSpec));
    }

    @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom) {
        int y=getPaddingTop();
        for(int[] line:lines){
            int x=(getWidth()-line[2])/2;
            for(int i=line[0];i<line[1];i++){
                View chip=getChildAt(i);
                int t=y+(line[3]-chip.getMeasuredHeight())/2;
                chip.layout(x,t,x+chip.getMeasuredWidth(),t+chip.getMeasuredHeight());
                x+=chip.getMeasuredWidth()+gap;
            }
            y+=line[3]+gap;
        }
    }
}
