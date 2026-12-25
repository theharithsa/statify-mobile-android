package com.statify.app;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import androidx.core.location.LocationManagerCompat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** One cancellable, foreground-only approximate fix. No address service or network geocoding. */
final class CityLocator {
    enum Issue {
        PERMISSION("Allow approximate location while using Statify, or search by name."),
        DISABLED("Location is off on this phone. Turn it on or search by name."),
        NO_FIX("Your phone couldn’t get a recent position. Try again near a window or search by name."),
        OUTSIDE("There’s no listed city nearby. Search for a city in your time zone."),
        DIRECTORY("The local city list couldn’t open. Search by name instead."),
        OLDER("These suggestions use your last known position. Check the city before continuing.");

        final String message;
        Issue(String message) { this.message = message; }
    }
    interface Callback { void result(NearbyCity.Match match, Issue issue); }
    private static final ExecutorService DIRECTORY = Executors.newSingleThreadExecutor();
    private static final long CURRENT = 30_000_000_000L;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<CancellationSignal> requests = new ArrayList<>();
    private final Context app;
    private final Runnable timeout = this::select;
    private Callback listener;
    private Location candidate;
    private int pending;
    private boolean resolving;

    static CityLocator start(Activity activity, Callback callback) {
        CityLocator result = new CityLocator(activity.getApplicationContext(), callback);
        result.main.post(result::locate);
        return result;
    }

    private CityLocator(Context app, Callback callback) { this.app = app; listener = callback; }

    static boolean usable(long ageNanos, float accuracy) {
        return ageNanos >= 0 && ageNanos <= 120_000_000_000L && accuracy > 0 && accuracy <= 20000;
    }

    static String country(String code) {
        return code != null && code.matches("[A-Za-z]{2}") ? code.toUpperCase(Locale.ROOT) : "";
    }

    // Prefer a current reading over an old cache. Within the same age group,
    // a broad network estimate must not displace a better fix by arriving last.
    static boolean better(long age, float accuracy, long priorAge, float priorAccuracy) {
        if (!usable(age,accuracy)) return false;
        if (!usable(priorAge,priorAccuracy)) return true;
        if ((age<=CURRENT) != (priorAge<=CURRENT)) return age<=CURRENT;
        return accuracy < priorAccuracy || (accuracy==priorAccuracy && age<priorAge);
    }

    private static long age(Location fix, long now) {
        return fix==null ? -1 : now-fix.getElapsedRealtimeNanos();
    }

    private void consider(Location fix) {
        if (fix==null || !NearbyCity.valid(fix.getLatitude(),fix.getLongitude())
                || (fix.getLatitude()==0 && fix.getLongitude()==0)) return;
        long now=SystemClock.elapsedRealtimeNanos();
        if (better(age(fix,now),fix.getAccuracy(),age(candidate,now),candidate==null ? 0 : candidate.getAccuracy()))
            candidate=fix;
    }

    private void locate() {
        if (listener == null) return;
        try {
            if (app.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED) {
                finish(null,Issue.PERMISSION); return;
            }
            LocationManager manager = app.getSystemService(LocationManager.class);
            if (manager == null || !LocationManagerCompat.isLocationEnabled(manager)) {
                finish(null,Issue.DISABLED); return;
            }
            List<String> providers = new ArrayList<>();
            if (Build.VERSION.SDK_INT>=31) providers.add(LocationManager.FUSED_PROVIDER);
            providers.add(LocationManager.NETWORK_PROVIDER);
            providers.add(LocationManager.GPS_PROVIDER);
            providers.add(LocationManager.PASSIVE_PROVIDER);
            for (String provider:providers) {
                try {
                    if (manager.isProviderEnabled(provider)) consider(manager.getLastKnownLocation(provider));
                } catch (IllegalArgumentException | SecurityException unavailable) { /* Try the next source. */ }
            }
            if (candidate!=null && age(candidate,SystemClock.elapsedRealtimeNanos())<=10_000_000_000L
                    && candidate.getAccuracy()<=3000) { select(); return; }
            // Keep the cache as a fallback, not an excuse to skip the current fix.
            main.postDelayed(timeout, 11000);
            for (String provider:providers) {
                if (LocationManager.PASSIVE_PROVIDER.equals(provider)) continue;
                try {
                    if (!manager.isProviderEnabled(provider)) continue;
                    CancellationSignal request=new CancellationSignal();
                    LocationManagerCompat.getCurrentLocation(manager,provider,request,main::post,this::received);
                    requests.add(request);
                    pending++;
                } catch (RuntimeException unavailable) { /* Unsupported provider or coarse permission only. */ }
            }
            if (pending==0) select();
        } catch (RuntimeException unavailable) { finish(null,Issue.NO_FIX); }
    }

    private void received(Location fix) {
        if (listener==null || resolving) return;
        consider(fix);
        if (--pending<=0) { select(); return; }
        // Allow a racing provider to improve a good fix. An old or very broad
        // estimate gets the full remaining window, never another 11 seconds.
        if (candidate!=null && age(candidate,SystemClock.elapsedRealtimeNanos())<=CURRENT
                && candidate.getAccuracy()<=5000) main.postDelayed(timeout,800);
    }

    private void select() {
        if (listener==null || resolving) return;
        resolving=true;
        stopProviders();
        Location fix=candidate;
        candidate=null;
        long elapsed=age(fix,SystemClock.elapsedRealtimeNanos());
        if (fix==null || !usable(elapsed,fix.getAccuracy())) { finish(null,Issue.NO_FIX); return; }
        DIRECTORY.execute(() -> {
            try {
                NearbyCity.Match match=NearbyCity.find(app,fix.getLatitude(),fix.getLongitude(),fix.getAccuracy());
                Issue issue=match==null ? Issue.OUTSIDE : elapsed>CURRENT ? Issue.OLDER : null;
                main.post(() -> finish(match,issue));
            } catch (java.io.IOException | RuntimeException invalid) { main.post(() -> finish(null,Issue.DIRECTORY)); }
        });
    }

    private void finish(NearbyCity.Match match, Issue issue) {
        Callback callback=listener;
        cancel();
        if (callback!=null) callback.result(match,issue);
    }

    private void stopProviders() {
        main.removeCallbacks(timeout);
        for (CancellationSignal request:requests) request.cancel();
        requests.clear();
    }

    void cancel() {
        listener=null;
        candidate=null;
        stopProviders();
    }
}
