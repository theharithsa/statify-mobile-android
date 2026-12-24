package com.statify.app;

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
    static int slot(int hour) { return hour / 6; }
}
