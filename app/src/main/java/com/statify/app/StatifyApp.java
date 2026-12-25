package com.statify.app;

import android.app.Application;

public class StatifyApp extends Application {
    private LiveClient client;

    LiveClient createClient() { return new LiveClient(this); }

    synchronized LiveClient client() {
        if (client == null) client = createClient();
        return client;
    }

    @Override public void onCreate() {
        super.onCreate();
        if (Agreement.current(client().prefs)) client().resume();
    }
}
