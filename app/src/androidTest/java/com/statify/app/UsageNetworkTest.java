package com.statify.app;

import android.net.NetworkCapabilities;
import android.os.Build;
import org.junit.Test;
import static org.junit.Assert.assertFalse;

public final class UsageNetworkTest {
    @Test public void missingAndUnvalidatedNetworksAreOffline() {
        assertFalse(UsageSdk.validated(null));
        if (Build.VERSION.SDK_INT >= 30)
            assertFalse(UsageSdk.validated(new NetworkCapabilities()));
    }
}
