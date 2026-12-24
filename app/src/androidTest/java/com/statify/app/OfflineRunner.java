package com.statify.app;

import android.app.Application;
import android.content.Context;
import androidx.test.runner.AndroidJUnitRunner;

/** Inject a completely local account and transport before any startup work. */
public final class OfflineRunner extends AndroidJUnitRunner {
    public static final class TestApp extends StatifyApp {
        @Override LiveClient createClient() { return new OfflineClient(this); }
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
