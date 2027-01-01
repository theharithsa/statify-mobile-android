package com.statify.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Instrumentation;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.intent.IntentStubberRegistry;

import com.google.firebase.FirebaseApp;

import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/** Fresh and upgrading readers use the production screens with OfflineRunner's local transport. */
public final class AgreementFlowTest {
    private final AppFlows flow = new AppFlows();
    private SharedPreferences prefs;

    @Before public void start() {
        flow.freshInstall();
        prefs = flow.client.prefs;
    }

    @After public void close() {
        flow.client.simulatedCredential = null;
        flow.close();
    }

    private void upgrade() {
        flow.screen.close();
        SharedPreferences.Editor reader = prefs.edit().putString("uid", "reader")
                .putBoolean("usage", true).putBoolean("notifications", true)
                .putInt(Agreement.VERSION_KEY, 2).putLong(Agreement.DATE_KEY, 1);
        new City("london", "London", "GB", "Europe/London").write(reader);
        assertTrue(reader.commit());
        flow.screen = ActivityScenario.launch(MainActivity.class);
        flow.see("Before you begin");
        flow.see(Agreement.COUNT);
        flow.see(Agreement.LIMIT);
        assertEquals(6, Agreement.VERSION);
        assertFalse(flow.client.pausePresence(true,EditionThought.now(java.time.ZoneId.of("Europe/London"))).isSuccessful());
        flow.screen.onActivity(a -> {
            assertNull(flow.find(a.content, "Sign in with Google"));
            assertFalse(a.usage.answered());
            a.onNewIntent(new Intent().putExtra("editionId", Edition.id(a.currentWindow())));
            assertEquals(Agreement.INTRO, a.page);
        });
        assertEquals(0, flow.client.editionRequests);
        assertEquals(0, flow.client.goodRequests);
        assertTrue(flow.client.presenceRequests.isEmpty());
    }

    @Test public void syncChoiceDefaultsOnAndCanBeDeclinedBeforeAnyAccountTraffic(){
        flow.screen.onActivity(a->assertTrue(((android.widget.CheckBox)flow.find(a.content,"Sync my saves")).isChecked()));
        flow.tap("Sync my saves");
        flow.screen.recreate();
        flow.tap("Agree and continue");
        flow.tap("Sign in with Google");
        flow.see("Help improve Statify?");
        assertFalse(prefs.getBoolean(DeviceSync.SAVES,true));
        assertFalse(prefs.getBoolean(DeviceSync.WRITING,true));
        assertEquals(0,flow.client.editionRequests);
    }

    @Test public void welcomeSeparatesAdditionalPhoneFromReplacingOne(){
        flow.tap("Agree and continue");
        flow.see("Link device");
        flow.see("Restore from backup");
        assertFalse(flow.client.active());
        assertEquals(0,flow.client.editionRequests);
    }

    @Test public void installationHandlesStayPrivateToOneAccount(){
        String first=DeviceSync.device(flow.app,"test-reader-one");
        assertEquals(4,java.util.UUID.fromString(first).version());
        assertNotEquals(first,DeviceSync.device(flow.app,"test-reader-two"));
        assertEquals(first,DeviceSync.device(flow.app,"test-reader-one"));
    }

    @Test public void fullAccountIsStoppedBeforeSetupOrAnalytics(){
        flow.client.admissionFull=true;
        flow.tap("Agree and continue");flow.tap("Sign in with Google");
        flow.see(LiveState.FULL);
        flow.screen.recreate();flow.see(LiveState.FULL);
        assertFalse(flow.client.prefs.contains("city"));
        flow.see("Delete account");
        assertNull(flow.client.registration);
        assertNull(City.restore(prefs));
        assertEquals(0,flow.client.editionRequests);
        flow.client.admissionFull=false;
        flow.tap("Retry");flow.see("Help improve Statify?");
    }

    @Test public void policyOpensWithoutCredentialsAndDecliningCreatesNothing() {
        List<Intent> intents = new ArrayList<>();
        IntentStubberRegistry.load(intent -> {
            if (!Intent.ACTION_VIEW.equals(intent.getAction())) return null;
            intents.add(new Intent(intent));
            return new Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null);
        });
        try {
            flow.see("Before you begin");
            flow.screen.onActivity(a -> {
                assertNull(flow.find(a.content, "Sign in with Google"));
                assertTrue(FirebaseApp.getApps(a).isEmpty());
                a.live.signIn(a);
                assertFalse(a.live.client.active());
                assertFalse(a.usage.answered());
            });
            flow.tap("Read the full policy notes");
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            assertEquals(1, intents.size());
            assertEquals("https://statify.today/docs/privacy.html", intents.get(0).getDataString());
            assertNull(intents.get(0).getExtras());
            assertNull(intents.get(0).getClipData());
            flow.tap("Don’t agree");
            flow.see("Statify needs this to create an account. Nothing has been saved.");
            flow.screen.recreate();
            flow.see("Close Statify");
            flow.tap("Go back");
            flow.see("Agree and continue");
            assertTrue(prefs.getAll().isEmpty());
            assertTrue(FirebaseApp.getApps(flow.app).isEmpty());
        } finally { IntentStubberRegistry.reset(); }
    }

    @Test public void signInGetsSeparateEqualChoicesAndSettingsCanRevoke() throws Exception {
        boolean capture="true".equals(InstrumentationRegistry.getArguments().getString("captureJanuary"));
        if(capture)flow.shot("agreement");
        flow.client.returning = true;
        flow.tap("Agree and continue");
        assertEquals(Agreement.VERSION, prefs.getInt(Agreement.VERSION_KEY, 0));
        long acceptedAt = prefs.getLong(Agreement.DATE_KEY, 0);
        assertTrue(acceptedAt > 0);
        flow.tap("Sign in with Google");
        flow.see("Help improve Statify?");
        flow.screen.recreate();
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        flow.screen.onActivity(a -> {
            assertFalse(a.usage.answered());
            TextView yes = (TextView) flow.find(a.content, "Yes, share");
            TextView no = (TextView) flow.find(a.content, "No, thanks");
            assertEquals(yes.getTextSize(), no.getTextSize(), .01f);
            assertEquals(yes.getCurrentTextColor(), no.getCurrentTextColor());
            for (View choice : new View[]{yes, no}) {
                assertTrue(choice.isClickable());
                assertTrue(choice.isFocusable());
                assertFalse(choice.isSelected());
                assertTrue(((TextView) choice).getMinHeight() >= a.dp(48));
                if (a.height() >= 480) {
                    android.graphics.Rect bounds = new android.graphics.Rect();
                    assertTrue(choice.getGlobalVisibleRect(bounds));
                    assertTrue(bounds.height() >= a.dp(48));
                }
            }
        });
        if(capture)flow.shot("analytics");
        flow.tap("Yes, share");
        flow.see("Write");
        flow.screen.onActivity(a -> assertTrue(a.usage.enabled()));
        flow.tap("Settings");
        flow.tap("Analytics");
        flow.see(Agreement.STOP);
        flow.tap("No, thanks");
        flow.see("Policy notes");
        flow.screen.recreate();
        flow.screen.onActivity(a -> {
            assertTrue(a.usage.answered());
            assertFalse(a.usage.enabled());
            assertEquals(MainActivity.OPTIONS, a.page);
        });
        assertEquals(acceptedAt, prefs.getLong(Agreement.DATE_KEY, 0));
    }

    @Test public void updateBlocksReminderNavigationUntilAgreementAndNeverInheritsLegacyAnalytics() {
        upgrade();
        flow.tap("Agree and continue");
        flow.see("Help improve Statify?");
        flow.tap("No, thanks");
        flow.see("Write");
        flow.screen.close();
        flow.screen = ActivityScenario.launch(MainActivity.class);
        flow.see("Write");
        flow.screen.onActivity(a -> assertFalse(a.usage.enabled()));
        assertTrue(Agreement.current(prefs));
    }

    @Test public void declineOnUpgradeOffersConfirmedSignOutAndAPathBack() {
        upgrade();
        flow.tap("Don’t agree");
        flow.see("You can sign out, or delete your account and its data.");
        flow.see("Delete account");
        flow.see("Sign out");
        flow.tap("Go back");
        assertTrue(flow.client.active());
        assertFalse(Agreement.current(prefs));
        flow.tap("Don’t agree");
        flow.screen.onActivity(a -> a.confirmAccount(false)
                .getButton(AlertDialog.BUTTON_POSITIVE).performClick());
        flow.see("Before you begin");
        assertTrue(flow.client.unregistered);
        assertTrue(prefs.getAll().isEmpty());
    }

    @Test public void declineAndCancelPreserveDataUntilDeletionIsConfirmed() {
        upgrade();
        flow.tap("Don’t agree");
        flow.screen.onActivity(a -> a.confirmAccount(true)
                .getButton(AlertDialog.BUTTON_NEGATIVE).performClick());
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        assertTrue(flow.client.active());
        assertNotNull(City.restore(prefs));
        assertFalse(Agreement.current(prefs));
        flow.screen.onActivity(a -> a.confirmAccount(true)
                .getButton(AlertDialog.BUTTON_POSITIVE).performClick());
        flow.see("Account deletion requested. You’re signed out and local history is cleared.");
        assertFalse(flow.client.active());
        assertTrue(prefs.getAll().isEmpty());
    }

    @Test public void expiredSessionKeepsAgreementAndWritingUntilSameReaderRecovers() {
        flow.client.simulatedCredential = "";
        upgrade();
        prefs.edit().putString("private.fixture", "kept locally").apply();
        flow.tap("Agree and continue");
        flow.see("Sign in with Google");
        long accepted = prefs.getLong(Agreement.DATE_KEY, 0);
        assertTrue(Agreement.current(prefs));
        flow.screen.recreate();
        flow.client.reader = "different-reader";
        flow.tap("Sign in with Google");
        flow.see("Use the Google account you signed in with.");
        assertEquals("reader", prefs.getString("uid", ""));
        assertEquals("kept locally", prefs.getString("private.fixture", ""));
        assertEquals(accepted, prefs.getLong(Agreement.DATE_KEY, 0));
        assertFalse(flow.client.active());
        assertEquals(0, flow.client.editionRequests);
        flow.client.reader = "reader";
        flow.tap("Sign in with Google");
        flow.tap("No, thanks");
        flow.see("Write");
        assertTrue(flow.client.active());
        assertEquals("kept locally", prefs.getString("private.fixture", ""));
        assertEquals(accepted, prefs.getLong(Agreement.DATE_KEY, 0));
    }

    @Test public void mismatchedSessionAfterRefusalAllowsVerificationOrConfirmedLocalExit() {
        flow.client.simulatedCredential = "wrong-reader";
        upgrade();
        prefs.edit().putString("private.fixture", "kept locally").apply();
        flow.tap("Don’t agree");
        flow.screen.onActivity(a -> a.confirmAccount(true)
                .getButton(AlertDialog.BUTTON_POSITIVE).performClick());
        flow.see("Your session has expired. Nothing was deleted. Verify deletion by email using your original Google account.");
        flow.see("Verify deletion by email");
        assertFalse(flow.client.unregistered);
        assertFalse(Agreement.current(prefs));
        assertEquals("reader", prefs.getString("uid", ""));
        assertEquals("kept locally", prefs.getString("private.fixture", ""));
        flow.screen.onActivity(a -> a.confirmAccount(false)
                .getButton(AlertDialog.BUTTON_NEGATIVE).performClick());
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        assertEquals("kept locally", prefs.getString("private.fixture", ""));
        flow.screen.onActivity(a -> a.confirmAccount(false)
                .getButton(AlertDialog.BUTTON_POSITIVE).performClick());
        flow.see("Signed out on this phone. Cloud data is unchanged. Reminders may still arrive.");
        assertFalse(flow.client.unregistered);
        assertTrue(prefs.getAll().isEmpty());
        assertTrue(FirebaseApp.getApps(flow.app).isEmpty());
    }
}
