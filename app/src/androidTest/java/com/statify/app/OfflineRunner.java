package com.statify.app;

import android.app.Application;
import android.content.Context;
import androidx.test.runner.AndroidJUnitRunner;

/** Stop before application startup can resume a real account from a previous install. */
public final class OfflineRunner extends AndroidJUnitRunner {
    @Override public void callApplicationOnCreate(Application app) {
        if (app.getSharedPreferences("statify-live", Context.MODE_PRIVATE).contains("profile")) {
            throw new IllegalStateException("Use a clean emulator without a connected profile.");
        }
        super.callApplicationOnCreate(app);
    }
}
