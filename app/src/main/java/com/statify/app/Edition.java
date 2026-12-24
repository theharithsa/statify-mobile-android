package com.statify.app;

import java.time.LocalDate;
import java.time.ZonedDateTime;

final class Edition {
    static final String[] period = {"Midnight", "Morning", "Noon", "Evening"};
    static final String[] topics = {
        "Nature", "Culture", "Sports", "Politics", "Philanthropy", "Technology", "Music",
        "Food", "Science", "Books", "Travel", "Design", "Business", "Wellness"
    };
    static final class Story {
        final int topic;
        final String headline, thought;
        Story(int topic, String headline, String thought) {
            this.topic = topic;
            this.headline = headline;
            this.thought = thought;
        }
    }
    // Keep the four-slot ID format so pre-upgrade history and links remain readable.
    static int slot(int hour) { return hour >= 6 && hour < 18 ? 1 : 3; }
    static LocalDate dateAt(ZonedDateTime local) {
        return local.getHour() < 6 ? local.toLocalDate().minusDays(1) : local.toLocalDate();
    }
    static long windowAt(ZonedDateTime local) {
        return EditionBook.window(dateAt(local), slot(local.getHour()));
    }
    static ZonedDateTime nextAt(ZonedDateTime local) {
        LocalDate date = local.toLocalDate();
        int hour = local.getHour();
        if (hour >= 18) date = date.plusDays(1);
        return date.atTime(slot(hour) == 1 ? 18 : 6, 0).atZone(local.getZone());
    }
}
