package com.statify.app;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import androidx.core.location.LocationManagerCompat;
import androidx.core.os.CancellationSignal;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** One foreground approximate fix. Only a locality and its country leave this class. */
final class CityLocator {
    interface Callback { void result(String city, String country); }
    private static final ExecutorService DIRECTORY = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final CancellationSignal cancellation = new CancellationSignal();
    private final Runnable timeout = () -> finish("", "");
    private Callback listener;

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

    @SuppressWarnings("deprecation")
    private void locate(Context app) {
        if (listener == null) return;
        main.postDelayed(timeout, 10000);
        try {
            LocationManager manager = app.getSystemService(LocationManager.class);
            if (app.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
                    || manager == null) {
                finish("", ""); return;
            }
            String provider = android.os.Build.VERSION.SDK_INT >= 31 && manager.isProviderEnabled(LocationManager.FUSED_PROVIDER)
                    ? LocationManager.FUSED_PROVIDER : LocationManager.NETWORK_PROVIDER;
            if (!manager.isProviderEnabled(provider)) { finish("", ""); return; }
            LocationManagerCompat.getCurrentLocation(manager, provider,
                    cancellation, main::post, location -> resolve(app, location));
        } catch (RuntimeException ignored) { finish("", ""); }
    }

    @SuppressWarnings("deprecation")
    private void resolve(Context app, Location location) {
        if (listener == null) return;
        if (location == null || !usable(SystemClock.elapsedRealtimeNanos() - location.getElapsedRealtimeNanos(),
                location.getAccuracy())) { finish("", ""); return; }
        DIRECTORY.execute(() -> {
            if (cancellation.isCanceled()) return;
            try {
                String[] place = NearbyCity.find(app, location.getLatitude(), location.getLongitude());
                if (!cancellation.isCanceled()) main.post(() -> finish(place[0],place[1]));
                return;
            } catch (Exception ignored) { /* Allow manual search if unavailable. */ }
            main.post(() -> finish("", ""));
        });
    }

    private void finish(String city, String iso) {
        Callback callback = listener;
        cancel();
        if (callback != null) callback.result(city, iso);
    }
    void cancel() {
        listener = null;
        main.removeCallbacks(timeout);
        cancellation.cancel();
    }
}
