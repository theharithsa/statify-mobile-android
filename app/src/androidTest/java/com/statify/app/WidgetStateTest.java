package com.statify.app;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.test.core.app.ApplicationProvider;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Collections;
import java.util.Map;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Instrument the real selection, cache, clock and account boundaries with an offline reader. */
public final class WidgetStateTest {
    private static final City CITY = new City("bengaluru", "Bengaluru", "IN", "Asia/Kolkata");
    // EditionThought validates the real clock too. Keep upcoming synthetic expiries in the future.
    private static final ZonedDateTime MORNING = ZonedDateTime.now(ZoneId.of(CITY.zone))
            .toLocalDate().plusDays(1).atTime(6, 0).atZone(ZoneId.of(CITY.zone));
    private static final long EXPIRES = MORNING.plusHours(1).toInstant().toEpochMilli();
    private static final long WINDOW = Edition.windowAt(MORNING);
    private static final String CACHE = EditionThought.CACHE + WINDOW;
    private static final String CHOICE = "usage.opt-in.v1";
    private Context app;
    private OfflineClient client;
    private SharedPreferences prefs, editorial;

    @Before public void setUp() {
        app = ApplicationProvider.getApplicationContext();
        client = (OfflineClient) LiveClient.get(app);
        client.simulatedCredential = null;
        client.ending = false;
        prefs = client.prefs;
        editorial = app.getSharedPreferences("editorial-public-v1", Context.MODE_PRIVATE);
        assertTrue(editorial.edit().clear().commit());
        OnlineLibrary.resetForTest();
        SharedPreferences.Editor e = prefs.edit().clear()
                .putString("uid", "widget-test").putBoolean(CHOICE, false);
        CITY.write(e);
        assertTrue(e.commit());
        assertTrue(Agreement.accept(prefs));
        Visits.record(prefs, WINDOW - 12);
    }

    @After public void tearDown() {
        client.ending = false;
        client.simulatedCredential = null;
        client.clearReader();
        assertTrue(editorial.edit().clear().commit());
        OnlineLibrary.resetForTest();
    }

    private WidgetState snapshot() { return WidgetState.read(app, MORNING.toInstant()); }

    private void assertLocked() {
        WidgetState locked = snapshot();
        assertFalse(locked.ready);
        assertNull(locked.thought);
        assertEquals(0, locked.days);
        assertEquals(0, locked.nextUpdateMillis);
    }

    @Test public void accountAndConsentBoundariesImmediatelyHideTheReader() {
        Visits.record(prefs, WINDOW);
        assertTrue(snapshot().ready);
        assertEquals(2, snapshot().days);
        client.ending = true;
        assertLocked();
        client.ending = false;
        client.simulatedCredential = "different-reader";
        assertLocked();
        client.simulatedCredential = "";
        assertLocked();
        client.simulatedCredential = null;
        prefs.edit().remove(CHOICE).apply();
        assertLocked();
        prefs.edit().putBoolean(CHOICE, true).remove(Agreement.DATE_KEY).apply();
        assertLocked();
        assertTrue(Agreement.accept(prefs));
        assertTrue(snapshot().ready);
        prefs.edit().remove("zone").apply();
        assertLocked();
        client.signOutLocally();
        assertLocked();
    }

    @Test public void noVisitNoRequestNoHistoryOrAnalyticsBeforeOpening() {
        prefs.edit().putBoolean("sync", true).putString("style", "reflective")
                .putStringSet("categories", Collections.singleton("love"))
                .putString("rotation.seen", "life-001,love-001").apply();
        Visits.record(prefs, WINDOW - 12);
        Visits.record(prefs, WINDOW - 10);
        Visits.record(prefs, WINDOW - 4);
        Map<String, ?> before = prefs.getAll();
        int calls = client.editionRequests, joins = client.presenceRequests.size();
        WidgetState first = snapshot();
        assertNotNull(first.thought);
        assertTrue(first.preview);
        assertEquals(first.thought, snapshot().thought);
        assertEquals(2, first.days);
        assertEquals(before, prefs.getAll());
        assertEquals(calls, client.editionRequests);
        assertEquals(joins, client.presenceRequests.size());
        // Only the actual reader makes the first pin and advances the rotation.
        assertNull(VisibleThought.id(prefs, WINDOW));
        assertEquals(first.thought, ThoughtLibrary.forWindow(app, WINDOW, client));
        assertEquals(first.thought, snapshot().thought);
        assertNotNull(VisibleThought.id(prefs, WINDOW));
        assertFalse(snapshot().preview);
    }

    @Test public void noDaysShowsOpenStatifyAndOnlyAnActualVisitTurnsTheLineGold() {
        prefs.edit().remove(Visits.KEY).apply();
        assertLocked();
        assertTrue(Visits.record(prefs, WINDOW - 4));
        assertEquals(1, snapshot().days);
        assertFalse(snapshot().visitedToday);
        assertTrue(Visits.record(prefs, WINDOW));
        assertTrue(snapshot().visitedToday);
        assertEquals(2, snapshot().days);
        assertFalse(Visits.record(prefs, WINDOW + 2));
        assertTrue(WidgetState.read(app, MORNING.plusHours(12).toInstant()).visitedToday);
        assertFalse(WidgetState.read(app, MORNING.plusDays(1).toInstant()).visitedToday);
    }

    @Test public void editionClockUsesTheCityBeforeDawnAtSixAndThroughDst() {
        Instant six = MORNING.toInstant();
        WidgetState dawn = WidgetState.read(app, six.minusSeconds(1));
        assertTrue(dawn.evening);
        assertEquals(six.toEpochMilli(), dawn.nextUpdateMillis);
        assertFalse(snapshot().evening);
        assertEquals(0,snapshot().editionHour);
        assertEquals(11,dawn.editionHour);
        assertEquals(six.plusSeconds(3600).toEpochMilli(), snapshot().nextUpdateMillis);
        assertEquals(7, WidgetState.read(app, six.plusSeconds(26100)).editionHour);
        WidgetState dusk = WidgetState.read(app, six.plusSeconds(43200));
        assertTrue(dusk.evening);
        assertEquals(0,dusk.editionHour);
        assertEquals(six.plusSeconds(46800).toEpochMilli(), dusk.nextUpdateMillis);
        SharedPreferences.Editor e = prefs.edit();
        new City("london", "London", "GB", "Europe/London").write(e);
        e.apply();
        WidgetState spring = WidgetState.read(app, Instant.parse("2027-03-27T18:00:00Z"));
        assertTrue(spring.evening);
        assertEquals(Instant.parse("2027-03-27T19:00:00Z").toEpochMilli(), spring.nextUpdateMillis);
        WidgetState london = WidgetState.read(app, Instant.parse("2027-03-28T04:30:00Z"));
        assertEquals(11,london.editionHour);
        assertEquals(Instant.parse("2027-03-28T05:00:00Z").toEpochMilli(), london.nextUpdateMillis);
    }

    @Test public void localChoiceSurvivesRotationRecoveryButHoldsWinImmediately() {
        String id = "growth-003";
        String text = ThoughtLibrary.text(app, id);
        ThoughtLibrary.record(app, prefs, WINDOW, id);
        assertEquals(text, snapshot().thought);
        assertTrue(VisibleThought.claim(prefs, WINDOW, id, VisibleThought.Source.LOCAL));
        assertEquals(text, snapshot().thought);
        OnlineLibrary.hold(app, "thought:" + id);
        assertNull(snapshot().thought);
        assertEquals(text, ThoughtLibrary.text(app, id)); // A widget must not change the open page.
        OnlineLibrary.resetForTest();
        assertNull(snapshot().thought);
        assertNull(ThoughtLibrary.text(app, id));
    }

    private JSONObject issued(String id) throws Exception {
        return new JSONObject().put("slot", 1).put("localDate", MORNING.toLocalDate().toString())
                .put("editionId", Edition.id(WINDOW)).put("city", CITY.city).put("country", CITY.country)
                .put("zone", CITY.zone).put("expiresMs", EXPIRES)
                .put("thoughtId", id).put("thought", ThoughtLibrary.text(app, id)).put("sensitive", false);
    }

    @Test public void serverAndAlertPinsRequireVerifiedNonSensitiveWording() throws Exception {
        String id = "life-001";
        assertTrue(VisibleThought.claim(prefs, WINDOW, id, VisibleThought.Source.ALERT));
        assertNull(snapshot().thought);
        assertTrue(VisibleThought.claim(prefs, WINDOW, id, VisibleThought.Source.ISSUED));
        assertNull(snapshot().thought);
        prefs.edit().putString(CACHE, issued(id).toString()).apply();
        assertEquals(ThoughtLibrary.text(app, id), snapshot().thought);
        assertEquals(EXPIRES, snapshot().nextUpdateMillis);
        assertNull(WidgetState.read(app, Instant.ofEpochMilli(EXPIRES)).thought);
        prefs.edit().putBoolean("remember", false).apply();
        assertNull(snapshot().thought);
        prefs.edit().putBoolean("remember", true).apply();
        for (String invalid : new String[] {
                "malformed", issued(id).put("sensitive", true).toString(),
                issued(id).put("thought", "Unverified replacement").toString(),
                issued(id).put("city", "Other city").toString(),
                issued(id).put("expiresMs", 1).toString(), issued("growth-003").toString()
        }) {
            prefs.edit().putString(CACHE, invalid).apply();
            assertNull(snapshot().thought);
            assertEquals(invalid, prefs.getString(CACHE, null));
        }
    }

    @Test public void verifiedPinNeedsNoHistoryAndExpiresEvenAfterOfflineRecovery() throws Exception {
        prefs.edit().putBoolean("remember", false).apply();
        EditionThought item = new EditionThought(issued("life-001"), WINDOW);
        assertTrue(VisibleThought.claimIssued(client, item));
        item.cache(prefs);
        assertFalse(prefs.contains(CACHE));
        assertFalse(prefs.getAll().containsValue(item.thought));
        assertEquals(item.thought, snapshot().thought);
        assertEquals(EXPIRES, snapshot().nextUpdateMillis);
        assertEquals(item.thought, ThoughtLibrary.forWindow(app, WINDOW, client));
        assertTrue(VisibleThought.local(prefs, WINDOW));
        assertEquals(item.thought, snapshot().thought);
        WidgetState expired = WidgetState.read(app, Instant.ofEpochMilli(EXPIRES));
        assertNull(expired.thought);
        assertEquals(MORNING.plusHours(12).toInstant().toEpochMilli(), expired.nextUpdateMillis);
        SharedPreferences.Editor e = prefs.edit();
        new EditionBook(prefs).changeCity(e);
        e.apply();
        assertFalse(prefs.contains(VisibleThought.WIDGET_UNTIL));
    }

    @Test public void sensitiveUpdateConcealsSamePinAfterHistoryClearAndOfflineRecovery() throws Exception {
        String id = "life-001";
        EditionThought ordinary = new EditionThought(issued(id), WINDOW);
        assertTrue(VisibleThought.claimIssued(client, ordinary));
        ordinary.cache(prefs);
        assertEquals(ordinary.thought, snapshot().thought);
        EditionThought sensitive = new EditionThought(issued(id).put("sensitive", true), WINDOW);
        assertTrue(VisibleThought.claimIssued(client, sensitive));
        assertNull(snapshot().thought); // Even while the old non-sensitive cache is still present.
        new EditionBook(prefs).clearHistory();
        prefs.edit().putBoolean("remember", false).apply();
        assertNull(snapshot().thought);
        assertEquals(sensitive.thought, ThoughtLibrary.forWindow(app, WINDOW, client));
        assertTrue(VisibleThought.local(prefs, WINDOW));
        assertNull(snapshot().thought);
        assertTrue(VisibleThought.claim(prefs, WINDOW + 2, id, VisibleThought.Source.LOCAL));
        assertEquals(ordinary.thought, WidgetState.read(app, MORNING.plusHours(12).toInstant()).thought);
    }

    @Test public void historyFreeAlertsAndMismatchesStayConcealedOnRecovery() throws Exception {
        String id = "life-001";
        prefs.edit().putBoolean("remember", false).apply();
        assertTrue(VisibleThought.claim(prefs, WINDOW, id, VisibleThought.Source.ALERT));
        ThoughtLibrary.forWindow(app, WINDOW, client);
        assertNull(snapshot().thought);
        SharedPreferences.Editor clear = prefs.edit();
        VisibleThought.clear(clear);
        clear.apply();
        EditionThought changed = new EditionThought(issued(id).put("thought", "Unverified"), WINDOW);
        assertTrue(VisibleThought.claimIssued(client, changed));
        assertNull(snapshot().thought);
        ThoughtLibrary.forWindow(app, WINDOW, client);
        assertNull(snapshot().thought);
    }

    @Test public void rejectsRetiredWrongSlotAndRestrictedReadings() throws Exception {
        for (String id : new String[]{"life-014", "life-004", "business-003", "unknown-123"}) {
            JSONObject item = issued(id);
            if (!item.has("thought")) item.put("thought", "Unavailable");
            prefs.edit().putString(CACHE, item.toString()).apply();
            assertNull(snapshot().thought);
        }
        prefs.edit().putStringSet("categories", Collections.singleton("business"))
                .putString(CACHE, issued("business-003").toString()).apply();
        assertEquals(ThoughtLibrary.text(app, "business-003"), snapshot().thought);
    }
}
