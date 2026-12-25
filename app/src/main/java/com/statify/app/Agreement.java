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
    static final int VERSION = 5;
    static final String COUNT = "When you open Statify online after signing in, we automatically count your account once per morning or evening edition. This works even with analytics and cloud history off.";
    static final String LIMIT = "Readers across cities see only a total, starting at three accounts. The total and your account’s duplicate check expire 48 hours after the first account joins. Cleanup can take longer.";
    static final String VERSION_KEY = "policy.version", DATE_KEY = "policy.acceptedAt";
    static final String INTRO = "Before you begin", REFUSED = "Your choice", ANALYTICS = "Analytics";
    static final String STOP = "We stop recording now. A few actions already recorded may still be sent.";

    static boolean current(SharedPreferences prefs) {
        return prefs.getInt(VERSION_KEY, 0) == VERSION && prefs.getLong(DATE_KEY, 0) > 0;
    }

    // The previous installation can be recognized locally, without initializing Auth.
    static boolean existing(SharedPreferences prefs) {
        return !prefs.getString("uid", "").isEmpty();
    }

    static boolean accept(SharedPreferences prefs) {
        return prefs.edit().putInt(VERSION_KEY, VERSION)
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
        a.label(COUNT, 17, a.INK, 20);
        a.label(LIMIT, 16, a.INK, 12);
        a.label("Your butterfly grows from days visited on this phone. Private writing is encrypted on this phone. Let it go allows recovery here for 24 hours. Statify doesn’t record your screen.", 17, a.INK, 14);
        a.label("Sync saved readings starts off. If you choose it, saved thought, story and wisdom IDs, dates, editions and quote preferences are stored with your account. These can reveal interests or beliefs. You can delete cloud saves separately. Writing is never part of this sync.", 17, a.INK, 14);
        a.label("Cloud backup starts off. Where available, if you turn it on, kept notes, dates and related thoughts are encrypted with your recovery key before upload. Only you have that key.", 17, a.INK, 14);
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
        a.label("From 1 to 7 January 2027, your phone sends the number of days you opened Statify, at most once a day. We also count when you open a reflection, good news or wisdom.", 16, a.MUTED, 16);
        a.label("We send no name or account ID. The service may use device or session identifiers and receive your network address. You can change this choice in Settings.", 16, a.MUTED, 16);
        if (a.usage.answered()) action(a, "Go back", false, a::back);
        choices(a, () -> {
            action(a, "Yes, share", false, () -> a.chooseUsage(true));
            action(a, "No, thanks", false, () -> a.chooseUsage(false));
        });
    }
}
