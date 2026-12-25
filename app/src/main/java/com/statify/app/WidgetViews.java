package com.statify.app;

import android.content.Context;
import android.view.View;
import android.widget.RemoteViews;

/** Launcher layouts are also safe, account-free picker previews before the first update. */
final class WidgetViews {
    private WidgetViews() {}

    static RemoteViews make(Context context, String kind, int widthDp, int heightDp,
                            String thought, int days, boolean evening, boolean ready, boolean preview) {
        String pkg = context.getPackageName();
        float scale = Math.max(1f, context.getResources().getConfiguration().fontScale);
        switch (kind) {
            case "days": {
                RemoteViews card = new RemoteViews(pkg, R.layout.widget_preview_days);
                if (ready) {
                    String count = Integer.toString(days);
                    String label = context.getString(days == 1 ? R.string.widget_day_label : R.string.widget_days_label);
                    card.setTextViewText(R.id.widget_days_count, count);
                    card.setTextViewText(R.id.widget_days_label, label);
                    card.setViewVisibility(R.id.widget_days_count, View.VISIBLE);
                    card.setContentDescription(R.id.widget_root, count + " " + label);
                    card.setViewVisibility(R.id.widget_icon, heightDp < 100 * scale ? View.GONE : View.VISIBLE);
                } else {
                    // The host can reapply this layout over a previous reader's RemoteViews.
                    card.setTextViewText(R.id.widget_days_count, "");
                    card.setTextViewText(R.id.widget_days_label, context.getString(R.string.widget_open_days));
                    card.setViewVisibility(R.id.widget_days_count, View.GONE);
                    card.setViewVisibility(R.id.widget_icon, View.VISIBLE);
                    card.setContentDescription(R.id.widget_root, context.getString(R.string.widget_open_days));
                }
                return card;
            }
            case "thought": {
                RemoteViews card = new RemoteViews(pkg, R.layout.widget_preview_thought);
                boolean show = ready && thought != null && !thought.trim().isEmpty();
                String label = context.getString(!show ? R.string.widget_brand :
                        preview ? R.string.widget_preview : evening ? R.string.widget_evening : R.string.widget_morning);
                String words = show ? thought : context.getString(R.string.widget_open_today);
                boolean compact = widthDp < 216 * scale || heightDp < 104 * scale
                        || (words.length() > 90 && heightDp < 130 * scale);
                card.setViewVisibility(R.id.widget_heading, compact ? View.GONE : View.VISIBLE);
                // 26 dp of padding and a 28 dp optional heading. At the minimum font size,
                // limit the last visible line so a resized card ellipsizes rather than clips.
                int lines = (int) ((heightDp - (compact ? 26 : 54)) / (18 * scale));
                card.setInt(R.id.widget_text, "setMaxLines", Math.max(1, lines));
                card.setImageViewResource(R.id.widget_icon, ready && evening ? R.drawable.widget_dusk : R.drawable.widget_dawn);
                card.setTextViewText(R.id.widget_edition, label);
                card.setTextViewText(R.id.widget_text, words);
                card.setContentDescription(R.id.widget_root, show ? label + ". " + words : words);
                return card;
            }
            case "write":
            case "good": {
                boolean write = "write".equals(kind);
                RemoteViews card = new RemoteViews(pkg, write ? R.layout.widget_preview_write : R.layout.widget_preview_good);
                String label = context.getString(write ? R.string.widget_write_label : !ready ? R.string.widget_daily_label :
                        evening ? R.string.widget_wise_label : R.string.widget_good_label);
                if (!write) {
                    card.setImageViewResource(R.id.widget_icon, ready && evening ? R.drawable.widget_dusk : R.drawable.widget_dawn);
                }
                card.setViewVisibility(R.id.widget_icon, widthDp < (write ? 112 : 136) * scale ? View.GONE : View.VISIBLE);
                card.setTextViewText(R.id.widget_text, label);
                card.setContentDescription(R.id.widget_root, label);
                return card;
            }
            default:
                throw new IllegalArgumentException("Unknown widget");
        }
    }
}
