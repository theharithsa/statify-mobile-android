package com.statify.app;

final class Edition {
    static final String[] period = {"Midnight", "Morning", "Noon", "Evening"};
    static final String[] weather = {"19°  Clear", "21°  Mist", "28°  Sunny", "23°  Light rain"};
    static final String[] topics = {"Nature", "Culture"};
    static final String[][] stories = {
        {"Lake survey records the return of night herons", "City library extends its weekend reading hours"},
        {"Cubbon Park opens a new trail beneath the rain trees", "A morning concert returns to the park bandstand"},
        {"Volunteers plant shade trees along the lake path", "Local artists turn a metro wall into a garden mural"},
        {"Rain brings a chorus of frogs back to the lake", "Neighbourhood bookshops host an evening of poetry"}
    };
    static final String[][] thoughts = {
        {"The world can take a turn while you rest.", "Leave a bookmark in today. Come back tomorrow."},
        {"Start small. A path is made one step at a time.", "Listen before the day asks you to make a sound."},
        {"Someone planted the shade you stand in.", "Give one idea a little more room today."},
        {"Let the rain take the last word today.", "Keep one line from today worth hearing again."}
    };
    static int slot(int hour) { return hour / 6; }
    static double score(int yes, int no) { return (1.0 + yes) / (2 + yes + no); }
    static int select(double nature, double culture, int slot) {
        return nature == culture ? slot % 2 : nature > culture ? 0 : 1;
    }
}
