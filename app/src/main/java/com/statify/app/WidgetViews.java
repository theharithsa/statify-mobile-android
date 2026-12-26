package com.statify.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.util.DisplayMetrics;
import android.widget.RemoteViews;

/** One canvas per orientation. Only spoken labels and immutable tap targets sit over the art. */
final class WidgetViews {
    private WidgetViews() {}

    static RemoteViews make(Context context, String kind, int widthDp, int heightDp,
                            String thought, int days, boolean evening, boolean ready,
                            boolean visitedToday, int editionHour) {
        return make(context,kind,widthDp,heightDp,thought,days,evening,ready,visitedToday,editionHour,null);
    }
    static RemoteViews make(Context context,String kind,int widthDp,int heightDp,String thought,int days,
                            boolean evening,boolean ready,boolean visitedToday,int editionHour,SpaceScene scene) {
        boolean all = "all".equals(kind);
        boolean open = ready && days > 0;
        String words = open && thought != null && !thought.trim().isEmpty() ? thought : null;
        String start = context.getString(R.string.widget_open);
        String read = (words == null ? WidgetArt.TODAY + "." : words) + " Open its explanation";
        String visit = days + (days == 1 ? " day" : " days") + " here. Open Statify";
        String write = scene==null?"Write about today’s thought":"Write about this space fact";
        RemoteViews card = new RemoteViews(context.getPackageName(),
                all ? R.layout.widget_all : R.layout.widget_single);
        if (all) {
            card.setContentDescription(R.id.widget_thought, open ? read : start);
            card.setContentDescription(R.id.widget_days, open ? visit : start);
            card.setContentDescription(R.id.widget_write, open ? write : start);
        } else {
            String action = "days".equals(kind) ? visit : "write".equals(kind) ? write : read;
            card.setContentDescription(R.id.widget_root, open ? action : start);
        }

        // Android allows 1.5 screens across the whole RemoteViews tree, including landscape.
        // Bound host-provided dimensions before allocating and preserve aspect when sampling.
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        float width = Math.max(1, Math.min(widthDp, 2048));
        float height = Math.max(1, Math.min(heightDp, 2048));
        double budget = Math.min(2_000_000, 0.60 * dm.widthPixels * dm.heightPixels);
        double scale = Math.min(dm.density, Math.sqrt(budget / (width * height)));
        int pixelsX = Math.max(1, (int) (width * scale));
        int pixelsY = Math.max(1, (int) (height * scale));
        Bitmap image = Bitmap.createBitmap(pixelsX, pixelsY, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        canvas.scale(pixelsX / width, pixelsY / height);
        WidgetArt art = new WidgetArt(context, canvas, width, height, evening);
        if(open&&scene!=null&&words!=null)art.sky(kind,scene,words,days,visitedToday);
        else art.draw(kind, open ? null : start, words, days, visitedToday, editionHour);
        card.setImageViewBitmap(all ? R.id.widget_art : R.id.widget_root, image);
        return card;
    }
}
