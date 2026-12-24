package com.statify.app;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.android.gms.tasks.Tasks;
import java.io.File;
import java.time.ZoneId;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import static org.junit.Assert.*;

/** Run in separate instrumentation processes with -e reader a, then b, then a. */
public final class ReaderRestartTest {
    @Test public void signOutErasesAccountStorageAndNoticesBeforeTheNextProcess() throws Exception {
        Context app = ApplicationProvider.getApplicationContext();
        OfflineClient client = (OfflineClient)LiveClient.get(app);
        SharedPreferences prefs = client.prefs;
        File folder = new File(app.getCacheDir(),"thoughts");
        File export = new File(folder,"share-fixture.png");
        NotificationManager manager = app.getSystemService(NotificationManager.class);
        // Deliberately do not clear preferences before checking the previous session.
        assertTrue(prefs.getAll().isEmpty());
        assertFalse(export.exists());
        assertEquals(0,manager.getActiveNotifications().length);
        String reader = InstrumentationRegistry.getArguments().getString("reader","a");
        client.reader = "fixture-reader-" + reader;
        Tasks.await(client.signIn(null));
        assertEquals(client.reader,client.uid());
        City city = new City("bengaluru","Bengaluru","IN","Asia/Kolkata");
        SharedPreferences.Editor edit = prefs.edit();
        city.write(edit);
        edit.putStringSet("categories", Collections.singleton("growth"))
                .putBoolean("sync",true).putBoolean("notifications",true).commit();
        long window = EditionThought.now(ZoneId.of(city.zone));
        String text = ThoughtLibrary.forWindow(app,window,client);
        assertTrue(VisibleThought.local(prefs,window));
        new PauseBook(prefs).store(new PauseBook.Item(Edition.id(window),"",text,true,"Only here."));
        client.history.restore(UUID.randomUUID().toString());
        client.history.queue(Edition.id(window),"heart");
        assertNotNull(client.history.next());
        assertTrue(folder.isDirectory() || folder.mkdirs());
        assertTrue(export.createNewFile());
        if (EditionMessagingService.permitted(app)) {
            EditionMessagingService.createChannel(app);
            manager.notify("other-generated-tag",42,new Notification.Builder(app,EditionMessagingService.CHANNEL)
                    .setSmallIcon(R.drawable.butterfly).setContentTitle("Fixture").build());
            for (int i=0; i<40 && manager.getActiveNotifications().length==0; i++) Thread.sleep(25);
            assertEquals(1,manager.getActiveNotifications().length);
        }
        Tasks.await(client.signOut(),5,TimeUnit.SECONDS);
        assertTrue(client.unregistered);
        assertFalse(client.active());
        assertTrue(prefs.getAll().isEmpty());
        assertFalse(export.exists());
        assertNull(client.history.next());
        for (int i=0; i<40 && manager.getActiveNotifications().length>0; i++) Thread.sleep(25);
        assertEquals(0,manager.getActiveNotifications().length);
    }
}
