package com.statify.app;

import android.app.Application;

public class StatifyApp extends Application {
    private LiveClient client;

    Usage.Sink usageSink() { return new UsageSdk(this); }

    LiveClient createClient() { return new LiveClient(this); }

    synchronized LiveClient client() {
        if (client == null) client = createClient();
        return client;
    }

    @Override public void onCreate() {
        super.onCreate();
        client().restoreUsage();
        client().resume();
    }
}
