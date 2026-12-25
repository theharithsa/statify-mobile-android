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
    interface Callback { void result(NearbyCity.Match match); }
    private static final ExecutorService DIRECTORY = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<CancellationSignal> requests = new ArrayList<>();
    private final Runnable timeout = () -> finish(null);
    private Callback listener;
    private int pending;
    private boolean resolving;

    static CityLocator start(Activity activity, Callback callback) {
        CityLocator result = new CityLocator(callback);
        Context app = activity.getApplicationContext();
        result.main.post(() -> result.locate(app));
        return result;
    }

    private CityLocator(Callback callback) { listener = callback; }

    static boolean usable(long ageNanos, float accuracy) {
        return ageNanos >= 0 && ageNanos <= 120_000_000_000L && accuracy > 0 && accuracy <= 20000;
    }

    static String country(String code) {
        return code != null && code.matches("[A-Za-z]{2}") ? code.toUpperCase(Locale.ROOT) : "";
    }

    private static boolean recent(Location fix) {
        return fix != null && usable(SystemClock.elapsedRealtimeNanos()-fix.getElapsedRealtimeNanos(),
                fix.getAccuracy());
    }

    private void locate(Context app) {
        if (listener == null) return;
        try {
            LocationManager manager = app.getSystemService(LocationManager.class);
            if (app.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED
                    || manager == null || !LocationManagerCompat.isLocationEnabled(manager)) {
                finish(null); return;
            }
            List<String> providers = new ArrayList<>();
            if (Build.VERSION.SDK_INT>=31) providers.add(LocationManager.FUSED_PROVIDER);
            providers.add(LocationManager.NETWORK_PROVIDER);
            providers.add(LocationManager.GPS_PROVIDER);
            providers.add(LocationManager.PASSIVE_PROVIDER);
            Location cached = null;
            for (String provider:providers) {
                try {
                    if (!manager.isProviderEnabled(provider)) continue;
                    Location fix=manager.getLastKnownLocation(provider);
                    if (recent(fix) && (cached==null || fix.getElapsedRealtimeNanos()>cached.getElapsedRealtimeNanos()))
                        cached=fix;
                } catch (IllegalArgumentException | SecurityException unavailable) { /* Try the next source. */ }
            }
            if (cached!=null) { resolve(app,cached); return; }
            // A fused provider can be enabled but silent. Try other enabled
            // providers at the same time, always under the same coarse grant.
            main.postDelayed(timeout, 11000);
            for (String provider:providers) {
                if (LocationManager.PASSIVE_PROVIDER.equals(provider)) continue;
                try {
                    if (!manager.isProviderEnabled(provider)) continue;
                    CancellationSignal request=new CancellationSignal();
                    LocationManagerCompat.getCurrentLocation(manager,provider,request,main::post,
                            fix -> resolve(app,fix));
                    requests.add(request);
                    pending++;
                } catch (RuntimeException unavailable) { /* Unsupported provider or coarse permission only. */ }
            }
            if (pending==0) finish(null);
        } catch (RuntimeException unavailable) { finish(null); }
    }

    private void resolve(Context app,Location fix) {
        if (listener==null || resolving) return;
        if (!recent(fix)) {
            if (--pending<=0) finish(null);
            return;
        }
        resolving=true;
        stopProviders();
        DIRECTORY.execute(() -> {
            try {
                NearbyCity.Match match=NearbyCity.find(app,fix.getLatitude(),fix.getLongitude(),fix.getAccuracy());
                main.post(() -> finish(match));
            } catch (java.io.IOException | RuntimeException invalid) { main.post(() -> finish(null)); }
        });
    }

    private void finish(NearbyCity.Match match) {
        Callback callback=listener;
        cancel();
        if (callback!=null) callback.result(match);
    }

    private void stopProviders() {
        main.removeCallbacks(timeout);
        for (CancellationSignal request:requests) request.cancel();
        requests.clear();
    }

    void cancel() {
        listener=null;
        stopProviders();
    }
}
