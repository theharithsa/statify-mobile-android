package com.statify.app;

import android.content.SharedPreferences;
import java.time.ZoneId;
import java.util.Map;

final class City {
    final String id, city, country, zone, region;

    City(String id, String city, String country, String zone) {
        this(id, city, country, zone, "");
    }

    City(String id, String city, String country, String zone, String region) {
        if (id == null || id.isEmpty() || city == null || city.trim().isEmpty()
                || country == null || !country.matches("[A-Z]{2}")) throw new IllegalArgumentException();
        this.zone = ZoneId.of(zone).getId();
        this.id = id;
        this.city = city;
        this.country = country;
        this.region = region == null ? "" : region;
    }

    static City read(Map<?, ?> record) {
        return new City((String) record.get("id"), (String) record.get("city"),
                (String) record.get("country"), (String) record.get("zone"), (String)record.get("region"));
    }

    static City restore(SharedPreferences prefs) {
        try {
            return new City(prefs.getString("id", ""), prefs.getString("city", ""),
                    prefs.getString("country", ""), prefs.getString("zone", ""), prefs.getString("region", ""));
        } catch (RuntimeException invalid) {
            return null;
        }
    }

    void write(SharedPreferences.Editor editor) {
        editor.putString("id", id).putString("city", city).putString("country", country).putString("zone", zone).putString("region", region);
    }

    String display() { return city + (region.isEmpty() ? "" : ", " + region) + ", " + country; }

    boolean matches(String name, String iso) {
        return city.equalsIgnoreCase(name.trim()) && country.equals(iso);
    }

    static City exact(Iterable<City> matches, String name, String iso) {
        City found = null;
        for (City match : matches) {
            if (!match.matches(name, iso)) continue;
            if (found != null && !found.id.equals(match.id)) return null;
            found = match;
        }
        return found;
    }
}
