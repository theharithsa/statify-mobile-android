package com.statify.app;

import android.app.Application;
import android.content.Context;
import androidx.test.runner.AndroidJUnitRunner;

/** Inject a completely local account and transport before any startup work. */
public final class OfflineRunner extends AndroidJUnitRunner {
    public static final class TestApp extends StatifyApp {
        final java.util.List<Usage.Action> measured = new java.util.concurrent.CopyOnWriteArrayList<>();
        @Override Usage.Sink usageSink() {
            return new Usage.Sink() {
                @Override public void consent(boolean allow) {}
                @Override public Usage.Completion begin(Usage.Action action) {
                    return result -> measured.add(action);
                }
            };
        }
        @Override LiveClient createClient() { return new OfflineClient(this); }

        // Deny location in the permission-path test without modifying the device's grants.
        boolean denyLocation, checkedLocation;
        @Override public int checkSelfPermission(String permission) {
            if (denyLocation && android.Manifest.permission.ACCESS_COARSE_LOCATION.equals(permission)) {
                checkedLocation = true;
                return android.content.pm.PackageManager.PERMISSION_DENIED;
            }
            return super.checkSelfPermission(permission);
        }
    }

    @Override public Application newApplication(ClassLoader loader, String name, Context context)
            throws InstantiationException, IllegalAccessException, ClassNotFoundException {
        return super.newApplication(TestApp.class.getClassLoader(), TestApp.class.getName(), context);
    }

    @Override public void callApplicationOnCreate(Application app) {
        if (app.getSharedPreferences(LiveClient.STORE, Context.MODE_PRIVATE).contains("uid"))
            throw new IllegalStateException("Use a clean emulator without a connected profile.");
        super.callApplicationOnCreate(app);
    }
}
