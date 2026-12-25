# Statify on Android

## Android 0.6.0 · build 12

[Issue #40](https://github.com/theharithsa/statify-mobile-android/issues/40) tracks the two test releases and their evidence. Build from the integrated reader tree with the matching Firebase client. Verify the package, upload certificate, version and embedded mapping against the signed bundle. Keep the automation disabled. Confirm that the [policy](https://statify.today/docs/privacy.html) describes both builds and that the deletion links work.

Use Google Play internal testing first. Update build 11 in place, decline analytics and verify sign-in, account isolation, saved writing and the two edition windows. Check the January dates on an isolated fixture. Promote the same bundle to the existing closed group only after verification. Record review, availability and installation separately. For a regression stop promotion and ship the last verified source with a higher code.

## Connect an installation

Google Play uses the application ID `com.theharithsa.statify`. The Java namespace, activity class prefix and instrumentation runner stay under `com.statify.app`. Firebase and share provider authorities follow the installed ID. Use `statifyApplicationId` overrides only for separate development installations.

Supply the matching ignored `app/google-services.json` from Firebase. Use [Google sign-in](https://firebase.google.com/docs/auth/android/google-signin) with the correct package and certificate fingerprints, then re-download the configuration including its web OAuth client. Open Credential Manager from the official Google sign-in button. Authentication and App Check must both succeed. An unconfigured build has no guest or sample account.

Use [debug App Check](https://firebase.google.com/docs/app-check/android/debug-provider) on an isolated debug install. Revoke temporary registrations after testing. For release use [Play Integrity](https://firebase.google.com/docs/app-check/android/play-integrity-provider) with the Play signing certificate, the matching Firebase registration and a Play-installed build. Keep configuration, signing files, tokens and device logs out of git.

## Daily card and Play disclosure draft

The January review build starts with the card visible and closed. The seven mornings from 1 through 7 January 2027 and eleven evening passages are packaged for offline use. The first evening rotation starts on 1 January. After midnight the preceding evening continues until 6 am in the selected city. No updates or story appear when the local switch is off. Bookmarks survive switching off and never sync.

For other mornings the app may request the same bounded file from https://statify.today/good-things.json for every reader. The host sees the network address and time. The request carries no account, location, preferences or writing. Disabled or malformed updates are omitted. The remote switch covers only downloaded material. The January package is independent and would require a build update to withdraw globally. Keep public updates disabled during review.

**Play disclosure draft.** Statify shows named sources and takes responsibility for AI summaries. Reader-initiated source navigation opens the publisher. Sharing exports an attributed image only when chosen. Review the actual signed build and the AI reporting, age and data disclosures before submission. Verify a real disabled Hosting response and the [acceptance checks](testing.md#daily-card-checks).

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

Choose **Keep it** to save your words on this phone. Choose **Let it go** to release them without saving them. Your writing stays out of cloud history, even when you turn history on.

Tap **I’m here** to join others in this edition. When at least three people have joined, you can see how many paused. You can also use **Talk to someone** to find support whenever you want.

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
2. For an upgrade, use a dedicated test profile with synthetic saved thoughts and a multiline note. Keep the installation and session intact. Update from 0.4.2 (10) to 0.5.0 (11) through Play. Also check the direct 9 → 11 path where available. Verify that the saved text, bookmarks, city and reminder choice survive. Confirm that an old news topic does not automatically select a restricted thought category.
3. For a fresh install, tap **Sign in with Google** and choose the test account. For a new profile, search for a city, select it, choose **Skip for now** and tap **See my edition**. Confirm that a thought appears immediately. Check that an ordinary issued edition enables a reaction and that the support entry stays visible when scrolling.
4. Signing out removes device writing and bookmarks. Only on the disposable test account, open **Profile → Sign out**, then sign in with the same account. Confirm the saved city returns. Check reminders separately under [Verify](#verify). Record the build, Android version, certification status, time and outcome without account or device identifiers.

If sign-in fails, keep wider distribution on hold and leave enforcement enabled. The account chooser runs before App Check, which must succeed before Firebase authentication. Compare the challenge, Play Integrity decode and token exchange results for the same attempt.

- **Decode returns 403** — check the linked project and the App Check service agent’s effective access. After permission changes propagate, restart the app process and try once. An exchange error can delay retries in the same process.
- **Decode succeeds but exchange fails** — compare the installed build and device with the configured Play Integrity requirements.

## Read an edition

Choose approximate foreground location or search manually. The city resolver rejects stale fixes, looks up nearby populated places on the phone and sends a city name and country for matching. It discards the coordinates. Confirm the result or correct it manually, particularly near borders. Automatic mode checks again while using the app. A closed app uses the last selected city. No background tracking. The public directory is adapted from [GeoNames cities500](https://download.geonames.org/export/dump/), under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Rebuild the compact name, country, population and centre file with python3 scripts/prepare_city_centres.py cities500.zip and coordinate directory revisions with the backend.

The city sets the edition clock. Choose categories with active thoughts, or skip this step. A category appears in the picker only when the installed library has an active morning or evening thought for it. **Settings → Personalisation** controls whether categories and style sync. New selections guide future editions. The old topic list does not opt anyone into a category, even when the name matches.

### Read inside Statify

The new design shows a thought and its actions directly on Today. The header shrinks from 68 dp to 48 dp as you scroll. If a previous issued edition is still valid, scroll to **Earlier editions**. Choose **Back to today** to return. Older article and weather fields are ignored and removed when a cached record is read. Expired copies are discarded.

### Talk to someone

Use the pinned **Talk to someone** link from Today, private writing or Profile. The dialog is built into the app and opens offline. For an Indian city, it offers [Tele-MANAS on 14416](https://telemanas.mohfw.gov.in/about/tele-manas), a [free, 24-hour service](https://telemanas.mohfw.gov.in/services). **Dial 14416** opens your phone’s dialler. You choose whether to call. Phone service is required.

[Find A Helpline](https://findahelpline.com/) opens a country directory in your browser. The directory requires internet access. The link carries no personal information. Neither choice depends on what you write.

### I’m here

Opening Today can read the count. Only tapping **I’m here** joins the count. This is independent of cloud history. An aggregate stores a number without names, plus an expiry. The service uses a separate account marker to prevent duplicate joins for the same edition. Both expire after two days. With fewer than three participants or no confirmed count, no number appears. If a join fails, you’ll see “You’re here. That’s enough.” Reconnect and tap again to join the current edition. A failed tap never carries into the next edition.

### Morning and evening

Your city sets the clock. The morning edition starts at 6 am and the evening edition at 6 pm. At 1 am on Thursday you still have Wednesday evening’s thought. The next change is at 6 am Thursday. The phone follows the saved city through a daylight saving change. It recalculates the next local boundary instead of adding twelve hours.

Enable **Settings → Notifications → Edition reminders** and grant Android notification access for up to two alerts a day. An approved thought can appear on your lock screen. Sensitive or uncertain editions have a short, neutral alert when a reminder is allowed. Alerts depend on connectivity, device settings and the service. There is no scheduled noon or midnight alert.

### Offline reading

Each reader gets a stable order of reviewed thoughts. On one of every three morning and evening turns, the picker looks first for an unseen thought in a chosen category. Otherwise it starts with Emotions, Love, Life and Gentle. If that pool is empty, any remaining eligible line can appear. Business, Rich Mindset and Inventions require explicit selection. A style preference can move a matching line forward only within the next three choices.

The phone gives a fast response up to 900 milliseconds before showing a local thought when no valid cache is available. A single current marker records the city, window, source and public thought ID before display. It also prevents a duplicate app-controlled reminder after reading. If an app-controlled reminder shows a reviewed thought first, Today opens on that thought. Changing cities, withdrawing permission for a restricted category or reaching the next local window can change the choice. Moving cities clears local edition copies and ratings for the previous city while keeping the reader’s seen IDs. **Clear history** still resets this rotation.

Only a current reminder with notifications enabled takes an open app to Today. Tapping it keeps an already visible thought. Launch data cannot provide the text or replace its ID. A foreground reminder carrying an unfamiliar ID uses neutral wording. Android can display background notification payloads itself, before the app runs. Verify those previews separately on a physical phone.

A local thought stays in place after reconnection or restart. Saves and writing for that thought stay on this phone. The app discards a different server result and offers no reaction or reporting controls for an unverified thought. The shared count belongs to the local edition, so you can still join it with a deliberate tap. An issued thought can be rated and reported while valid. A sensitive hold suppresses rating and sharing.

### Bookmarks, lines and cloud history

- **Keep it** stores up to 12,000 UTF-16 units per note with paragraph breaks intact. Earlier single lines remain editable. **Let it go** clears the text immediately. The empty editor fades away when motion is enabled. When replacing kept writing, deletion requires confirmation. **Back** asks before discarding edits. A same-process interruption can restore unfinished writing on this screen. Closing the process loses unkept words. Only a successful local save dismisses the editor and marks writing as kept. If the edition changes while you write, your note belongs to the edition you started with. Both explicit choices count as a pause. No draft is written to saved instance state or disk.
- **Profile → Saved thoughts** contains bookmarks and kept writing. Removing a bookmark leaves writing intact. **Delete writing** leaves an existing bookmark intact.
- Private writing stays in this installation’s account storage. It is excluded from Android backups and device transfers. Statify sends none of the words to Firebase, AI, feedback, notifications or share cards. Signing out, removing the app or choosing **Delete device saves** erases these local copies. Sign-out also dismisses posted notifications, clears the pending history queue and removes temporary share images. Images you saved to your photo library are yours to keep. A cloud bookmark can still appear on the phone until you remove it or clear cloud history. The words cannot be recovered from the cloud.
- In **Settings → Privacy & history**, **Remember editions** controls cached thoughts and the local rotation of recent IDs. Turning it off clears the recent archive. The single visible marker remains until a new edition replaces it or you sign out. Explicit bookmarks and lines have separate storage.
- **Cloud history** starts off. When enabled, the service stores daily records for up to 365 days. These include edition and thought IDs, reactions, bookmark state and whether you kept writing. Letting go clears any earlier writing flag for that note. Rating, saving or writing marks the edition’s local day once. Simply opening it does not. Profile can show bookmarks from the latest 31 recorded days alongside device saves. Only actions on issued library thoughts can sync.
- **Clear cloud history** erases the server history and keeps syncing enabled for future pauses. Turn **Cloud history** off to erase it and stop syncing. If the network fails, use **Retry removing cloud history**. Pending actions from the old grant cannot recreate the cleared history.
- This build does not learn from activity or submit pending learning events. **Remove past learned preferences** remains available to withdraw an earlier opt-in. See [privacy and account deletion](https://statify.today/docs/privacy.html).

### Response contract

- Save categories in `topics` with `topicMode` set to `categories`. An older profile without that marker cannot select Business, Rich Mindset or Inventions. A new registration beyond beta capacity returns `RESOURCE_EXHAUSTED`. Remain in setup and allow retry.
- `currentEdition` supplies a `reflection` when `edition` is null. Validate slot 1 or 3, date, edition ID, country, city, zone, expiry, sensitivity, thought and thought ID. The legacy envelope accepts the same fields. Cache only these fields. The next local boundary ends the current display even if the copy in History is still valid. Recheck the original city, time zone and current window when a response returns. An ID already in the installed library must still be active, eligible for that slot and match its reviewed text exactly. A newer service ID can be received before its library ships on this device.
- `pausePresence` requires a Boolean `join` and the current city-local `editionId` such as `2026-01-01-1`. A join bypasses the history queue. A mismatched window requires a fresh tap. Accept a null count or an integer of at least three. Ignore responses after an account, city or edition change. The client uses an authenticated callable for both reads and writes.
- `pauseHistory` accepts `enable`, `disable`, `clear` and `list` using only `op`. For an issued thought, send exactly `op`, `grant`, `editionId` and an allowlisted `action`. Keep it uses `wrote`. Let it go uses `pause` for a fresh draft or `eraseLine` to remove a previously kept flag. Refresh the grant on clear and discard stale queued actions. No retrospective import. Offline-only thoughts without a matching issued ID stay local.

## Verify

Run the Gradle tasks in the README on a disposable emulator. OfflineRunner injects fixtures from the instrumentation package. Verify city lookup, travel, denied permission, Google cancellation, account isolation, private writing, voluntary presence, support destinations, reporting, exports and withdrawal of legacy preferences. For a simulated foreground fix enable only coarse access on a disposable test device, inject a test location and run CityFixTest#optInDeviceLocation with the expectedCountry instrumentation argument. Reset mock providers between cases and remove them afterwards.

On an enrolled installation verify the natural 6 am and 6 pm changes using city time. Check midnight and noon retain the existing edition. If an eligible silent edition allows a test, verify the actual notification and tap-through separately. A test counts toward the delivery limit. Denied permission, quiet settings or the limit can suppress delivery. Never reset an installation under observation.

## Policy and measurement review

The January candidate links to the [policy notes](https://statify.today/docs/privacy.html). Coordinate version 1 with website draft #43 before releasing. Persist the meaning version and acceptance timestamp on this device. A copy edit alone does not renew the agreement. An unconfirmed exit never deletes a reader. A mismatch after a session expires leaves private writing locked. The original account can return or the reader can request deletion verification through the policy contact.

The startup provider for Firebase is removed. Application startup checks local agreement before restoring a session. The policy link opens the public site on demand. The messaging handlers check agreement before invoking reader operations. Existing server notifications may still be displayed by Android on upgraded devices.

Only a configured, non-debug build for the Statify Firebase project can start usage recording. No ingest token is included. Keep automatic screen tracking, automatic actions, replay, crash reports and Firebase Analytics off. The SDK can attach technical and pseudonymous session data. The device stores a bit per test date and a submission guard. Counts use the selected city, or device time before city selection. They are cumulative and attempted at most once per day. Do not add them together as daily totals or treat an opt-in sample as the full tester group.

Withdrawal disables recording immediately, cancels pending transport requests where possible and leaves previously accepted batches subject to delivery. The notice must remain visible under Analytics. Consent is cleared on sign-out. Use only synthetic inputs for network checks. A separate signed adapter was verified on 25 December 2026. It was not a distribution build.

**Play review draft.** Check the 18+ audience, policy link, deletion path, optional app interactions and device or other identifiers for analytics, network metadata, and the existing account, cloud history, city and reminder disclosures against the exact signed candidate. Record the verified form and track states in the release issue. Backend telemetry stays off.
