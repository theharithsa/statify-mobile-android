package com.statify.app;

import android.app.Dialog;
import android.appwidget.AppWidgetManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Keep placement under launcher control, including its confirmation and cancellation UI. */
final class WidgetPicker {
    private static final String MANUAL="Touch and hold an empty spot on your home screen, choose Widgets, then find Statify.";

    static void show(MainActivity a){
        Dialog dialog=new Dialog(a);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setTitle("Home screen widgets");
        AppWidgetManager manager=AppWidgetManager.getInstance(a);
        boolean supported=manager!=null && manager.isRequestPinAppWidgetSupported();
        ScrollView scroll=new ScrollView(a);
        LinearLayout panel=a.column();
        panel.setPadding(a.dp(22),a.dp(22),a.dp(22),a.dp(12));
        GradientDrawable sheet=new GradientDrawable();
        sheet.setColor(a.PAPER);
        sheet.setCornerRadius(a.dp(28));
        scroll.setBackground(sheet);
        scroll.setClipToOutline(true);
        scroll.addView(panel);
        panel.addView(a.type("Home screen widgets",23,a.INK,true));
        TextView intro=a.type((supported?"Choose a widget, confirm, then visit your home screen before adding another.":MANUAL)
                +" Anyone looking at your home screen can see the thought or day count. Your writing stays inside Statify.",15,a.MUTED,false);
        intro.setPadding(0,a.dp(9),0,a.dp(15));
        panel.addView(intro);
        boolean sky=a.universe.isSkyEdition();
        if(sky)panel.addView(a.type("Your widgets follow the sky. Tap a fact to go closer.",15,a.INK,false));
        for(StatifyWidgets.Kind kind:StatifyWidgets.Kind.values()){
            View line=new View(a);line.setBackgroundColor(a.SOFT);panel.addView(line,-1,1);
            LinearLayout row=new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0,a.dp(14),0,a.dp(14));
            LinearLayout words=a.column();
            String name=a.getString(kind.title),detail=a.getString(kind.detail);
            if(sky)switch(kind){
                case THOUGHT:name="Today’s sky";detail="Open the space fact you see. 4 × 3, 4 × 2 or 2 × 2.";break;
                case WRITE:name="Write";break;
                case ALL:detail="Tap the fact, days or Write separately. 4 × 4.";break;
                default:break;
            }
            words.addView(a.type(name,17,a.INK,true));
            TextView hint=a.type(detail,14,a.MUTED,false);
            hint.setPadding(0,a.dp(4),a.dp(12),0);
            words.addView(hint);
            a.flex(row,words);
            if(supported){
                Glyph plus=new Glyph(a,"M12 5V19M5 12H19",a.PAPER,18);
                plus.setBackground(a.capsule(a.INK,0));
                row.addView(plus,a.dp(31),a.dp(31));
                row.setContentDescription("Add "+name+". "+detail);
                a.click(row,()->{
                    if(kind!=StatifyWidgets.Kind.WRITE)a.usage.record(Usage.Action.WIDGET_PIN);
                    dialog.dismiss();
                    try{
                        if(manager.requestPinAppWidget(kind.component(a),ReaderWidgets.preview(a,kind),null))return;
                    }catch(IllegalStateException|SecurityException blocked){ /* Launcher changed or restricted. */ }
                    a.toast(MANUAL);
                });
            }
            panel.addView(row,-1,-2);
        }
        TextView done=a.type("Close",16,a.INK,true);
        done.setGravity(Gravity.CENTER);
        a.click(done,()->{a.usage.record(Usage.Action.WIDGET_CLOSE);dialog.dismiss();});
        panel.addView(done,-1,a.dp(50));
        dialog.setContentView(scroll);
        dialog.setCanceledOnTouchOutside(true);
        Window window=dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        dialog.show();
        window.setLayout(Math.min(a.dp(440),a.getResources().getDisplayMetrics().widthPixels-a.dp(32)),-2);
    }
}
