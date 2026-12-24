package com.statify.app;

import android.app.Application;

/** FirebaseInitProvider is deliberately absent. The offline preview never starts Firebase. */
public final class StatifyApp extends Application {
    private LiveClient client;

    synchronized LiveClient client() {
        if (client == null) client = new LiveClient(this);
        return client;
    }

    @Override public void onCreate() {
        super.onCreate();
        client().resume();
    }
}
