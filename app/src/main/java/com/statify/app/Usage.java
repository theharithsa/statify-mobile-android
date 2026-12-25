package com.statify.app;

import android.app.Application;
import android.content.SharedPreferences;
import java.time.LocalDate;

/** Main-thread boundary. No strings, account identifiers, dates or item details go to the sink. */
final class Usage {
    enum Action {
        REFLECTION("statify.reflection_opened"),
        GOOD_NEWS("statify.good_news_opened"),
        WISDOM("statify.wisdom_opened"),
        THOUGHT("statify.thought_opened"),
        CLOSE_READER("statify.reader_closed"),
        SOURCE("statify.source_opened"),
        EARLIER("statify.earlier_editions"),
        EDITION_STEP("statify.edition_switched"),
        TODAY("statify.today_returned"),
        SETTINGS("statify.settings_opened"),
        BACK("statify.settings_back"),
        APPEARANCE("statify.appearance_opened"),
        THEME("statify.theme_selected"),
        MOTION("statify.artwork_motion"),
        DAILY_CARD("statify.daily_card_tapped"),
        ALERTS("statify.reminders_opened"),
        REMINDER("statify.reminders_edited"),
        SAVE_REMINDERS("statify.reminders_saved"),
        SYSTEM_ALERTS("statify.system_notifications"),
        TEST_ALERT("statify.reminder_test"),
        WIDGETS("statify.widgets_opened"),
        WIDGET_PIN("statify.widget_pin_requested"),
        WIDGET_CLOSE("statify.widgets_closed"),
        CREDITS("statify.credits_opened"),
        UPDATE("statify.readings_refresh"),
        SHARE_OPEN("statify.share_opened"),
        SHARE_THEME("statify.share_theme"),
        SHARE_FORMAT("statify.share_format"),
        IMAGE_SAVE("statify.image_save_requested"),
        SHARE_SEND("statify.share_requested"),
        SHARE_CLOSE("statify.share_closed");

        final String name;
        Action(String name) { this.name = name; }
    }

    interface Sink {
        boolean start();
        void count(int days);
        void record(Action action);
        void stop();
    }

    interface State {
        Boolean choice();
        void choose(boolean yes);
        int masks();
        void masks(int masks);
    }

    // Never interpret the old draft's default-on "usage" preference as explicit consent.
    static final String CONSENT = "usage.opt-in.v1";
    private static final String WEEK = "usage.jan-2027";
    private static final int ALL_DAYS = 0x7f;
    private final State state;
    private final Sink sink;
    private boolean foregroundGranted;

    Usage(Application app, SharedPreferences prefs) {
        this(new State() {
            public Boolean choice() {
                return prefs.contains(CONSENT) ? prefs.getBoolean(CONSENT, false) : null;
            }
            public void choose(boolean yes) { prefs.edit().putBoolean(CONSENT, yes).apply(); }
            public int masks() { return prefs.getInt(WEEK, 0); }
            public void masks(int value) { prefs.edit().putInt(WEEK, value).apply(); }
        }, UsageSdk.shared(app));
    }

    Usage(State state, Sink sink) {
        this.state = state;
        this.sink = sink;
    }

    static boolean answered(SharedPreferences prefs) { return prefs.contains(CONSENT); }
    boolean answered() { return state.choice() != null; }
    boolean enabled() { return Boolean.TRUE.equals(state.choice()); }

    void choose(boolean yes) {
        if (!yes) stop();
        state.choose(yes);
    }

    // Called after agreement and sign-in, also immediately after the reader chooses Yes.
    void opened(LocalDate day) {
        if (!enabled()) return;
        foregroundGranted = true;
        // Three 7-bit sets track counted opens, sent dates and the last submitted total.
        int index = day.getDayOfYear() - 1;
        boolean inWeek = day.getYear() == 2027 && index < 7;
        int dayBit = inWeek ? 1 << index : 0;
        int masks = state.masks();
        if ((masks & dayBit) == 0 && inWeek) {
            masks |= dayBit;
            state.masks(masks);
        }
        int attempted = dayBit << 7;
        if (!sink.start() || !inWeek || (masks & attempted) != 0) return;
        // Mark before handing off. There is no retry queue or delivery acknowledgment.
        state.masks((masks & 0x3fff) | attempted | ((masks & ALL_DAYS) << 14));
        sink.count(Integer.bitCount(masks & ALL_DAYS));
    }

    void record(Action action) {
        if (foregroundGranted && enabled() && sink.start()) sink.record(action);
    }

    // An authenticated share activity inherits consent, but must not count another app open.
    void editorAction(Action action) {
        if(enabled()&&sink.start())sink.record(action);
    }

    void stop() {
        foregroundGranted = false;
        sink.stop();
        // Forget unsent opens. The local guard keeps already counted days from being repeated.
        int masks = state.masks();
        if (masks != 0) state.masks((masks & ~ALL_DAYS) | ((masks >>> 14) & ALL_DAYS));
    }
}
