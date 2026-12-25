# Statify on Android

## Connect an installation

Google Play uses the application ID `com.theharithsa.statify`. The Java namespace, activity class prefix and instrumentation runner stay under `com.statify.app`. Firebase and share provider authorities follow the installed ID. Use `statifyApplicationId` overrides only for separate development installations.

Supply the matching ignored `app/google-services.json` from Firebase. Use [Google sign-in](https://firebase.google.com/docs/auth/android/google-signin) with the correct package and certificate fingerprints, then re-download the configuration including its web OAuth client. Open Credential Manager from the official Google sign-in button. Authentication and App Check must both succeed. An unconfigured build has no guest or sample account.

Use [debug App Check](https://firebase.google.com/docs/app-check/android/debug-provider) on an isolated debug install. Revoke temporary registrations after testing. For release use [Play Integrity](https://firebase.google.com/docs/app-check/android/play-integrity-provider) with the Play signing certificate, the matching Firebase registration and a Play-installed build. Keep configuration, signing files, tokens and device logs out of git.

## Statify service addresses

From build 9, the app calls `https://statify.today/api/<function>`. [StatifyEndpoint](../app/src/main/java/com/statify/app/StatifyEndpoint.java) defines all 13 destinations. [LiveClient](../app/src/main/java/com/statify/app/LiveClient.java) passes the fixed URL to the [Firebase Functions SDK](https://firebase.google.com/docs/reference/android/com/google/firebase/functions/FirebaseFunctions) so Firebase Auth and App Check still accompany the request. Only the request body carries user choices. Hosting must rewrite each POST directly to its matching callable. The client has no alternate origin.

Version 0.4.2 gives each call its own reference and applies the two-minute client timeout with [setTimeout](https://firebase.google.com/docs/reference/android/com/google/firebase/functions/HttpsCallableReference). In Firebase Functions for Android 23.0.1, the copying method can lose a custom URL before the first request leaves the device. Preserve the original reference. The hosting service can still time out earlier.

The sign-in page and Settings open [Privacy & account deletion](https://statify.today/docs/privacy.html). **Contact Statify** opens the [contact section](https://statify.today/docs/privacy.html#contact). The browser receives no account data in either URL. Google sign-in, Firebase Auth, App Check and messaging still connect to Google. Original articles and credits open their owners’ sites when tapped.

Verify [routing and denial](testing.md#statify-domain) before uploading. If the domain or certificate fails, keep build 8 available while restoring DNS and the last working Hosting release. Preserve all 13 rewrites during future site updates. A recovery build needs a new version code. No account or local data migration is required.

## Prepare a Play build

Use a clean checkout of the checked commit and the matching Firebase client file. Export `STATIFY_ANDROID_APP_ID` with the Android app ID allowed by the deployed backend to verify the registration match.

```sh
./gradlew -PstatifyPlayRelease=true :app:bundleRelease
```

The guard checks the Play package, Firebase project number and app ID, Android API key presence and web OAuth client format. If supplied, the environment value must match the Firebase app ID. A plain bundleRelease remains available for isolated CI. These checks neither sign the bundle nor exercise Google authentication. Never upload a leftover artifact from an earlier invocation.

Before rollout, verify the Play signing certificate’s SHA-1 registration for Google sign-in, SHA-256 for App Check and the linked Play Integrity project. Run the [device check](#verify-a-play-installation) on the build delivered by Play. Keep the registered package fixed. If you need a replacement bundle after upload, increment its version code and repeat the checks.

## Internal testing snapshot

**25 December 2026 · 09:15 IST · Android 0.4.2 (10)**

Google Play showed **Available to internal testers** on the existing Statify Android internal QA list. Build 10 replaced build 9, with no older bundles retained. No closed or production rollout was made. Google Play may display the temporary name `com.theharithsa.statify (unreviewed)`.

- [Issue #28](https://github.com/theharithsa/statify-mobile-android/issues/28) and [PR #29](https://github.com/theharithsa/statify-mobile-android/pull/29) cover the Firebase timeout fix. The tree of [release v0.4.2](https://github.com/theharithsa/statify-mobile-android/releases/tag/v0.4.2) at `908e584cfdd54d8d09390c438e667f08c8b2a6e0` matched the built source at `a5a621caf253998cfe4910e8ec82f552cb2a9290`.
- [Android checks](https://github.com/theharithsa/statify-mobile-android/actions/runs/51718785880) and [foundation](https://github.com/theharithsa/statify-mobile-android/actions/runs/51718785822) passed. Local runs passed 36 JVM, 40 offline API 37 and 66 foundation tests. All 13 live routes rejected unsigned requests.
- The signed upload SHA-256 was `2531c8acb735a169376409e16b987855b9183871113e25f53fc4f923a5414809`. Its embedded R8 mapping matched the retained file. Play flagged missing native symbols for the bundled AndroidX DataStore library.
- The locally signed 9 → 10 upgrade preserved test notes and preferences. The release check still needs a Play-installed update and [certified phone verification](#verify-a-play-installation) for sign-in, profile recovery, city search, the current edition and real reminders. A replacement needs an unused higher version code and the same Firebase and URL safeguards.

**0.4.1 (9)** on the internal track. The closed Alpha release **0.3.0 (3)** was in review. Recheck both tracks before a release decision.

**0.4.2 (10) · draft only**

[Issue #28](https://github.com/theharithsa/statify-mobile-android/issues/28) preserves the original callable URL when applying the two-minute timeout. Build 10 is a local candidate for the installed internal version. No upload, track change or release is part of this draft. Verify the actual signed update from build 9 on a certified device before widening access. Check Google sign-in, profile recovery, city search and the current edition. Confirm version-code availability again before upload.

**0.4.1 (9) · earlier domain change**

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
2. Tap **Sign in with Google** and choose the test account. For a new profile, search for a city, select it, choose **Use city edition only** and tap **See my edition**. Check that a thought is already visible while the app checks local news. On build 8, an empty news result still leaves a thought and private actions visible without a retry prompt.
3. Open **Profile → Sign out**, then sign in with the same account. Confirm the saved city returns. Check reminders separately under [Verify](#verify). Record the build, Android version, certification status, time and outcome without account or device identifiers.

If sign-in fails, keep wider distribution on hold and leave enforcement enabled. The account chooser runs before App Check, which must succeed before Firebase authentication. Compare the challenge, Play Integrity decode and token exchange results for the same attempt.

- **Decode returns 403** — check the linked project and the App Check service agent’s effective access. After permission changes propagate, restart the app process and try once. An exchange error can delay retries in the same process.
- **Decode succeeds but exchange fails** — compare the installed build and device with the configured Play Integrity requirements.

## Read an edition

Choose approximate foreground location or search manually. The city resolver rejects stale fixes, looks up nearby populated places on the phone and sends a city name and country for matching. It discards the coordinates. Confirm the result or correct it manually, particularly near borders. Automatic mode checks again while using the app. A closed app uses the last selected city. No background tracking. The public directory is adapted from [GeoNames cities500](https://download.geonames.org/export/dump/), under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Rebuild the compact name, country, population and centre file with python3 scripts/prepare_city_centres.py cities500.zip and coordinate directory revisions with the backend.

Interests and preferred thought style are optional. The service checks recent local headlines discovered through [GDELT](https://www.gdeltproject.org/) and additional publisher feeds. With interest sync on, a new story must match at least one selected category. Changes apply to the next unissued edition. Without selected interests, the service can offer general news. [Open-Meteo](https://open-meteo.com/) supplies city-centre conditions with rounded temperatures and grouped codes under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) for non-commercial testing. Thoughts are currently in English.

### Read inside Statify

Tap a headline on **Today** or in **History**. Statify opens the summary in the app. Check the publisher and publication time, then read **In brief** for what happened, who is affected and a useful detail beyond the headline. You can select the text.

Look for **AI-assisted summary by Statify** and, where applicable, **News data by The GDELT Project**. The thought and **Report a story or thought** remain available in Statify.

For the full report, tap **Read on** followed by the publisher’s name. Only this tap opens the original article in a compatible app or browser. The publisher controls access to its site. If Statify shows **No browser available**, enable a browser and try again. If you see **This edition is no longer available**, return to Today and open a current headline.

As you scroll, the header shrinks from 68 dp to 48 dp. Scroll to the top to expand it. **Profile** and **Settings** stay visible on Today. In the reader, **Back** returns you to your previous position.

With **Remember editions** enabled, you can reopen a saved summary offline until the edition expires. Opening the publisher page generally requires a connection. If the summary cannot load or has yet to be verified, the thought and publisher link stay visible. Reconnect and tap **Try again** to check for the summary. Clearing history removes locally saved summaries with their editions.

### When the story comes from another city

Starting with build 5, a nearby story shows a label such as **Mysuru · about 128 km away** above the topic and original publisher. If your city has no eligible article, the service can select the nearest city with a suitable story within 200 km. The distance is an estimate between cities. Statify keeps your city, local time and weather at the top and asks for no additional location access. The same label follows the story into its reader and saved history. A broader regional story without a specific city still says **Regional**.

### Morning and evening

Your city sets the clock. The morning edition starts at 6 am and the evening edition at 6 pm. At 1 am on Thursday you still have Wednesday evening’s thought. The next change is at 6 am Thursday. The phone follows the saved city through a daylight saving change. It recalculates the next local boundary instead of adding twelve hours.

Enable **Settings → Notifications → Edition reminders** and grant Android notification access for up to two alerts a day. An approved thought can appear on your lock screen. Sensitive or uncertain editions have a short, neutral alert when a reminder is allowed. Alerts depend on connectivity, device settings and the service. There is no scheduled noon or midnight alert.

### When news is missing

**Today** opens with a reviewed line even if the app is offline. Build 8 bundles 121 active, reviewed thoughts. The morning slot has 60 ordinary choices and 7 gentle ones. The evening slot has 84 ordinary choices and 12 gentle ones. Some lines fit both slots. The server rotates ordinary choices within each slot. The phone follows the same gentle rotation as the server when it has no safety result. An ordinary server edition can be rated or shared, including one without a headline. The app keeps a quiet thought while safety is unknown. It hides sharing and ratings on sensitive editions. Use **Report** to flag an issued thought or story. Local fallback text has no server edition to report.

A missing story leaves the thought and its actions in place. **Settings → Refresh edition** is available for an empty or failed result. If an unexpired article is already saved, **Saved copy · Tap to retry** can refresh it. Returning to Today on a later foreground visit retries a failed request after one minute or checks a quiet window again after ten minutes. These checks need no background permission. An expired or mismatched edition cannot replace Today.

### Bookmarks, lines and cloud history

- Tap the bookmark to save a thought, or tap the pencil to add one optional line of up to 240 characters. Find both under **Profile → Saved thoughts**. Open the pencil to edit a line or choose **Delete line**. Removing a bookmark leaves a private line intact.
- Private writing stays in this installation’s account storage. It is excluded from Android backups and device transfers. Statify sends none of the words to Firebase, AI, feedback, notifications or share cards. Signing out, removing the app or choosing **Delete device saves** erases these local copies. A cloud bookmark can still appear on the phone until you remove it or clear cloud history. The words cannot be recovered from the cloud.
- In **Settings → Privacy & history**, **Remember editions** controls cached stories and summaries until they expire. Turning it off clears the recent archive. Explicit bookmarks and lines have separate storage.
- **Cloud history** starts off. When enabled, the service stores daily records for up to 365 days. These include edition, thought and available story IDs, reactions, bookmark state and whether you wrote. Rating, saving or writing marks the edition’s local day once. Simply opening it does not. Profile can show bookmarks from the latest 31 recorded days alongside device saves. Only actions on issued library thoughts can sync.
- **Clear cloud history** erases the server history and keeps syncing enabled for future pauses. Turn **Cloud history** off to erase it and stop syncing. If the network fails, use **Retry removing cloud history**. Pending actions from the old grant cannot recreate the cleared history.
- **Learn from my activity** is a separate opt-in for eligible story impressions, opens, saves and ratings. Thought-only feedback, written words, sensitive items, politics and wellness are excluded. Turning learning off removes learned scores and queues deletion of examples. The activity does not train a shared model. See [privacy and account deletion](https://statify.today/docs/privacy.html).

### Response contract

The server uses `YYYY-MM-DD-1` for morning and `YYYY-MM-DD-3` for evening. Preserve the four-slot storage format so unexpired older midnight and noon records can still appear in History. An older server’s slot 0 or 2 cannot be treated as a new current edition. The bundled library covers this transition. Coordinate any rollback with the service clock and preserve existing local data.

An issued thought may include a `thoughtId` in either response shape. Save it with a cached story. The `pauseHistory` callable supports `enable`, `disable`, `clear` and `list` using only `op`. For a record, send exactly `op`, `grant`, `editionId` and one allowlisted `action`. Read `historyEnabled` and `historyGrant` from the signed-in profile. A clear rotates the grant. Discard old queued actions on grant changes. Sync only deliberate actions while opted in, with no automatic backfill. The account is derived from the authenticated session.

A verified `currentEdition` result carries the existing `edition` object. If `edition` is null, build 4 also understands an optional sibling `reflection` with `localDate`, `slot`, `editionId`, `city`, `country`, `zone`, `expiresMs`, `sensitive` and `thought`. Validate the city and slot, sensitivity, expiry and text before display. Standalone reflections stay in memory. A `newsStatus` of `quiet` or a legacy null edition is an empty result. `retry` and `unavailable` indicate temporary failure. Local copy covers absent or invalid data, including earlier servers. The client never synthesizes a headline or a publisher.

For a nearby story, build 5 accepts `scope: "region"` with both `storyCity` and `distanceKm`. The city is a distinct name of up to 128 characters. The distance is a whole number from 1 to 200. Both fields survive the same cache checks as the story. Keep `publisher` unchanged. The confirmed `city`, `country` and `zone` still identify the reader’s edition. An incomplete pair, invalid distance or pair attached to a local story fails validation. Omitting both fields preserves older editions.

Build 7 accepts an optional `edition.article` with two required fields.

| Field | Requirement |
| --- | --- |
| `url` | Exactly the HTTPS source URL on the verified edition. Only an explicit tap can open the publisher page. |
| `summary` | Plain text of 60–600 UTF-16 code units with a concrete detail beyond the headline. |

Reject markup, embedded links, control characters and repeated headlines. Ignore legacy `paragraphs` and retain a valid summary from an older payload. An invalid optional summary leaves the edition and thought intact.

Use the embedded summary first, then a saved copy for the same unexpired edition and source. **Remember editions** controls the local copy. The service separately stores approved summaries in Firestore so eligible readers of the same report receive the same text. Readers access those summaries through their own authenticated editions. Clearing local history does not remove the shared summary.

If both copies are missing, send only `editionId` to the authenticated `readArticle` callable. Success returns `article` in the same shape. When `article` is null and `status` is `pending`, check again after two seconds and then four seconds. Offer a manual retry on `retry` or `unavailable`. Ignore late results after navigation, an account or city change, or expiry.

Require an HTTPS article path on a public hostname without user information or a custom port. Check the owner, city and expiry again at the time of the tap. For the publisher link, send the verified edition URL via Android `ACTION_VIEW` with `CATEGORY_BROWSABLE`. Never derive a destination from summary text or add account, location or tracking data to the URL.

## Verify

Run the Gradle tasks in the README on a disposable emulator. OfflineRunner injects fixtures from the instrumentation package. Verify city lookup, travel, denied permission, Google cancellation, account isolation, native reader, reporting, exports and learning withdrawal. For a simulated foreground fix enable only coarse access on a disposable test device, inject a test location and run CityFixTest#optInDeviceLocation with the expectedCountry instrumentation argument. Reset mock providers between cases and remove them afterwards.

On an enrolled installation verify the natural 6 am and 6 pm changes using city time. Check midnight and noon retain the existing edition. If an eligible silent edition allows a test, verify the actual notification and tap-through separately. A test counts toward the delivery limit. Denied permission, quiet settings or the limit can suppress delivery. Never reset an installation under observation.
