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

**24 December 2026, 11:56 UTC · 0.3.0 (3)**

[PR #6](https://github.com/theharithsa/statify-mobile-android/pull/6) merged as `6b0ffaf4fdee345a67ab9c12ec31adccafb0ef5f`. All five [Android checks](https://github.com/theharithsa/statify-mobile-android/actions/runs/51571809312) passed for candidate `7ea6959f50f25310f0f759df4560a1b9e59e5170`.

- **Signed bundle** — SHA-256 `4e6785a8cfb3cebe7cd84f48a1e23516954106afbc07580185d113cf033ad7fc`. Play has the matching R8 mapping. The native symbols warning concerns a pre-stripped AndroidX DataStore library.
- **Installation verified** — Google Play (`com.android.vending`) installed version code 3. The delivered APK’s signing certificate matched both fingerprints (SHA-1 and SHA-256) registered in Firebase for Play.
- **Sign-in blocked** — the uncertified emulator stopped at App Check. Real-account sign-in and profile recovery remain unverified. Alpha is staged pending verification under [issue #5](https://github.com/theharithsa/statify-mobile-android/issues/5). There is no production rollout.

## Verify a Play installation

1. Use a Play Protect certified physical phone running Android 8.0 or later. In Play Store settings, check **About → Play Protect certification**. With an enrolled test account, install or update Statify through Google Play and confirm the version in Android’s **App info**.
2. Tap **Sign in with Google** and choose the test account. For a new profile, search for a city, select it, choose **Use city edition only** and tap **See my edition**. Confirm the edition request completes. **No verified story yet** is a valid empty result.
3. Open **Profile → Sign out**, then sign in with the same account. Confirm the saved city returns. Check reminders separately under [Verify](#verify). Record the build, Android version, certification status, time and outcome without account or device identifiers.

If sign-in fails, keep wider distribution on hold and leave enforcement enabled. The account chooser runs before App Check, which must succeed before Firebase authentication. Compare the challenge, Play Integrity decode and token exchange results for the same attempt.

- **Decode returns 403** — check the linked project and the App Check service agent’s effective access. After permission changes propagate, restart the app process and try once. An exchange error can delay retries in the same process.
- **Decode succeeds but exchange fails** — compare the installed build and device with the configured Play Integrity requirements.

## Read an edition

Choose approximate foreground location or search manually. The city resolver rejects stale fixes, looks up nearby populated places on the phone and sends a city name and country for matching. It discards the coordinates. Confirm the result or correct it manually, particularly near borders. Automatic mode checks again while using the app. A closed app uses the last selected city. No background tracking. The public directory is adapted from [GeoNames cities500](https://download.geonames.org/export/dump/), under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Rebuild the compact name, country, population and centre file with python3 scripts/prepare_city_centres.py cities500.zip and coordinate directory revisions with the backend.

Interests and preferred thought style are optional. The service checks recent local headlines discovered through [GDELT](https://www.gdeltproject.org/) and additional publisher feeds. It credits the original publisher and links out from the native article view. Regional or general local matches are labelled. [Open-Meteo](https://open-meteo.com/) supplies city-centre conditions with rounded temperatures and grouped codes under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) for non-commercial testing. A missing or unsafe story can leave an empty window. Never fill it with a demonstration story. The current generation language is English.

The user can report a story or thought in the app. The first preset reason is stored with the unexpired edition. Optional learning records eligible displays, opens, saves and ratings in Firestore. Distressing content, politics and wellness are excluded. Interests and style influence later choices. Turning learning off clears scores and queues deletion of examples. Shared training and advertising are off. Account deletion requires recent Google verification and removes the Statify account. See [privacy and deletion](https://theharithsa.github.io/statify/docs/privacy.html).

## Verify

Run the Gradle tasks in the README on a disposable emulator. OfflineRunner injects fixtures from the instrumentation package. Verify city lookup, travel, denied permission, Google cancellation, account isolation, native reader, reporting, exports and learning withdrawal. For a simulated foreground fix enable only coarse access on a disposable test device, inject a test location and run CityFixTest#optInDeviceLocation with the expectedCountry instrumentation argument. Reset mock providers between cases and remove them afterwards.

On a separately enrolled installation, verify midnight, 6 am, noon and 6 pm in the city zone. A first foreground request is silent. When a silent edition exists, enable reminders and request one test reminder from Settings. Confirm the actual notification in Android, tap through and compare the edition. The test consumes one of the four rolling daily sends. No story, permission denial, safety holds or the daily limit can suppress a reminder. Check the next natural slots independently. Never run data-reset tests on an installation under observation.
