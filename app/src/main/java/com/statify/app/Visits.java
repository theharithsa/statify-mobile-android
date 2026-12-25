package com.statify.app;

import android.content.SharedPreferences;
import java.time.LocalDate;
import java.util.*;

/** Local visits are separate from history and from the opt-in week counter. */
final class Visits {
    static final String KEY="visits.editionDays";
    static LocalDate date(long window){return LocalDate.ofEpochDay(Math.floorDiv(window,4L));}
    static int count(SharedPreferences p){return p.getStringSet(KEY,Collections.emptySet()).size();}
    static synchronized boolean record(SharedPreferences p,long window){
        Set<String> days=new HashSet<>(p.getStringSet(KEY,Collections.emptySet()));
        if(!days.add(date(window).toString()))return false;
        p.edit().putStringSet(KEY,days).apply();
        return true;
    }
}
