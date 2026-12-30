# Statify on Android

## Your first reading

Take a minute to notice what’s on your mind. Statify offers one reading each morning and evening, at 6 am and 6 pm in your chosen city.

1. After setup, tap **Read today’s words**. Tap the words themselves to see the rest of the reading.
2. Tap **Save for later** if you want to return to it. Open your profile picture, then **Saved**, to find it again. **Continue** works either way.
3. **Write** opens your private editor. Only **Keep it** puts a note in Saved. With **Let it go**, you have 24 hours to recover it on this phone.
4. Tap **Chapters** to explore a feature or **Skip** to leave. You can always return from **Settings → How to use Statify**.

## What you can try

- **Encryption & sync** opens **Saved & sync**. Kept writing is encrypted on your phone. With backup on, notes are end-to-end encrypted. Check **Writing & backup** for your backup status and recovery options. Keep your recovery key somewhere safe. You can link another phone in **Manage devices**.
- **Saved & Calendar** opens your own timeline. Pick **Calendar** to look up a day or **Writing** to see kept notes. Tap a thought to read the explanation again. **Sync saved readings** syncs bookmarks separately from writing backup.
- **One good thing** is a morning story. **One wise line** introduces an evening verse or passage with its translation, context and source. Look below your thought when **Daily card** is on and a reading is available. Bookmark a story under **Good things** or a verse under **Wisdom** in Saved.
- **Home screen widgets** lets you preview today’s reading, days here, a writing shortcut and all three together. Tap **Choose a widget** when you’re ready. Anyone looking at your home screen can see the reading or day count. Your notes stay out of the widget.
- **Your butterfly** shows how the wings change. Your first visit each day adds a line. After the wings fill, the lines turn gold. Missing days costs nothing. Neither the previews nor looking at a widget adds visits. Tap **Start my day** to go home.

## Returning to Saved

Use the same Google account. Open **Profile → Saved** online, then check **Settings → Saved & sync** if anything is missing. Reading bookmarks and encrypted writing have separate settings. Cloud history can stay off.

If the sign-out message says the phone keeps your key protected, your linked phone can unlock the latest synced writing when you return. Sign-out clears the local notes and saves. The protected key stays on that phone until restore succeeds. If the app says changes are pending, stay signed in, reconnect and check sync before trying again. Device-only items cannot be downloaded.

If **Saved** says some bookmarks are only on this phone, the account couldn’t store them. Choose **Cancel** at sign-out to keep them here. If you sign out, those bookmarks will be removed. Your synced bookmarks will still be available when you sign back in.

Build 30 and earlier remove the local key on sign-out. If you see **Unlock your writing**, use **Writing & backup → Restore with a key**. Another linked phone that still shows the notes can show **Recovery key**. Keep it private. On a new phone use **Link device** before signing in, as described below. Keep your first phone signed in until you can open your notes on the new one.

## Build 25

[Issue #66](https://github.com/theharithsa/statify-mobile-android/issues/66) · Android 0.13.0

Your first phone uses **Sign in with Google**. Returning on that installation needs no scan. Existing links carry over when you update. You can have four phones in total.

1. On the new phone, choose **Link device** on the welcome screen before selecting a Google account. Keep this screen open.
2. On a linked phone, open **Settings → Saved & sync → Manage devices → Link device**. Scan the code directly on your new phone. Approve only a phone you control. Verify your Google account when asked.
3. On the new phone, tap **Continue with Google** and choose the same account within three minutes. If the code expires, request a new one and repeat the scan.

Saved readings and kept writing sync according to your settings. With writing sync on, the linked phone encrypts your writing key for the new phone. If writing is paused, the transfer omits the key. If the backup cannot be unlocked, use **Writing & backup → Restore with a key** after signing in. Find **Recovery key** on a linked phone with your writing. Keep a private copy before signing out.

Choose another phone in **Manage devices** to remove it. Its existing local copies remain. If you remove the primary phone from another, that other phone becomes primary. Rotate the writing key if a phone is lost. Signing out removes the local writing key. Reinstalling or clearing app data makes a new installation that needs approval. If every trusted installation is gone, neither a Google sign-in nor a recovery key alone can approve a new phone.

## Build 24

[Issue #64](https://github.com/theharithsa/statify-mobile-android/issues/64) · Android 0.12.1

Statify can be installed without portrait support. If scanning is unavailable, open **Settings → Saved & sync → Writing & backup → Restore with a key** on the new device. Enter your private recovery key there. Keep it out of messages and screenshots. The [setup and sharing guide](#build-23) also applies to this build.

## Build 23

[Issue #62](https://github.com/theharithsa/statify-mobile-android/issues/62) · Android 0.12.0

Tap a thought for the explanation. Tap **Share**, choose **Story** (9∶16), **Portrait** (4∶5) or **Square**, then **Invert** to switch the background. The preview shows the same artwork and credits that **Save image** or the Android share sheet receives. Personal writing and visit counts stay out of the image. Sharing is unavailable for sensitive editions.

### Set up a second phone

1. Read the new notice. **Sync my saves** starts checked. Uncheck it before agreeing to keep new saves local. An earlier explicit stop stays in effect. Sign in with the same Google account on both phones. If the test is full, return later and tap **Retry**.
2. Find existing thoughts, One good thing stories and wisdom in **Profile → Saved**. The cloud stores public bookmark identifiers and edition details that can reveal interests or beliefs. Control that collection in **Settings → Saved & sync → Sync saved readings**. The collection holds up to 4,096 bookmarks.
3. Keep a note on your first phone. Once connected, Statify makes a key and encrypts the writing, associated dates and thought references on that phone. In **Settings → Saved & sync → Writing & backup**, choose **Link another phone**. On your second phone, use **Scan a code** in the same place. The code contains your key. Keep it private.
4. You can also choose **Restore with a key**. Save the recovery key somewhere private before signing out or deleting device saves. Losing the last key and every unlocked copy makes the cloud writing inaccessible. Statify cannot recover it. A **Show key** shortcut appears in the confirmation when a usable key is available.
5. **Manage devices** lists up to four linked installations. Verify your Google account to remove a lost phone or relink it. Removal stops further syncing. It leaves downloaded copies on that phone. Rotate your recovery key after losing a phone and reconnect your trusted phones. The newest reminder registration receives notifications.

Keep the phone signed in if sync is pending. Reopen Statify online to retry. Independent note edits can merge. If the same note was changed differently, compare both copies before changing or deleting either. **Delete cloud backup** removes the encrypted copy and turns backup off. **Let it go** stays on this phone, outside Saved and backup, for up to 24 hours.

### Find a setting

- **Your day** holds your city, reading preferences, daily card and reminders.
- **Look & feel** holds appearance and home screen widgets.
- **Your data** groups Saved & sync, Privacy & history and Analytics. Optional Cloud history and optional analytics have separate choices. Choose **No, thanks** in Analytics to stop collection.
- **About Statify** includes policy notes, credits and **Check for updates** below the app version. Refreshing the readings keeps the current edition in place.

## Build 22

Tap the line on **Today** to read its explanation. Choose **Settings → Check for updates** to refresh the text and book sources. You’ll still see the same thought until 6 am or 6 pm in your city. Corrections can change the explanation, and a withdrawn reading can disappear. Statify waits until you finish reading or writing before applying updates. The last checked copy works offline.

### Sync saved readings

1. Sign in and open **Settings → Privacy & history → Sync saved readings**. You can also reach this choice at the bottom of **Profile → Saved**.
2. Review what the account will store and choose **Turn on**. Sync starts off on each phone. Agreeing to the policy, enabling Cloud history or choosing writing backup leaves this setting off.
3. On another phone, sign in with the same account and turn on the same setting. The app combines existing bookmarks and restores the ones available for that account. Open **Profile → Saved** to check for changes. Tap a saved thought for its latest matching explanation. Some sensitive editions show the thought alone.

You can sync up to 4,096 thought, story and wisdom bookmarks. The account stores public reading IDs, dates, the edition for a thought and any restriction to displaying only the quote. These details can reveal personal interests or beliefs. Older cards without dates remain under **Earlier saves**. Private writing, drafts and the time you kept a note stay out of bookmark sync. [Writing and backup](#writing-and-backup) has separate controls. New backup setup still needs a successful signed-in recovery test.

Saving or removing a reading works offline. Statify retries pending changes when you return or open Saved. You can also choose **Retry syncing readings**. Items that can’t be verified or exceed the limit can stay on this phone. Removing a bookmark keeps any writing attached to the thought.

To delete the synced reading list for the account, turn off **Sync saved readings** and confirm **Delete**. This phone stops sending changes immediately. If offline, reconnect to finish deletion. Other phones stop syncing when they next contact the service. Local copies, Cloud history and encrypted writing backup remain separate. **Delete device saves** clears this phone’s copies. Synced readings can reappear on the next refresh. Signing out clears device data, including changes that haven’t reached the account.

## Build 21

**Today** keeps one thought per edition. At 6 am and 6 pm in your chosen city the next edition begins. A book explanation can change while the first line stays the same. Tap the line or **Stay with this thought** to open it.

Build 21 included a separate reading list. [Build 22](#build-22) replaces that screen with a single refresh action in Settings.

In **Profile → Saved**, tap a thought marked **Read reflection** in the timeline or calendar. An older bookmark follows the current reviewed explanation for that exact thought. **Read the source** opens the book when linked. A sensitive edition or a withdrawn explanation can still show the line alone. **Read writing** opens your own words separately.

To update, install over your existing app. Signing out removes device-only data. New backup setup remains paused on both test tracks. If you have a recovery key, you can still restore or remove an existing backup.

## Build 20 availability

All four widgets and the local recovery controls described below are in closed build 20. Build 19 allowed new backup enrollment in internal testing. If you previously used encrypted backup, choose **Already have a recovery key?** for restore or deletion. With no existing backup, your writing stays encrypted on the phone and **Let it go** still has its local 24-hour window.

## Pin a widget

In Android 0.10.0 (19), open **Statify → Settings → Home screen widgets**. Tap a row, then confirm **Add to home screen** in Android. If your launcher does not offer that button, touch and hold an empty space on the home screen, choose **Widgets** and find **Statify**. Return to Home before adding the next one. Hold a widget to resize or remove it.

| Widget | On the home screen | When you tap |
| --- | --- | --- |
| Today’s thought | A thought for this morning or evening | Open the displayed thought and its explanation, even after rollover. A withdrawn thought falls back to Today |
| Days here | How many different edition days you opened Statify | Return to Today and the butterfly |
| Write | A writing prompt | Write for this edition or return to your open draft |
| All in one | Thought, days and writing prompt | Each area opens its own action |

Only opening the app counts a day. Both editions belong to the same day, starting at 6 am in the selected city. Skipping a day never resets your total. The evening edition begins at 6 pm. Android can delay a widget refresh while the phone sleeps. A **Thought preview** comes from the reviewed library on your phone. Opening Statify can replace it with the latest edition.

Anyone who sees your home screen can see a pinned thought or day count. Choose only **Write** for a shortcut that shows no personal content. Writing, photos, saved items and wisdom text stay off the widgets. A sensitive or withdrawn thought becomes a neutral prompt after the device receives the change. Signing out also clears the day count. Removing a widget leaves your notes alone.

## Writing and backup

In build 19, choose **Keep it** to save encrypted writing on the phone. Anyone who can open your signed-in app can see the note. **Let it go** removes kept writing from Saved. Its separate encrypted copy stays on this phone for 24 hours. In **Settings → Writing & backup**, use **Restore to Saved** or **Delete now**. A newer note is never replaced. Recovery checks the phone clock and key deadline. Android can defer file cleanup during sleep or while powered off.

Backup is off until you generate a recovery key on the phone, save it outside the app and re-enter it. It covers your kept notes, their dates and related thoughts. Your phone encrypts these before upload. Firebase sees the account, request time, size and revision. Backup is independent of cloud history. A signed-in device can read its notes. Statify cannot recover a lost key.

- On a new phone, sign in to the same account and choose **Restore with a key**. A conflicting note stops restore. Restore enables backup here too. This is a replaceable backup, not simultaneous editing across devices.
- **Rotate recovery key** replaces the current backup with a newly encrypted copy. Keep both keys until confirmation. Rotation cannot revoke copies already downloaded.
- **Delete cloud backup** leaves device notes intact. Signing out, deleting device saves or uninstalling clears the local key and notes. The encrypted cloud copy remains until you delete it or your account.
- If a backup update or removal is pending, reconnect and check Settings before signing out. Until it completes a previous cloud copy can still exist. The encrypted snapshot limit is 3.75 MiB. Larger collections stay local. Keep your recovery key offline and never send it to support.

## Finding your city and reading sources

Choose **Settings → Your city → Use approximate location**. Allow approximate location while using the app and turn on Android Location. Google Location Accuracy can use nearby Wi-Fi and mobile networks when available. If the phone cannot find a recent position, open location settings, check your connection and retry.

The phone compares that estimate with listed city centres. A suburb may appear before the larger city. Confirm the city you want to follow. Only a clear, newly measured position can change the clock automatically. Older positions or conflicting readings require confirmation. Statify sends the selected city ID to its service and keeps coordinates out of the request. Search by name to stay on a fixed city.

Reviewed explanations can refresh from Firestore through the normal safety check. A matching parent ID and wording, two review passes and an increasing publication version are required. Follow **Read the source** for the original book. A phone offline can only know its latest received corrections. When a reflection alone is withdrawn, the parent remains readable.

## Android 0.8.1 · build 17 testing candidate

See [issue #50](https://github.com/theharithsa/statify-mobile-android/issues/50) for availability. Update in place and stay signed in. Signing out clears writing and other device saves.

### Open a reflection

The 160 thoughts in this build have matching explanations stored on the phone. You’ll still see the thought alone if the edition is sensitive or its explanation has been withdrawn. On Today, tap the words or **Stay with this thought**. The butterfly moves beside the heading and the explanation rises underneath. Scroll to read, then tap Close or use Back. On shorter screens you can start scrolling on the heading itself. With animations off, the same text appears immediately. **Open thought** means you can read the line on its own. **Share** appears separately on eligible thoughts.

The background extends behind the status bar in both themes. Tap the picture in the header to reach Profile, Saved and your city. Statify loads the linked Google account photo from Google when available and keeps the thumbnail in memory for that account. Your initial or the butterfly stands in when the picture is unavailable. The thought and its controls stay on Today.

### Read your writing

1. Choose **Write**, enter your words and choose **Keep it**. You can keep writing without bookmarking the thought.
2. Open **Profile → Saved → Writing**. Choose **Timeline** to browse or **Calendar** to pick a date. **All** also includes writing. The list keeps your words hidden.
3. Tap **Read writing** to read the whole note privately. Choose **Edit writing** to make changes and **Keep it** to save them. A blank edit cannot replace a kept note. Deleting writing requires confirmation and leaves any thought bookmark intact.

New notes use the selected city’s date and time when you first choose **Keep it**. A note kept at 2 am on Tuesday appears on Tuesday under **Writing**, even though Monday’s evening thought is still showing. Find the original edition under **Thoughts** on Monday. Editing or travelling leaves the first save time unchanged. Notes from older builds show the edition date and period because their exact save time is unknown.

[Cloud history](#bookmarks-lines-and-cloud-history) cannot restore writing or its save time. Update without uninstalling. Use [Saved](#find-a-saved-reading) for thought, story and wisdom bookmarks.

### Choose your city

On first use or in **Profile → Your city**, tap **Use approximate location**. Give foreground access, then choose the nearby place with the right region and time zone. The closest listed place appears first. Your phone compares the approximate position with a built-in directory. Statify registers the chosen city ID. The coordinates stay on your phone.

Once you confirm an automatic choice, Today can follow a clear move while open. If two places are plausible, Statify keeps the current match or asks you to choose. To stop automatic changes, select **Keep this city manually**. If no recent location is available, check that Location is on and try again, or search by name. A closed app uses the last confirmed city.

The sections below describe earlier versions and setup.

## Android 0.8.0 · build 16 testing candidate

Check [issue #48](https://github.com/theharithsa/statify-mobile-android/issues/48) for availability. Update in place and stay signed in to preserve device saves. Today keeps the same [thought and sharing controls](#open-and-share-a-thought) in both themes. Agreement version 3 and your analytics choice carry over from build 15.

### Find a saved reading

1. Open **One good thing** in the morning or **One wise line** in the evening. Tap **Save** to bookmark the reading on this phone.
2. Open **Profile → Saved** and select **All**, **Thoughts**, **Good things** or **Wisdom**. Kept writing appears with thoughts. Use **Timeline** to browse or **Calendar** to choose a day.
3. Tap a thought to open it full screen. Your words stay hidden until you choose **Edit writing** or **Write about it**. A saved thought offers Share and a matching reflection only when the phone can confirm the original edition is still eligible.
4. Open a saved story or evening line. **Saved** removes the bookmark. **Share** opens the image preview. Use **Report a mistake** to [send a report](#online-readings-and-reports) while connected. Follow the publisher link on a story or **See source** on a passage to open the original site.

Thoughts and notes use their edition date. Stories and wisdom use the calendar date in your selected city when you tapped **Save**. For example, at 2 am on Tuesday, Monday evening’s thought is under Monday. A passage saved at that moment is under Tuesday. Older stories with no save date appear under **Earlier saves** in either view. They do not mark a day on the calendar.

Switching off **Daily card** leaves saved readings available offline. Statify uses the latest available correction and hides withdrawn readings. Story and wisdom bookmarks stay on the device, even with cloud history on. Saving a passage does not create a preference for a tradition. Signing out clears the local copies. To erase them while staying signed in, use **Settings → Privacy & history → Delete device saves**. See [which thought bookmarks can sync](#bookmarks-lines-and-cloud-history).

## Android 0.7.1 · build 15 testing candidate

Check [testing availability](https://github.com/theharithsa/statify-mobile-android/issues/46) before updating. In build 14, tapping a thought without a reflection did nothing. Build 15 gives that thought its own page.

### Open and share a thought

1. On Today, tap the thought or the hint beneath it. **Stay with this thought** opens a longer reflection. **Open thought** shows the original line with its morning or evening label.
2. To keep the thought, choose **Save thought**. For your own words, choose **Write about it**. Use **Report this thought** to flag a problem with the line. A reflection has its own **Report a mistake** option. The actions at the bottom stay within reach as you scroll.
3. To preview a share image, tap **Share** on Today or **Share thought** on the full page. Choose Story, Portrait or Square, then **Save image** or **Share**. Opening the preview sends nothing to another app. Close it to return to your reading. Your private writing stays out of the image. Sensitive editions hide sharing and feedback.

Below the horizon, tap either half to open the daily reading or **Write**. In the morning look for **One good thing**, and in the evening look for **One wise line**. If the reading is unavailable or you switch off **Settings → Daily card**, **Write** sits in the centre of the full row.

The [shared total](#shared-edition-total), local days visited and optional analytics work as in build 14. Opening a thought on its own does not count as opening a reflection.

## Android 0.7.0 · build 14

[Follow testing availability](https://github.com/theharithsa/statify-mobile-android/issues/44). The [version 3 policy](https://statify.today/docs/privacy.html) explains the [shared edition total](#shared-edition-total). Existing readers see the revised notice before returning. They can decline, go back, sign out or request deletion. The analytics choice remains separate.

Your butterfly uses Profile’s on-device count. Each visit date starts at 6 am in the selected city. The sun or moon moves along one horizon until the next edition. Both daily readings offer sharing, reporting and a source link. Build 14 supports bookmarks for stories. Build 16 adds bookmarks for wisdom. **Stay with this thought** appears for a reviewed longer reading. Thought actions also live in Profile, including when there is no longer reading.

The package contains [library 3](https://github.com/theharithsa/statify/releases/tag/v0.6.4). A copy older than the package cannot replace the 59 reviewed reflections. Temporary holds survive the upgrade.

## Android 0.6.1 · build 13

[Issue #42](https://github.com/theharithsa/statify-mobile-android/issues/42) tracks this candidate. Follow the [rollout plan](release-plan.md#build-13-rollout) and verify each track separately. Keep the app installed to preserve device writing. Check the [policy](https://statify.today/docs/privacy.html) before a signed upgrade. The previous reader was [build 12](https://github.com/theharithsa/statify-mobile-android/issues/40).

### Profile and days visited

**With Statify since** uses the Firebase account creation date in the selected city. It shows only the month and year and is omitted when no date is available. The **days here** count records distinct edition dates on this installation. Opening morning and evening on Tuesday counts once. Wednesday at 5:59 am still counts as Tuesday. At 6 am a new day begins. A missed week takes nothing away.

The phone keeps these dates independently of Remember editions, cloud history and optional analytics. There is no streak or upload of this local list. Sign-out, account removal or uninstall clears the local count. Signing back in can restore the original membership month without restoring the count.

## Connect an installation

Google Play uses the application ID `com.theharithsa.statify`. The Java namespace, activity class prefix and instrumentation runner stay under `com.statify.app`. Firebase and share provider authorities follow the installed ID. Use `statifyApplicationId` overrides only for separate development installations.

Supply the matching ignored `app/google-services.json` from Firebase. Use [Google sign-in](https://firebase.google.com/docs/auth/android/google-signin) with the correct package and certificate fingerprints, then re-download the configuration including its web OAuth client. Open Credential Manager from the official Google sign-in button. Authentication and App Check must both succeed. An unconfigured build has no guest or sample account.

Use [debug App Check](https://firebase.google.com/docs/app-check/android/debug-provider) on an isolated debug install. Revoke temporary registrations after testing. For release use [Play Integrity](https://firebase.google.com/docs/app-check/android/play-integrity-provider) with the Play signing certificate, the matching Firebase registration and a Play-installed build. Keep configuration, signing files, tokens and device logs out of git.

## Daily card and Play disclosure draft

The Daily card starts closed. A tap opens one morning summary or one evening passage and its explanation. The app includes seven morning summaries and eleven evening passages from nine traditions. For the 25–31 December 2026 preview, each edition uses the matching date seven days later. The 1–7 January 2027 schedule follows normally, so readings can repeat. The previous evening continues through 5:59 am in the selected city. After the test week, evening readings rotate. Another morning can have just a thought if no eligible story is available.

**Settings → Daily card** hides both cards and stops the separate request for new stories. Bookmarks remain local. **Let it go** quiets the current visit. Outside the scheduled mornings, [good-things.json](https://statify.today/good-things.json) can supply a dated item. Missing, disabled or malformed data leaves the card absent. The shared reading library still checks for corrections.

**Play disclosure draft.** Statify identifies sources and credits AI-assisted summaries and explanations. Selecting the original source opens the publisher. Sharing exports an attributed image only when chosen. Verify publication rights, the correction path, AI reporting, age and data disclosures on the actual signed app.

## Online readings and reports

The [shared library](https://statify.today/library.json) contains reviewed thoughts, reflections, morning stories, evening readings and a withdrawal list. It is public and common to all readers. The download sends no profile, city, category choice or writing. The host can see connection metadata such as the network address and time.

The configured reader checks on its first signed-in opening or after at least 15 minutes away. An eligible reminder handled by the app also requests a fresh copy. Requests use HTTPS, an ETag when available and a 1 MiB limit. The reader retains the last valid copy on a timeout, a malformed response or a rollback. A new install without a valid copy uses bundled readings. Today waits up to 1.8 seconds when it can safely apply a change. A late response or a check during reading can take effect on a later opening. Offline withdrawals cannot be immediate.

A corrected ID resolves to the new wording in cached editions and saved readings. Hiding a thought hides its reflection. Hiding only a reflection keeps the thought visible. A withdrawn thought with a kept note leaves **Private writing** accessible in Saved (Saved thoughts on earlier builds). A held or withdrawn story or wisdom passage disappears from Saved. Apply the same check when reopening an item. The app checks separate temporary holds through the existing authenticated `reportEdition` callable with `checkHidden` set to true. A new public revision alone does not clear a separate hold.

Choose **Report this thought** or **Report a mistake** on the relevant item. Select harmful or inappropriate, incorrect or misleading, or something else. A connection is required. A failed submission can be retried. The client sends only `kind`, `itemId`, `contentVersion`, `reason` and `appVersion` in the report body. The four kinds are `thought`, `reflection`, `news` and `wisdom`. An evening passage and its explanation share one ID. The three reason values are `harmful`, `incorrect` and `other`.

Firebase verifies the reader and app. A separate marker prevents duplicate reports for the same reader and item for 30 days. Deleting the account removes its markers. The report event excludes account identifiers, free text and private writing and follows the provider’s retention policy. Reports work with usage analytics off. The service can hold a reported item for review. Reports on an evening reading trigger a source comparison and editorial review. The acknowledgement confirms receipt. Editorial review happens separately.

## Statify service addresses

Call [setTimeout](https://firebase.google.com/docs/reference/android/com/google/firebase/functions/HttpsCallableReference) on each original Firebase URL reference. Functions 23.0.1 drops the URL if the timeout is applied by copying the reference. Presence has a ten-second limit. The other requests keep their two-minute limit. Check the [device regression](testing.md#statify-domain) on each SDK update.

From build 9, the app calls `https://statify.today/api/<function>`. [StatifyEndpoint](../app/src/main/java/com/statify/app/StatifyEndpoint.java) defines the 12 routes used by build 11, including `pausePresence` in place of the former article and learning event requests. [LiveClient](../app/src/main/java/com/statify/app/LiveClient.java) passes the fixed URL to the [Firebase Functions SDK](https://firebase.google.com/docs/reference/android/com/google/firebase/functions/FirebaseFunctions) so Firebase Auth and App Check still accompany the request. Only the request body carries user choices. Hosting must rewrite each POST directly to its matching callable. The client has no alternate origin.

The sign-in page and Settings open [Privacy & account deletion](https://statify.today/docs/privacy.html). **Contact Statify** opens the [contact section](https://statify.today/docs/privacy.html#contact). The browser receives no account data in either URL. Google sign-in, Firebase Auth, App Check and messaging still connect to Google. Support and licensing links open their respective sites only when tapped.

Verify [routing and denial](testing.md#statify-domain) before uploading. Keep the routes for earlier builds during migration. A recovery build needs a new version code. Preserve `PauseBook`’s multiline format on rollback so opening a note never truncates the saved version.

## Prepare a Play build

Before every build, obtain the approved `functions/thoughts.json` from the matching backend revision. Compare it byte for byte with `app/src/main/assets/thoughts.json` and copy the reviewed file into the app through a reviewed change if the two differ. Check the active Gentle entries and order, lowercase slugs, valid IDs, reviewed flags and at least 60 ordinary choices per slot. Retain retired IDs for existing bookmarks. Exclude unreviewed content. Do not package review sheets.

Release the category-aware backend and Hosting route first. Verify the beta cap, withdrawal, support actions, privacy notice and Play disclosures, including the optional count and device-only writing. Do not widen access during verification.

Use a clean checkout of the checked commit and the matching Firebase client file. Export `STATIFY_ANDROID_APP_ID` with the Android app ID allowed by the deployed backend to verify the registration match.

```sh
./gradlew -PstatifyPlayRelease=true :app:bundleRelease
```

The guard checks the Play package, Firebase project number and app ID, Android API key presence and web OAuth client format. If supplied, the environment value must match the Firebase app ID. A plain bundleRelease remains available for isolated CI. These checks neither sign the bundle nor exercise Google authentication. Never upload a leftover artifact from an earlier invocation.

Before rollout, verify the Play signing certificate’s SHA-1 registration for Google sign-in, SHA-256 for App Check and the linked Play Integrity project. Run the [device check](#verify-a-play-installation) on the build delivered by Play. Keep the registered package fixed. If you need a replacement bundle after upload, increment its version code and repeat the checks.

## Internal testing snapshot

**25 December 2026 · 0.5.0 internal test candidate (11)**

Build 11 follows the internal release of build 10. Deploy the compatible service before adding the `pausePresence` route to Hosting. Check all 14 routes, including the 13 used by build 10. The reader uses 12 of those 14. Reject a missing or redirected route before upload. The previous backend refuses new category registration. Preserve `topicMode` when investigating a rejection.

Keep this release on the existing internal track. Usage analytics, advertising identifiers and session replay are outside its scope. Verify the installed update, registration, pause history and actual reminders before wider distribution. Record the signed upload and Play availability separately from those phone checks.

[Issue #20](https://github.com/theharithsa/statify-mobile-android/issues/20) covers private writing and the edition count. Run the [candidate tests](testing.md#two-editions-and-privacy) and review the coordinated rollout. An unsigned build is for verification only.

### Play copy for review

**Short description**

A thought each morning and evening, with a private space to write.

**Description**

Statify gives you a moment to pause at 6 am and 6 pm in the city you choose. Pick the kinds of thoughts you’d like to see. Save one for yourself, share it as an image or write about what’s on your mind.

Choose **Keep it** to save your words on this phone. From build 19, **Let it go** allows recovery on this phone for 24 hours. Your writing stays out of cloud history, even when you turn history on.

In builds 14 and 15, opening online after agreement counts your signed-in account once each morning or evening. A shared total appears from three accounts. **Talk to someone** stays available.

**Release checks**

Review the actual signed build, backend and SDK traffic against the Play data safety form. Cover sign-in, city and time zone, notification registration, participation, optional pause history and deletion. Distinguish the public total from the separate account marker used to prevent duplicate joins. Both expire after two days. Verify that writing never leaves the phone. Check legacy installations and retained data before removing any earlier disclosures. Replace previous story screenshots and review the privacy page with this release.

Ask testers “Did you feel a little lighter afterwards?”

**25 December 2026 · 0.4.2 internal testing (10)**

Google Play made [Android 0.4.2 (10)](https://github.com/theharithsa/statify-mobile-android/releases/tag/v0.4.2) available to internal testers at 09:15 IST. This replaced 0.4.1 (9) with no earlier bundles retained. [PR #29](https://github.com/theharithsa/statify-mobile-android/pull/29) fixed the URL timeout copy. The tag at `908e584cfdd54d8d09390c438e667f08c8b2a6e0` matched the built source tree. The signed upload SHA-256 was `2531c8acb735a169376409e16b987855b9183871113e25f53fc4f923a5414809`. Its R8 mapping was attached. Native debug symbols were unavailable for the bundled AndroidX DataStore library.

**25 December 2026 · 0.4.1 internal testing (9)**

[Issue #18](https://github.com/theharithsa/statify-mobile-android/issues/18) covers the domain change. Record the HTTPS and unsigned route checks, signed bundle and Play installation separately. Verify that a signed-in tester can load a profile, choose a city and open an edition through the new domain.

**24 December 2026 · 0.4.0 candidate (8)**

[Issue #16](https://github.com/theharithsa/statify-mobile-android/issues/16) covers the two daily windows, reviewed library and private writing. Check [local data and history](testing.md#two-editions-and-privacy), public privacy disclosures and the Play data safety form before releasing. Record signed build, track availability, certification, installation, account and notification results separately. Earlier checks apply only to their original candidate.

**24 December 2026 · 0.3.4 candidate (7)**

[Issue #14](https://github.com/theharithsa/statify-mobile-android/issues/14) covers the summary and direct publisher link. Run the [reader checks](testing.md#native-reader-and-navigation), then verify the signed bundle, Play installation, account recovery and publisher destination separately. Earlier builds used different reader formats.

**24 December 2026 · 0.3.3 candidate (6)**

[Issue #12](https://github.com/theharithsa/statify-mobile-android/issues/12) covers the native reader and compact navigation. Verify the [reader journeys](testing.md#native-reader-and-navigation), signed bundle, Play-installed version and account recovery for this candidate. The earlier record below applies only to build 3.

**24 December 2026, 11:56 UTC · 0.3.0 (3)**

[PR #6](https://github.com/theharithsa/statify-mobile-android/pull/6) merged as `6b0ffaf4fdee345a67ab9c12ec31adccafb0ef5f`. All five [Android checks](https://github.com/theharithsa/statify-mobile-android/actions/runs/51571809312) passed for candidate `7ea6959f50f25310f0f759df4560a1b9e59e5170`.

- **Signed bundle** — SHA-256 `4e6785a8cfb3cebe7cd84f48a1e23516954106afbc07580185d113cf033ad7fc`. Play has the matching R8 mapping. The native symbols warning concerns a pre-stripped AndroidX DataStore library.
- **Installation verified** — Google Play (`com.android.vending`) installed version code 3. The delivered APK’s signing certificate matched both fingerprints (SHA-1 and SHA-256) registered in Firebase for Play.
- **Sign-in blocked** — the uncertified emulator stopped at App Check. Real-account sign-in and profile recovery remain unverified. Alpha is staged pending verification under [issue #5](https://github.com/theharithsa/statify-mobile-android/issues/5). There is no production rollout.

## Verify a Play installation

1. Use a Play Protect certified physical phone running Android 8.0 or later. In Play Store settings, check **About → Play Protect certification**. With an enrolled test account, install or update Statify through Google Play and confirm the version in Android’s **App info**.
2. For an upgrade, use a dedicated test profile with synthetic saved thoughts and a multiline note. Keep the installation and session intact. Update from build 11 or 12 to 0.6.1 (13) through Play. Verify the policy renewal and the separate analytics choice. Verify that the saved text, bookmarks, city and reminder choice survive. Confirm that an old news topic does not automatically select a restricted thought category.
3. For a fresh install, review and accept the agreement, then tap **Sign in with Google**. Choose the test account and respond to the separate analytics prompt. For a new profile, search for a city, select it, choose **Skip for now** and tap **See my edition**. Confirm that a thought appears immediately. Check that an ordinary issued edition enables a reaction and that the support entry stays visible when scrolling.
4. Signing out removes device writing and bookmarks. Only on the disposable test account, open **Profile → Sign out**, then sign in with the same account. Confirm the saved city returns. Check reminders separately under [Verify](#verify). Record the build, Android version, certification status, time and outcome without account or device identifiers.

If sign-in fails, keep wider distribution on hold and leave enforcement enabled. The account chooser runs before App Check, which must succeed before Firebase authentication. Compare the challenge, Play Integrity decode and token exchange results for the same attempt.

- **Decode returns 403** — check the linked project and the App Check service agent’s effective access. After permission changes propagate, restart the app process and try once. An exchange error can delay retries in the same process.
- **Decode succeeds but exchange fails** — compare the installed build and device with the configured Play Integrity requirements.

## Read an edition

Follow [Choose your city](#choose-your-city) for foreground lookup or manual search. The app discards the fix after matching. Manual name search and registration use the service. There is no background location request.

### Refresh the city directory

Use the same [GeoNames](https://download.geonames.org/export/dump/) snapshot as the backend, licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Place `cities500.zip` containing `cities500.txt` beside `admin1.txt`, a copy of `admin1CodesASCII.txt`. Preserve its tab-separated country and region key in column one and region name in column two. The generator reads both files locally.

```sh
python3 scripts/prepare_city_centres.py /path/to/cities500.zip
```

Review [the generator](../scripts/prepare_city_centres.py) and its output `app/src/main/res/raw/city_centres.gz` together. It packs the public place ID, coordinates, population and name with a country, time zone and region table. Check IDs and zones against the backend directory and run the [city checks](testing.md#build-17-reader-checks) before shipping a new snapshot.

The city sets the edition clock. Choose categories with active thoughts, or skip this step. A category appears in the picker only when the installed library has an active morning or evening thought for it. **Settings → Personalisation** controls whether categories and style sync. New selections guide future editions. The old topic list does not opt anyone into a category, even when the name matches.

### Read inside Statify

The new design shows a thought and its actions directly on Today. The header shrinks from 68 dp to 48 dp as you scroll. If a previous issued edition is still valid, scroll to **Earlier editions**. Choose **Back to today** to return. Older article and weather fields are ignored and removed when a cached record is read. Expired copies are discarded.

### Talk to someone

Use the pinned **Talk to someone** link from Today, private writing or Profile. The dialog is built into the app and opens offline. For an Indian city, it offers [Tele-MANAS on 14416](https://telemanas.mohfw.gov.in/about/tele-manas), a [free, 24-hour service](https://telemanas.mohfw.gov.in/services). **Dial 14416** opens your phone’s dialler. You choose whether to call. Phone service is required.

[Find A Helpline](https://findahelpline.com/) opens a country directory in your browser. The directory requires internet access. The link carries no personal information. Neither choice depends on what you write.

### Shared edition total

Build 13 and earlier use a manual button. With agreement 3 in builds 14–16, an online opening joins the dated edition once per signed-in account across devices. The same date and morning or evening slot share a total across cities. Only a number of at least three appears. A separate account marker prevents duplicates. Both the marker and total expire 48 hours after the first account joins. Physical cleanup can follow later. Account deletion removes the marker and leaves the aggregate until expiry. The shared total, local days visited, optional analytics and cloud history are separate.

### Morning and evening

Your city sets the clock. The morning edition starts at 6 am and the evening edition at 6 pm. At 1 am on Thursday you still have Wednesday evening’s thought. The next change is at 6 am Thursday. The phone follows the saved city through a daylight saving change. It recalculates the next local boundary instead of adding twelve hours.

Enable **Settings → Notifications → Edition reminders** and grant Android notification access for up to two alerts a day. The app posts a neutral reminder so an older reading cannot appear on the lock screen. Check Android-managed background payloads separately. Alerts depend on connectivity, device settings and the service. There is no scheduled noon or midnight alert.

### Offline reading

Each reader gets a stable order of reviewed thoughts. On one of every three morning and evening turns, the picker looks first for an unseen thought in a chosen category. Otherwise it starts with Emotions, Love, Life and Gentle. If that pool is empty, any remaining eligible line can appear. Business, Rich Mindset and Inventions require explicit selection. A style preference can move a matching line forward only within the next three choices.

After the library check, the existing edition request can wait up to 900 milliseconds before showing a local thought when no valid cache is available. A single current marker records the city, window, source and public thought ID before display. It also prevents a duplicate app-controlled reminder after reading. A reminder can reserve a reviewed thought for Today without displaying its text on the lock screen. Changing cities, withdrawing permission for a restricted category or reaching the next local window can change the choice. Moving cities clears local edition copies and ratings for the previous city while keeping the reader’s seen IDs. **Clear history** still resets this rotation.

Only a current reminder with notifications enabled takes an open app to Today. Tapping it keeps an already visible thought. Launch data cannot provide the text or replace its ID. A foreground reminder carrying an unfamiliar ID uses neutral wording. Android can display background notification payloads itself, before the app runs. Verify those previews separately on a physical phone.

A locally chosen thought stays in place after reconnection or restart unless corrected or withdrawn. Writing for that thought can be included in optional encrypted backup from build 19. The app discards a different server result. A known public ID can be reported when connected. Reactions require an issued edition. The [shared count](#shared-edition-total) belongs to the local edition. Offline joins are never queued. An issued thought can be rated while valid. A sensitive hold suppresses rating and sharing.

### Bookmarks, lines and cloud history

- **Keep it** stores up to 12,000 UTF-16 units per note. The separate one-day recovery area applies from build 19.
- In build 17, use [Profile → Saved → Writing](#read-your-writing) for notes by save date or **Thoughts** for the associated editions. Build 16 grouped writing with thoughts in **Profile → Saved → Thoughts**. Earlier builds used **Profile → Saved thoughts**. Removing a bookmark leaves writing intact. **Delete writing** leaves an existing bookmark intact.
- Private writing is excluded from Android backup, transfers, analytics, reports and AI. See [Writing and backup](#writing-and-backup) for the encrypted backup option.
- In **Settings → Privacy & history**, **Remember editions** controls cached thoughts and the local rotation of recent IDs. Turning it off clears the recent archive. The single visible marker remains until a new edition replaces it or you sign out. Explicit bookmarks and lines have separate storage.
- **Cloud history** starts off. When enabled, the service stores daily records for up to 365 days. These include edition and thought IDs, reactions, bookmark state and whether you kept writing. Letting go clears any earlier writing flag for that note. Rating, saving or writing marks the edition’s local day once. Simply opening it does not. Profile can show thought bookmarks from the latest 31 recorded days alongside device saves. Only actions on issued library thoughts can sync.
- **Clear cloud history** erases the server history and keeps syncing enabled for future pauses. Turn **Cloud history** off to erase it and stop syncing. If the network fails, use **Retry removing cloud history**. Pending actions from the old grant cannot recreate the cleared history.
- This build does not learn from activity or submit pending learning events. **Remove past learned preferences** remains available to withdraw an earlier opt-in. See [privacy and account deletion](https://statify.today/docs/privacy.html).

### Response contract

- Save categories in `topics` with `topicMode` set to `categories`. An older profile without that marker cannot select Business, Rich Mindset or Inventions. A new registration beyond beta capacity returns `RESOURCE_EXHAUSTED`. Remain in setup and allow retry.
- `currentEdition` supplies a `reflection` when `edition` is null. Validate slot 1 or 3, date, edition ID, country, city, zone, expiry, sensitivity, thought and thought ID. The legacy envelope accepts the same fields. Cache only these fields. The next local boundary ends the current display even if the copy in History is still valid. Recheck the original city, time zone and current window when a response returns. Resolve a known ID against the current library, including corrections and withdrawals. Verify active status and slot eligibility. A newer service ID can be received before its library ships on this device.
- `pausePresence` accepts only `join` and the city-local `editionId`. Builds 14 and 15 use a direct authenticated join after agreement 3. Accept null or an integer of at least three. Drop stale responses after a city, account or window change. Never enqueue joins or replay an earlier edition.
- `pauseHistory` accepts `enable`, `disable`, `clear` and `list` using only `op`. For an issued thought, send exactly `op`, `grant`, `editionId` and an allowlisted `action`. Keep it uses `wrote`. Let it go uses `pause` for a fresh draft or `eraseLine` to remove a previously kept flag. Refresh the grant on clear and discard stale queued actions. No retrospective import. Offline-only thoughts without a matching issued ID stay local.

## Verify

Run the Gradle tasks in the README on a disposable emulator. OfflineRunner injects fixtures from the instrumentation package. Verify city lookup, travel, denied permission, Google cancellation, account isolation, private writing, voluntary presence, support destinations, reporting, exports and withdrawal of legacy preferences. For a simulated foreground fix enable only coarse access on a disposable test device, inject a test location and run CityFixTest#optInDeviceLocation with the expectedCountry instrumentation argument. Reset mock providers between cases and remove them afterwards.

On an enrolled installation verify the natural 6 am and 6 pm changes using city time. Check midnight and noon retain the existing edition. If an eligible silent edition allows a test, verify the actual notification and tap-through separately. A test counts toward the delivery limit. Denied permission, quiet settings or the limit can suppress delivery. Never reset an installation under observation.

## Policy and measurement review

Check [Policy notes](https://statify.today/docs/privacy.html) against the candidate. Build 22 uses agreement 5 and asks separately for saved reading sync. Builds 19–21 use version 4. Builds 14–18 use agreement version 3. Build 13 used version 2. Builds 16 and 17 add no analytics events for the Saved views, filters, dates, reopening saved readings or changing bookmarks. Review the Google thumbnail request separately in build 17. Keep its address, image, location fixes, writing and local save times out of logs and analytics. Keep reading IDs and traditions out of usage events. The agreement precedes Google sign-in on upgrade and fresh install. Persist the meaning version and acceptance timestamp on this device. A copy edit alone does not renew the agreement. An unconfirmed exit never deletes a reader. A mismatch after a session expires leaves private writing locked. The original account can return or the reader can request deletion verification through the policy contact.

The startup provider for Firebase is removed. Application startup checks local agreement before restoring a session. The policy link opens the public site on demand. The messaging handlers check agreement before invoking reader operations. Existing server notifications may still be displayed by Android on upgraded devices.

Only a configured, non-debug build for the Statify Firebase project can start usage recording. No ingest token is included. Keep automatic screen tracking, automatic actions, replay, crash reports and Firebase Analytics off. The SDK can attach technical and pseudonymous session data. The device stores a bit per test date and a submission guard. Optional usage covers opening a reflection, good story or evening reading and a distinct-day total for 1–7 January 2027. Counts use the same 6 am boundary as the local edition, or the device clock before city selection. They are cumulative and attempted at most once per day. Do not add them together as daily totals or treat an opt-in sample as the full tester group.

Withdrawal disables recording immediately, cancels pending transport requests where possible and leaves previously accepted batches subject to delivery. The notice must remain visible under Analytics. Consent is cleared on sign-out. Use only synthetic inputs for network checks. A separate signed adapter was verified on 25 December 2026. It was not a distribution build.

**Play review draft.** Check the 18+ audience, policy link, deletion path, optional app interactions and device or other identifiers for analytics, network metadata, and the existing account, cloud history, city and reminder disclosures against the exact signed candidate. Record the verified form and track states in the release issue. Verify report handling and service monitoring separately from the reader’s analytics choice.
