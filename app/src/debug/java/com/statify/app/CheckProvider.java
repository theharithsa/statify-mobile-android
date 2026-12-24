package com.statify.app;

import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory;

final class CheckProvider {
    static void install() {
        // The SDK generates a per-install debug token. Register it privately in Firebase.
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance(), false);
    }
}
