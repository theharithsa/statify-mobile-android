# Statify on Android

## Connect an installation

Google Play uses the application ID `com.theharithsa.statify`. The Java namespace, activity class prefix and instrumentation runner stay under `com.statify.app`. Firebase and share provider authorities follow the installed ID. Use `statifyApplicationId` overrides only for separate development installations.

Supply the matching ignored `app/google-services.json` from Firebase. Use [Google sign-in](https://firebase.google.com/docs/auth/android/google-signin) with the correct package and certificate fingerprints, then re-download the configuration including its web OAuth client. Open Credential Manager from the official Google sign-in button. Authentication and App Check must both succeed. An unconfigured build has no guest or sample account.

Use [debug App Check](https://firebase.google.com/docs/app-check/android/debug-provider) on an isolated debug install. Revoke temporary registrations after testing. For release use [Play Integrity](https://firebase.google.com/docs/app-check/android/play-integrity-provider) with the Play signing certificate, the matching Firebase registration and a Play-installed build. Keep configuration, signing files, tokens and device logs out of git.

## Prepare a Play build

Use a clean checkout of the checked commit and the matching Firebase client file. Export `STATIFY_ANDROID_APP_ID` with the Android app ID allowed by the deployed backend to verify the registration match.

```sh
./gradlew -PstatifyPlayRelease=true :app:bundleRelease
```

The guard checks the Play package, Firebase project number and app ID, Android API key presence and web OAuth client format. If supplied, the environment value must match the Firebase app ID. A plain bundleRelease remains available for isolated CI. These checks neither sign the bundle nor exercise Google authentication. Never upload a leftover artifact from an earlier invocation.

Before rollout, verify the Play signing certificate’s SHA-1 registration for Google sign-in, SHA-256 for App Check and the linked Play Integrity project. Run the [device check](#verify-a-play-installation) on the build delivered by Play. Keep the registered package fixed. If you need a replacement bundle after upload, increment its version code and repeat the checks.

## Internal testing snapshot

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
2. Tap **Sign in with Google** and choose the test account. For a new profile, search for a city, select it, choose **Use city edition only** and tap **See my edition**. Check that a thought is already visible while the app checks local news. On 0.3.1 or newer, **No verified story yet** should still leave a thought on screen.
3. Open **Profile → Sign out**, then sign in with the same account. Confirm the saved city returns. Check reminders separately under [Verify](#verify). Record the build, Android version, certification status, time and outcome without account or device identifiers.

If sign-in fails, keep wider distribution on hold and leave enforcement enabled. The account chooser runs before App Check, which must succeed before Firebase authentication. Compare the challenge, Play Integrity decode and token exchange results for the same attempt.

- **Decode returns 403** — check the linked project and the App Check service agent’s effective access. After permission changes propagate, restart the app process and try once. An exchange error can delay retries in the same process.
- **Decode succeeds but exchange fails** — compare the installed build and device with the configured Play Integrity requirements.

## Read an edition

Choose approximate foreground location or search manually. The city resolver rejects stale fixes, looks up nearby populated places on the phone and sends a city name and country for matching. It discards the coordinates. Confirm the result or correct it manually, particularly near borders. Automatic mode checks again while using the app. A closed app uses the last selected city. No background tracking. The public directory is adapted from [GeoNames cities500](https://download.geonames.org/export/dump/), under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Rebuild the compact name, country, population and centre file with python3 scripts/prepare_city_centres.py cities500.zip and coordinate directory revisions with the backend.

Interests and preferred thought style are optional. The service checks recent local headlines discovered through [GDELT](https://www.gdeltproject.org/) and additional publisher feeds. With interest sync on, a new story must match at least one selected category. Changes apply to the next unissued edition. Without selected interests, the service can offer general news. [Open-Meteo](https://open-meteo.com/) supplies city-centre conditions with rounded temperatures and grouped codes under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) for non-commercial testing. Thoughts are currently in English.

### Read inside Statify

Tap a headline on **Today** or in **History**. Build 7 opens the summary in Statify. Check the publisher and publication time, then read **In brief** for what happened, who is affected and a useful detail beyond the headline. You can select the text.

Look for **AI-assisted summary by Statify** and, where applicable, **News data by The GDELT Project**. The thought and **Report a story or thought** remain available in Statify.

For the full report, tap **Read on** followed by the publisher’s name. Only this tap opens the original article in a compatible app or browser. The publisher controls access to its site. If Statify shows **No browser available**, enable a browser and try again. If you see **This edition is no longer available**, return to Today and open a current headline.

As you scroll, the header shrinks from 68 dp to 48 dp. Scroll to the top to expand it. **Profile** and **Settings** stay visible on Today. In the reader, **Back** returns you to your previous position.

With **Remember editions** enabled, you can reopen a saved summary offline until the edition expires. Opening the publisher page generally requires a connection. If the summary cannot load or has yet to be verified, the thought and publisher link stay visible. Reconnect and tap **Try again** to check for the summary. Clearing history removes locally saved summaries with their editions.

### When the story comes from another city

Starting with build 5, a nearby story shows a label such as **Mysuru · about 128 km away** above the topic and original publisher. If your city has no eligible article, the service can select the nearest city with a suitable story within 200 km. The distance is an estimate between cities. Statify keeps your city, local time and weather at the top and asks for no additional location access. The same label follows the story into its reader and saved history. A broader regional story without a specific city still says **Regional**.

### When news is missing

After sign-in and city setup, **Today** offers a thought immediately. Each six-hour window starts at midnight, 6 am, noon or 6 pm in the saved city. While the app checks news, it can select a line on the device using the date, time and saved writing style. The thought stays visible even without a network connection.

- **No verified story yet** means the service has no approved article for this window. A standalone reflection may appear instead. Tap **Try again** to check for a later update.
- **Couldn’t refresh local news** means the check failed or the service asked for a retry. Reconnect if needed and tap **Try again**. If a valid article is already saved, tap **Saved copy · Tap to retry**. Copies from a different city, a different time window or past their expiry are never used for Today.
- Returning to the foreground on Today rechecks a failed request after one minute or an empty result after ten minutes. A new six-hour window checks for its own story. These checks require no background activity or notification permission.

A standalone reflection is independent of the story archive. It creates no news, rating, report, training event or reminder. Sharing is available for a standalone reflection only when the server marks it non-sensitive. A verified story replaces the standalone view when it arrives.

The user can report a verified story or its accompanying thought in the app. The first preset reason is stored with the unexpired edition. Optional learning records eligible displays, opens, saves and ratings in Firestore. Distressing content, politics and wellness are excluded. Interests and style influence later choices. Turning learning off clears scores and queues deletion of examples. Shared training and advertising are off. Account deletion requires recent Google verification and removes the Statify account. See [privacy and deletion](https://theharithsa.github.io/statify/docs/privacy.html).

### Response contract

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

On a separately enrolled installation, verify midnight, 6 am, noon and 6 pm in the city zone. A first foreground request is silent. When a silent edition exists, enable reminders and request one test reminder from Settings. Confirm the actual notification in Android, tap through and compare the edition. The test consumes one of the four rolling daily sends. No story, permission denial, safety holds or the daily limit can suppress a reminder. Check the next natural slots independently. Never run data-reset tests on an installation under observation.
