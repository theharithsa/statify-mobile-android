package com.statify.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class UsageTest {
    static final class Recorder implements Usage.Sink {
        final List<String> calls = new ArrayList<>();
        @Override public void consent(boolean allow) { calls.add("allow " + allow); }
        @Override public Usage.Completion begin(Usage.Action action) {
            calls.add("begin " + action.id);
            return result -> calls.add("end " + result);
        }
    }

    @Test public void noCallbackUntilRestoredAndNoLaterReplay() {
        Recorder sink = new Recorder();
        Usage usage = new Usage(sink);
        Usage.Span original = usage.begin(Usage.Action.LOAD_PROFILE);
        usage.event(Usage.Action.SIGN_IN);
        usage.consent(false);
        assertTrue(sink.calls.isEmpty());
        usage.consent(true);
        usage.consent(true);
        original.finish(Usage.Result.OK);
        usage.event(Usage.Action.SCREEN_TODAY);
        assertEquals(Arrays.asList("allow true","begin screen_today","end OK"), sink.calls);
    }

    @Test public void rejectStaleAsyncResultsAfterWithdrawalAndReenable() {
        Recorder sink = new Recorder();
        Usage usage = new Usage(sink);
        usage.consent(true);
        Usage.Span original = usage.begin(Usage.Action.LOAD_EDITION);
        usage.consent(false);
        usage.event(Usage.Action.SCREEN_PROFILE);
        usage.consent(true);
        original.finish(Usage.Result.OK);
        Usage.Span second = usage.begin(Usage.Action.LOAD_EDITION);
        second.finish(Usage.Result.FAILED);
        second.finish(Usage.Result.OK);
        assertEquals(Arrays.asList("allow true","begin load_edition","allow false","allow true",
                "begin load_edition","end FAILED"), sink.calls);
    }

    @Test public void signOutInvalidatesCallbacksWithoutReversingOptOut() {
        Recorder sink = new Recorder();
        Usage usage = new Usage(sink);
        usage.consent(true);
        Usage.Span pending = usage.begin(Usage.Action.LOAD_PROFILE);
        usage.endSession();
        pending.finish(Usage.Result.OK);
        usage.consent(false);
        usage.endSession();
        assertFalse(usage.enabled());
        assertEquals(Arrays.asList("allow true","begin load_profile","allow false"), sink.calls);
    }

    @Test public void noPrivateCallablesOrFreeFormAttributes() throws Exception {
        for (StatifyEndpoint endpoint : new StatifyEndpoint[] {
                StatifyEndpoint.PAUSE_HISTORY, StatifyEndpoint.PAUSE_PRESENCE,
                StatifyEndpoint.SET_TRAINING_CONSENT, StatifyEndpoint.REPORT_EDITION})
            assertNull(Usage.Action.request(endpoint));
        Set<String> fields = new HashSet<>(Arrays.asList("service.namespace", "service.name", "service.version",
                "deployment.environment.name","schema.version","statify.platform","event.authority",
                "statify.operation","statify.outcome","statify.duration_ms"));
        for (Usage.Action action : Usage.Action.values()) {
            assertTrue(action.id, ("statify_" + action.id).matches("[a-z][a-z_]{1,39}"));
            assertFalse(action.id.matches(".*(write|draft|line|support|contact|report|presence|join|vote|reaction|category|topic|location|thought_id).*"));
            JSONObject data = UsageSdk.payload(action, Usage.Result.OK, 50);
            assertEquals(fields.size(), data.length());
            for (String field : fields) assertTrue(field, data.has(field));
            assertEquals("client-observed", data.getString("event.authority"));
            assertEquals(action.id, data.getString("statify.operation"));
            assertEquals("ok", data.getString("statify.outcome"));
        }
    }

    @Test public void errorClassificationDropsMessages() {
        assertEquals(Usage.Result.TIMEOUT, Usage.Result.failure(new java.net.SocketTimeoutException("private")));
        assertEquals(Usage.Result.NETWORK, Usage.Result.failure(new java.io.IOException("private")));
        assertEquals(Usage.Result.FAILED, Usage.Result.failure(new IllegalStateException("private")));
    }

    @Test public void failingProviderCannotInterruptNetworkRevocation() {
        Recorder other = new Recorder();
        UsageSdk.bestEffort(() -> { throw new IllegalStateException("unavailable"); });
        UsageSdk.bestEffort(() -> other.consent(false));
        assertEquals(Arrays.asList("allow false"), other.calls);
    }

    @Test public void unavailableSdkCannotBlockTheApp() {
        Usage usage = new Usage(new Usage.Sink() {
            @Override public void consent(boolean allow) { throw new IllegalStateException(); }
            @Override public Usage.Completion begin(Usage.Action action) { throw new AssertionError(); }
        });
        usage.consent(true);
        usage.event(Usage.Action.SCREEN_TODAY);
        assertFalse(usage.enabled());
    }
}
