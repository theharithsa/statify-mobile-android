package com.statify.app;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.location.LocationListener;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import androidx.core.location.LocationManagerCompat;
import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailabilityLight;
import com.google.android.gms.location.CurrentLocationRequest;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.Granularity;
import com.google.android.gms.location.LastLocationRequest;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** A single foreground lookup. Android estimates position, the bundled directory resolves the city. */
final class CityLocator {
    enum Issue {
        PERMISSION("Allow approximate location while using Statify, or search by name."),
        DISABLED("Location is off on this phone. Turn it on or search by name."),
        ACCURACY("Google Location Accuracy is off. To use nearby Wi-Fi and mobile networks, turn it on in Location settings and retry. You can also search by name."),
        NO_FIX("No recent position yet. Check Wi-Fi or mobile data and Location settings, then try again or search by name."),
        OUTSIDE("There’s no listed city nearby. Search for a city in your time zone."),
        DIRECTORY("The local city list couldn’t open. Search by name instead."),
        OLDER("These suggestions use your last known position. Check the city before continuing.");

        final String message;
        Issue(String message) { this.message = message; }
        boolean openLocationSettings() { return this==DISABLED || this==ACCURACY || this==NO_FIX; }
    }
    interface Callback { void result(NearbyCity.Match match, Issue issue); }
    private static final ExecutorService DIRECTORY = Executors.newSingleThreadExecutor();
    private static final long CURRENT = 30_000_000_000L;
    private static final long CACHE_MS = 120_000;
    private static final long WINDOW_MS = 11_000;
    private final Handler main = new Handler(Looper.getMainLooper());
    private LocationManager nativeManager;
    private final LocationListener nativeFix=new LocationListener() {
        @Override public void onLocationChanged(Location fix) {
            if (listener==null || resolving) return;
            consider(fix,false,true);
            settle();
        }
        @Override public void onStatusChanged(String provider,int status,Bundle extras) {}
        @Override public void onProviderEnabled(String provider) {}
        @Override public void onProviderDisabled(String provider) {}
    };
    private final CancellationTokenSource fused = new CancellationTokenSource();
    private final Context app;
    private final Runnable timeout = this::select;
    private Callback listener;
    private Location candidate, cached, platformHint;
    private long startedAt;
    private int pending;
    private boolean resolving, accuracyDisabled, conflict, nativeCandidate;

    static CityLocator start(Activity activity, Callback callback) {
        CityLocator result = new CityLocator(activity.getApplicationContext(), callback);
        result.main.post(result::locate);
        return result;
    }

    private CityLocator(Context app, Callback callback) { this.app = app; listener = callback; }

    static boolean usable(long ageNanos, float accuracy) {
        return ageNanos >= 0 && ageNanos <= CACHE_MS * 1_000_000L && accuracy > 0 && accuracy <= 20000;
    }

    static String country(String code) {
        return code != null && code.matches("[A-Za-z]{2}") ? code.toUpperCase(Locale.ROOT) : "";
    }

    static boolean better(long age, float accuracy, long priorAge, float priorAccuracy) {
        if (!usable(age,accuracy)) return false;
        if (!usable(priorAge,priorAccuracy)) return true;
        if ((age<=CURRENT) != (priorAge<=CURRENT)) return age<=CURRENT;
        return accuracy < priorAccuracy || (accuracy==priorAccuracy && age<priorAge);
    }

    private static long age(Location fix, long now) {
        return fix==null ? -1 : now-fix.getElapsedRealtimeNanos();
    }

    // Framework "current" can be an immediate cached reply. A pre-request fix
    // may suggest a city, but must never win a race or move an edition clock.
    static boolean fresh(boolean lastKnown, long measuredAt, long startedAt, long now) {
        return !lastKnown && measuredAt>=startedAt && measuredAt<=now && now-measuredAt<=CURRENT;
    }

    // An approximate provider may repeat a previously blurred position with
    // a new timestamp. Independent contradictory fixes need reader review.
    static boolean disagree(double km,float firstMetres,float secondMetres) {
        return km>5+(firstMetres+secondMetres)/1000.0;
    }

    private void consider(Location fix, boolean lastKnown,boolean platform) {
        if (fix==null || !NearbyCity.valid(fix.getLatitude(),fix.getLongitude())
                || (fix.getLatitude()==0 && fix.getLongitude()==0)) return;
        long now=SystemClock.elapsedRealtimeNanos();
        boolean current=fresh(lastKnown,fix.getElapsedRealtimeNanos(),startedAt,now);
        Location previous=current ? candidate : cached;
        if (!usable(age(fix,now),fix.getAccuracy())) return;
        if (platform && !current && (platformHint==null || age(fix,now)<age(platformHint,now)))
            platformHint=fix;
        boolean differs=current && previous!=null && disagree(NearbyCity.km(fix.getLatitude(),fix.getLongitude(),
                previous.getLatitude(),previous.getLongitude()),fix.getAccuracy(),previous.getAccuracy());
        conflict|=differs;
        if (differs && nativeCandidate!=platform) {
            if (!platform) return;
        } else if (!better(age(fix,now),fix.getAccuracy(),age(previous,now),previous==null ? 0 : previous.getAccuracy())) return;
        if (current) { candidate=fix; nativeCandidate=platform; }
        else cached=fix;
    }

    private Issue blocked() {
        if (app.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED)
            return Issue.PERMISSION;
        LocationManager manager=app.getSystemService(LocationManager.class);
        return manager!=null && !LocationManagerCompat.isLocationEnabled(manager) ? Issue.DISABLED : null;
    }

    private void locate() {
        if (listener==null) return;
        try {
            Issue unavailable=blocked();
            if (unavailable!=null) { finish(null,unavailable); return; }
            startedAt=SystemClock.elapsedRealtimeNanos();
            main.postDelayed(timeout,WINDOW_MS);
            requestPlayServices();
            LocationManager manager=app.getSystemService(LocationManager.class);
            if (manager!=null) {
                if (Build.VERSION.SDK_INT>=31) requestNative(manager,LocationManager.FUSED_PROVIDER);
                requestNative(manager,LocationManager.NETWORK_PROVIDER);
                requestNative(manager,LocationManager.GPS_PROVIDER);
                requestNative(manager,LocationManager.PASSIVE_PROVIDER);
            }
            if (pending==0) select();
        } catch (RuntimeException unavailable) {
            if (pending==0) select();
        }
    }

    static CurrentLocationRequest currentRequest() {
        return new CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_BALANCED_POWER_ACCURACY)
                .setGranularity(Granularity.GRANULARITY_COARSE)
                .setMaxUpdateAgeMillis(0)
                .setDurationMillis(WINDOW_MS-1000)
                .build();
    }

    private void requestPlayServices() {
        if (app.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED) return;
        FusedLocationProviderClient client;
        try {
            // Do not launch a Play services repair dialog on an unsupported device.
            if (GoogleApiAvailabilityLight.getInstance().isGooglePlayServicesAvailable(app)!=ConnectionResult.SUCCESS)
                return;
            client=LocationServices.getFusedLocationProviderClient(app);
            client.getCurrentLocation(currentRequest(),fused.getToken()).addOnCompleteListener(main::post,
                    task->received(task.isSuccessful() ? task.getResult() : null,false));
            pending++;
        } catch (RuntimeException unsupported) { return; }
        try {
            // Only used to explain a failed fix. Never turn this setting on for the reader.
            LocationServices.getSettingsClient(app).isGoogleLocationAccuracyEnabled().addOnCompleteListener(main::post,
                    task->{
                        if (listener==null || resolving) return;
                        accuracyDisabled=task.isSuccessful() && Boolean.FALSE.equals(task.getResult());
                        received(null,false);
                    });
            pending++;
        } catch (RuntimeException unsupported) { /* Older Play services may lack the setting. */ }
        try {
            LastLocationRequest last=new LastLocationRequest.Builder()
                    .setGranularity(Granularity.GRANULARITY_COARSE).setMaxUpdateAgeMillis(CACHE_MS).build();
            client.getLastLocation(last).addOnCompleteListener(main::post,
                    task->received(task.isSuccessful() ? task.getResult() : null,true));
            pending++;
        } catch (RuntimeException unsupported) { /* The current request is independent of the cache. */ }
    }

    private void requestNative(LocationManager manager,String provider) {
        if (app.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED) return;
        try {
            if (!manager.isProviderEnabled(provider)) return;
            consider(manager.getLastKnownLocation(provider),true,true);
        } catch (RuntimeException unavailable) { /* A cache failure must not prevent a live request. */ }
        if (LocationManager.PASSIVE_PROVIDER.equals(provider)) return;
        try {
            // getCurrentLocation may immediately return the old cached position.
            // Listen only within this foreground request, until the first fixes settle.
            manager.requestLocationUpdates(provider,0L,0f,nativeFix,main.getLooper());
            if (nativeManager==null) pending++;
            nativeManager=manager;
        } catch (RuntimeException unavailable) { /* Unsupported provider or coarse permission only. */ }
    }

    private void received(Location fix,boolean lastKnown) {
        if (listener==null || resolving) return;
        consider(fix,lastKnown,false);
        if (--pending<=0) { select(); return; }
        settle();
    }

    private void settle() {
        // Only a usable, newly measured position can shorten the shared deadline.
        if (candidate!=null && candidate.getAccuracy()<=5000) main.postDelayed(timeout,1400);
    }

    private void checkLatest(String provider) {
        if (app.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED) return;
        try {
            Location fix=nativeManager.getLastKnownLocation(provider);
            if (fix!=null && fix.getElapsedRealtimeNanos()>=startedAt) consider(fix,false,true);
        } catch (RuntimeException unavailable) { /* A provider may have been disabled. */ }
    }

    private void select() {
        if (listener==null || resolving) return;
        resolving=true;
        // Approximate callbacks are rate limited. A framework fix measured
        // *during* this request can predate the next allowed notification.
        if (nativeManager!=null) {
            if (Build.VERSION.SDK_INT>=31) checkLatest(LocationManager.FUSED_PROVIDER);
            checkLatest(LocationManager.NETWORK_PROVIDER);
            checkLatest(LocationManager.GPS_PROVIDER);
        }
        stopProviders();
        // A freshly timestamped Play response can still repeat an older
        // approximate position. Do not change cities if the phone itself
        // just saw a very different one. Show that hint for review only.
        if (candidate!=null && !nativeCandidate && platformHint!=null &&
                age(platformHint,SystemClock.elapsedRealtimeNanos())<=CURRENT &&
                disagree(NearbyCity.km(candidate.getLatitude(),candidate.getLongitude(),
                        platformHint.getLatitude(),platformHint.getLongitude()),
                        candidate.getAccuracy(),platformHint.getAccuracy())) {
            cached=platformHint;
            candidate=null;
            conflict=true;
        }
        boolean fallback=candidate==null;
        Location fix=fallback ? cached : candidate;
        candidate=cached=platformHint=null;
        long elapsed=age(fix,SystemClock.elapsedRealtimeNanos());
        if (fix==null || !usable(elapsed,fix.getAccuracy())) {
            finish(null,accuracyDisabled ? Issue.ACCURACY : Issue.NO_FIX);
            return;
        }
        DIRECTORY.execute(() -> {
            try {
                NearbyCity.Match match=NearbyCity.find(app,fix.getLatitude(),fix.getLongitude(),fix.getAccuracy());
                Issue issue=match==null ? Issue.OUTSIDE : fallback || elapsed>CURRENT ? Issue.OLDER : null;
                NearbyCity.Match result=match!=null && conflict ? match.requireReview() : match;
                main.post(() -> finish(result,issue));
            } catch (java.io.IOException | RuntimeException invalid) { main.post(() -> finish(null,Issue.DIRECTORY)); }
        });
    }

    private void finish(NearbyCity.Match match, Issue issue) {
        Callback callback=listener;
        cancel();
        if (callback==null) return;
        // Permission or the device switch can change while the providers are running.
        Issue unavailable;
        try { unavailable=blocked(); }
        catch (RuntimeException failure) { unavailable=Issue.NO_FIX; }
        if (unavailable!=null) callback.result(null,unavailable);
        else callback.result(match,issue);
    }

    private void stopProviders() {
        main.removeCallbacks(timeout);
        fused.cancel();
        if (nativeManager!=null) {
            try { nativeManager.removeUpdates(nativeFix); }
            catch (RuntimeException unavailable) { /* Permission may have changed during the request. */ }
            nativeManager=null;
        }
    }

    void cancel() {
        listener=null;
        candidate=cached=platformHint=null;
        stopProviders();
    }
}
