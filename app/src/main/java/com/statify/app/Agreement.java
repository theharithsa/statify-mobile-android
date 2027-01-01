package com.statify.app;

import android.content.SharedPreferences;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.view.ViewCompat;

/** The public notes have a meaning ID independent of their publication date. */
final class Agreement {
    static final int VERSION = 6;
    static final String COUNT = "When you open Statify online after signing in, we automatically count your account once per morning or evening edition. This works even with analytics and cloud history off.";
    static final String LIMIT = "Readers across cities see only a total, starting at three accounts. The total and your account’s duplicate check expire 48 hours after the first account joins. Cleanup can take longer.";
    static final String VERSION_KEY = "policy.version", DATE_KEY = "policy.acceptedAt";
    static final String INTRO = "Before you begin", REFUSED = "Your choice", ANALYTICS = "Analytics";
    static final String STOP = "If you choose No, thanks, collection stops immediately. Events already sent may finish processing.";

    static boolean current(SharedPreferences prefs) {
        return prefs.getInt(VERSION_KEY, 0) == VERSION && prefs.getLong(DATE_KEY, 0) > 0;
    }

    // The previous installation can be recognized locally, without initializing Auth.
    static boolean existing(SharedPreferences prefs) {
        return !prefs.getString("uid", "").isEmpty();
    }

    static boolean accept(SharedPreferences prefs) {
        return accept(prefs,true);
    }

    static boolean accept(SharedPreferences prefs,boolean sync) {
        return prefs.edit().putInt(VERSION_KEY, VERSION)
                .putBoolean(DeviceSync.SAVES,sync&&prefs.getBoolean(DeviceSync.SAVES,true))
                .putBoolean(DeviceSync.WRITING,sync&&prefs.getBoolean(DeviceSync.WRITING,true))
                .putLong(DATE_KEY, System.currentTimeMillis()).commit();
    }

    static boolean screen(String page) {
        return INTRO.equals(page) || REFUSED.equals(page) || ANALYTICS.equals(page);
    }

    private static void title(MainActivity a, String title) {
        a.mark(a.row(24), 31);
        ViewCompat.setAccessibilityPaneTitle(a.content, title);
        ViewCompat.setAccessibilityHeading(a.label(title, 32, a.INK, 28), true);
    }

    private static void action(MainActivity a, String label, boolean primary, Runnable onTap) {
        TextView control = a.button(label, primary, 12, onTap);
        control.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View view, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(view, info);
                info.setClassName(Button.class.getName());
            }
        });
    }

    // Both decisions stay in view while large text scrolls independently above them.
    private static void choices(MainActivity a, Runnable build) {
        if (a.height() < 480) {
            a.space();
            build.run();
            return;
        }
        LinearLayout text = a.body;
        LinearLayout column = a.column();
        a.content.removeView(a.scroll);
        a.content.addView(column, -1, -1);
        column.addView(a.scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        a.body = a.column();
        a.body.setPadding(0, 0, 0, a.dp(20));
        column.addView(a.body, -1, -2);
        build.run();
        a.body = text;
    }

    static void before(MainActivity a) {
        title(a, INTRO);
        a.label("Keep your saves together",21,a.INK,22);
        a.label("Up to four phones can share your saved thoughts, stories and wisdom. We store their IDs, dates, editions and quote preferences with your account. They can reveal interests or beliefs.",16,a.MUTED,10);
        a.label("Kept writing, dates and related thoughts are end-to-end encrypted on your phone before upload. Statify makes your key automatically. To add a phone, scan its code. To replace this phone, choose Move to a new phone before signing out. Your password manager saves a transfer credential. Statify holds an encrypted copy of the key for the move, usable for 30 days. This phone keeps your key protected across sign-out for the same account. Save a copy in case you lose the phone. We can’t replace it.",16,a.MUTED,12);
        android.widget.CheckBox choice=new android.widget.CheckBox(a);
        choice.setText("Sync my saves");
        choice.setTextColor(a.INK);
        choice.setButtonTintList(android.content.res.ColorStateList.valueOf(a.INK));
        choice.setTextSize(17);choice.setMinHeight(a.dp(48));
        choice.setChecked(a.syncChoice);
        choice.setOnClickListener(v -> a.syncChoice = choice.isChecked());
        a.row(8).addView(choice,-1,-2);
        a.label("Includes existing and new saves. Earlier choices to stop sync stay in effect. Change this in Settings → Saved & sync. Let it go stays on this phone for 24 hours.",15,a.MUTED,6);
        a.label(COUNT, 17, a.INK, 20);
        a.label(LIMIT, 16, a.MUTED, 12);
        a.label("Your butterfly grows from days visited on this phone. Statify doesn’t record your screen.", 16, a.MUTED, 14);
        a.label("Good news comes from named sources, and AI writes the short summary. Lines from sacred books and philosophers are copied exactly from named editions.", 17, a.INK, 20);
        a.label("Some reflections draw on books. We name the work when we use it. You can report mistakes in the app.", 17, a.INK, 14);
        a.label("Statify offers a quiet moment. It is not medical or religious advice. It is for people aged 18 and over.", 17, a.INK, 14);
        a.label("The app checks online for corrections. Reports are separate from analytics. An account marker prevents duplicate reports for 30 days.", 17, a.INK, 14);
        action(a, "Read the full policy notes", false, () -> a.openSource(StatifyEndpoint.PRIVACY));
        choices(a, () -> {
            action(a, "Agree and continue", true, a::agree);
            action(a, "Don’t agree", false, () -> a.open(REFUSED));
        });
    }

    static void declined(MainActivity a) {
        title(a, "That’s all right.");
        if (existing(a.prefs)) {
            a.label("You can sign out, or delete your account and its data.", 18, a.INK, 20);
            a.label("We’ll connect to your account only if you confirm one of these requests.", 16, a.MUTED, 14);
            a.space();
            action(a, "Sign out", false, () -> a.confirmAccount(false));
            action(a, "Delete account", false, () -> a.confirmAccount(true));
            action(a, "Verify deletion by email", false, () -> a.openSource(StatifyEndpoint.PRIVACY + "#delete-account"));
        } else {
            a.label("Statify needs this to create an account. Nothing has been saved.", 18, a.INK, 20);
            a.space();
        }
        action(a, "Go back", false, a::back);
        action(a, "Close Statify", false, a::finish);
    }

    static void analytics(MainActivity a) {
        title(a, "Help improve Statify?");
        a.label("Separately from the shared edition total, we’d like to count a few actions, such as opening the app. Analytics never includes your writing, what you let go, which tradition you read, or when you look for support.", 17, a.INK, 20);
        a.label("From 1 to 7 January 2027, your phone sends the number of days you opened Statify, at most once a day. We count opens of a reflection, good news or wisdom and actions such as navigation, changing the theme, checking for updates and exporting a share image. No reading titles, images or selections are sent.", 16, a.MUTED, 16);
        a.label("We send no name or account ID. The service may use device or session identifiers and receive your network address. You can change this choice in Settings.", 16, a.MUTED, 16);
        if (a.usage.answered()) {
            a.label(STOP, 15, a.MUTED, 12);
            action(a, "Go back", false, a::back);
        }
        choices(a, () -> {
            action(a, "Yes, share", false, () -> a.chooseUsage(true));
            action(a, "No, thanks", false, () -> a.chooseUsage(false));
        });
    }
}
